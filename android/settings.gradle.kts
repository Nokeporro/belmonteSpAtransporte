// Define dónde buscar las herramientas que compilan y preparan el proyecto Android.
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
// Permite que Gradle encuentre la versión de Java que solicita el proyecto.
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
// Centraliza las fuentes de bibliotecas: los módulos no pueden agregar repositorios distintos.
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Belmonte"
// app es el módulo que contiene la aplicación instalable en el teléfono.
include(":app")
 