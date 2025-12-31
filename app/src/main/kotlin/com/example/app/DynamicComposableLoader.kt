package com.example.app

import androidx.compose.runtime.Composable
import androidx.navigation.NavBackStackEntry
import com.example.shared.utils.Logger

/**
 * Dynamic Composable Loader
 *
 * Loads Composable functions from dynamic feature modules using reflection.
 *
 * WHY REFLECTION?
 * ===============
 * - App module cannot directly import from dynamic feature modules
 *   (would create circular dependency: app → feature, feature → app)
 * - Dynamic modules may not be installed yet (Play Store scenario)
 * - SplitCompat makes classes available at runtime after module installation
 *
 * HOW IT WORKS:
 * =============
 * 1. Use Class.forName() to load the Kotlin file class (e.g., "AuthScreenKt")
 * 2. Get the @Composable function via reflection
 * 3. Invoke the function with required parameters
 * 4. Compose renders the result
 *
 * DEBUG vs PLAY STORE:
 * ====================
 * - DEBUG: Classes available immediately (all modules bundled)
 * - PLAY STORE: Classes available after SplitInstallManager downloads module
 */
object DynamicComposableLoader {

    /**
     * Load and invoke a @Composable function from a dynamic module
     *
     * @param className Fully qualified class name (e.g., "com.example.feature_auth.AuthScreenKt")
     * @param functionName The @Composable function name (e.g., "AuthScreen")
     * @param onBackPressed Callback for back navigation
     * @return Composable content or error screen
     */
    @Composable
    fun LoadComposable(
        className: String,
        functionName: String,
        onBackPressed: () -> Unit
    ): @Composable () -> Unit = {
        try {
            Logger.log("DynamicComposableLoader", "Loading $functionName from $className")

            // Load the class from the dynamic module
            // This works because SplitCompat patches the ClassLoader
            val clazz = Class.forName(className)

            // Get the Composable function
            // Composable functions have signature: (params..., Composer, Int) -> Unit
            val method = clazz.getDeclaredMethod(
                functionName,
                Function0::class.java,  // onBackPressed parameter
                androidx.compose.runtime.Composer::class.java,
                Int::class.javaPrimitiveType
            )

            // Invoke the Composable
            // null = static function (top-level Composable)
            // onBackPressed = our callback
            // null, 0 = Compose runtime parameters (handled automatically)
            method.invoke(null, onBackPressed, null, 0)

            Logger.log("DynamicComposableLoader", "✓ Successfully loaded $functionName")
        } catch (e: ClassNotFoundException) {
            Logger.log("DynamicComposableLoader", "✗ Class not found: $className")
            Logger.log("DynamicComposableLoader", "Module may not be installed yet")
            // Show error screen
            ErrorScreen(
                message = "Module not loaded: ${e.message}",
                onBack = onBackPressed
            )
        } catch (e: NoSuchMethodException) {
            Logger.log("DynamicComposableLoader", "✗ Method not found: $functionName")
            Logger.log("DynamicComposableLoader", "Check function signature")
            ErrorScreen(
                message = "Composable not found: ${e.message}",
                onBack = onBackPressed
            )
        } catch (e: Exception) {
            Logger.log("DynamicComposableLoader", "✗ Error loading composable: ${e.message}")
            e.printStackTrace()
            ErrorScreen(
                message = "Failed to load screen: ${e.message}",
                onBack = onBackPressed
            )
        }
    }
}

/**
 * Extension function for easier usage in NavHost
 *
 * Usage:
 * ```kotlin
 * composable(DynamicRoutes.AUTH) {
 *     LoadAuthScreen(navController)
 * }
 * ```
 */
@Composable
fun LoadAuthScreen(onBack: () -> Unit) {
    DynamicComposableLoader.LoadComposable(
        className = "com.example.feature_auth.AuthScreenKt",
        functionName = "AuthScreen",
        onBackPressed = onBack
    )()
}

@Composable
fun LoadProfileScreen(onBack: () -> Unit) {
    DynamicComposableLoader.LoadComposable(
        className = "com.example.feature_profile.ProfileScreenKt",
        functionName = "ProfileScreen",
        onBackPressed = onBack
    )()
}