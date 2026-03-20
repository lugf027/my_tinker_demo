plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.tinker.patch)
}

android {
    namespace = "io.github.lugf027.mytinkerdemo"
    compileSdk = 35

    defaultConfig {
        applicationId = "io.github.lugf027.mytinkerdemo"
        minSdk = 23
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            // Tinker 要求每个构建变体都设置 TINKER_ID，用于标识 base APK 版本
            // debug 构建使用固定值，release 构建建议使用 git commit hash 或 versionName
            manifestPlaceholders["TINKER_ID"] = "debug-${defaultConfig.versionName}"
        }
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            manifestPlaceholders["TINKER_ID"] = defaultConfig.versionName.toString()
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        viewBinding = true
    }
}

dependencies {
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.recyclerview)
    implementation(libs.constraintlayout)
    implementation(libs.lifecycle.livedata.ktx)
    implementation(libs.lifecycle.viewmodel.ktx)
    implementation(libs.navigation.fragment)
    implementation(libs.navigation.ui)
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)

    // Tinker 热修复
    implementation(libs.tinker.android.lib)
    annotationProcessor(libs.tinker.android.anno)
}

// 引入 Tinker 补丁构建配置
apply(from = "tinker.gradle")