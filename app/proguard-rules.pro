# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

# ──────────────────────────────────────────────────────────────────────────────
# Tinker 热修复混淆规则
# 参考：https://github.com/Tencent/tinker/blob/master/tinker-sample-android/app/proguard-rules.pro
# ──────────────────────────────────────────────────────────────────────────────

# 保留 Tinker 核心类，防止混淆后无法加载补丁
-keep class com.tencent.tinker.** { *; }
-dontwarn com.tencent.tinker.**

# 保留注解生成的壳 Application，必须与 AndroidManifest 中 android:name 保持一致
-keep class io.github.lugf027.mytinkerdemo.MyApplication { *; }

# 保留 ApplicationLike 实现类（含注解中声明的构造方法）
-keep class io.github.lugf027.mytinkerdemo.MyApplicationLike { *; }

# 保留补丁合成结果 Service
-keep class io.github.lugf027.mytinkerdemo.ResultServiceImpl { *; }

# 保留行号信息，方便崩溃定位（生产环境建议开启）
-keepattributes SourceFile,LineNumberTable
