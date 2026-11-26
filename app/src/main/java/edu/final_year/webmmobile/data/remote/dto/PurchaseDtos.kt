package edu.final_year.webmmobile.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class PurchaseItemRequest(
    val productId: String,
    val quantity: Double,
    val unitCostPrice: Double
)

@Serializable
data class CreatePurchaseRequest(
    val supplierId: String? = null,
    val items: List<PurchaseItemRequest>,
    val movementType: StockMovementType,
    val invoiceRef: String? = null,
    val notes: String? = null,
    // ISO-8601 instant, e.g. "2026-11-01T10:00:00Z".
    val purchaseDate: String? = null,
    val importer: Boolean = false,
    val referenceDmc: String? = null,
    val rubriqueTarifaire: String? = null,
    val nombreParPaquet: String? = null,
    val descriptionPaquet: String? = null
)

@Serializable
data class PurchaseItemResponse(
    val id: String,
    val productId: String,
    val productName: String,
    val unitOfMeasurement: String,
    val quantity: Double,
    val unitCostPrice: Double,
    val lineTotal: Double
)

@Serializable
data class PurchaseResponse(
    val id: String,
    val supplierId: String?,
    val supplierNif: String?,
    val supplierFiscalName: String?,
    val items: List<PurchaseItemResponse>,
    val subtotal: Double,
    val movementType: StockMovementType,
    val invoiceRef: String?,
    val notes: String?,
    val purchaseDate: String,
    val createdAt: String
)

/** OBR's fiscal name for the supplier attached to this purchase, falling back to their NIF, or "Unknown supplier" if none. */
fun PurchaseResponse.supplierDisplayName(): String = supplierFiscalName ?: supplierNif ?: "Unknown supplier"
