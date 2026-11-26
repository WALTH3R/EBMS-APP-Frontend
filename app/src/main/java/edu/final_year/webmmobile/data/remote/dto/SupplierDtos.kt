package edu.final_year.webmmobile.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class SupplierRequest(
    val nif: String? = null,
    val fiscalName: String? = null,
    val phone: String? = null,
    val email: String? = null
)

@Serializable
data class SupplierResponse(
    val id: String,
    val nif: String?,
    val fiscalName: String?,
    val phone: String?,
    val email: String?,
    val verifiedAt: String?,
    val createdAt: String,
    val updatedAt: String?
)

@Serializable
data class SupplierSyncResponse(
    val suppliers: List<SupplierResponse>,
    val page: Int,
    val size: Int,
    val totalElements: Long,
    val totalPages: Int,
    val serverTime: String
)

/** OBR's fiscal name when a NIF is set, otherwise the merchant-typed name, falling back to whatever contact info exists. */
fun SupplierResponse.displayName(): String = fiscalName ?: nif ?: phone ?: email ?: "Unnamed supplier"
