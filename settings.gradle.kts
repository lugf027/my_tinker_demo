pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
    // tinker-patch-gradle-plugin 未发布 Gradle Plugin Marker Artifact，
    // 手动将插件 ID 映射到 Maven 坐标，使 alias(libs.plugins.tinker.patch) 可用
    resolutionStrategy {
        eachPlugin {
            if (requested.id.id == "com.tencent.tinker.patch") {
                useModule("com.tencent.tinker:tinker-patch-gradle-plugin:${requested.version}")
            }
        }
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "MyTinkerDemo"
include(":app")
 