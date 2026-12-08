pluginManagement {
    // KSP is published to Maven Central. Resolve the implementation directly,
    // retaining the version requested by the version catalog.
    resolutionStrategy {
        eachPlugin {
            if (requested.id.id == "com.google.devtools.ksp") {
                val version = requireNotNull(requested.version) { "KSP requires a pinned version" }
                useModule("com.google.devtools.ksp:symbol-processing-gradle-plugin:$version")
            }
        }
    }
    repositories {
        mavenCentral {
            content { includeGroup("com.google.devtools.ksp") }
        }
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                excludeGroup("com.google.devtools.ksp")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "OpenRadio"
include(":app")
