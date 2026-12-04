import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    id("com.google.devtools.ksp")
}

val localProperties = Properties().apply {
    val localFile = rootProject.file("local.properties")
    if (localFile.exists()) {
        localFile.inputStream().use { load(it) }
    }
}

android {
    namespace = "com.hyorita.balletlog"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.hyorita.balletlog"
        minSdk = 26
        targetSdk = 36
        versionCode = 23
        versionName = "1.18"

        // Ballet Studio Map (Google Places API). Not committed — set
        // MAPS_API_KEY in local.properties (or the env var of the same name
        // for CI). Blank until the key is created in Google Cloud Console,
        // restricted to this package name + the release SHA-1 fingerprint,
        // with a billing budget alert on. An empty value renders the map
        // screen's "not configured" state instead of crashing.
        val mapsApiKey = localProperties.getProperty("MAPS_API_KEY")
            ?: System.getenv("MAPS_API_KEY") ?: ""
        manifestPlaceholders["MAPS_API_KEY"] = mapsApiKey
        buildConfigField("String", "MAPS_API_KEY", "\"$mapsApiKey\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            storeFile = file("keystore/ballet-log-release.jks")
            storePassword = localProperties.getProperty("STORE_PASSWORD")
                ?: System.getenv("STORE_PASSWORD") ?: ""
            keyAlias = localProperties.getProperty("KEY_ALIAS")
                ?: System.getenv("KEY_ALIAS") ?: ""
            keyPassword = localProperties.getProperty("KEY_PASSWORD")
                ?: System.getenv("KEY_PASSWORD") ?: ""
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    kotlin {
        jvmToolchain(21)
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)

    // Material Icons Extended
    implementation("androidx.compose.material:material-icons-extended")

    // Navigation
    implementation("androidx.navigation:navigation-compose:2.8.9")

    // Room 2.7.0 (KSP2 지원)
    implementation("androidx.room:room-runtime:2.7.0")
    implementation("androidx.room:room-ktx:2.7.0")
    ksp("androidx.room:room-compiler:2.7.0")

    // Coil (이미지 로딩)
    implementation("io.coil-kt:coil-compose:2.6.0")

    // Health Connect
    implementation("androidx.health.connect:connect-client:1.1.0-rc01")

    // Gson (JSON 직렬화 - Note.imagesData용)
    implementation("com.google.code.gson:gson:2.10.1")

    // ViewModel
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")

    // ExifInterface
    implementation("androidx.exifinterface:exifinterface:1.3.7")

    // Capturable (Compose screenshot)
    implementation("dev.shreyaspatil:capturable:2.1.0")

    // Custom Tabs (1.16.1: in-app browser for the ballet-persona web quiz)
    implementation("androidx.browser:browser:1.8.0")

    // Ballet Studio Map
    implementation("com.google.android.gms:play-services-maps:19.0.0")
    implementation("com.google.maps.android:maps-compose:6.2.1")
    implementation("com.google.android.libraries.places:places:3.5.0")
    implementation("com.google.android.gms:play-services-location:21.3.0")

    // play-services-maps' POM declares androidx.fragment:fragment:1.0.0 as its
    // floor; Gradle correctly resolves the transitive version up to 1.3.6+ at
    // build time, but lintVitalRelease's InvalidFragmentVersionForActivityResult
    // check reads that raw POM floor instead of the resolved version, so it
    // false-positives (60x, once per call site) on MainActivity's existing
    // registerForActivityResult. A direct dependency makes the real resolved
    // version visible to lint's own model.
    implementation("androidx.fragment:fragment-ktx:1.8.5")

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

tasks.whenTaskAdded {
    if (name == "assembleRelease") {
        doLast {
            val apkDir = file("build/outputs/apk/release")
            val versionName = android.defaultConfig.versionName
            apkDir.listFiles()?.forEach { file ->
                if (file.name.endsWith(".apk")) {
                    file.renameTo(File(apkDir, "BalletLog-$versionName.apk"))
                }
            }
        }
    }
}
