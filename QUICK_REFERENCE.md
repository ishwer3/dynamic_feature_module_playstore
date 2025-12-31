# Dynamic Feature Modules - Quick Reference

## 🎯 What You Built

A complete Android + KMP app with **on-demand dynamic features** that download from Play Store when needed.

---

## 📦 Module Structure at a Glance

```
┌─────────────────────────────────────────────────────┐
│  App Install                                        │
├─────────────────────────────────────────────────────┤
│                                                     │
│  Initial Install (20MB):                            │
│  ┌──────────┐         ┌──────────┐                │
│  │   app    │────────▶│  shared  │                │
│  │ (base)   │         │  (KMP)   │                │
│  └──────────┘         └──────────┘                │
│       │                                             │
│       │  User taps "Open Auth"                     │
│       ▼                                             │
│  ┌──────────────────────────────────┐             │
│  │  Downloads from Play Store       │             │
│  │  feature_auth (10MB)             │             │
│  └──────────────────────────────────┘             │
│       │                                             │
│       ▼                                             │
│  ┌──────────┐                                      │
│  │  Auth    │                                      │
│  │ Feature  │                                      │
│  └──────────┘                                      │
│                                                     │
└─────────────────────────────────────────────────────┘
```

---

## 🔑 Critical Files

### 1. Build Configuration

| File | Key Content |
|------|------------|
| `app/build.gradle.kts` | `dynamicFeatures += setOf(":feature_auth", ":feature_profile")` |
| `feature_auth/build.gradle.kts` | `alias(libs.plugins.androidDynamicFeature)` |
| `feature_auth/build.gradle.kts` | `implementation(project(":app"))` ← REQUIRED |

### 2. Manifest Configuration

**`feature_auth/AndroidManifest.xml`:**
```xml
<dist:module dist:title="@string/feature_auth_title">
    <dist:delivery>
        <dist:on-demand />  ← Downloads when requested
    </dist:delivery>
    <dist:fusing dist:include="true" />  ← Included in debug APK
</dist:module>
```

### 3. Runtime Code

**Check if installed:**
```kotlin
featureManager.isModuleInstalled("feature_auth")
```

**Install module:**
```kotlin
featureManager.installModule("feature_auth").collect { state ->
    when (state) {
        is InstallState.Downloading -> showProgress(state.progress)
        is InstallState.Installed -> navigateToFeature()
        is InstallState.Failed -> showError(state.error)
    }
}
```

**Navigate to feature:**
```kotlin
val activityClass = Class.forName("com.example.feature_auth.AuthActivity")
startActivity(Intent(this, activityClass))
```

---

## 🔄 DEBUG vs PLAY STORE

### Debug Build (APK)

```bash
./gradlew :app:assembleDebug
```

| Aspect | Behavior |
|--------|----------|
| Modules | ALL pre-installed |
| Install Size | ~50MB (everything) |
| SplitInstallManager | Returns "already installed" |
| Good For | Fast local testing |

### Play Store Build (AAB)

```bash
./gradlew :app:bundleRelease
```

| Aspect | Behavior |
|--------|----------|
| Modules | Downloaded on-demand |
| Initial Size | ~20MB (base only) |
| SplitInstallManager | Real download with progress |
| Good For | Production, size testing |

---

## 🚨 Common Mistakes

| ❌ Mistake | ✅ Solution |
|-----------|-----------|
| Forgot `SplitCompat.install()` | Add in `MainActivity.attachBaseContext()` |
| Module names don't match | Use same name in settings.gradle, build.gradle, and code |
| Dynamic feature doesn't depend on `:app` | Add `implementation(project(":app"))` |
| Using `-` instead of `_` in name | Use `feature_auth`, not `feature-auth` |
| Testing downloads in debug build | Use AAB + Play Store for real testing |

---

## 📊 Build Commands

```bash
# Debug (local testing)
./gradlew :app:assembleDebug

# Release AAB (for Play Store)
./gradlew :app:bundleRelease

# Install to device
./gradlew :app:installDebug

# Clean build
./gradlew clean

# Check what's in the build
./gradlew :app:dependencies
```

---

## 🧪 Testing Workflow

### 1. Local Testing

1. Build: `./gradlew :app:assembleDebug`
2. Run on emulator/device
3. **Expected:** All features immediately available
4. **Check:** Logs show "DEBUG BUILD" message

### 2. Play Store Testing

1. Build AAB: `./gradlew :app:bundleRelease`
2. Upload to Play Console → Internal Testing
3. Install from Play Store
4. **Expected:** Only base app installed
5. Tap "Install Module" → See real download
6. **Check:** Progress bar shows 0-100%

---

## 💡 Key Concepts

### SplitInstallManager

```kotlin
// Create manager
val manager = SplitInstallManagerFactory.create(context)

// Check installed modules
val installed = manager.installedModules  // Set<String>

// Install a module
val request = SplitInstallRequest.newBuilder()
    .addModule("feature_auth")
    .build()
manager.startInstall(request)
```

