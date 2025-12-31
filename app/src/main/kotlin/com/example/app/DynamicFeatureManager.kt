package com.example.app

import android.content.Context
import android.util.Log
import com.example.shared.utils.Logger
import com.google.android.play.core.splitinstall.SplitInstallManager
import com.google.android.play.core.splitinstall.SplitInstallManagerFactory
import com.google.android.play.core.splitinstall.SplitInstallRequest
import com.google.android.play.core.splitinstall.SplitInstallStateUpdatedListener
import com.google.android.play.core.splitinstall.model.SplitInstallSessionStatus
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Manages dynamic feature module installation and loading
 *
 * KEY CONCEPTS:
 * ==============
 *
 * 1. DEBUG vs PLAY STORE BEHAVIOR:
 *    - DEBUG BUILD (APK):
 *      * All dynamic modules are pre-installed in the APK
 *      * isModuleInstalled() always returns true
 *      * installModule() completes immediately with "already installed"
 *      * This allows fast local testing without network requests
 *
 *    - PLAY STORE BUILD (AAB):
 *      * Only base app is initially installed
 *      * isModuleInstalled() returns false for uninstalled modules
 *      * installModule() triggers actual download from Play Store
 *      * Progress callbacks show real download progress
 *
 * 2. WHY THE DIFFERENCE?
 *    - APK builds cannot split modules (single file)
 *    - AAB (Android App Bundle) allows Play Store to split and serve modules on-demand
 *    - Debug builds use APK for faster install/test cycle
 *    - Release builds should use AAB for Play Store upload
 *
 * 3. TESTING REAL DOWNLOAD BEHAVIOR:
 *    To test actual on-demand delivery:
 *    - Build a release AAB: ./gradlew bundleRelease
 *    - Upload to Play Store (internal test track)
 *    - Install from Play Store
 *    - Then modules will download on-demand
 */
class DynamicFeatureManager(context: Context) {

    private val splitInstallManager: SplitInstallManager =
        SplitInstallManagerFactory.create(context)

    companion object {
        private const val TAG = "DFM_Manager"

        // Module names MUST match the gradle module names (without the colon)
        const val MODULE_AUTH = "feature_auth"
        const val MODULE_PROFILE = "feature_profile"
    }

    /**
     * Checks if a dynamic module is already installed
     *
     * RETURNS:
     * - true: Module is available (can navigate to it immediately)
     * - false: Module needs to be downloaded (call installModule first)
     *
     * DEBUG NOTE: Always returns true in debug builds
     */
    fun isModuleInstalled(moduleName: String): Boolean {
        val installed = splitInstallManager.installedModules.contains(moduleName)
        Logger.log(TAG, "Module '$moduleName' installed: $installed")
        Logger.logModuleInfo(moduleName, installed)
        return installed
    }

    /**
     * Lists all currently installed modules
     * Useful for debugging and showing user what's available
     */
    fun getInstalledModules(): Set<String> {
        return splitInstallManager.installedModules
    }

    /**
     * Installs a dynamic feature module with progress updates
     *
     * FLOW EMISSIONS:
     * - InstallState.Downloading(progress): Download in progress (0-100)
     * - InstallState.Installing: Download complete, installing module
     * - InstallState.Installed: Module ready to use
     * - InstallState.Failed(error): Installation failed
     *
     * DEBUG BEHAVIOR: Immediately emits Installed (no actual download)
     * PLAY STORE BEHAVIOR: Shows real download progress
     *
     * @param moduleName The module to install (e.g., MODULE_AUTH)
     * @return Flow of installation states
     */
    fun installModule(moduleName: String): Flow<InstallState> = callbackFlow {
        Logger.log(TAG, "Starting installation of module: $moduleName")

        // Check if already installed
        if (isModuleInstalled(moduleName)) {
            Logger.log(TAG, "⚡ Module already installed (DEBUG build or previously downloaded)")
            trySend(InstallState.Installed)
            close()
            return@callbackFlow
        }

        // Create install request
        val request = SplitInstallRequest.newBuilder()
            .addModule(moduleName)
            .build()

        // Listen for install state updates
        val listener = SplitInstallStateUpdatedListener { state ->
            // Only process updates for our session
            if (state.moduleNames().contains(moduleName)) {
                when (state.status()) {
                    SplitInstallSessionStatus.DOWNLOADING -> {
                        val progress = if (state.totalBytesToDownload() > 0) {
                            (100 * state.bytesDownloaded() / state.totalBytesToDownload()).toInt()
                        } else {
                            0
                        }
                        Logger.log(TAG, "📥 Downloading $moduleName: $progress%")
                        trySend(InstallState.Downloading(progress))
                    }

                    SplitInstallSessionStatus.INSTALLING -> {
                        Logger.log(TAG, "📦 Installing $moduleName...")
                        trySend(InstallState.Installing)
                    }

                    SplitInstallSessionStatus.INSTALLED -> {
                        Logger.log(TAG, "✅ $moduleName installed successfully")
                        trySend(InstallState.Installed)
                        close()
                    }

                    SplitInstallSessionStatus.FAILED -> {
                        val errorCode = state.errorCode()
                        Logger.log(TAG, "❌ Installation failed with error code: $errorCode")
                        trySend(InstallState.Failed("Error code: $errorCode"))
                        close()
                    }

                    SplitInstallSessionStatus.CANCELED -> {
                        Logger.log(TAG, "⚠️ Installation canceled")
                        trySend(InstallState.Failed("Canceled by user"))
                        close()
                    }

                    SplitInstallSessionStatus.PENDING,
                    SplitInstallSessionStatus.DOWNLOADED,
                    SplitInstallSessionStatus.REQUIRES_USER_CONFIRMATION,
                    SplitInstallSessionStatus.CANCELING,
                    SplitInstallSessionStatus.UNKNOWN -> {
                        // Intermediate states - just log
                        Logger.log(TAG, "Status: ${state.status()}")
                    }
                }
            }
        }

        // Register listener
        splitInstallManager.registerListener(listener)

        // Start installation
        splitInstallManager.startInstall(request)
            .addOnSuccessListener { sessionId ->
                Logger.log(TAG, "Install session started: $sessionId")
            }
            .addOnFailureListener { exception ->
                Logger.log(TAG, "Failed to start install: ${exception.message}")
                trySend(InstallState.Failed(exception.message ?: "Unknown error"))
                close()
            }

        // Cleanup when flow is canceled
        awaitClose {
            splitInstallManager.unregisterListener(listener)
            Logger.log(TAG, "Unregistered listener for $moduleName")
        }
    }

    /**
     * Uninstalls a dynamic module to free up space
     * Note: Cannot uninstall in debug builds (modules are part of APK)
     */
    fun uninstallModule(moduleName: String) {
        if (isModuleInstalled(moduleName)) {
            splitInstallManager.deferredUninstall(listOf(moduleName))
                .addOnSuccessListener {
                    Logger.log(TAG, "Module $moduleName queued for uninstall")
                }
                .addOnFailureListener { e ->
                    Logger.log(TAG, "Failed to uninstall $moduleName: ${e.message}")
                }
        }
    }
}

/**
 * Represents the state of a dynamic module installation
 */
sealed class InstallState {
    data class Downloading(val progress: Int) : InstallState()
    data object Installing : InstallState()
    data object Installed : InstallState()
    data class Failed(val error: String) : InstallState()
}