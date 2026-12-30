import org.gradle.api.GradleException
import java.net.URI
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

val localOAuthProperties = Properties().apply {
    val localFile = rootProject.file("local.properties")
    if (localFile.exists()) localFile.inputStream().use { propertiesFile -> load(propertiesFile) }
}
val kakaoNativeAppKey = localOAuthProperties.getProperty("kakao.native.app.key", localOAuthProperties.getProperty("KAKAO_NATIVE_APP_KEY", "")).trim()
val googleWebClientId = localOAuthProperties.getProperty("google.web.client.id", localOAuthProperties.getProperty("GOOGLE_SERVER_CLIENT_ID", "")).trim()
val googleServerClientId = localOAuthProperties.getProperty("GOOGLE_SERVER_CLIENT_ID", googleWebClientId).trim()
val releaseApiBaseUrl = providers.gradleProperty("releaseApiBaseUrl").orNull?.trim().orEmpty()
val debugApiBaseUrl = "https://eum.https.gsmsv.site/"
val debugApiHost = URI(debugApiBaseUrl).host
fun buildConfigString(value: String) = "\"${value.replace("\\", "\\\\").replace("\"", "\\\"")}\""

val validateReleaseApiBaseUrl = tasks.register("validateReleaseApiBaseUrl") {
    group = "verification"
    description = "Validates the required HTTPS API base URL for Release builds."
    doLast {
        if (releaseApiBaseUrl.isBlank()) {
            throw GradleException("Release API URL is required. Set the Gradle property releaseApiBaseUrl.")
        }
        val uri = try {
            URI(releaseApiBaseUrl)
        } catch (failure: Exception) {
            throw GradleException("releaseApiBaseUrl must be a valid HTTPS base URL.", failure)
        }
        val validPort = uri.port == -1 || uri.port in 1..65535
        if (!uri.scheme.equals("https", ignoreCase = true) || uri.host.isNullOrBlank() ||
            uri.rawUserInfo != null || uri.rawQuery != null || uri.rawFragment != null ||
            !uri.path.orEmpty().endsWith("/") || !validPort
        ) {
            throw GradleException(
                "releaseApiBaseUrl must use HTTPS, include a host and trailing slash, and omit credentials, query, and fragment.",
            )
        }
        if (uri.host.equals(debugApiHost, ignoreCase = true)) {
            throw GradleException("releaseApiBaseUrl must not use the Debug development API host.")
        }
    }
}

android {
    namespace = "com.nativelap.eumshoppingmall"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.nativelap.eumshoppingmall"
        minSdk = 34
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "API_BASE_URL", buildConfigString(debugApiBaseUrl))
        buildConfigField("String", "KAKAO_NATIVE_APP_KEY", buildConfigString(kakaoNativeAppKey))
        buildConfigField("String", "GOOGLE_SERVER_CLIENT_ID", buildConfigString(googleServerClientId))
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", buildConfigString(googleWebClientId))
        manifestPlaceholders["KAKAO_NATIVE_APP_KEY"] = kakaoNativeAppKey
        manifestPlaceholders["kakaoScheme"] = "kakao$kakaoNativeAppKey"
    }

    buildTypes {
        release {
            buildConfigField("String", "API_BASE_URL", buildConfigString(releaseApiBaseUrl))
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

tasks.configureEach {
    if (name == "preReleaseBuild" || name == "assembleRelease" || name == "bundleRelease") {
        dependsOn(validateReleaseApiBaseUrl)
    }
}

dependencies {
    implementation(project(":core:network"))
    implementation(project(":core:data"))
    implementation(project(":core:domain"))
    implementation(project(":core:session"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:ui"))
    implementation(project(":feature:startup"))
    implementation(project(":feature:catalog"))
    implementation(project(":feature:reviews"))
    implementation(project(":feature:account"))
    implementation(project(":feature:auth"))
    implementation(project(":feature:home"))
    implementation(project(":feature:events"))
    implementation(project(":feature:support"))
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.koin.android)
    implementation(libs.koin.androidx.compose)
    implementation(libs.coil.compose)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)
    implementation(libs.kakao.user)
    testImplementation(libs.junit)
    testImplementation(libs.koin.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
