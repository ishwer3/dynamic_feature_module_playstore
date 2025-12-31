# Dynamic Feature Module (DFM) Implementation Guide

## 🎯 Project Overview

This project demonstrates a complete **Dynamic Feature Module** architecture for Android + Kotlin Multiplatform (KMP), allowing features to be downloaded on-demand from the Google Play Store.

## 📁 Final Project Structure

```
DynamicFeatureModuleApp/
├── shared/                     # KMP module (commonMain + androidMain)
│   ├── build.gradle.kts
│   └── src/
│       ├── commonMain/kotlin/com/example/shared/
│       │   ├── models/User.kt           # Shared data models
│       │   ├── utils/Logger.kt          # Shared utilities
│       │   └── viewmodels/              # Shared ViewModels
│       │       └── BaseViewModel.kt
│       └── androidMain/                 # Android-specific shared code
│
├── app/                        # Base Android app module
│   ├── build.gradle.kts        # Declares dynamicFeatures
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── kotlin/com/example/app/
│       │   ├── MainActivity.kt          # Entry point + SplitInstallManager UI
│       │   └── DynamicFeatureManager.kt # SplitInstallManager wrapper
│       └── res/
│
├── feature_auth/               # Dynamic feature #1
│   ├── build.gradle.kts        # Uses com.android.dynamic-feature plugin
│   └── src/main/
│       ├── AndroidManifest.xml  # Contains <dist:module> config
│       ├── kotlin/com/example/feature_auth/
│       │   └── AuthActivity.kt
│       └── res/
│
├── feature_profile/            # Dynamic feature #2
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── kotlin/com/example/feature_profile/
│       │   └── ProfileActivity.kt
│       └── res/
│
├── settings.gradle.kts         # Includes all modules
├── build.gradle.kts            # Root build file
└── gradle/libs.versions.toml   # Version catalog (includes Play Core)
```

---

## 🏗️ Architecture Explained

### Module Relationships

```
┌─────────────────┐
│  feature_auth   │──┐
└─────────────────┘  │
                     │    ┌─────────────┐
┌─────────────────┐  ├───▶│   shared    │
│ feature_profile │──┘    │    (KMP)    │
└─────────────────┘       └─────────────┘
         │                       ▲
         │                       │
         ▼                       │
    ┌─────────┐                 │
    │   app   │─────────────────┘
    │ (base)  │
    └─────────┘
```

**Dependency Flow:**
- `app` → `shared` (business logic)
- `feature_auth` → `app` + `shared`
- `feature_profile` → `app` + `shared`

### Why This Structure?

1. **shared (KMP)**: Contains platform-agnostic business logic (ViewModels, models, utilities) that can be reused across all features and potentially other platforms (iOS, Web)

2. **app (base)**: The container that:
   - Declares which modules are dynamic (`dynamicFeatures` in build.gradle)
   - Manages module installation with `SplitInstallManager`
   - Provides navigation to features
   - Must be Android-only (not KMP)

3. **feature_* (dynamic)**: On-demand Android modules that:
   - Are downloaded from Play Store when needed
   - Can access shared KMP code
   - Are Android-only (use `com.android.dynamic-feature` plugin)

---

## 🔧 Key Configuration Files

### 1. settings.gradle.kts

```kotlin
// Shared KMP module - contains business logic used by all features
include(":shared")

// Base Android app module - the container that declares dynamic features
include(":app")

// Dynamic Feature Modules - downloaded on-demand from Play Store
include(":feature_auth")
include(":feature_profile")
```

**What it does:**
- Registers all modules with Gradle
- Required for multi-module builds

---

### 2. gradle/libs.versions.toml

```toml
[versions]
playCore = "1.10.3"

[libraries]
google-play-core = { module = "com.google.android.play:core", version.ref = "playCore" }

[plugins]
androidDynamicFeature = { id = "com.android.dynamic-feature", version.ref = "agp" }
```

**What it does:**
- Adds Play Core library (provides `SplitInstallManager`)
- Adds `com.android.dynamic-feature` plugin for feature modules

---

### 3. app/build.gradle.kts (Base Module)

