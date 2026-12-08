plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.nrfw.countdownwidget"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.nrfw.countdownwidget"
        minSdk = 26
        targetSdk = 35
        versionCode = 5
        versionName = "1.2.0"
    }

    signingConfigs {
        val keystorePath = providers.environmentVariable("NRFW_KEYSTORE_PATH").orNull
        val storePassword = providers.environmentVariable("NRFW_KEYSTORE_PASSWORD").orNull
        val keyAliasValue = providers.environmentVariable("NRFW_KEY_ALIAS").orNull
        val keyPasswordValue = providers.environmentVariable("NRFW_KEY_PASSWORD").orNull
        if (listOf(keystorePath, storePassword, keyAliasValue, keyPasswordValue).all { !it.isNullOrBlank() }) {
            create("release") {
                storeFile = file(keystorePath!!)
                this.storePassword = storePassword
                keyAlias = keyAliasValue
                keyPassword = keyPasswordValue
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
                enableV4Signing = false
            }
        }
    }

    buildTypes {
        release {
            isDebuggable = false
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("release")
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
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.work:work-runtime-ktx:2.10.0")
}
