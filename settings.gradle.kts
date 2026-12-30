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
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://devrepo.kakao.com/nexus/content/groups/public/") }
    }
}

rootProject.name = "EumShoppingMall"
include(
    ":app",
    ":core:network",
    ":core:model",
    ":core:domain",
    ":core:data",
    ":core:session",
    ":core:ui",
    ":core:designsystem",
    ":feature:startup",
    ":feature:auth",
    ":feature:account",
    ":feature:home",
    ":feature:catalog",
    ":feature:events",
    ":feature:support",
    ":feature:reviews",
)
