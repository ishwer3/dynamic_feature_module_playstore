package com.example.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.shared.utils.Logger
import com.google.android.play.core.splitcompat.SplitCompat
import kotlinx.coroutines.launch

/**
 * Main Activity - Now with Compose Navigation
 *
 * ARCHITECTURE CHANGE:
 * ====================
 * OLD: Separate Activities in each dynamic module
 * NEW: Single Activity + Compose Navigation
 *
 * BENEFITS:
 * - Cleaner architecture
 * - Better performance (no Activity overhead)
 * - Easier testing
 * - Simpler DFM navigation
 * - Shared ViewModels work naturally
 *
 * HOW NAVIGATION WORKS:
 * =====================
 * 1. NavHost defines all routes (home, auth, profile)
 * 2. DynamicNavigationUtil checks if module is installed
 * 3. If not installed → Downloads first
 * 4. After download → Navigates to the route
 * 5. NavHost loads the Composable from the dynamic module
 *
 * DEBUG vs PLAY STORE:
 * ====================
 * DEBUG: All Composables available immediately
 * PLAY STORE: Downloads module first, then loads Composable
 */
class MainActivity : ComponentActivity() {

    private lateinit var featureManager: DynamicFeatureManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        featureManager = DynamicFeatureManager(this)
        logInstalledModules()

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation(featureManager = featureManager)
                }
            }
        }
    }

    /**
     * CRITICAL: Install SplitCompat
     */
    override fun attachBaseContext(newBase: Context?) {
        super.attachBaseContext(newBase)
        SplitCompat.install(this)
        Logger.log("MainActivity", "SplitCompat installed")
    }

    private fun logInstalledModules() {
        val installed = featureManager.getInstalledModules()
        Logger.log("MainActivity", "=== INSTALLED MODULES ===")
        if (installed.isEmpty()) {
            Logger.log("MainActivity", "No dynamic modules installed (Play Store AAB build)")
        } else {
            Logger.log("MainActivity", "Installed modules: ${installed.joinToString()}")
            Logger.log("MainActivity", "Note: All modules pre-installed = DEBUG BUILD")
        }
        Logger.log("MainActivity", "========================")
    }
}

/**
 * App Navigation Setup
 *
 * Defines the navigation graph for the entire app
 */
@Composable
fun AppNavigation(featureManager: DynamicFeatureManager) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = DynamicRoutes.HOME
    ) {
        // Home screen (always available - in base module)
        composable(DynamicRoutes.HOME) {
            HomeScreen(
                navController = navController,
                featureManager = featureManager
            )
        }

        // Auth screen (dynamic module - loaded on-demand)
        composable(DynamicRoutes.AUTH) {
            // Load AuthScreen from feature_auth module via DynamicComposableLoader
            // This will work because:
            // 1. In DEBUG: Module pre-installed, Composable available immediately
            // 2. In PLAY STORE: Module downloaded first via DynamicNavigationUtil,
            //    then SplitCompat makes the class available for reflection
            LoadAuthScreen(onBack = { navController.popBackStack() })
        }

        // Profile screen (dynamic module - loaded on-demand)
        composable(DynamicRoutes.PROFILE) {
            LoadProfileScreen(onBack = { navController.popBackStack() })
        }
    }
}

