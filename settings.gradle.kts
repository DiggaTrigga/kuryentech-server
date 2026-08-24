pluginManagement {
    repositories {
        gradlePluginPortal()
    }
}

plugins {
    // Auto-provisions the exact JDK via DiscoAPI if it's missing locally
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        mavenCentral()
    }
}

rootProject.name = "KuryentechServer"