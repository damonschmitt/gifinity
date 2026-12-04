package com.gifinity.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class Gif(
    val id: String,
    val title: String,
    val previewUrl: String,
    val originalUrl: String,
    val width: Int,
    val height: Int,
    val username: String? = null,
)
