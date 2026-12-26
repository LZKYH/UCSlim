import java.util.Properties

plugins {
    id("com.android.application")
}

// 签名信息不入库：从 local.properties 或环境变量读取。
// 参见 local.properties.example 与 docs/构建指南.md。
val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().reader(Charsets.UTF_8).use { load(it) }
}

fun signingValue(propertyKey: String, envKey: String): String? {
    val fromEnv = System.getenv(envKey)
    if (!fromEnv.isNullOrBlank()) return fromEnv
    val fromFile = localProps.getProperty(propertyKey)
    return if (fromFile.isNullOrBlank()) null else fromFile
}

val storePath = signingValue("ucslim.keystore.path", "UCSLIM_KEYSTORE_PATH")
val storePass = signingValue("ucslim.keystore.password", "UCSLIM_KEYSTORE_PASSWORD")
val aliasName = signingValue("ucslim.key.alias", "UCSLIM_KEY_ALIAS")
val keyPass = signingValue("ucslim.key.password", "UCSLIM_KEY_PASSWORD")
val hasReleaseSigning = storePath != null && storePass != null && aliasName != null && keyPass != null

android {
    namespace = "com.lzkyhc.ucslim"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.lzkyhc.ucslim"
        minSdk = 24
        targetSdk = 35
        versionCode = 7
        versionName = "2.4.0"
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = rootProject.file(storePath!!)
                storePassword = storePass
                keyAlias = aliasName
                keyPassword = keyPass
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            if (hasReleaseSigning) signingConfig = signingConfigs.getByName("release")
        }
        debug {
            if (hasReleaseSigning) signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        resources {
            excludes += setOf("META-INF/**")
        }
    }

    lint {
        abortOnError = false
    }

    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    compileOnly(files("libs/api-82.jar"))
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.14.0")
    implementation("androidx.core:core:1.17.0")
}
