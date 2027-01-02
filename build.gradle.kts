// Top-level build file where you can add configuration options common to all sub-projects/modules.
buildscript {
    dependencies {
        // O AGP traz o próprio plugin do Kotlin; isto faz valer a versão do catálogo
        classpath(libs.kotlin.gradle.plugin)
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.sonarqube) apply false
}