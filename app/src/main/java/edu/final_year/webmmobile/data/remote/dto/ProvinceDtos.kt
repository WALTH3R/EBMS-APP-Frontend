package edu.final_year.webmmobile.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class ProvinceResponse(
    val id: String,
    val name: String
)

@Serializable
data class CommuneResponse(
    val id: String,
    val name: String
)
