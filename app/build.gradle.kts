plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.brendon978.menulauncher"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.brendon978.menulauncher"
        minSdk = 35
        targetSdk = 37
        versionCode = 5
        versionName = "0.5.0"
    }

    buildTypes {
        release {
            // R8: encolhe, otimiza e tira recurso sem uso. Assinado com a chave de debug para instalar
            // por cima da versão já instalada sem apagar os dados.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.core.ktx)
    implementation(libs.datastore.preferences)
    implementation(libs.androidsvg)
    implementation(libs.coroutines.android)
    implementation(libs.profileinstaller)
    debugImplementation(libs.compose.ui.tooling)
    testImplementation(libs.junit)
    testImplementation("org.json:json:20240303")
}
