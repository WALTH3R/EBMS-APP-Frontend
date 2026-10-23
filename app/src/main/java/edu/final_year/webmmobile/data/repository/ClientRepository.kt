package edu.final_year.webmmobile.data.repository

import edu.final_year.webmmobile.data.ApiResult
import edu.final_year.webmmobile.data.remote.ApiService
import edu.final_year.webmmobile.data.remote.dto.ClientRequest
import edu.final_year.webmmobile.data.remote.dto.ClientResponse
import edu.final_year.webmmobile.data.remote.dto.TinCheckResponse
import edu.final_year.webmmobile.data.safeApiCall
import kotlinx.serialization.json.JsonObject

private const val PAGE_SIZE = 50

class ClientRepository(private val api: ApiService) {

    // GET /clients is a paginated delta-sync endpoint; this app has no local cache yet, so it
    // just walks every page and flattens the result into the full list screens expect.
    suspend fun listClients(storeId: String): ApiResult<List<ClientResponse>> {
        val all = mutableListOf<ClientResponse>()
        var page = 0
        while (true) {
            when (val result = safeApiCall { api.listClients(storeId, page = page, size = PAGE_SIZE) }) {
                is ApiResult.Success -> {
                    all += result.data.clients
                    if (page + 1 >= result.data.totalPages) return ApiResult.Success(all)
                    page++
                }
                is ApiResult.Error -> return result
            }
        }
    }

    suspend fun checkTin(storeId: String, nif: String): ApiResult<TinCheckResponse> =
        safeApiCall { api.checkTin(storeId, nif) }

    suspend fun createClient(storeId: String, request: ClientRequest): ApiResult<ClientResponse> =
        safeApiCall { api.createClient(storeId, request) }

    suspend fun updateClient(storeId: String, clientId: String, patch: JsonObject): ApiResult<ClientResponse> =
        safeApiCall { api.updateClient(storeId, clientId, patch) }

    suspend fun deleteClient(storeId: String, clientId: String): ApiResult<Unit> =
        safeApiCall { api.deleteClient(storeId, clientId) }
}
