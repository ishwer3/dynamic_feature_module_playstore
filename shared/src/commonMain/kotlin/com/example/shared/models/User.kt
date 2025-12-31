package com.example.shared.models

/**
 * Shared user model that can be used across all features
 * This demonstrates how commonMain code is accessible to all platforms
 */
data class User(
    val id: String,
    val name: String,
    val email: String
)