package edu.final_year.webmmobile.data.repository

import edu.final_year.webmmobile.data.ApiResult
import edu.final_year.webmmobile.data.remote.ApiService
import edu.final_year.webmmobile.data.remote.dto.SupplierRequest
import edu.final_year.webmmobile.data.remote.dto.SupplierResponse
import edu.final_year.webmmobile.data.remote.dto.TinCheckResponse
import edu.final_year.webmmobile.data.safeApiCall
import kotlinx.serialization.json.JsonObject

private const val PAGE_SIZE = 50

class SupplierRepository(private val api: ApiService) {

    // GET /suppliers is a paginated delta-sync endpoint; this app has no local cache yet, so it
    // just walks every page and flattens the result into the full list screens expect.
    suspend fun listSuppliers(storeId: String): ApiResult<List<SupplierResponse>> {
        val all = mutableListOf<SupplierResponse>()
        var page = 0
        while (true) {
            when (val result = safeApiCall { api.listSuppliers(storeId, page = page, size = PAGE_SIZE) }) {
                is ApiResult.Success -> {
                    all += result.data.suppliers
                    if (page + 1 >= result.data.totalPages) return ApiResult.Success(all)
                    page++
                }
                is ApiResult.Error -> return result
            }
        }
    }

    suspend fun checkTin(storeId: String, nif: String): ApiResult<TinCheckResponse> =
        safeApiCall { api.checkSupplierTin(storeId, nif) }

    suspend fun createSupplier(storeId: String, request: SupplierRequest): ApiResult<SupplierResponse> =
        safeApiCall { api.createSupplier(storeId, request) }

    suspend fun updateSupplier(storeId: String, supplierId: String, patch: JsonObject): ApiResult<SupplierResponse> =
        safeApiCall { api.updateSupplier(storeId, supplierId, patch) }

    suspend fun deleteSupplier(storeId: String, supplierId: String): ApiResult<Unit> =
        safeApiCall { api.deleteSupplier(storeId, supplierId) }
}