/**
 * Home Screen - Feature List
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    navController: NavHostController,
    featureManager: DynamicFeatureManager
) {
    val scope = rememberCoroutineScope()

    // Track navigation state for each module
    var authNavState by remember { mutableStateOf<DynamicNavigationState?>(null) }
    var profileNavState by remember { mutableStateOf<DynamicNavigationState?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Dynamic Feature Modules") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Info Card
            InfoCard()

            HorizontalDivider()

            // Debug Info
            DebugInfoSection(featureManager)

            HorizontalDivider()

            // Auth Feature
            Text("Authentication Feature", style = MaterialTheme.typography.titleLarge)

            DynamicFeatureCard(
                moduleName = DynamicFeatureManager.MODULE_AUTH,
                route = DynamicRoutes.AUTH,
                featureManager = featureManager,
                navController = navController,
                navigationState = authNavState,
                onNavigationStateChange = { authNavState = it },
                icon = Icons.Default.Lock,
                title = "Auth Module",
                description = "Login, signup, and authentication flows"
            )

            HorizontalDivider()

            // Profile Feature
            Text("Profile Feature", style = MaterialTheme.typography.titleLarge)

            DynamicFeatureCard(
                moduleName = DynamicFeatureManager.MODULE_PROFILE,
                route = DynamicRoutes.PROFILE,
                featureManager = featureManager,
                navController = navController,
                navigationState = profileNavState,
                onNavigationStateChange = { profileNavState = it },
                icon = Icons.Default.Person,
                title = "Profile Module",
                description = "User profile, settings, and preferences"
            )
        }
    }
}

@Composable
fun DynamicFeatureCard(
    moduleName: String,
    route: String,
    featureManager: DynamicFeatureManager,
    navController: NavHostController,
    navigationState: DynamicNavigationState?,
    onNavigationStateChange: (DynamicNavigationState?) -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String
) {
    val scope = rememberCoroutineScope()
    val isInstalled = remember { featureManager.isModuleInstalled(moduleName) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    modifier = Modifier.size(40.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(description, style = MaterialTheme.typography.bodySmall)
                }
            }

            // Navigation status
            when (navigationState) {
                is DynamicNavigationState.DebugDirectNavigation -> {
                    Text(
                        "🚀 DEBUG: Navigating directly...",
                        color = MaterialTheme.colorScheme.tertiary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                is DynamicNavigationState.Downloading -> {
                    LinearProgressIndicator(
                        progress = { navigationState.progress / 100f },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("📥 RELEASE: Downloading ${navigationState.progress}%")
                }

                is DynamicNavigationState.Installing -> {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Text("📦 RELEASE: Installing...")
                }

                is DynamicNavigationState.Installed -> {
                    Text("✓ Installed, navigating...", color = MaterialTheme.colorScheme.primary)
                }

                is DynamicNavigationState.Failed -> {
                    Text("✗ Failed: ${navigationState.error}", color = MaterialTheme.colorScheme.error)
                }

                else -> {
                    // No operation in progress
                }
            }

            // Action button
            Button(
                onClick = {
                    scope.launch {
                        DynamicNavigationUtil.navigateToDynamicFeature(
                            moduleName = moduleName,
                            route = route,
                            navController = navController,
                            featureManager = featureManager,
                            onProgress = { progress ->
                                onNavigationStateChange(DynamicNavigationState.Downloading(progress))
                            },
                            onInstallComplete = {
                                onNavigationStateChange(DynamicNavigationState.Installed)
                            },
                            onError = { error ->
                                onNavigationStateChange(DynamicNavigationState.Failed(error))
                            }
                        ).collect { state ->
                            onNavigationStateChange(state)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = navigationState == null || navigationState is DynamicNavigationState.Failed
            ) {
                Icon(
                    if (isInstalled) Icons.Default.ArrowForward else Icons.Default.Download,
                    contentDescription = null
                )
                Spacer(Modifier.width(4.dp))
                Text(if (isInstalled) "Open Feature" else "Install & Open")
            }
        }
    }
}

@Composable
fun InfoCard() {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Compose Navigation + DFM", style = MaterialTheme.typography.titleMedium)
            Text(
                "• Modern: Single Activity + Compose Navigation\n" +
                        "• DEBUG: All modules available instantly\n" +
                        "• PLAY STORE: Downloads on-demand\n" +
                        "• Shared ViewModels across features",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
fun DebugInfoSection(featureManager: DynamicFeatureManager) {
    val installedModules = remember { featureManager.getInstalledModules() }

    Card {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Info, "Info")
                Text("Debug Information", style = MaterialTheme.typography.titleMedium)
            }

            if (installedModules.isEmpty()) {
                Text(
                    "Build Type: PLAY STORE (AAB)\nNo modules pre-installed",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                Text(
                    "Build Type: DEBUG (APK)\nPre-installed: ${installedModules.joinToString()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

@Composable
fun ErrorScreen(message: String, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "Error",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.error
        )
        Spacer(Modifier.height(16.dp))
        Text(message)
        Spacer(Modifier.height(24.dp))
        Button(onClick = onBack) {
            Text("Go Back")
        }
    }
}