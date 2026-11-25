package edu.final_year.webmmobile.data.remote.dto

import kotlinx.serialization.Serializable

enum class Currency {
    BIF, USD, EUR
}

enum class TaxpayerType {
    INDIVIDUAL, COMPANY
}

// Taxpayer-registration fields are filled in later via UpdateStoreFiscalDetailsRequest (Settings
// -> Taxpayer Info), not at store creation.
@Serializable
data class CreateStoreRequest(
    val name: String,
    val nif: String,
    val communeId: String,
    val phone: String? = null,
    val currency: String,
    val obrUsername: String? = null,
    val obrPassword: String? = null
)

@Serializable
data class StoreResponse(
    val id: String,
    val name: String,
    val nif: String,
    val fiscalName: String,
    val obrUsername: String? = null,
    val communeId: String,
    val communeName: String,
    val provinceId: String,
    val provinceName: String,
    val phone: String?,
    val currency: String,
    // Null until UpdateStoreFiscalDetailsRequest fills them in - a store missing any of these
    // can't have its sales submitted to OBR (see ObrReceiptSubmissionService.missingFiscalData).
    val taxpayerType: String?,
    val tradeNumber: String?,
    val postalNumber: String?,
    val fiscalCenter: String?,
    val activitySector: String?,
    val legalForm: String?,
    val addressQuartier: String?,
    val addressAvenue: String?,
    val addressRue: String?,
    val addressNumber: String?,
    val vatTaxpayer: Boolean?,
    val ctTaxpayer: Boolean?,
    val tlTaxpayer: Boolean?,
    val createdAt: String
)

@Serializable
data class UpdateStoreFiscalDetailsRequest(
    val phone: String,
    val taxpayerType: String,
    val tradeNumber: String,
    val postalNumber: String? = null,
    val fiscalCenter: String,
    val activitySector: String,
    val legalForm: String,
    val addressQuartier: String,
    val addressAvenue: String? = null,
    val addressRue: String? = null,
    val addressNumber: String? = null,
    val vatTaxpayer: Boolean,
    val ctTaxpayer: Boolean,
    val tlTaxpayer: Boolean
)

/** True once a store has everything ObrReceiptSubmissionService.missingFiscalData requires. */
fun StoreResponse.hasFiscalDetails(): Boolean =
    !phone.isNullOrBlank() && taxpayerType != null && !tradeNumber.isNullOrBlank() &&
        !fiscalCenter.isNullOrBlank() && !activitySector.isNullOrBlank() && !legalForm.isNullOrBlank() &&
        !addressQuartier.isNullOrBlank() && vatTaxpayer != null && ctTaxpayer != null && tlTaxpayer != null
