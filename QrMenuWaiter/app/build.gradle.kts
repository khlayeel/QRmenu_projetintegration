plugins {
    alias(libs.plugins.android.application)
}


android {
    namespace = "com.example.qrmenuwaiter"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.qrmenuwaiter"
        minSdk = 26
        // 36 et non 37 : à partir de targetSdk 37 (Android 17), Android bloque par défaut l'accès au réseau local
        // (donc à l'API FastAPI sur votre PC, adresse 10.0.2.2 ou 192.168.x.x) tant que la permission
        // ACCESS_LOCAL_NETWORK n'est pas demandée à l'utilisateur. Avec 36, l'accès est accordé automatiquement.
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Adresse de l'API FastAPI utilisée par défaut.
        //  - Émulateur Android Studio : 10.0.2.2 = le "localhost" de votre PC
        //  - Vrai téléphone           : l'adresse IP de votre PC sur le Wi-Fi (ex. http://192.168.1.20:8000/)
        // Elle se change aussi depuis l'écran de connexion ("Paramètres du serveur").
        buildConfigField("String", "DEFAULT_BASE_URL", "\"http://10.0.2.2:8001/\"")
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.swiperefreshlayout)
    implementation(libs.androidx.fragment.ktx)

    // ViewModel + coroutines
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.kotlinx.coroutines.android)

    // Appels réseau vers l'API FastAPI
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp.logging.interceptor)

    // QR codes des tables (génération de l'image)
    implementation(libs.zxing.core)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}
