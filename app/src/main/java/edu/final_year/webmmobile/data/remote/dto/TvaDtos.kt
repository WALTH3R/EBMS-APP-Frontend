package edu.final_year.webmmobile.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class TvaResponse(
    val id: String,
    val name: String,
    val rate: Double
)