### Module States

| State | Meaning |
|-------|---------|
| `PENDING` | Request queued |
| `DOWNLOADING` | Downloading from Play Store |
| `DOWNLOADED` | Download complete, not yet installed |
| `INSTALLING` | Applying the module |
| `INSTALLED` | Ready to use |
| `FAILED` | Error occurred |

### SplitCompat

```kotlin
override fun attachBaseContext(newBase: Context?) {
    super.attachBaseContext(newBase)
    SplitCompat.install(this)  // Patches ClassLoader
}
```

**Without SplitCompat:**
```
❌ ClassNotFoundException: com.example.feature_auth.AuthActivity
```

**With SplitCompat:**
```
✅ Class.forName("com.example.feature_auth.AuthActivity") works
```

---

## 📈 Module Size Breakdown

```
app (base):         20 MB
  ├── MainActivity
  ├── DynamicFeatureManager
  └── SplitInstallManager

shared (KMP):       5 MB (included in base)
  ├── UserViewModel
  ├── Models
  └── Utils

feature_auth:       10 MB (on-demand)
  └── AuthActivity

feature_profile:    8 MB (on-demand)
  └── ProfileActivity

TOTAL INSTALLED:    43 MB (base + all features)
INITIAL INSTALL:    20 MB (60% smaller!)
```

---

## 🎨 Architecture Diagram

```
┌────────────────────────────────────────────────────┐
│                    USER DEVICE                      │
├────────────────────────────────────────────────────┤
│                                                     │
│  📱 Initial Install                                 │
│  ┌──────────────────────────────┐                 │
│  │        App Module             │                 │
│  │  • MainActivity               │                 │
│  │  • DynamicFeatureManager      │                 │
│  │  • SplitInstallManager        │                 │
│  └───────────┬──────────────────┘                 │
│              │                                      │
│              ▼                                      │
│  ┌──────────────────────────────┐                 │
│  │      Shared Module            │                 │
│  │  • UserViewModel              │                 │
│  │  • Business Logic             │                 │
│  └──────────────────────────────┘                 │
│                                                     │
│  ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━  │
│                                                     │
│  💾 Downloaded On-Demand                            │
│  ┌──────────────────────────────┐                 │
│  │    Auth Feature Module        │                 │
│  │  • AuthActivity               │                 │
│  │  • Login UI                   │                 │
│  └──────────────────────────────┘                 │
│                                                     │
│  ┌──────────────────────────────┐                 │
│  │   Profile Feature Module      │                 │
│  │  • ProfileActivity            │                 │
│  │  • Profile UI                 │                 │
│  └──────────────────────────────┘                 │
│                                                     │
└────────────────────────────────────────────────────┘
         ▲                           ▲
         │                           │
         │    📡 Play Store API     │
         │    (AAB deployment)      │
         └──────────────────────────┘
```

---

## 🔍 Debugging Tips

### Check Installed Modules

```kotlin
val installed = splitInstallManager.installedModules
Logger.log("Installed: ${installed.joinToString()}")

// Debug build:  [feature_auth, feature_profile]
// Play Store:   [] (until downloaded)
```

### Monitor Installation

```kotlin
featureManager.installModule("feature_auth").collect { state ->
    when (state) {
        is InstallState.Downloading -> {
            Log.d("DFM", "Progress: ${state.progress}%")
        }
        is InstallState.Installed -> {
            Log.d("DFM", "✅ Module ready!")
        }
        is InstallState.Failed -> {
            Log.e("DFM", "❌ Error: ${state.error}")
        }
    }
}
```

### Logcat Filters

```
# All DFM logs
adb logcat | grep "DFM"

# Installation progress
adb logcat | grep "Downloading\|Installing\|Installed"

# Navigation logs
adb logcat | grep "Navigation"
```

---

## 🎯 When to Use Dynamic Features

### ✅ Good Use Cases

- **Optional features** (premium, pro versions)
- **Regional features** (language packs, country-specific)
- **Camera features** (AR, filters) on devices with good cameras
- **Large resources** (high-res textures, videos)
- **Rarely used features** (advanced settings, admin panels)

### ❌ Not Recommended For

- **Core features** needed at app launch
- **Small modules** (<5MB - overhead not worth it)
- **Frequently accessed** features
- **Critical user flows** (onboarding, checkout)

---

## 📚 Files to Check

| Purpose | File Path |
|---------|-----------|
| Main documentation | `DFM_IMPLEMENTATION_GUIDE.md` |
| This quick reference | `QUICK_REFERENCE.md` |
| Base app code | `app/src/main/kotlin/com/example/app/` |
| Auth feature | `feature_auth/src/main/kotlin/com/example/feature_auth/` |
| Profile feature | `feature_profile/src/main/kotlin/com/example/feature_profile/` |
| Shared KMP code | `shared/src/commonMain/kotlin/com/example/shared/` |

---

**Need help? Check `DFM_IMPLEMENTATION_GUIDE.md` for detailed explanations!**