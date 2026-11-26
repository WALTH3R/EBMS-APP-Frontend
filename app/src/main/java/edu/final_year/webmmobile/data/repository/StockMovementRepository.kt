package edu.final_year.webmmobile.data.repository

import edu.final_year.webmmobile.data.ApiResult
import edu.final_year.webmmobile.data.remote.ApiService
import edu.final_year.webmmobile.data.remote.dto.CreateStockMovementRequest
import edu.final_year.webmmobile.data.remote.dto.StockMovementResponse
import edu.final_year.webmmobile.data.safeApiCall

class StockMovementRepository(private val api: ApiService) {

    suspend fun createStockMovement(storeId: String, request: CreateStockMovementRequest): ApiResult<StockMovementResponse> =
        safeApiCall { api.createStockMovement(storeId, request) }

    suspend fun listStockMovements(storeId: String): ApiResult<List<StockMovementResponse>> =
        safeApiCall { api.listStockMovements(storeId) }
}
