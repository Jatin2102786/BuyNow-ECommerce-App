package com.example.buynow.data.model
data class Tutorial(
    val id: String = "",
    val name: String = "",
    val videoLink: String = "", // Appwrite URL or YouTube link
    val timestamp: Long = System.currentTimeMillis(),
    val uid: String = ""
)