```kotlin
plugins {
    alias(libs.plugins.androidApplication)  // ← Application plugin
    alias(libs.plugins.composeCompiler)
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.example.app"

    // CRITICAL: Declare dynamic features
    dynamicFeatures += setOf(":feature_auth", ":feature_profile")
    //                        ↑ Must match module names in settings.gradle
}

dependencies {
    implementation(project(":shared"))        // Access shared KMP code
    implementation(libs.google.play.core)     // SplitInstallManager

    // Compose, AndroidX, etc.
}
```

**Key Points:**
- Uses `com.android.application` plugin
- `dynamicFeatures` tells Gradle which modules to treat as on-demand
- In **DEBUG**: All features bundled in APK
- In **RELEASE AAB**: Features separated for on-demand delivery

---

### 4. feature_auth/build.gradle.kts (Dynamic Feature)

```kotlin
plugins {
    alias(libs.plugins.androidDynamicFeature)  // ← Dynamic feature plugin
    alias(libs.plugins.composeCompiler)
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.example.feature_auth"
    // No applicationId - inherits from base app
}

dependencies {
    implementation(project(":app"))      // REQUIRED: Reference to base
    implementation(project(":shared"))   // Access shared KMP code

    // Compose, AndroidX, etc.
}
```

**Key Differences from Regular Library:**
- Uses `com.android.dynamic-feature` plugin (not `library` or `application`)
- MUST depend on `:app` module
- No `applicationId` (inherits from base)

---

### 5. feature_auth/AndroidManifest.xml

```xml
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:dist="http://schemas.android.com/apk/distribution">

    <!-- CRITICAL: Dynamic feature configuration -->
    <dist:module
        dist:instant="false"
        dist:title="@string/feature_auth_title">

        <!-- On-demand delivery -->
        <dist:delivery>
            <dist:on-demand />
        </dist:delivery>

        <!-- Fusing: Include in debug APK and pre-Lollipop devices -->
        <dist:fusing dist:include="true" />
    </dist:module>

    <application>
        <activity android:name=".AuthActivity" android:exported="false" />
    </application>
</manifest>
```

**Configuration Options:**

| Attribute | Value | Meaning |
|-----------|-------|---------|
| `dist:on-demand` | - | Module downloaded when user requests it |
| `dist:install-time` | - | Module included in initial install (still modular) |
| `dist:fusing include="true"` | - | Include in debug APK builds (pre-installed) |
| `dist:fusing include="false"` | - | Exclude from debug APK (harder to test) |

---

## 📲 Runtime Behavior: DEBUG vs PLAY STORE

### DEBUG BUILD (APK)

| Aspect | Behavior |
|--------|----------|
| Installation | ALL modules pre-installed in the APK |
| `isModuleInstalled()` | Always returns `true` |
| `installModule()` | Returns "already installed" immediately |
| Testing | Fast local testing without network |
| Why? | APK = single file, cannot split modules |

**What You'll See:**
```
[MainActivity] === INSTALLED MODULES ===
[MainActivity] Installed modules: feature_auth, feature_profile
[MainActivity] Note: All modules pre-installed = DEBUG BUILD
[MainActivity] ========================
```

---

### PLAY STORE BUILD (AAB)

| Aspect | Behavior |
|--------|----------|
| Installation | Only base app installed initially |
| `isModuleInstalled()` | Returns `false` for uninstalled modules |
| `installModule()` | Triggers actual download from Play Store |
| Progress | Shows real download progress (0-100%) |
| Why? | AAB allows Play Store to split and serve modules |

**What You'll See:**
```
[DFM_Manager] Starting installation of module: feature_auth
[DFM_Manager] 📥 Downloading feature_auth: 25%
[DFM_Manager] 📥 Downloading feature_auth: 50%
[DFM_Manager] 📥 Downloading feature_auth: 75%
[DFM_Manager] 📦 Installing feature_auth...
[DFM_Manager] ✅ feature_auth installed successfully
```

---

## 🚀 How to Run

### Local Testing (Debug Build)

```bash
# Build and install debug APK
./gradlew :app:assembleDebug

# Or install directly to device/emulator
./gradlew :app:installDebug
```

**Expected Behavior:**
- All features immediately available
- "Install Module" button exists but is a no-op
- "Open Feature" button works instantly

---

### Testing Real On-Demand Delivery

To test actual download behavior from Play Store:

#### 1. Build Release AAB

```bash
./gradlew :app:bundleRelease
```

Output: `app/build/outputs/bundle/release/app-release.aab`

#### 2. Upload to Play Store

