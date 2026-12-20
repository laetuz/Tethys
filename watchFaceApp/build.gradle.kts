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
        versionCode = System.getenv("CI_VERSION_CODE")?.toIntOrNull() ?: 21
        versionName = "1.2.0-beta.13"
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
            applicationIdSuffix = ".dev"
            isMinifyEnabled = true
            signingConfig = signingConfigs.getByName(if (hasReleaseKeys) "release" else "debug")
        }
        create("debugRelease") {
            applicationIdSuffix = ".dev"
            isMinifyEnabled = true
            isShrinkResources = false
            signingConfig = signingConfigs.getByName(if (hasReleaseKeys) "release" else "debug")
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
