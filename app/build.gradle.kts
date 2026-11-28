
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    id("com.google.gms.google-services")
}

val archivoMaps = rootProject.file("secrets.properties")

if (!archivoMaps.exists()) {
    throw GradleException(
        "No se encontró secrets.properties en la raíz del proyecto MiPedido"
    )
}

val propiedadesMaps = Properties()

archivoMaps.inputStream().use { input ->
    propiedadesMaps.load(input)
}

val claveMaps = propiedadesMaps
    .getProperty("MAPS_API_KEY")
    ?.trim()
    .orEmpty()

if (claveMaps.isBlank() || claveMaps == "DEFAULT_API_KEY") {
    throw GradleException(
        "MAPS_API_KEY no contiene una clave válida. Revisa secrets.properties"
    )
}

android {
    namespace = "com.app.mipedido"

    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.app.mipedido"

        minSdk = 31
        targetSdk = 36

        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner =
            "androidx.test.runner.AndroidJUnitRunner"

        manifestPlaceholders["MAPS_API_KEY"] = claveMaps
    }

    buildTypes {
        release {
            isMinifyEnabled = false

            proguardFiles(
                getDefaultProguardFile(
                    "proguard-android-optimize.txt"
                ),
                "proguard-rules.pro"
            )
        }
    }

    buildFeatures {
        viewBinding = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

configurations.all {
    resolutionStrategy {
        force("com.google.android.material:material:1.12.0")
        force("androidx.appcompat:appcompat:1.7.0")
        force("androidx.activity:activity:1.9.0")
        force("androidx.constraintlayout:constraintlayout:2.1.4")
    }
}

dependencies {

    implementation(
        platform("com.google.firebase:firebase-bom:34.4.0")
    )
    implementation("com.google.firebase:firebase-firestore")
    implementation("com.google.firebase:firebase-auth")

    implementation("androidx.work:work-runtime:2.10.1")
    implementation("androidx.room:room-runtime:2.6.1")
    annotationProcessor("androidx.room:room-compiler:2.6.1")

    implementation("com.google.android.gms:play-services-maps:19.2.0")
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("androidx.work:work-runtime:2.10.5")

    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}
