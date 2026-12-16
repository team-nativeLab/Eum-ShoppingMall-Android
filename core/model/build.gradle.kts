plugins { alias(libs.plugins.android.library) }

android {
    namespace = "com.nativelap.eumshoppingmall.core.model"
    compileSdk = 37
    defaultConfig { minSdk = 34 }
}

dependencies {
    api(libs.kotlinx.coroutines.core)
}
