package com.example.app

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import com.example.shared.utils.Logger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Dynamic Navigation Utility
 *
 * Automatically detects build variant and uses appropriate navigation:
 * - DEBUG: Direct navigation (modules pre-installed)
 * - RELEASE: Play Store flow (download if needed)
 *
 * ===========================================
 * BUILD VARIANT DETECTION
 * ===========================================
 *
 * Uses BuildConfig.IS_DEBUG_BUILD to determine behavior:
 * - BuildConfig is generated at compile time
 * - DEBUG builds: IS_DEBUG_BUILD = true
 * - RELEASE builds: IS_DEBUG_BUILD = false
 *
 * ===========================================
 * DEBUG BUILD (APK) - FAST PATH
 * ===========================================
 *
 * When BuildConfig.IS_DEBUG_BUILD == true:
 * - Skips module installation checks
 * - Navigates directly to the route
 * - No SplitInstallManager calls
 * - Instant navigation (no waiting)
 * - Perfect for local development and testing
 *
 * WHY SKIP CHECKS IN DEBUG?
 * - All modules are bundled in the APK
 * - SplitInstallManager always returns "installed"
 * - No point checking what we know is true
 * - Faster navigation, better DX
 *
 * ===========================================
 * RELEASE BUILD (AAB) - PLAY STORE PATH
 * ===========================================
 *
 * When BuildConfig.IS_DEBUG_BUILD == false:
 * - Uses full SplitInstallManager flow
 * - Checks if module is installed
 * - Downloads module if needed
 * - Shows progress (0-100%)
 * - Navigates after installation
 * - Real on-demand delivery
 *
 * ===========================================
 * USAGE
 * ===========================================
 *
 * ```kotlin
 * DynamicNavigationUtil.navigateToDynamicFeature(
 *     moduleName = DynamicFeatureManager.MODULE_AUTH,
 *     route = DynamicRoutes.AUTH,
 *     navController = navController,
 *     featureManager = featureManager,
 *     onInstallStart = { /* Show loading */ },
 *     onProgress = { progress -> /* Update progress bar */ },
 *     onInstallComplete = { /* Hide loading */ },
 *     onError = { error -> /* Show error */ }
 * )
 * ```
 */
object DynamicNavigationUtil {

    /**
     * Navigate to a dynamic feature module
     *
     * AUTOMATIC BUILD VARIANT DETECTION:
     * - DEBUG: Navigates directly (modules pre-installed)
     * - RELEASE: Uses SplitInstallManager (Play Store flow)
     *
     * @param moduleName The dynamic feature module name (e.g., "feature_auth")
     * @param route The navigation route (e.g., "auth")
     * @param navController NavHostController for navigation
     * @param featureManager DynamicFeatureManager for module installation
     * @param onInstallStart Called when download starts (RELEASE only)
     * @param onProgress Called with download progress 0-100 (RELEASE only)
     * @param onInstallComplete Called when module is ready (RELEASE only)
     * @param onError Called if installation fails (RELEASE only)
     * @return Flow of installation states
     */
    fun navigateToDynamicFeature(
        moduleName: String,
        route: String,
        navController: NavHostController,
        featureManager: DynamicFeatureManager,
        onInstallStart: (() -> Unit)? = null,
        onProgress: ((Int) -> Unit)? = null,
        onInstallComplete: (() -> Unit)? = null,
        onError: ((String) -> Unit)? = null
    ): Flow<DynamicNavigationState> = flow {
        Logger.log("DynamicNavigation", "=== Navigation Request ===")
        Logger.log("DynamicNavigation", "Route: $route")
        Logger.log("DynamicNavigation", "Module: $moduleName")
        Logger.log("DynamicNavigation", "Build Type: ${if (BuildConfig.IS_DEBUG_BUILD) "DEBUG" else "RELEASE"}")
        Logger.log("DynamicNavigation", "========================")

        // ====================================================
        // DEBUG BUILD: FAST PATH (Direct Navigation)
        // ====================================================
        if (BuildConfig.IS_DEBUG_BUILD) {
            Logger.log("DynamicNavigation", "🚀 DEBUG MODE: Direct navigation enabled")
            Logger.log("DynamicNavigation", "Skipping module installation checks (all modules pre-installed)")
            Logger.log("DynamicNavigation", "Navigating to $route immediately...")

            // Navigate directly without any checks
            emit(DynamicNavigationState.DebugDirectNavigation)
            navController.navigate(route)
            emit(DynamicNavigationState.NavigationComplete)

            Logger.log("DynamicNavigation", "✓ Navigation complete")
            return@flow
        }

        // ====================================================
        // RELEASE BUILD: PLAY STORE PATH (Full DFM Flow)
        // ====================================================
        Logger.log("DynamicNavigation", "📦 RELEASE MODE: Play Store flow enabled")
        Logger.log("DynamicNavigation", "Checking if module $moduleName is installed...")

        // Check if module is already installed
        if (featureManager.isModuleInstalled(moduleName)) {
            Logger.log("DynamicNavigation", "✓ Module $moduleName already installed")
            Logger.log("DynamicNavigation", "Navigating to $route immediately")

            emit(DynamicNavigationState.AlreadyInstalled)
            navController.navigate(route)
            emit(DynamicNavigationState.NavigationComplete)
            return@flow
        }

        // Module not installed - need to download from Play Store
        Logger.log("DynamicNavigation", "⚠️ Module $moduleName not installed")
        Logger.log("DynamicNavigation", "Starting download from Play Store...")

        emit(DynamicNavigationState.Installing)
        onInstallStart?.invoke()

        // Install the module with progress tracking
        featureManager.installModule(moduleName).collect { installState ->
            when (installState) {
                is InstallState.Downloading -> {
                    val progress = installState.progress
                    Logger.log("DynamicNavigation", "📥 Downloading: $progress%")
                    emit(DynamicNavigationState.Downloading(progress))
                    onProgress?.invoke(progress)
                }

                is InstallState.Installing -> {
                    Logger.log("DynamicNavigation", "📦 Installing module...")
                    emit(DynamicNavigationState.Installing)
                }

                is InstallState.Installed -> {
                    Logger.log("DynamicNavigation", "✅ Module installed successfully!")
                    Logger.log("DynamicNavigation", "Navigating to $route")

                    emit(DynamicNavigationState.Installed)
                    onInstallComplete?.invoke()

                    // Navigate after installation
                    navController.navigate(route)
                    emit(DynamicNavigationState.NavigationComplete)
                }

                is InstallState.Failed -> {
                    val error = installState.error
                    Logger.log("DynamicNavigation", "❌ Installation failed: $error")
                    emit(DynamicNavigationState.Failed(error))
                    onError?.invoke(error)
                }
            }
        }
    }

