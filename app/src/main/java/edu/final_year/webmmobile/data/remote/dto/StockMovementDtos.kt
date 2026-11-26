package edu.final_year.webmmobile.data.remote.dto

import kotlinx.serialization.Serializable

/**
 * OBR's item_movement_type codes for AddStockMovement/AddStockMovementImporters (see the OBR
 * spec, section II.2 STOCK). Importer movements only ever allow EN (enforced server-side).
 */
enum class StockMovementType {
    EN, ER, EI, EAJ, ET, EAU, SN, SP, SV, SD, SC, SAJ, ST, SAU
}

val StockMovementType.isEntry: Boolean
    get() = name.startsWith("E")

val StockMovementType.label: String
    get() = when (this) {
        StockMovementType.EN -> "Entrée normale"
        StockMovementType.ER -> "Retour marchandises"
        StockMovementType.EI -> "Entrée d'inventaire"
        StockMovementType.EAJ -> "Ajustement (entrée)"
        StockMovementType.ET -> "Transfert (entrée)"
        StockMovementType.EAU -> "Autre entrée"
        StockMovementType.SN -> "Sortie normale"
        StockMovementType.SP -> "Perte"
        StockMovementType.SV -> "Vol"
        StockMovementType.SD -> "Désuétude"
        StockMovementType.SC -> "Casse"
        StockMovementType.SAJ -> "Ajustement (sortie)"
        StockMovementType.ST -> "Transfert (sortie)"
        StockMovementType.SAU -> "Autre sortie"
    }

@Serializable
data class CreateStockMovementRequest(
    val systemOrDeviceId: String,
    val itemCode: String,
    val itemDesignation: String,
    val itemQuantity: Double,
    val itemMeasurementUnit: String,
    val itemCostPrice: Double,
    val itemCostPriceCurrency: String,
    val movementType: StockMovementType,
    val movementInvoiceRef: String? = null,
    val movementDescription: String? = null,
    // ISO-8601 instant, e.g. "2026-11-01T10:00:00Z".
    val movementDate: String,
    val importer: Boolean = false,
    val referenceDmc: String? = null,
    val rubriqueTarifaire: String? = null,
    val nombreParPaquet: String? = null,
    val descriptionPaquet: String? = null
)

@Serializable
data class StockMovementResponse(
    val id: String,
    val systemOrDeviceId: String?,
    val itemCode: String,
    val itemDesignation: String,
    val itemQuantity: Double,
    val itemMeasurementUnit: String,
    val itemCostPrice: Double,
    val itemCostPriceCurrency: String,
    val movementType: StockMovementType,
    val movementInvoiceRef: String?,
    val movementDescription: String?,
    val movementDate: String,
    val importer: Boolean,
    val referenceDmc: String?,
    val rubriqueTarifaire: String?,
    val nombreParPaquet: String?,
    val descriptionPaquet: String?,
    val createdAt: String
)