- Go to [Google Play Console](https://play.google.com/console)
- Create a new app or select existing
- Navigate to **Release** → **Internal testing**
- Upload the AAB file
- Create a release and publish

#### 3. Install from Play Store

- Add yourself as an internal tester
- Install the app from the Play Store link
- Now modules will download on-demand

**Expected Behavior:**
- Only base app installed initially
- Tapping "Install Module" triggers actual download
- Progress bar shows real download progress
- Module becomes available after installation completes

---

## 💻 Code Deep Dive

### SplitInstallManager Wrapper

`app/src/main/kotlin/com/example/app/DynamicFeatureManager.kt`

```kotlin
class DynamicFeatureManager(context: Context) {
    private val splitInstallManager: SplitInstallManager =
        SplitInstallManagerFactory.create(context)

    fun isModuleInstalled(moduleName: String): Boolean {
        return splitInstallManager.installedModules.contains(moduleName)
    }

    fun installModule(moduleName: String): Flow<InstallState> = callbackFlow {
        // Check if already installed
        if (isModuleInstalled(moduleName)) {
            trySend(InstallState.Installed)
            close()
            return@callbackFlow
        }

        // Create install request
        val request = SplitInstallRequest.newBuilder()
            .addModule(moduleName)
            .build()

        // Listen for state updates
        val listener = SplitInstallStateUpdatedListener { state ->
            when (state.status()) {
                SplitInstallSessionStatus.DOWNLOADING -> {
                    val progress = (100 * state.bytesDownloaded() /
                                   state.totalBytesToDownload()).toInt()
                    trySend(InstallState.Downloading(progress))
                }
                SplitInstallSessionStatus.INSTALLED -> {
                    trySend(InstallState.Installed)
                    close()
                }
                // Handle other states...
            }
        }

        splitInstallManager.registerListener(listener)
        splitInstallManager.startInstall(request)

        awaitClose { splitInstallManager.unregisterListener(listener) }
    }
}
```

**Key APIs:**
- `SplitInstallManagerFactory.create()` - Creates manager instance
- `installedModules` - Set of currently installed modules
- `startInstall()` - Triggers download
- `SplitInstallStateUpdatedListener` - Monitors progress

---

### Navigation to Dynamic Features

```kotlin
// app/src/main/kotlin/com/example/app/MainActivity.kt

private fun navigateToFeature(
    context: Context,
    moduleName: String,
    className: String
) {
    try {
        // Use Class.forName() because the class might not be loaded yet
        val activityClass = Class.forName(className)
        val intent = Intent(context, activityClass)
        context.startActivity(intent)
    } catch (e: ClassNotFoundException) {
        // Module not installed or SplitCompat not configured
        Logger.log("Navigation", "Class not found: $className")
    }
}
```

**Why `Class.forName()`?**
- Dynamic module classes aren't available at compile time
- `SplitCompat` patches the ClassLoader to include dynamic modules
- `Class.forName()` searches the updated ClassLoader at runtime

---

### SplitCompat Installation

```kotlin
class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context?) {
        super.attachBaseContext(newBase)
        SplitCompat.install(this)  // ← CRITICAL
    }
}
```

**What `SplitCompat.install()` does:**
- Patches the ClassLoader to include dynamic module code
- Makes classes from installed modules accessible
- **REQUIRED** - without this, you'll get `ClassNotFoundException`

---

### Using Shared KMP Code

```kotlin
// feature_auth/src/main/kotlin/com/example/feature_auth/AuthActivity.kt

@Composable
fun AuthScreen(viewModel: UserViewModel = viewModel()) {  // ← From shared module
    val currentUser by viewModel.currentUser.collectAsState()

    Button(onClick = {
        viewModel.loginUser(email, password)  // ← Shared business logic
    }) {
        Text("Sign In")
    }
}
```

**Benefits:**
- ViewModels shared across features
- State synchronized between modules
- Common business logic in one place
- Can be reused for iOS/Web (KMP)

---

## 🎓 Common Gotchas and Solutions

### 1. ClassNotFoundException when navigating

**Problem:**
```
java.lang.ClassNotFoundException: com.example.feature_auth.AuthActivity
```

**Solution:**
- Ensure `SplitCompat.install(this)` is called in `attachBaseContext()`
- Verify module is actually installed (`isModuleInstalled()`)
- Check module name matches exactly (no typos)

---

### 2. Module names mismatch

**Problem:**
```
Module "feature-auth" not found
```

**Solution:**
- Module names MUST match across:
  - `settings.gradle.kts`: `include(":feature_auth")`
  - `app/build.gradle.kts`: `dynamicFeatures += setOf(":feature_auth")`
  - `DynamicFeatureManager`: `const val MODULE_AUTH = "feature_auth"`
- Note: Use underscore `_`, not hyphen `-`

---

### 3. "Debug builds never download modules"

**This is expected behavior!**

**Explanation:**
- Debug builds use APK format
- APK = single file, cannot split modules
- All modules pre-installed for fast testing
- To test real downloads, use AAB and upload to Play Store

---

### 4. Build error: "Dynamic feature must depend on base app"

**Problem:**
```
Dynamic feature module must have a dependency on the base application module
```

**Solution:**
- Add to dynamic feature's `build.gradle.kts`:
  ```kotlin
  dependencies {
      implementation(project(":app"))  // REQUIRED
  }
  ```

---

### 5. "Module not found" in Play Store release

**Possible causes:**
- Module not declared in `app/build.gradle.kts` `dynamicFeatures`
- AAB not built correctly (missing modules)
- Play Console configuration issue

**Solution:**
```bash
# Verify AAB contents
bundletool build-apks --bundle=app-release.aab \
    --output=output.apks \
    --mode=universal

# Extract and inspect
unzip output.apks
# Look for feature modules in splits/
```

---

## 📊 Module Size Comparison

### Without Dynamic Features (Monolithic App)

```
Total APK size: 50 MB
- All features included
- Users download everything upfront
- Slower install time
```

### With Dynamic Features

```
Initial install: 20 MB (base app only)
+ Auth module: 10 MB (downloaded on first login)
+ Profile module: 8 MB (downloaded on profile access)
+ Other modules: 12 MB (optional features)

Total: 50 MB (if all modules installed)
Typical user: 30-40 MB (not all modules needed)
```

**Benefits:**
- 60% smaller initial install
- Faster app open time
- Users only download features they use

---

## 🧪 Testing Checklist

### Local Testing (Debug APK)

- [ ] App builds successfully
- [ ] All modules show as "installed" on launch
- [ ] Can navigate to Auth feature
- [ ] Can navigate to Profile feature
- [ ] Shared ViewModel state works across features
- [ ] Logging shows "DEBUG BUILD" message

### Play Store Testing (AAB)

- [ ] AAB builds successfully
- [ ] Upload to Internal Testing track
- [ ] Install from Play Store
- [ ] Only base app installed initially
- [ ] "Install Module" triggers download
- [ ] Download progress shows correctly
- [ ] Can navigate after installation
- [ ] Module persists after app restart

---

## 📚 Additional Resources

### Official Documentation

- [Dynamic Feature Modules Guide](https://developer.android.com/guide/playcore/feature-delivery)
- [SplitInstallManager API](https://developer.android.com/reference/com/google/android/play/core/splitinstall/SplitInstallManager)
- [Android App Bundle](https://developer.android.com/guide/app-bundle)

### Build Commands

```bash
# Build debug APK (all modules pre-installed)
./gradlew :app:assembleDebug

# Build release AAB (for Play Store)
./gradlew :app:bundleRelease

# Install debug to device
./gradlew :app:installDebug

# Clean build
./gradlew clean :app:assembleDebug
```

---

## 🎯 Summary

You now have a fully functional Dynamic Feature Module setup with:

✅ **Shared KMP module** for business logic
✅ **Base app module** with SplitInstallManager
✅ **2 dynamic features** (auth + profile)
✅ **On-demand delivery** ready for Play Store
✅ **Debug-friendly** setup (all modules pre-installed in APK)
✅ **Complete navigation** system with progress tracking
✅ **Comprehensive logging** to understand DEBUG vs PLAY STORE behavior

The app is ready to:
- Run locally for development
- Build AAB for Play Store upload
- Download modules on-demand in production

---

## 📝 Next Steps

1. **Add More Features**: Create additional dynamic modules
2. **Conditional Delivery**: Use device capabilities to determine which modules to deliver
3. **Uninstall Modules**: Add functionality to remove unused modules
4. **Analytics**: Track which modules are downloaded and used
5. **A/B Testing**: Test different module combinations
6. **Size Optimization**: Further reduce module sizes with ProGuard/R8

---

**Happy Coding! 🚀**