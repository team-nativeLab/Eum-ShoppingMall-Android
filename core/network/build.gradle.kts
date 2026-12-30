plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.nativelap.eumshoppingmall.core.network"
    compileSdk = 37
    defaultConfig { minSdk = 34 }
    buildTypes {
        debug {
            buildConfigField("boolean", "ENABLE_NETWORK_LOGGING", "false")
            buildConfigField("long", "CONNECT_TIMEOUT_MILLIS", "10000L")
            buildConfigField("long", "READ_TIMEOUT_MILLIS", "15000L")
            buildConfigField("long", "WRITE_TIMEOUT_MILLIS", "15000L")
        }
        release {
            buildConfigField("boolean", "ENABLE_NETWORK_LOGGING", "false")
            buildConfigField("long", "CONNECT_TIMEOUT_MILLIS", "10000L")
            buildConfigField("long", "READ_TIMEOUT_MILLIS", "15000L")
            buildConfigField("long", "WRITE_TIMEOUT_MILLIS", "15000L")
        }
    }
    buildFeatures { buildConfig = true }
}

dependencies {
    implementation(project(":core:session"))
    implementation(libs.koin.core)
    api(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.core)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
