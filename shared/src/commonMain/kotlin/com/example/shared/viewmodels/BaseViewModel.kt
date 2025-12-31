package com.example.shared.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.shared.models.User
import com.example.shared.utils.Logger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Shared ViewModel demonstrating KMP business logic
 * This can be used by any feature module (auth, profile, etc.)
 */
class UserViewModel : ViewModel() {
    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    fun loginUser(email: String, password: String) {
        viewModelScope.launch {
            Logger.log("UserViewModel", "Logging in user: $email")
            // Simulate login
            _currentUser.value = User(
                id = "user_123",
                name = "John Doe",
                email = email
            )
            Logger.log("UserViewModel", "User logged in successfully")
        }
    }

    fun updateProfile(name: String) {
        _currentUser.value?.let { user ->
            _currentUser.value = user.copy(name = name)
            Logger.log("UserViewModel", "Profile updated: $name")
        }
    }

    fun logout() {
        _currentUser.value = null
        Logger.log("UserViewModel", "User logged out")
    }
}