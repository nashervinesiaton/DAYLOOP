import java.io.File
import java.io.IOException
import java.util.Properties
import org.gradle.api.GradleException

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

val releaseSigningPropertiesFile = File(
    System.getProperty("user.home"),
    "dayloop-signing/keystore.properties"
)
if (!releaseSigningPropertiesFile.isFile) {
    throw GradleException(
        "Release signing properties file is missing: ${releaseSigningPropertiesFile.absolutePath}"
    )
}

val releaseSigningProperties = Properties()
try {
    releaseSigningPropertiesFile.inputStream().use(releaseSigningProperties::load)
} catch (exception: IOException) {
    throw GradleException(
        "Unable to read release signing properties file: ${releaseSigningPropertiesFile.absolutePath}",
        exception
    )
}

val requiredReleaseSigningProperties =
    listOf("storeFile", "storePassword", "keyAlias", "keyPassword")
val missingReleaseSigningProperties = requiredReleaseSigningProperties.filter { name ->
    releaseSigningProperties.getProperty(name)?.isNotBlank() != true
}
if (missingReleaseSigningProperties.isNotEmpty()) {
    throw GradleException(
        "Release signing properties are incomplete in " +
            "${releaseSigningPropertiesFile.absolutePath}; missing or blank: " +
            missingReleaseSigningProperties.joinToString()
    )
}

val configuredKeystorePath = releaseSigningProperties.getProperty("storeFile").trim()
val releaseKeystoreFile = File(configuredKeystorePath).let { configuredFile ->
    if (configuredFile.isAbsolute) configuredFile
    else File(releaseSigningPropertiesFile.parentFile, configuredKeystorePath)
}
if (!releaseKeystoreFile.isFile) {
    throw GradleException(
        "Release keystore file specified by storeFile does not exist: " +
            releaseKeystoreFile.absolutePath
    )
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

android {
    namespace = "com.nash.dayloop"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.nash.dayloop"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            storeFile = releaseKeystoreFile
            storePassword = releaseSigningProperties.getProperty("storePassword")
            keyAlias = releaseSigningProperties.getProperty("keyAlias")
            keyPassword = releaseSigningProperties.getProperty("keyPassword")
            storeType = "PKCS12"
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            optimization {
                enable = true
                packageScope = setOf("androidx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.sqlite.framework)
    implementation(libs.androidx.datastore.preferences)
    ksp(libs.androidx.room.compiler)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}