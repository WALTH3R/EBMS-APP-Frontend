package edu.final_year.webmmobile.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class ProductRequest(
    val name: String,
    val categoryId: String,
    val unitOfMeasurement: String,
    val costPerUnit: Double,
    val sellPricePerUnit: Double,
    val tvaId: String
)

@Serializable
data class ProductResponse(
    val id: String,
    val name: String,
    val categoryId: String,
    val categoryName: String,
    val unitOfMeasurement: String,
    val costPerUnit: Double,
    val sellPricePerUnit: Double,
    val tvaId: String,
    val tvaName: String
)