    /**
     * Check if a module needs to be downloaded before navigation
     *
     * Useful for showing/hiding "Install" vs "Open" buttons in UI
     *
     * @return true if module is ready for navigation, false if needs download
     */
    fun isModuleReady(
        moduleName: String,
        featureManager: DynamicFeatureManager
    ): Boolean {
        return featureManager.isModuleInstalled(moduleName)
    }

    /**
     * Preload a module without navigating
     *
     * Useful for:
     * - Preloading modules the user is likely to use
     * - Background downloads during app idle time
     * - Preparing modules before user requests them
     *
     * PLAY STORE USE CASE:
     * Download optional modules in the background to improve UX.
     * User won't need to wait when they actually want to use the feature.
     */
    fun preloadModule(
        moduleName: String,
        featureManager: DynamicFeatureManager,
        onProgress: ((Int) -> Unit)? = null,
        onComplete: (() -> Unit)? = null,
        onError: ((String) -> Unit)? = null
    ): Flow<InstallState> {
        Logger.log("DynamicNavigation", "Preloading module: $moduleName")

        return featureManager.installModule(moduleName).also { flow ->
            // You can collect this flow to monitor progress
        }
    }

    /**
     * Get all installed dynamic modules
     *
     * Useful for:
     * - Showing user which features are available offline
     * - Analytics (which features users have downloaded)
     * - Debugging (verify modules are installed correctly)
     */
    fun getInstalledModules(featureManager: DynamicFeatureManager): Set<String> {
        val installed = featureManager.getInstalledModules()
        Logger.log("DynamicNavigation", "Installed modules: ${installed.joinToString()}")
        return installed
    }

    /**
     * Uninstall a module to free up space
     *
     * PLAY STORE USE CASE:
     * Allow users to remove optional features they no longer need.
     * Helps manage device storage.
     *
     * NOTE: Cannot uninstall in debug builds (modules are part of APK)
     */
    fun uninstallModule(
        moduleName: String,
        featureManager: DynamicFeatureManager,
        onSuccess: (() -> Unit)? = null,
        onError: ((String) -> Unit)? = null
    ) {
        Logger.log("DynamicNavigation", "Uninstalling module: $moduleName")
        featureManager.uninstallModule(moduleName)
        // Note: SplitInstallManager doesn't provide callbacks for uninstall
        // It happens asynchronously in the background
        onSuccess?.invoke()
    }
}

/**
 * Navigation states for dynamic features
 */
sealed class DynamicNavigationState {
    /**
     * DEBUG BUILD: Module available immediately (pre-installed in APK)
     * Navigation happens directly without module checks
     */
    data object DebugDirectNavigation : DynamicNavigationState()

    /**
     * RELEASE BUILD: Module already installed (from previous download)
     */
    data object AlreadyInstalled : DynamicNavigationState()

    /**
     * RELEASE BUILD: Module is being installed
     */
    data object Installing : DynamicNavigationState()

    /**
     * RELEASE BUILD: Module is downloading from Play Store
     * @param progress Download progress (0-100)
     */
    data class Downloading(val progress: Int) : DynamicNavigationState()

    /**
     * RELEASE BUILD: Module installation completed
     */
    data object Installed : DynamicNavigationState()

    /**
     * Navigation completed successfully
     */
    data object NavigationComplete : DynamicNavigationState()

    /**
     * RELEASE BUILD: Module installation failed
     * @param error Error message
     */
    data class Failed(val error: String) : DynamicNavigationState()
}

/**
 * Navigation routes for dynamic features
 */
object DynamicRoutes {
    const val HOME = "home"
    const val AUTH = "auth"
    const val PROFILE = "profile"
}

/**
 * Helper to get Composable from dynamic module using reflection
 *
 * IMPORTANT: This is for advanced use cases.
 * In most scenarios, you should define routes in the NavHost and let
 * the Navigation Component handle loading the Composables.
 *
 * HOW IT WORKS:
 * - Uses Class.forName() to load the Composable function
 * - Requires the dynamic module to be installed first
 * - Works because SplitCompat patches the ClassLoader
 *
 * EXAMPLE:
 * ```kotlin
 * val authScreen = loadDynamicComposable<@Composable (NavBackStackEntry) -> Unit>(
 *     className = "com.example.feature_auth.AuthScreenKt",
 *     functionName = "AuthScreen"
 * )
 * ```
 */
inline fun <reified T> loadDynamicComposable(
    className: String,
    functionName: String
): T? {
    return try {
        val clazz = Class.forName(className)
        val method = clazz.getDeclaredMethod(functionName)
        method.invoke(null) as? T
    } catch (e: Exception) {
        Logger.log("DynamicNavigation", "Failed to load composable: ${e.message}")
        null
    }
}