// Where Gradle looks for libraries. FAIL_ON_PROJECT_REPOS keeps all sources in this one place.
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "AnimationScale"
include(":app")
