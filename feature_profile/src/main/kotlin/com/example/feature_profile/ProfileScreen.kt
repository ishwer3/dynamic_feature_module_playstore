package com.example.feature_profile

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.shared.viewmodels.UserViewModel
import com.example.shared.utils.Logger

/**
 * Profile Feature Screen (Composable)
 *
 * Another dynamic feature demonstrating:
 * - Composable-based navigation (no Activity)
 * - Shared ViewModel usage across features
 * - Independent feature that can be installed/uninstalled
 * - On-demand delivery via DynamicNavigationUtil
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onBackPressed: () -> Unit,
    viewModel: UserViewModel = viewModel()
) {
    var isEditing by remember { mutableStateOf(false) }
    var editedName by remember { mutableStateOf("") }
    val currentUser by viewModel.currentUser.collectAsState()

    LaunchedEffect(Unit) {
        Logger.log("ProfileScreen", "📱 Profile feature module loaded successfully!")
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Profile Feature") },
                navigationIcon = {
                    IconButton(onClick = onBackPressed) {
                        Icon(Icons.Default.ArrowBack, "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Module info banner
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Dynamic Profile Module",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        "This module shares the UserViewModel with the Auth module via Compose Navigation, " +
                                "demonstrating cross-feature communication.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // User profile card
            currentUser?.let { user ->
                Card(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = null,
                            modifier = Modifier.size(80.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )

                        Text(
                            user.name,
                            style = MaterialTheme.typography.headlineMedium
                        )

                        HorizontalDivider()

                        // Profile details
                        ProfileDetailRow("Email", user.email)
                        ProfileDetailRow("User ID", user.id)

                        // Edit name section
                        if (isEditing) {
                            OutlinedTextField(
                                value = editedName,
                                onValueChange = { editedName = it },
                                label = { Text("New Name") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        isEditing = false
                                        editedName = ""
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Cancel")
                                }

                                Button(
                                    onClick = {
                                        if (editedName.isNotBlank()) {
                                            viewModel.updateProfile(editedName)
                                            isEditing = false
                                            editedName = ""
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    enabled = editedName.isNotBlank()
                                ) {
                                    Text("Save")
                                }
                            }
                        } else {
                            Button(
                                onClick = {
                                    isEditing = true
                                    editedName = user.name
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Edit Profile")
                            }
                        }

                        HorizontalDivider()

                        OutlinedButton(
                            onClick = { viewModel.logout() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Logout")
                        }
                    }
                }
            } ?: run {
                // Not logged in
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "Not Logged In",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            "Please go to the Auth feature to login first.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            // Info card
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        "Module Info",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        "• Module: feature_profile\n" +
                                "• Type: Composable Screen (not Activity)\n" +
                                "• Shares UserViewModel with Auth\n" +
                                "• Demonstrates cross-feature state\n" +
                                "• Downloaded independently",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
fun ProfileDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.secondary
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}