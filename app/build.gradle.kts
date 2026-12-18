plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.tes"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.alfatindoinventori"
        minSdk = 25
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.constraintlayout)
    testImplementation(libs.junit)

    // 1. Pustaka OpenStreetMap (OSM)
    implementation("org.osmdroid:osmdroid-android:6.1.18")

    // 2. Pustaka Volley untuk Web Service Jaringan
    implementation("com.android.volley:volley:1.2.1")

    // 3. Pustaka ZXing untuk Scan & Membaca QR-Code
    implementation("com.journeyapps:zxing-android-embedded:4.3.0")
    implementation("com.google.zxing:core:3.4.1")

    // 4. Glide untuk memuat gambar
    implementation("com.github.bumptech.glide:glide:4.16.0")
    annotationProcessor("com.github.bumptech.glide:compiler:4.16.0")

    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}