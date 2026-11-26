package edu.final_year.webmmobile.data.remote.dto

import kotlinx.serialization.Serializable

enum class AuditAction {
    SIGNUP,
    LOGIN,
    LOGIN_FAILED,
    LOGOUT,
    STORE_CREATED,
    STORE_FISCAL_DETAILS_UPDATED,
    STAFF_CREATED,
    STAFF_UPDATED,
    STAFF_DELETED,
    SALE_CREATED,
    SALE_SUBMITTED_TO_OBR,
    SALE_OBR_SUBMISSION_CANCELLED,
    SALE_CREDIT_NOTE_ISSUED,
    SALE_DISCOUNT_APPLIED,
    STOCK_MOVEMENT_CREATED,
    PROFORMA_CREATED,
    PROFORMA_CONVERTED,
    PROFORMA_CANCELLED,
    PURCHASE_CREATED
}

val AuditAction.label: String
    get() = when (this) {
        AuditAction.SIGNUP -> "Account created"
        AuditAction.LOGIN -> "Logged in"
        AuditAction.LOGIN_FAILED -> "Failed login attempt"
        AuditAction.LOGOUT -> "Logged out"
        AuditAction.STORE_CREATED -> "Store created"
        AuditAction.STORE_FISCAL_DETAILS_UPDATED -> "Fiscal details updated"
        AuditAction.STAFF_CREATED -> "User added"
        AuditAction.STAFF_UPDATED -> "User updated"
        AuditAction.STAFF_DELETED -> "User removed"
        AuditAction.SALE_CREATED -> "Sale recorded"
        AuditAction.SALE_SUBMITTED_TO_OBR -> "Sale submitted to OBR"
        AuditAction.SALE_OBR_SUBMISSION_CANCELLED -> "OBR submission cancelled"
        AuditAction.SALE_CREDIT_NOTE_ISSUED -> "Credit note issued"
        AuditAction.SALE_DISCOUNT_APPLIED -> "Discount applied"
        AuditAction.STOCK_MOVEMENT_CREATED -> "Stock movement recorded"
        AuditAction.PROFORMA_CREATED -> "Pro forma created"
        AuditAction.PROFORMA_CONVERTED -> "Pro forma converted"
        AuditAction.PROFORMA_CANCELLED -> "Pro forma cancelled"
        AuditAction.PURCHASE_CREATED -> "Purchase recorded"
    }

@Serializable
data class AuditLogResponse(
    val id: String,
    val storeId: String?,
    val actorEmail: String,
    val action: AuditAction,
    val entityType: String?,
    val entityId: String?,
    val description: String?,
    val ipAddress: String?,
    val userAgent: String?,
    val createdAt: String
)

@Serializable
data class AuditLogPageResponse(
    val entries: List<AuditLogResponse>,
    val page: Int,
    val size: Int,
    val totalElements: Long,
    val totalPages: Int
)
