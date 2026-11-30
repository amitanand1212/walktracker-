import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Upload-key signing is read from keystore.properties (gitignored). Without it,
// a release build is produced unsigned so nothing secret ever lives in git.
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

// AdMob IDs. Debug builds always use Google's official TEST banner unit:
// loading or clicking your own live ads while testing can get the account banned.
val admobAppId = "ca-app-pub-7760368408975742~6236466786"
val bannerTest = "ca-app-pub-3940256099942544/9214589741"
val bannerProd = "ca-app-pub-7760368408975742/2736205475"

android {
    namespace = "com.lushapp.walktracker"
    compileSdk = 36

    defaultConfig {
        // Must stay exactly this: it is the live Play Store listing.
        applicationId = "com.lushapp.walktracker"
        minSdk = 24
        targetSdk = 36
        // Live on Play: versionCode 4 / 1.0.1. Every upload must go higher.
        versionCode = 5
        versionName = "2.0.0"

        manifestPlaceholders["admobAppId"] = admobAppId
    }

    signingConfigs {
        if (keystoreProps.isNotEmpty()) {
            create("upload") {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            // Installs next to the Play Store version instead of replacing it.
            applicationIdSuffix = ".debug"
            resValue("string", "app_name", "Walk Tracker (dev)")
            buildConfigField("String", "BANNER_AD_UNIT_ID", "\"$bannerTest\"")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            resValue("string", "app_name", "Walk Tracker")
            buildConfigField("String", "BANNER_AD_UNIT_ID", "\"$bannerProd\"")
            signingConfig = signingConfigs.findByName("upload")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    // The old build shipped 87 locales, almost all pulled in by libraries. The
    // app's own text is English only, so drop the rest.
    androidResources {
        localeFilters += listOf("en")
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2025.08.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.0")

    implementation("com.google.android.gms:play-services-ads:24.5.0")
    implementation("com.google.android.ump:user-messaging-platform:3.2.0")
}
