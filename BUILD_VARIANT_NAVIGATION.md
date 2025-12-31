# Build Variant-Aware Navigation

## 🎯 Overview

The navigation system automatically detects the build variant and uses the appropriate flow:

- **DEBUG**: Direct navigation (fast, no module checks)
- **RELEASE**: Full Play Store flow (download on-demand)

---

## 🔧 How It Works

### **BuildConfig Detection**

The system uses `BuildConfig.IS_DEBUG_BUILD` to determine the build type at runtime:

```kotlin
// app/build.gradle.kts
buildTypes {
    debug {
        buildConfigField("boolean", "IS_DEBUG_BUILD", "true")
    }

    release {
        buildConfigField("boolean", "IS_DEBUG_BUILD", "false")
    }
}
```

### **DynamicNavigationUtil Logic**

```kotlin
fun navigateToDynamicFeature(...): Flow<DynamicNavigationState> = flow {
    if (BuildConfig.IS_DEBUG_BUILD) {
        // DEBUG PATH: Direct navigation
        emit(DynamicNavigationState.DebugDirectNavigation)
        navController.navigate(route)
        emit(DynamicNavigationState.NavigationComplete)
        return@flow
    }

    // RELEASE PATH: Full SplitInstallManager flow
    if (featureManager.isModuleInstalled(moduleName)) {
        // Already installed
        navController.navigate(route)
    } else {
        // Download first
        featureManager.installModule(moduleName).collect { ... }
    }
}
```

---

## 📊 Build Variant Comparison

### **DEBUG BUILD**

| Aspect | Behavior |
|--------|----------|
| **Build Command** | `./gradlew :app:assembleDebug` |
| **Output** | APK (single file) |
| **Module Installation** | All modules bundled |
| **BuildConfig.IS_DEBUG_BUILD** | `true` |
| **Navigation Flow** | Direct (skips checks) |
| **SplitInstallManager** | Not called |
| **Speed** | Instant |
| **Logging** | "🚀 DEBUG MODE: Direct navigation enabled" |

#### Navigation Flow:
```
User taps button
    ↓
DynamicNavigationUtil.navigateToDynamicFeature()
    ↓
Checks BuildConfig.IS_DEBUG_BUILD → TRUE
    ↓
Emits: DebugDirectNavigation
    ↓
navController.navigate(route) ← DIRECT
    ↓
LoadAuthScreen() loads Composable
    ↓
Screen rendered ✓
```

---

### **RELEASE BUILD**

| Aspect | Behavior |
|--------|----------|
| **Build Command** | `./gradlew :app:bundleRelease` |
| **Output** | AAB (app bundle) |
| **Module Installation** | Only base app |
| **BuildConfig.IS_DEBUG_BUILD** | `false` |
| **Navigation Flow** | Full DFM flow |
| **SplitInstallManager** | Checks + Downloads |
| **Speed** | Depends on module size |
| **Logging** | "📦 RELEASE MODE: Play Store flow enabled" |

#### Navigation Flow:
```
User taps button
    ↓
DynamicNavigationUtil.navigateToDynamicFeature()
    ↓
Checks BuildConfig.IS_DEBUG_BUILD → FALSE
    ↓
Checks: isModuleInstalled() → FALSE
    ↓
Emits: Installing
    ↓
SplitInstallManager.startInstall()
    ↓
Emits: Downloading(0%), Downloading(25%), ...
    ↓
Emits: Installed
    ↓
navController.navigate(route)
    ↓
LoadAuthScreen() loads Composable
    ↓
Screen rendered ✓
```

---

## 🔍 Logging Output

### **DEBUG Build Logs**

```
[DynamicNavigation] === Navigation Request ===
[DynamicNavigation] Route: auth
[DynamicNavigation] Module: feature_auth
[DynamicNavigation] Build Type: DEBUG
[DynamicNavigation] ========================
[DynamicNavigation] 🚀 DEBUG MODE: Direct navigation enabled
[DynamicNavigation] Skipping module installation checks (all modules pre-installed)
[DynamicNavigation] Navigating to auth immediately...
[DynamicNavigation] ✓ Navigation complete
```

### **RELEASE Build Logs**

```
[DynamicNavigation] === Navigation Request ===
[DynamicNavigation] Route: auth
[DynamicNavigation] Module: feature_auth
[DynamicNavigation] Build Type: RELEASE
[DynamicNavigation] ========================
[DynamicNavigation] 📦 RELEASE MODE: Play Store flow enabled
[DynamicNavigation] Checking if module feature_auth is installed...
[DynamicNavigation] ⚠️ Module feature_auth not installed
[DynamicNavigation] Starting download from Play Store...
[DynamicNavigation] 📥 Downloading: 25%
[DynamicNavigation] 📥 Downloading: 50%
[DynamicNavigation] 📥 Downloading: 75%
[DynamicNavigation] 📦 Installing module...
[DynamicNavigation] ✅ Module installed successfully!
[DynamicNavigation] Navigating to auth
```

