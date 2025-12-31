plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.example.app"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.example.dynamicfeaturemoduleapp"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Enable BuildConfig generation for build type detection
        buildConfigField("boolean", "IS_DEBUG_BUILD", "true")
    }

    buildTypes {
        debug {
            // Debug build: All modules pre-installed in APK
            buildConfigField("boolean", "IS_DEBUG_BUILD", "true")
        }

        release {
            // Release build: Modules delivered on-demand via Play Store
            buildConfigField("boolean", "IS_DEBUG_BUILD", "false")
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        compose = true
        buildConfig = true  // Enable BuildConfig generation
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    /**
     * CRITICAL: This declares the dynamic feature modules
     *
     * HOW IT WORKS:
     * - Gradle includes these modules in the build process
     * - In DEBUG builds: All features are installed automatically in the APK
     * - In RELEASE builds (AAB): Features are separated and delivered on-demand via Play Store
     *
     * The names here MUST match the module names in settings.gradle.kts
     */
    dynamicFeatures += setOf(":feature_auth", ":feature_profile")
}

dependencies {
    // Depend on the shared KMP module for business logic
    implementation(project(":shared"))

    // Core Android dependencies
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)

    // Compose dependencies
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    // Lifecycle
    implementation(libs.androidx.lifecycle.runtimeCompose)
    implementation(libs.androidx.lifecycle.viewmodelCompose)

    // Navigation
    implementation(libs.androidx.navigation.compose)

    /**
     * Play Core Library for Dynamic Feature Modules
     *
     * KEY API: SplitInstallManager
     * - Checks if a module is installed
     * - Downloads modules on-demand
     * - Monitors download progress
     * - Handles installation completion
     *
     * IMPORTANT: In debug builds, SplitInstallManager will immediately
     * return "already installed" because all modules are pre-installed
     */
    implementation(libs.google.play.core)

    // Debug
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    // Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.testExt.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}