plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
    apply(plugin = "com.google.firebase.crashlytics")
}

kotlin {
    jvmToolchain(17)
}

// Release signing and the version code come from the owner's ~/.gradle/gradle.properties.
// Nothing secret is stored in this repository. Without all four signing properties, the release bundle is unsigned.
val uploadStoreFile = providers.gradleProperty("witgridUploadStoreFile").orNull?.takeIf(String::isNotBlank)
val uploadStorePassword = providers.gradleProperty("witgridUploadStorePassword").orNull?.takeIf(String::isNotBlank)
val uploadKeyAlias = providers.gradleProperty("witgridUploadKeyAlias").orNull?.takeIf(String::isNotBlank)
val uploadKeyPassword = providers.gradleProperty("witgridUploadKeyPassword").orNull?.takeIf(String::isNotBlank)
val releaseVersionCode: Int = providers.gradleProperty("witgridVersionCode").orNull?.toInt() ?: 1

// Live AdMob IDs (AGENTS.md rule 2, S3). Every build uses Google's public test IDs, closed test included,
// unless the release bundle is built with -PwitgridProductionAds=true on the command line. Then the four live IDs
// come from the repository's gradle.properties (owner decision, 7 Dec 2026); a missing one stops the build
// rather than shipping test ads.
val productionAds = providers.gradleProperty("witgridProductionAds").orNull == "true"
val testAdIds = mapOf(
    "witgridAdmobAppId" to "ca-app-pub-3940256099942544~3347511713",
    "witgridAdmobInterstitial" to "ca-app-pub-3940256099942544/1033173712",
    "witgridAdmobRewarded" to "ca-app-pub-3940256099942544/5224354917",
    "witgridAdmobBanner" to "ca-app-pub-3940256099942544/9214589741",
)
fun releaseAdId(property: String): String =
    if (!productionAds) {
        testAdIds.getValue(property)
    } else {
        providers.gradleProperty(property).orNull?.takeIf(String::isNotBlank)
            ?: throw GradleException("witgridProductionAds=true needs $property in gradle.properties")
    }

fun com.android.build.api.dsl.VariantDimension.adIds(idFor: (String) -> String) {
    manifestPlaceholders["admobAppId"] = idFor("witgridAdmobAppId")
    buildConfigField("String", "ADMOB_APP_ID", "\"${idFor("witgridAdmobAppId")}\"")
    buildConfigField("String", "ADMOB_INTERSTITIAL", "\"${idFor("witgridAdmobInterstitial")}\"")
    buildConfigField("String", "ADMOB_REWARDED", "\"${idFor("witgridAdmobRewarded")}\"")
    buildConfigField("String", "ADMOB_BANNER", "\"${idFor("witgridAdmobBanner")}\"")
}

android {
    namespace = "com.datathecodie.witgrid"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.datathecodie.witgrid"
        minSdk = 24
        targetSdk = 36
        versionCode = releaseVersionCode
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (uploadStoreFile != null &&
            uploadStorePassword != null &&
            uploadKeyAlias != null &&
            uploadKeyPassword != null
        ) {
            create("upload") {
                storeFile = file(uploadStoreFile)
                storePassword = uploadStorePassword
                keyAlias = uploadKeyAlias
                keyPassword = uploadKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            isPseudoLocalesEnabled = true
            adIds { property -> testAdIds.getValue(property) }
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfigs.findByName("upload")?.let { signingConfig = it }
            adIds { property -> releaseAdId(property) }
        }
    }

    bundle {
        language {
            enableSplit = false
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests.all { it.useJUnitPlatform() }
    }
}

dependencies {
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.config)
    implementation(project(":engine"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.androidx.activity.compose)
    implementation(libs.appcompat)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    implementation(libs.datastore.preferences)
    implementation(libs.gma.next.gen)
    implementation(libs.ump)
    implementation(libs.billing)
    ksp(libs.room.compiler)
    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.test.manifest)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.junit4)
    testImplementation(libs.robolectric)
    testRuntimeOnly(libs.junit.platform.launcher)
    testRuntimeOnly(libs.junit.vintage.engine)
}
