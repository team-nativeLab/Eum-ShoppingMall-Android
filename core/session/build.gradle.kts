plugins { alias(libs.plugins.android.library) }

dependencies {
    implementation(libs.koin.core)
    implementation(libs.kotlinx.coroutines.core)
    testImplementation(libs.junit)
}

android {
    namespace = "com.nativelap.eumshoppingmall.core.session"
    compileSdk = 37
    defaultConfig { minSdk = 34 }
}

dependencies {
    implementation(libs.kotlinx.coroutines.core)
    testImplementation(libs.junit)
}
