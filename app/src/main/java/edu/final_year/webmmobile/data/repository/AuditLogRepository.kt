package edu.final_year.webmmobile.data.repository

import edu.final_year.webmmobile.data.ApiResult
import edu.final_year.webmmobile.data.remote.ApiService
import edu.final_year.webmmobile.data.remote.dto.AuditAction
import edu.final_year.webmmobile.data.remote.dto.AuditLogPageResponse
import edu.final_year.webmmobile.data.safeApiCall

class AuditLogRepository(private val api: ApiService) {

    suspend fun listAuditLogs(
        storeId: String,
        action: AuditAction?,
        page: Int,
        size: Int = 20
    ): ApiResult<AuditLogPageResponse> =
        safeApiCall { api.listAuditLogs(storeId, action, page, size) }
}
