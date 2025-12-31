package com.example.dynamicfeaturemoduleapp

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform