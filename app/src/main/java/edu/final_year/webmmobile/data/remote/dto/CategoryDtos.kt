package edu.final_year.webmmobile.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class CreateCategoryRequest(
    val name: String
)

@Serializable
data class CategoryResponse(
    val id: String,
    val name: String
)
