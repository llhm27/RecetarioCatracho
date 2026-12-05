plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.recetario_catracho_7"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.recetario_catracho_7"
        minSdk = 26
        // targetSdk 36: con 37 (Android 17) la app necesita el permiso en tiempo de ejecución
        // ACCESS_LOCAL_NETWORK para llegar a 10.0.2.2 o a la IP de la computadora, y sin él las
        // peticiones a la API local se quedan sin respuesta ("No se pudo conectar con el servidor").
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "API_BASE_URL", "\"http://10.0.2.2:5009/\"")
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
        buildConfig = true
        viewBinding = true
    }
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.swiperefreshlayout:swiperefreshlayout:1.1.0")

    // Configuracion de Retrofit y OkHttp
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    implementation("com.squareup.okhttp3:okhttp:4.11.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.11.0")

    // Imagenes desde la API (lista y detalle)
    implementation("com.github.bumptech.glide:glide:4.16.0")

    // Reproduccion del video de la receta
    implementation("androidx.media3:media3-exoplayer:1.5.1")
    implementation("androidx.media3:media3-ui:1.5.1")

    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}
