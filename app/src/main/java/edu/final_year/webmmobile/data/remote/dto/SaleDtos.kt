package edu.final_year.webmmobile.data.remote.dto

import kotlinx.serialization.Serializable

enum class PaymentMethod {
    CASH, CARD, LUMICASH, BANK_TRANSFER
}

@Serializable
data class SaleItemRequest(
    val productId: String,
    val quantity: Int
)

@Serializable
data class PaymentRequest(
    val method: String,
    val amount: Double,
    val reference: String? = null
)

@Serializable
data class CreateSaleRequest(
    val clientId: String? = null,
    val items: List<SaleItemRequest>,
    val payment: PaymentRequest
)

@Serializable
data class CancelObrSubmissionRequest(
    val motif: String? = null
)

@Serializable
data class IssueCreditNoteRequest(
    val motif: String? = null
)

@Serializable
data class SaleItemResponse(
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
data class SaleResponse(
    val id: String,
    val clientId: String?,
    val clientNif: String?,
    val clientFiscalName: String?,
    val items: List<SaleItemResponse>,
    val subtotal: Double,
    val tvaAmount: Double,
    val totalAmount: Double,
    val paymentMethod: String,
    val paymentAmount: Double,
    val paymentReference: String?,
    val changeDue: Double,
    val obrSubmitted: Boolean,
    val obrSubmittedAt: String?,
    val obrInvoiceRegisteredNumber: String?,
    val obrInvoiceRegisteredDate: String?,
    val obrElectronicSignature: String?,
    val obrCancelled: Boolean,
    val obrCancelledAt: String?,
    val obrCancellationMotif: String?,
    val obrCreditNoteIssued: Boolean,
    val obrCreditNoteIssuedAt: String?,
    val obrCreditNoteRegisteredNumber: String?,
    val obrCreditNoteRegisteredDate: String?,
    val obrCreditNoteMotif: String?,
    val createdAt: String
)

/** OBR's fiscal name for the client attached to this sale, falling back to their NIF, or "Walk-in" if none. */
fun SaleResponse.clientDisplayName(): String = clientFiscalName ?: clientNif ?: "Walk-in"
