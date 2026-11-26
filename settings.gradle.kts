pluginManagement {
    repositories {
        google()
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
rootProject.name = "critters"
include(
    ":app",
    ":core:sim",
    ":core:creatures",
    ":core:ui",
    ":core:data",
    ":feature:home",
    ":feature:dex",
    ":feature:notify",
    ":feature:minigames",
    ":feature:signals",
    ":feature:journal",
    ":feature:nfc",
)
