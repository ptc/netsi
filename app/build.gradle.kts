import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Signing-Konfiguration fuer Release aus local.properties (gitignored):
// netsi.keystore, netsi.key.alias, netsi.store.password, netsi.key.password
// Ohne diese Eintraege wird das Release-APK unsigniert gebaut.
val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
val releaseKeystore = localProps.getProperty("netsi.keystore")

android {
    namespace = "org.netsi.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "org.netsi.app"
        minSdk = 26
        targetSdk = 35
        // Version can be overridden via -PversionName/-PversionCode (CI: tag -> version)
        versionCode = (project.findProperty("versionCode") as String?)?.toInt() ?: 1
        versionName = project.findProperty("versionName") as String? ?: "1.0"
    }

    signingConfigs {
        create("release") {
            if (releaseKeystore != null) {
                storeFile = file(releaseKeystore)
                storePassword = localProps.getProperty("netsi.store.password")
                keyAlias = localProps.getProperty("netsi.key.alias")
                keyPassword = localProps.getProperty("netsi.key.password")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (releaseKeystore != null) {
                signingConfig = signingConfigs.getByName("release")
            }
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

    testImplementation("junit:junit:4.13.2")
}
