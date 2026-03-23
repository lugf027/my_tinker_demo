# Tinker 热修复接入说明

> 基于 [腾讯 Tinker](https://github.com/Tencent/tinker) `1.9.15.1`，适配本项目（MyTinkerDemo）。

---

## 目录

1. [版本要求](#1-版本要求)
2. [改动文件一览](#2-改动文件一览)
3. [接入详解](#3-接入详解)
4. [完整操作指引](#4-完整操作指引)
5. [Demo 操作面板](#5-demo-操作面板)
6. [架构说明](#6-架构说明)
7. [注意事项](#7-注意事项)
8. [已知兼容性问题](#8-已知兼容性问题)

---

## 1. 版本要求

| 组件 | 版本 |
|------|------|
| Tinker | `1.9.15.1` |
| Android Gradle Plugin (AGP) | `8.9.3` |
| Gradle Wrapper | `8.11.1` |
| compileSdk / targetSdk | `35` |
| minSdk | `23` |
| Java | `11` |

> ⚠️ **重要兼容性说明**：Tinker `1.9.15.1` 的 Gradle 插件内部使用了 `android.applicationVariants` 和 Groovy `XmlParser`，这两个 API 在 AGP 9.x / Gradle 9.x 中已被移除。因此本项目将 AGP 从 `9.0.1` 降级为 `8.9.3`，Gradle 从 `9.2.1` 降级为 `8.11.1`。

---

## 2. 改动文件一览

| 文件 | 改动类型 | 说明 |
|------|----------|------|
| `gradle/wrapper/gradle-wrapper.properties` | 修改 | Gradle 降级至 `8.11.1` |
| `gradle/libs.versions.toml` | 修改 | AGP 降至 `8.9.3`；新增 Tinker 版本 `1.9.15.1`、lib/anno/plugin 声明 |
| `settings.gradle.kts` | 修改 | 添加 `resolutionStrategy`，将 `com.tencent.tinker.patch` 插件 ID 映射到 Maven artifact |
| `build.gradle.kts`（根） | 修改 | 引入 `tinker.patch` 插件（`apply false`） |
| `app/build.gradle.kts` | 修改 | 应用插件、添加依赖、配置签名、注入 `TINKER_ID`、引入 `tinker.gradle` |
| `app/tinker.gradle` | **新增** | Tinker 补丁构建全量配置（dex/res/lib 策略、备份任务） |
| `app/src/main/AndroidManifest.xml` | 修改 | 指定 `android:name=".MyApplication"`；注册 `TinkerPatchService`（含 `tools:replace`） |
| `app/proguard-rules.pro` | 修改 | 添加 Tinker 混淆保留规则 |
| `MyApplicationLike.java` | **新增** | 真正的 Application 逻辑类（`@DefaultLifeCycle` 注解驱动） |
| `MyApplication.java` | **自动生成** | 注解处理器编译期自动生成的壳 Application，**无需手动创建** |
| `TinkerManager.java` | **新增** | 封装安装 / 应用补丁 / 清除补丁 / 状态查询 |
| `ResultServiceImpl.java` | **新增** | 补丁合成结果回调 Service，合成成功后自动杀进程重启 |
| `SettingsViewModel.java` | 修改 | 改为 `AndroidViewModel`，暴露补丁操作方法 |
| `SettingsFragment.java` | 修改 | 接入 ViewModel，处理运行时存储权限 |
| `fragment_settings.xml` | 修改 | 热修复操作面板 UI（状态展示 / 应用补丁 / 清除补丁） |

---

## 3. 接入详解

### 3.1 依赖声明（`gradle/libs.versions.toml`）

```toml
[versions]
agp    = "8.9.3"
tinker = "1.9.15.1"

[libraries]
tinker-android-lib  = { group = "com.tencent.tinker", name = "tinker-android-lib",  version.ref = "tinker" }
tinker-android-anno = { group = "com.tencent.tinker", name = "tinker-android-anno", version.ref = "tinker" }

[plugins]
tinker-patch = { id = "com.tencent.tinker.patch", version.ref = "tinker" }
```

### 3.2 插件解析映射（`settings.gradle.kts`）

`tinker-patch-gradle-plugin` 未发布 Gradle Plugin Marker，需在 `pluginManagement` 中手动映射：

```kotlin
pluginManagement {
    resolutionStrategy {
        eachPlugin {
            if (requested.id.id == "com.tencent.tinker.patch") {
                useModule("com.tencent.tinker:tinker-patch-gradle-plugin:${requested.version}")
            }
        }
    }
}
```

### 3.3 模块级配置（`app/build.gradle.kts`）

```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.tinker.patch)         // Tinker 补丁插件
}

android {
    signingConfigs {
        // 本地开发用 debug keystore 签名 release 包，方便 adb install
        // 生产环境请替换为正式 keystore
        create("releaseWithDebugKey") {
            storeFile     = file("${System.getProperty("user.home")}/.android/debug.keystore")
            storePassword = "android"
            keyAlias      = "androiddebugkey"
            keyPassword   = "android"
        }
    }

    buildTypes {
        debug {
            manifestPlaceholders["TINKER_ID"] = "debug-${defaultConfig.versionName}"
        }
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            manifestPlaceholders["TINKER_ID"] = defaultConfig.versionName.toString()
            signingConfig = signingConfigs.getByName("releaseWithDebugKey")
        }
    }
}

dependencies {
    implementation(libs.tinker.android.lib)       // Tinker 运行时库
    annotationProcessor(libs.tinker.android.anno) // 注解处理器（生成壳 Application）
}

apply(from = "tinker.gradle") // 补丁构建配置
```

> **签名说明**：release APK 必须签名才能安装。`useSign = true` 时，补丁包签名自动继承 `buildTypes.release.signingConfig`，无需在 `tinker.gradle` 中重复配置。

### 3.4 补丁构建配置（`app/tinker.gradle`）

核心配置项：

```groovy
// 制作补丁前填入 base APK 的备份目录名
ext.baseApkDir = ""   // 例如 "2026-03-20_14-30"

tinkerPatch {
    oldApk     = bakApkFile("app-release.apk")
    useSign    = true   // 补丁签名自动继承 buildTypes.release.signingConfig

    buildConfig {
        tinkerId             = "${project.android.defaultConfig.versionName}"
        applyMapping         = bakApkFile("app-release-mapping.txt")
        applyResourceMapping = bakApkFile("app-release-R.txt")
    }

    dex {
        dexMode = "jar"
        loader  = [
            "com.tencent.tinker.loader.*",
            "io.github.lugf027.mytinkerdemo.MyApplication"  // ★ 壳 Application 必须在此
        ]
    }
}
```

### 3.5 Application 层

Tinker 要求将 Application 逻辑迁移到 `DefaultApplicationLike` 子类，由注解处理器自动生成壳 Application：

```java
@DefaultLifeCycle(
    application = "io.github.lugf027.mytinkerdemo.MyApplication",
    flags = ShareConstants.TINKER_ENABLE_ALL
)
public class MyApplicationLike extends DefaultApplicationLike {

    @Override
    public void onBaseContextAttached(Context base) {
        super.onBaseContextAttached(base);
        TinkerManager.installTinker(this); // 必须在此处安装
    }
}
```

> `MyApplication.java` 由注解处理器自动生成，**不要手动创建同名文件**。

### 3.6 AndroidManifest.xml

```xml
<application android:name=".MyApplication" ...>

    <!-- tools:replace 覆盖 AAR 自带的 process 声明，避免合并冲突 -->
    <service
        android:name="com.tencent.tinker.lib.service.TinkerPatchService"
        android:exported="false"
        android:process=":tinker_patch"
        tools:replace="android:process" />

</application>
```

---

## 4. 完整操作指引

### 第一步：构建 base APK（基准包）

```bash
./gradlew assembleRelease
```

### 第二步：备份 base APK

```bash
./gradlew tinkerBackup
```

备份文件将保存到 `app/bakApk/<yyyy-MM-dd_HH-mm>/`：

```
app/bakApk/2026-03-20_14-30/
├── app-release.apk
├── app-release-mapping.txt   # 开启混淆时存在
└── app-release-R.txt
```

### 第三步：安装 base APK 到设备

```bash
adb install app/build/outputs/apk/release/app-release.apk
```

### 第四步：修改代码（模拟 Bug 修复）

修改任意 Java 代码（不支持 AndroidManifest 变更、四大组件增删）。

### 第五步：配置补丁构建路径

打开 `app/tinker.gradle`，将 `ext.baseApkDir` 改为备份目录名：

```groovy
ext.baseApkDir = "2026-03-20_14-30"  // 改为你的实际目录名
```

### 第六步：生成补丁包

```bash
./gradlew tinkerPatchRelease
```

补丁输出位置：

```
app/build/outputs/apk/tinkerPatch/release/
├── patch_signed_7zip.apk   # 7zip 压缩（体积更小，推荐）
└── patch_signed.apk        # 标准签名包
```

### 第七步：推送补丁到设备

```bash
adb push app/build/outputs/apk/tinkerPatch/release/app-release-patch_signed.apk /sdcard/Downloads/patch_signed.apk
```

### 第八步：在 App 内应用补丁

打开 App → **Settings 页面** → 确认路径为 `/sdcard/patch_signed.apk` → 点击「**应用补丁**」。

合成成功后 App 自动重启，重启后修复内容即刻生效。

---

## 5. Demo 操作面板

Settings 页面提供了完整的热修复演示 UI：

| 功能 | 说明 |
|------|------|
| **当前状态** | 显示 Tinker 是否已安装、补丁是否已加载 |
| **补丁文件路径** | 可编辑的补丁 `.apk` 绝对路径，默认 `/sdcard/patch_signed.apk` |
| **应用补丁** | 触发补丁合成，成功后自动重启生效 |
| **清除补丁** | 清除已合成的补丁，重启后恢复原始版本 |
| **刷新状态** | 手动刷新当前补丁状态 |

---

## 6. 架构说明

```
┌──────────────────────────────────────┐
│  MyApplication（壳，编译期自动生成）    │  ← AndroidManifest android:name
└──────────────────┬───────────────────┘
                   │ 委托
┌──────────────────▼───────────────────┐
│         MyApplicationLike            │  ← 真正的 Application 逻辑
│   onBaseContextAttached()            │
│     └─ TinkerManager.installTinker() │
└──────────────────┬───────────────────┘
                   │
     ┌─────────────┼─────────────────┐
     │             │                 │
┌────▼────┐  ┌─────▼──────┐  ┌──────▼──────────────┐
│ Tinker  │  │  Tinker    │  │  ResultServiceImpl   │
│ Manager │  │  SDK 合成   │  │  :tinker_patch 进程  │
│         │  │  引擎       │  │  合成成功→杀进程重启   │
└────┬────┘  └────────────┘  └─────────────────────┘
     │
┌────▼──────────────┐
│  SettingsFragment │  ← Demo 操作面板
│  SettingsViewModel│
└───────────────────┘
```

---

## 7. 注意事项

| 事项 | 说明 |
|------|------|
| **每次出包都要备份** | base APK、mapping、R.txt 三件套缺一不可，否则补丁无法制作 |
| **versionCode 必须一致** | 补丁只能应用于完全相同 `versionCode` 的 base APK |
| **tinkerId 必须一致** | 补丁包的 `tinkerId` 必须与 base APK 中写入的完全相同 |
| **不支持的变更** | AndroidManifest 修改、四大组件增删、SO 新增均不支持热修复 |
| **release APK 必须签名** | 未签名的 APK 无法安装（`INSTALL_PARSE_FAILED_NO_CERTIFICATES`）；本项目复用 debug.keystore，生产环境须换正式 keystore |
| **补丁与 base APK 签名必须一致** | `useSign = true` 时 Tinker 自动校验，签名不一致则补丁拒绝加载 |
| **混淆开启时** | `applyMapping` 必须指向正确的 `mapping.txt`，否则补丁合成失败 |
| **生产环境建议** | 补丁应从自有服务端下发，本 Demo 使用 `adb push` 模拟本地加载 |
| **进程隔离** | `TinkerPatchService` 运行在 `:tinker_patch` 独立进程，合成失败不影响主进程 |

---

## 8. 已知兼容性问题

| 问题 | 根因 | 解决方案 |
|------|------|----------|
| `applicationVariants` 不存在 | AGP 9.x 移除了该 API | AGP 降至 `8.9.3` |
| `groovy/util/XmlParser` ClassNotFound | Gradle 9.x 移除了 Groovy 内置模块 | Gradle 降至 `8.11.1` |
| Tinker 插件找不到 | `tinker-patch-gradle-plugin` 未发布 Plugin Marker | 在 `settings.gradle.kts` 中添加 `resolutionStrategy` 映射 |
| Manifest 合并冲突（`android:process`） | Tinker AAR 自带 Service 声明与项目冲突 | 在 Service 标签添加 `tools:replace="android:process"` |
| `tinkerId is not set` | Tinker 插件要求在 `buildConfig.tinkerId` 显式声明 | 在 `tinker.gradle` 的 `buildConfig` 块中设置 `tinkerId` |
| `DefaultApplicationLike` 找不到 | 包名应为 `com.tencent.tinker.entry`，不是 `loader.app` | 修正所有 import |
| `PatchResult.patchFilePath` 不存在 | 实际字段名为 `rawPatchFilePath` | 修正字段引用 |
