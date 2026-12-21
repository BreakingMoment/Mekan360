package com.mekan360.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class UserRole{
    @SerialName("buyer")
    BUYER,
    @SerialName("seller")
    SELLER}

@Serializable
data class Profile(
    val id: String,
    @SerialName("full_name")
    val fullName: String,
    val phone: String? = null,
    val role: UserRole = UserRole.BUYER,
    @SerialName("avatar_url")
    val avatarUrl: String? = null,
    @SerialName("created_at")
    val createdAt: String? = null
)


