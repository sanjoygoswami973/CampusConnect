package com.example.campusconnect

data class Post(
    val id: String,
    val text: String,
    val imageUrl: String,
    val userId: String,
    val userName: String,
    val likesCount: Int = 0,
    val commentsCount: Int = 0   // 🔥 NEW
)