---

## 🎨 UI Indicators

### **DEBUG Mode Indicator**

When navigating in DEBUG mode, the UI briefly shows:

```
🚀 DEBUG: Navigating directly...
```

This confirms to developers that the debug fast-path is being used.

### **RELEASE Mode Indicators**

When navigating in RELEASE mode, the UI shows:

```
📥 RELEASE: Downloading 50%
[Progress Bar: ████████░░░░░░░░░░]

or

📦 RELEASE: Installing...
[Indeterminate Progress]
```

---

## 💻 Code Examples

### **Using the Navigation Util**

```kotlin
// In your UI code
scope.launch {
    DynamicNavigationUtil.navigateToDynamicFeature(
        moduleName = "feature_auth",
        route = "auth",
        navController = navController,
        featureManager = featureManager,
        // These callbacks only fire in RELEASE mode
        onProgress = { progress ->
            // Update progress bar (RELEASE only)
            progressState.value = progress
        },
        onInstallComplete = {
            // Hide loading (RELEASE only)
            showLoading.value = false
        },
        onError = { error ->
            // Show error (RELEASE only)
            showError(error)
        }
    ).collect { state ->
        when (state) {
            is DebugDirectNavigation -> {
                // DEBUG: Navigation happening instantly
            }
            is Downloading -> {
                // RELEASE: Show download progress
            }
            is Installed -> {
                // RELEASE: Module ready
            }
            is NavigationComplete -> {
                // All done
            }
        }
    }
}
```

### **No Code Changes Needed**

The same code works for both DEBUG and RELEASE builds automatically. No need to check the build type yourself!

---

## ✅ Benefits

### **For Developers (DEBUG)**

✅ **Faster development** - No waiting for module checks
✅ **Instant navigation** - All features available immediately
✅ **No network calls** - SplitInstallManager never invoked
✅ **Clear logging** - Confirms debug mode is active
✅ **Better DX** - Smooth local testing experience

### **For Production (RELEASE)**

✅ **Real Play Store flow** - Tests actual on-demand delivery
✅ **Progress tracking** - Shows download progress
✅ **Error handling** - Catches installation failures
✅ **Smaller initial install** - Only base app downloaded
✅ **Production-ready** - Exactly how users experience it

---

## 🧪 Testing Both Modes

### **Test DEBUG Mode**

```bash
# Build debug APK
./gradlew :app:assembleDebug

# Install to device
./gradlew :app:installDebug

# Or run directly from Android Studio
```

**Expected Behavior:**
- Tap "Open Feature" → Instant navigation
- Logs show "DEBUG MODE: Direct navigation"
- No progress bars or downloads

### **Test RELEASE Mode**

```bash
# Build release AAB
./gradlew :app:bundleRelease

# Upload to Play Console (Internal Testing)
# Install from Play Store

# Or use bundletool for local testing:
bundletool build-apks \
  --bundle=app/build/outputs/bundle/release/app-release.aab \
  --output=app.apks \
  --connected-device

bundletool install-apks --apks=app.apks
```

**Expected Behavior:**
- Tap "Install & Open" → Download progress shown
- Logs show "RELEASE MODE: Play Store flow enabled"
- Progress bar: 0% → 100%
- Navigation after installation completes

---

## 🎓 Key Points

1. **Automatic Detection**
   - No manual configuration needed
   - BuildConfig handles everything
   - Works seamlessly in both modes

2. **Same Codebase**
   - No `if (BuildConfig.DEBUG)` checks in your code
   - `DynamicNavigationUtil` handles it internally
   - Write once, works everywhere

3. **Debug-Friendly**
   - Fast iteration during development
   - No Play Store required for testing
   - Instant feature access

4. **Production-Ready**
   - Real on-demand delivery
   - Progress tracking
   - Error handling
   - Exactly how users experience it

---

## 📚 Files Modified

| File | Change |
|------|--------|
| `app/build.gradle.kts` | Added `buildConfig = true` and `IS_DEBUG_BUILD` field |
| `app/src/main/kotlin/com/example/app/DynamicNavigationUtil.kt` | Added build variant detection logic |
| `app/src/main/kotlin/com/example/app/MainActivity.kt` | Added `DebugDirectNavigation` state handling |

---

## 🚀 Summary

The navigation system is now **build variant-aware**:

- ✅ **DEBUG**: Direct navigation (no module checks, instant)
- ✅ **RELEASE**: Full Play Store flow (download on-demand)
- ✅ **Automatic**: No code changes needed
- ✅ **Production-ready**: Works for both development and production

**You can now develop locally with instant navigation and deploy to Play Store with on-demand delivery!** 🎉