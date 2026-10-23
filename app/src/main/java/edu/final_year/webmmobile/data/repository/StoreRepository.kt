package edu.final_year.webmmobile.data.repository

import edu.final_year.webmmobile.data.ApiResult
import edu.final_year.webmmobile.data.remote.ApiService
import edu.final_year.webmmobile.data.remote.dto.CommuneResponse
import edu.final_year.webmmobile.data.remote.dto.CreateStoreRequest
import edu.final_year.webmmobile.data.remote.dto.Currency
import edu.final_year.webmmobile.data.remote.dto.ProvinceResponse
import edu.final_year.webmmobile.data.remote.dto.StoreResponse
import edu.final_year.webmmobile.data.remote.dto.UpdateStoreFiscalDetailsRequest
import edu.final_year.webmmobile.data.safeApiCall

class StoreRepository(private val api: ApiService) {

    suspend fun createStore(
        name: String,
        nif: String,
        communeId: String,
        phone: String?,
        currency: Currency,
        obrUsername: String? = null,
        obrPassword: String? = null
    ): ApiResult<StoreResponse> =
        safeApiCall {
            api.createStore(
                CreateStoreRequest(
                    name = name,
                    nif = nif,
                    communeId = communeId,
                    phone = phone?.takeIf { it.isNotBlank() },
                    currency = currency.name,
                    obrUsername = obrUsername?.takeIf { it.isNotBlank() },
                    obrPassword = obrPassword?.takeIf { it.isNotBlank() }
                )
            )
        }

    suspend fun listStores(): ApiResult<List<StoreResponse>> =
        safeApiCall { api.listStores() }

    suspend fun updateFiscalDetails(storeId: String, request: UpdateStoreFiscalDetailsRequest): ApiResult<StoreResponse> =
        safeApiCall { api.updateStoreFiscalDetails(storeId, request) }

    suspend fun listProvinces(): ApiResult<List<ProvinceResponse>> =
        safeApiCall { api.listProvinces() }

    suspend fun listCommunes(provinceId: String): ApiResult<List<CommuneResponse>> =
        safeApiCall { api.listCommunes(provinceId) }
}
