plugins { alias(libs.plugins.android.library) }

android {
    namespace = "com.nativelap.eumshoppingmall.core.domain"
    compileSdk = 37
    defaultConfig { minSdk = 34 }
}

dependencies {
    api(project(":core:model"))
    api(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.core)
}
