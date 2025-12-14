plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.example.chromecase"
    compileSdk {
        version = release(36)
    }

    defaultConfig {
        applicationId = "com.example.chromecase"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        viewBinding =  true
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
}

dependencies {
    // Core Android
    implementation(libs.androidx.core.ktx.v1120)
    implementation(libs.androidx.appcompat.v171)
    implementation(libs.material.v1110)
    implementation(libs.androidx.constraintlayout.v221)

    // NanoHTTPD - Local Web Server for Car Display Browser Casting
    implementation(libs.nanohttpd)

    implementation("com.github.ConnectSDK:Connect-SDK-Android:2.0.0")
    // implementation("com.github.ConnectSDK:Connect-SDK-Android-Google-Cast:2.0.0")
    // Google Cast SDK (Optional)
    implementation(libs.play.services.cast.framework.v2140)

    // RecyclerView
    implementation(libs.androidx.recyclerview)

    // Glide for image loading
    implementation(libs.glide)

    // Lifecycle
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)

    // Coroutines
    implementation(libs.kotlinx.coroutines.android)

    // Activity KTX
    implementation(libs.androidx.activity.ktx)

    // JSON handling
    implementation(libs.json)

    // Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit.v115)
    androidTestImplementation(libs.androidx.espresso.core.v351)
}