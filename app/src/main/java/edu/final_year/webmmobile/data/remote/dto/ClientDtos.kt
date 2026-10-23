package edu.final_year.webmmobile.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class ClientRequest(
    val nif: String? = null,
    val fiscalName: String? = null,
    val phone: String? = null,
    val email: String? = null
)

@Serializable
data class ClientResponse(
    val id: String,
    val nif: String?,
    val fiscalName: String?,
    val phone: String?,
    val email: String?,
    val verifiedAt: String?,
    val createdAt: String,
    // Nullable: existing rows from before this column existed have it null until next edited.
    val updatedAt: String?
)

@Serializable
data class ClientSyncResponse(
    val clients: List<ClientResponse>,
    val page: Int,
    val size: Int,
    val totalElements: Long,
    val totalPages: Int,
    val serverTime: String
)

@Serializable
data class TinCheckResponse(
    val nif: String,
    val fiscalName: String,
    val valid: Boolean
)

/** OBR's fiscal name when a NIF is set, otherwise the merchant-typed name, falling back to whatever contact info exists. */
fun ClientResponse.displayName(): String = fiscalName ?: nif ?: phone ?: email ?: "Unnamed client"
