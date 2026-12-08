import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "dev.liquid.messages"
    compileSdk = 36
    defaultConfig {
        applicationId = "dev.liquid.messages"
        minSdk = 33
        targetSdk = 36
        versionCode = 1
        versionName = "0.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
    // fixedSigningKey — CI (GitHub Actions build-apk.yml) restores the project debug keystore from a
    // secret and points here, so CI builds install over local ones. Local builds leave it unset and
    // use the normal debug keystore (same key, SHA-256 EE:B7:99:52...).
    signingConfigs {
        getByName("debug") {
            System.getenv("LIQUID_MESSAGES_DEBUG_KEYSTORE_FILE")?.let { storeFile = file(it) }
        }
    }
}

kotlin { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }

dependencies {
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.compose.ui:ui:1.10.3")
    implementation("androidx.compose.foundation:foundation:1.10.3")
    implementation("androidx.compose.animation:animation:1.10.3")
    // Purpose: supply the node-based ripple required by Foundation 1.10.3 clickables.
    // Invocation: MainActivity's MaterialTheme supplies LocalIndication to both screens.
    // Contract: Material3 1.3.0 uses RippleNodeFactory by default; 1.2.1 supplies the
    // legacy PlatformRipple and crashed during node attachment on the user's phone.
    // Verification: phone exception and published library source agree; the replacement
    // still requires compilation and MessagesStartupTest on the actual phone.
    implementation("androidx.compose.material3:material3:1.3.0")
    implementation("io.github.kyant0:backdrop:1.0.6")
    // Purpose: durable live glass preferences without main-thread disk writes.
    // Invocation: GlassTuningStore; Contract: one application-scoped DataStore file.
    // Verification: cached 1.1.1 API inspected; device persistence test pending.
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4:1.10.3")
    androidTestImplementation("androidx.test:runner:1.5.2")
}
