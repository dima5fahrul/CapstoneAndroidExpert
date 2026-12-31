// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.android.dynamic.feature) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.parcelize) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.ktlint) apply false
    alias(libs.plugins.owasp)
}

subprojects {
    apply(plugin = "org.jlleitschuh.gradle.ktlint")
}

dependencyCheck {
    // Kunci API NVD dibaca dari environment (secret CI) agar tidak pernah ditulis di repositori.
    // Tanpa kunci, pembaruan data NVD sangat lambat dan sering ditolak karena rate limit.
    nvd.apiKey = providers.environmentVariable("NVD_API_KEY").orNull
}