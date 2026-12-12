// Корневой build-файл: только объявление плагинов, без применения.
buildscript {
    dependencies {
        // AGP 9 использует встроенный Kotlin; явно задаём версию Kotlin Gradle Plugin,
        // чтобы она совпадала с версией stdlib в зависимостях.
        classpath(libs.kotlin.gradle.plugin)
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.ksp) apply false
}
