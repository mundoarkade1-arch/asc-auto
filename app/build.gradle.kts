plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.ascauto.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.ascauto.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 8
        versionName = "0.1.7"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            val keystorePath = System.getenv("ASC_KEYSTORE_PATH")
            val storePassword = System.getenv("ASC_UPLOAD_STORE_PASSWORD")
            val keyPassword = System.getenv("ASC_UPLOAD_KEY_PASSWORD")
            val keyAlias = System.getenv("ASC_UPLOAD_KEY_ALIAS")
            if (!keystorePath.isNullOrBlank() &&
                !storePassword.isNullOrBlank() &&
                !keyPassword.isNullOrBlank() &&
                !keyAlias.isNullOrBlank()
            ) {
                storeFile = file(keystorePath)
                this.storePassword = storePassword
                this.keyPassword = keyPassword
                this.keyAlias = keyAlias
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = true
            signingConfig = if (System.getenv("ASC_KEYSTORE_PATH").isNullOrBlank()) {
                null
            } else {
                signingConfigs.getByName("release")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        viewBinding = true
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.constraintlayout:constraintlayout:2.2.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
}
