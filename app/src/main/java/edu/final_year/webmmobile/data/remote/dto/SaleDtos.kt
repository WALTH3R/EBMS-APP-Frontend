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
data class CreditNoteItemRequest(
    val saleItemId: String,
    val quantity: Int
)

@Serializable
data class IssueCreditNoteRequest(
    val motif: String? = null,
    // Null/empty credits the full sale (every item, at its original quantity). Otherwise only
    // these items are credited, each at up to its original quantity, for a partial correction.
    val items: List<CreditNoteItemRequest>? = null
)

@Serializable
data class ApplyDiscountRequest(
    val percentage: Double,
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
data class CreditNoteItemResponse(
    val id: String,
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
    val obrCreditNoteElectronicSignature: String?,
    val obrCreditNoteMotif: String?,
    val creditNoteItems: List<CreditNoteItemResponse> = emptyList(),
    val obrCreditNoteSubtotal: Double? = null,
    val obrCreditNoteTvaAmount: Double? = null,
    val obrCreditNoteTotalAmount: Double? = null,
    val createdAt: String
)

/** OBR's fiscal name for the client attached to this sale, falling back to their NIF, or "Walk-in" if none. */
fun SaleResponse.clientDisplayName(): String = clientFiscalName ?: clientNif ?: "Walk-in"

/**
 * The credit note line for a discount applied via [ApplyDiscountRequest], or null if this sale's
 * credit note (if any) is a real return/cancellation instead. The backend represents a discount
 * as a single synthetic credit note line named "Discount X%" (see ObrReceiptSubmissionService.
 * issueDiscount) rather than crediting any real sale item, which is what distinguishes the two.
 */
fun SaleResponse.appliedDiscount(): CreditNoteItemResponse? =
    creditNoteItems.singleOrNull()?.takeIf { obrCreditNoteIssued && it.productName.startsWith("Discount ") }

/** True if [query] (blank always matches) shows up in anything a cashier would search a receipt by. */
fun SaleResponse.matchesSearch(query: String): Boolean {
    val q = query.trim()
    if (q.isBlank()) return true
    return clientDisplayName().contains(q, ignoreCase = true) ||
        clientNif?.contains(q, ignoreCase = true) == true ||
        obrInvoiceRegisteredNumber?.contains(q, ignoreCase = true) == true ||
        paymentReference?.contains(q, ignoreCase = true) == true ||
        createdAt.contains(q, ignoreCase = true) ||
        items.any { it.productName.contains(q, ignoreCase = true) }
}
