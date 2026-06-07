plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

import java.util.Properties
import java.io.FileInputStream
import java.security.KeyStore
import java.security.MessageDigest

val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        keystorePropertiesFile.inputStream().use(::load)
    }
}
val hasReleaseKeystore = keystorePropertiesFile.exists()

fun ByteArray.toHex(): String = joinToString("") { "%02X".format(it) }

fun certificateSha256(storeFile: java.io.File, storePassword: CharArray, keyAlias: String): String {
    if (!storeFile.exists()) return ""
    val storeType = when (storeFile.extension.lowercase()) {
        "jks" -> "JKS"
        else -> KeyStore.getDefaultType()
    }
    val keyStore = KeyStore.getInstance(storeType)
    FileInputStream(storeFile).use { keyStore.load(it, storePassword) }
    val certificate = keyStore.getCertificate(keyAlias) ?: return ""
    return MessageDigest.getInstance("SHA-256").digest(certificate.encoded).toHex()
}

fun releaseCertificateSha256(): String {
    if (!hasReleaseKeystore) return ""
    return certificateSha256(
        rootProject.file(keystoreProperties["storeFile"] as String),
        (keystoreProperties["storePassword"] as String).toCharArray(),
        keystoreProperties["keyAlias"] as String,
    )
}

fun debugCertificateSha256(): String {
    return certificateSha256(
        file("${System.getProperty("user.home")}/.android/debug.keystore"),
        "android".toCharArray(),
        "androiddebugkey",
    )
}

val expectedReleaseSignatureSha256 = releaseCertificateSha256()
val expectedDebugSignatureSha256 = debugCertificateSha256()

android {
    namespace = "com.XiaoBaiAccount.mobile"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.XiaoBaiAccount.mobile"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"

        buildConfigField("String", "DEFAULT_API_BASE", "\"https://YOU_API_DOMAIN/api\"")

        externalNativeBuild {
            cmake {
                cppFlags += listOf("-std=c++17")
            }
        }
    }

    signingConfigs {
        if (hasReleaseKeystore) {
            create("release") {
                storeFile = rootProject.file(keystoreProperties["storeFile"] as String)
                storePassword = keystoreProperties["storePassword"] as String
                keyAlias = keystoreProperties["keyAlias"] as String
                keyPassword = keystoreProperties["keyPassword"] as String
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            isDebuggable = true
            buildConfigField("String", "DEFAULT_API_BASE", "\"https://YOU_API_DOMAIN/api\"")
            externalNativeBuild {
                cmake {
                    arguments += listOf(
                        "-DMYSSO_EXPECTED_PACKAGE=com.XiaoBaiAccount.mobile.debug",
                        "-DMYSSO_EXPECTED_SIGNATURE_SHA256=$expectedDebugSignatureSha256",
                        "-DMYSSO_ALLOW_UNKNOWN_INSTALLER=1"
                    )
                }
            }
        }
        release {
            isDebuggable = false
            isMinifyEnabled = true
            isShrinkResources = true
            externalNativeBuild {
                cmake {
                    arguments += listOf(
                        "-DMYSSO_EXPECTED_PACKAGE=com.XiaoBaiAccount.mobile",
                        "-DMYSSO_EXPECTED_SIGNATURE_SHA256=$expectedReleaseSignatureSha256",
                        "-DMYSSO_ALLOW_UNKNOWN_INSTALLER=0"
                    )
                }
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (hasReleaseKeystore) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }

    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }

    packaging {
        jniLibs {
            keepDebugSymbols += "*/libandroidx.graphics.path.so"
        }
        resources {
            excludes += setOf(
                "DebugProbesKt.bin",
                "kotlin-tooling-metadata.json",
                "META-INF/*.version",
                "META-INF/com/android/build/gradle/app-metadata.properties",
                "META-INF/version-control-info.textproto",
                "META-INF/LICENSE*",
                "META-INF/NOTICE*",
                "META-INF/*.kotlin_module"
            )
        }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
        }
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.05.00"))
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.4")
    implementation("androidx.navigationevent:navigationevent-android:1.1.1")
    implementation("androidx.navigationevent:navigationevent-compose-android:1.1.1")
    implementation("androidx.security:security-crypto:1.1.0")
    implementation("com.google.errorprone:error_prone_annotations:2.42.0")
    implementation("top.yukonga.miuix.kmp:miuix-ui-android:0.9.1")
    implementation("top.yukonga.miuix.kmp:miuix-preference-android:0.9.1")
    implementation("top.yukonga.miuix.kmp:miuix-blur-android:0.9.1")
    implementation("com.squareup.okhttp3:okhttp:5.3.0")
    implementation("com.squareup.okhttp3:logging-interceptor:5.3.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
    implementation("com.journeyapps:zxing-android-embedded:4.3.0")
}
