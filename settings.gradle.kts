pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        // Google-hosted Maven Central mirror reduces CI exposure to Central's shared-IP rate limits.
        maven { url = uri("https://maven-central-eu.storage-download.googleapis.com/maven2/") }
        google()
        mavenCentral()
    }
}
rootProject.name = "NerdTube"
include(":app")
