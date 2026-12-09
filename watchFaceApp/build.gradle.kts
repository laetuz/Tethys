plugins {
    alias(libs.plugins.android.application)
}

val keystorePropertiesFile = rootProject.file("keystore.properties")
fun keystoreProperty(key: String): String? {
    if (!keystorePropertiesFile.exists()) return null
    return keystorePropertiesFile.readLines()
        .firstOrNull { it.startsWith("$key=") }
        ?.substringAfter("=")
        ?.trim()
}

android {
    namespace = "id.neotica.tethys"
    compileSdk = 36

    defaultConfig {
        applicationId = "id.neotica.tethys"
        minSdk = 33
        targetSdk = 36
        versionCode = 4
        versionName = "1.0.8"
    }

    val hasReleaseKeys = keystoreProperty("storeFile")?.let { rootProject.file(it).exists() } == true
    if (hasReleaseKeys) {
        signingConfigs {
            create("release") {
                storeFile = rootProject.file(keystoreProperty("storeFile")!!)
                storePassword = keystoreProperty("storePassword") ?: ""
                keyAlias = keystoreProperty("keyAlias") ?: ""
                keyPassword = keystoreProperty("keyPassword") ?: ""
            }
        }
    }

    buildTypes {
        getByName("debug") {
            isMinifyEnabled = true
        }
        create("debugRelease") {
            isMinifyEnabled = true
            isShrinkResources = false
            signingConfig = signingConfigs.getByName("debug")
        }
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = false
            signingConfig = signingConfigs.getByName(if (hasReleaseKeys) "release" else "debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}
