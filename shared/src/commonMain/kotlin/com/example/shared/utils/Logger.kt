package com.example.shared.utils

/**
 * Shared logger utility
 * In a real app, this could use expect/actual for platform-specific logging
 */
object Logger {
    fun log(tag: String, message: String) {
        println("[$tag] $message")
    }

    fun logModuleInfo(moduleName: String, isInstalled: Boolean) {
        val status = if (isInstalled) "✓ INSTALLED" else "✗ NOT INSTALLED"
        log("DFM", "$moduleName: $status")
    }
}