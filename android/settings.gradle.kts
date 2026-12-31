pluginManagement {
    repositories {
        google()
        maven { url = uri("https://repo1.maven.org/maven2") }
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        maven { url = uri("https://repo1.maven.org/maven2") }
    }
}
rootProject.name = "madder-android"
include(":app")

// The game's rules live in ../shared, the same engine the iPhone app can use.
includeBuild("../shared") {
    dependencySubstitution { substitute(module("madder:shared")).using(project(":")) }
}
