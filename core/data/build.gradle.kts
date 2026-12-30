plugins { alias(libs.plugins.android.library) }

android {
    namespace = "com.nativelap.eumshoppingmall.core.data"
    compileSdk = 37
    defaultConfig { minSdk = 34 }
}

dependencies {
    implementation(project(":core:network"))
    implementation(project(":core:session"))
    implementation(project(":core:model"))
    implementation(project(":core:domain"))
    implementation(project(":core:session"))
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.koin.core)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
    testImplementation(libs.koin.test)
    testImplementation(libs.kotlinx.coroutines.core)
}
