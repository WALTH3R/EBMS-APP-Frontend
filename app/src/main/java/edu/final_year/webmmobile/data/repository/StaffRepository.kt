package edu.final_year.webmmobile.data.repository

import edu.final_year.webmmobile.data.ApiResult
import edu.final_year.webmmobile.data.local.StaffPinStore
import edu.final_year.webmmobile.data.remote.ApiService
import edu.final_year.webmmobile.data.remote.dto.StaffRequest
import edu.final_year.webmmobile.data.remote.dto.StaffResponse
import edu.final_year.webmmobile.data.safeApiCall

class StaffRepository(private val api: ApiService, private val pinStore: StaffPinStore) {

    suspend fun listStaff(storeId: String): ApiResult<List<StaffResponse>> =
        safeApiCall { api.listStaff(storeId) }

    suspend fun createStaff(storeId: String, request: StaffRequest): ApiResult<StaffResponse> {
        val result = safeApiCall { api.createStaff(storeId, request) }
        if (result is ApiResult.Success) pinStore.setPin(result.data.id, request.pin)
        return result
    }

    suspend fun updateStaff(storeId: String, staffId: String, request: StaffRequest): ApiResult<StaffResponse> {
        val result = safeApiCall { api.updateStaff(storeId, staffId, request) }
        if (result is ApiResult.Success) pinStore.setPin(result.data.id, request.pin)
        return result
    }

    suspend fun deleteStaff(storeId: String, staffId: String): ApiResult<Unit> {
        val result = safeApiCall { api.deleteStaff(storeId, staffId) }
        if (result is ApiResult.Success) pinStore.removePin(staffId)
        return result
    }

    /** Checks an entered PIN against this device's local cache (see [StaffPinStore]). */
    suspend fun verifyPin(staffId: String, pin: String): Boolean = pinStore.verifyPin(staffId, pin)
}
