package edu.final_year.webmmobile.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class ErrorResponse(val message: String, val fieldErrors: Map<String, String>? = null)
