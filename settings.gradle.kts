pluginManagement {
    includeBuild("build-logic")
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
    }
}

// GitHub code scanning (CodeQL, default setup) reads Kotlin only from compile tasks that really run.
// Its dependency caching restores Gradle's build cache, so modules that didn't change came FROM-CACHE
// and were missing from the analysis (core:network, core:datastore, core:data, core:database). While
// CodeQL traces the build (it sets CODEQL_EXTRACTOR_JAVA_ROOT), the local build cache stays off.
buildCache {
    local {
        isEnabled = System.getenv("CODEQL_EXTRACTOR_JAVA_ROOT") == null
    }
}

rootProject.name = "Tsuzuki"
include(":app")
include(":baselineprofile")
include(":core:common")
include(":core:data")
include(":core:database")
include(":core:datastore")
include(":core:designsystem")
include(":core:model")
include(":core:network")
include(":core:testing")
include(":core:ui")
include(":feature:auth")
include(":feature:browse")
include(":feature:home")
include(":feature:lists")
include(":feature:media")
include(":feature:notifications")
include(":feature:people")
include(":feature:profile")
include(":feature:settings")
include(":feature:widgets")
