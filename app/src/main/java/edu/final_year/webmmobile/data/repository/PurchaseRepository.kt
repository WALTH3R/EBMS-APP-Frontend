package edu.final_year.webmmobile.data.repository

import edu.final_year.webmmobile.data.ApiResult
import edu.final_year.webmmobile.data.remote.ApiService
import edu.final_year.webmmobile.data.remote.dto.CreatePurchaseRequest
import edu.final_year.webmmobile.data.remote.dto.PurchaseResponse
import edu.final_year.webmmobile.data.safeApiCall

class PurchaseRepository(private val api: ApiService) {

    suspend fun createPurchase(storeId: String, request: CreatePurchaseRequest): ApiResult<PurchaseResponse> =
        safeApiCall { api.createPurchase(storeId, request) }

    suspend fun listPurchases(storeId: String): ApiResult<List<PurchaseResponse>> =
        safeApiCall { api.listPurchases(storeId) }
}
