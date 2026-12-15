// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.spotless)
}

val ktlintEditorConfig =
    mapOf(
        "ktlint_function_naming_ignore_when_annotated_with" to "Composable,Test",
        "ktlint_standard_filename" to "disabled",
    )

spotless {
    kotlin {
        target("app/src/**/*.kt", "core/*/src/**/*.kt", "feature/*/src/**/*.kt")
        ktlint(libs.versions.ktlint.get()).editorConfigOverride(ktlintEditorConfig)
    }
    kotlinGradle {
        target("*.gradle.kts", "app/*.gradle.kts", "core/*/build.gradle.kts", "feature/*/build.gradle.kts")
        ktlint(libs.versions.ktlint.get()).editorConfigOverride(ktlintEditorConfig)
    }
}
