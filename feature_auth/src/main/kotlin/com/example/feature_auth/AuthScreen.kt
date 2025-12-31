package com.example.feature_auth

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.shared.viewmodels.UserViewModel
import com.example.shared.utils.Logger

/**
 * Auth Feature Screen (Composable)
 *
 * IMPORTANT: This is a Composable, not an Activity!
 *
 * WHY COMPOSABLE INSTEAD OF ACTIVITY?
 * ===================================
 * 1. Modern Architecture: Single-Activity + Compose Navigation
 * 2. Easier Testing: Composables are easier to test than Activities
 * 3. Better Integration: Works seamlessly with Navigation Component
 * 4. Simpler DFM: No need to use Class.forName() for navigation
 * 5. Shared NavHost: All screens in one navigation graph
 *
 * HOW IT WORKS WITH DYNAMIC FEATURES:
 * ====================================
 * - In DEBUG: This composable is available immediately (all modules bundled)
 * - In PLAY STORE: Downloaded on-demand, then loaded via reflection
 * - Navigation handles the complexity of dynamic loading
 * - DynamicNavigationUtil checks if module is installed before navigating
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    onBackPressed: () -> Unit,
    viewModel: UserViewModel = viewModel()
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val currentUser by viewModel.currentUser.collectAsState()

    LaunchedEffect(Unit) {
        Logger.log("AuthScreen", "📱 Auth feature module loaded successfully!")
        Logger.log("AuthScreen", "This is a Composable screen, not an Activity")
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Authentication Feature") },
                navigationIcon = {
                    IconButton(onClick = onBackPressed) {
                        Icon(Icons.Default.ArrowBack, "Back")
                    }
                },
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
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Success message if logged in
            currentUser?.let { user ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "✓ Logged In Successfully",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text("Name: ${user.name}")
                        Text("Email: ${user.email}")
                        Text("ID: ${user.id}")

                        Spacer(Modifier.height(8.dp))

                        Text(
                            "This data comes from the shared KMP module!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )

                        Spacer(Modifier.height(8.dp))

                        Button(
                            onClick = { viewModel.logout() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Logout")
                        }
                    }
                }
            }

            if (currentUser == null) {
                // Login form
                Card(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            "Sign In",
                            style = MaterialTheme.typography.headlineMedium
                        )

                        Text(
                            "This is a dynamic feature module with Compose Navigation!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )

                        Spacer(Modifier.height(8.dp))

                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("Email") },
                            leadingIcon = {
                                Icon(Icons.Default.Email, contentDescription = null)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Password") },
                            leadingIcon = {
                                Icon(Icons.Default.Lock, contentDescription = null)
                            },
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        Button(
                            onClick = {
                                viewModel.loginUser(email, password)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = email.isNotBlank() && password.isNotBlank()
                        ) {
                            Text("Sign In")
                        }

                        HorizontalDivider()

                        // Info card
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    "Module Info",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    "• Module: feature_auth\n" +
                                            "• Type: Composable Screen (not Activity)\n" +
                                            "• Navigation: Jetpack Compose Navigation\n" +
                                            "• Uses shared UserViewModel\n" +
                                            "• Loaded dynamically at runtime",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}