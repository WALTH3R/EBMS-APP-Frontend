package edu.final_year.webmmobile.data.remote.dto

import kotlinx.serialization.Serializable

enum class StaffRole {
    CASHIER, MANAGER, ADMIN
}

@Serializable
data class StaffRequest(
    val fullName: String,
    val pin: String,
    val role: String
)

@Serializable
data class StaffResponse(
    val id: String,
    val fullName: String,
    val role: String,
    val createdAt: String
)
