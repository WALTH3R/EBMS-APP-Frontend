package edu.final_year.webmmobile.data.remote.dto

import kotlinx.serialization.Serializable

enum class ProFormaStatus {
    ISSUED, CONVERTED, EXPIRED, CANCELLED
}

@Serializable
data class CreateProFormaRequest(
    val clientId: String? = null,
    val items: List<SaleItemRequest>,
    // yyyy-MM-dd, must be strictly after today.
    val validUntil: String,
    val notes: String? = null
)

@Serializable
data class ConvertProFormaRequest(
    val payment: PaymentRequest
)

@Serializable
data class CancelProFormaRequest(
    val reason: String? = null
)

@Serializable
data class ProFormaItemResponse(
    val id: String,
    val productId: String,
    val productName: String,
    val unitOfMeasurement: String,
    val quantity: Int,
    val unitPrice: Double,
    val tvaRate: Double,
    val lineSubtotal: Double,
    val lineTvaAmount: Double,
    val lineTotal: Double
)

@Serializable
data class ProFormaResponse(
    val id: String,
    val pfNumber: String,
    val status: ProFormaStatus,
    val clientId: String?,
    val clientNif: String?,
    val clientFiscalName: String?,
    val clientPhone: String?,
    val clientEmail: String?,
    val items: List<ProFormaItemResponse>,
    val subtotal: Double,
    val tvaAmount: Double,
    val totalAmount: Double,
    val issueDate: String,
    val validUntil: String,
    val notes: String?,
    val convertedAt: String?,
    val convertedSaleId: String?,
    val cancelledAt: String?,
    val cancelledReason: String?,
    val createdAt: String
)

/** The quoted client's display name, falling back to their NIF, or "Walk-in" if none was attached. */
fun ProFormaResponse.clientDisplayName(): String = clientFiscalName ?: clientNif ?: "Walk-in"
