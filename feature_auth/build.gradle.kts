plugins {
    /**
     * CRITICAL: Use com.android.dynamic-feature plugin
     *
     * This is DIFFERENT from com.android.library or com.android.application
     *
     * What it does:
     * - Marks this module as a dynamic feature
     * - Allows on-demand delivery via Play Store
     * - Requires a base application module reference
     */
    alias(libs.plugins.androidDynamicFeature)
    alias(libs.plugins.composeCompiler)
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.example.feature_auth"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        minSdk = libs.versions.android.minSdk.get().toInt()
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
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
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
        }
    }
}

dependencies {
    /**
     * REQUIRED: Reference to the base app module
     *
     * Dynamic features MUST depend on the base app.
     * This establishes the parent-child relationship.
     */
    implementation(project(":app"))

    /**
     * Shared KMP module for business logic
     *
     * This demonstrates how dynamic features can use shared code.
     * The UserViewModel from shared module is accessible here.
     */
    implementation(project(":shared"))

    // Core Android
    implementation(libs.androidx.core.ktx)

    // Compose
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    // Lifecycle
    implementation(libs.androidx.lifecycle.runtimeCompose)
    implementation(libs.androidx.lifecycle.viewmodelCompose)

    // Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.testExt.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}