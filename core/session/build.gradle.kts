plugins { alias(libs.plugins.android.library) }

android {
    namespace = "com.nativelap.eumshoppingmall.core.session"
    compileSdk = 37
    defaultConfig { minSdk = 34 }
}

dependencies {
    implementation(libs.kotlinx.coroutines.core)
    testImplementation(libs.junit)
}
