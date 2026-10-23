package edu.final_year.webmmobile.data.repository

import edu.final_year.webmmobile.data.ApiResult
import edu.final_year.webmmobile.data.local.TokenStore
import edu.final_year.webmmobile.data.remote.ApiService
import edu.final_year.webmmobile.data.remote.dto.LoginRequest
import edu.final_year.webmmobile.data.remote.dto.LoginResponse
import edu.final_year.webmmobile.data.remote.dto.SignupRequest
import edu.final_year.webmmobile.data.remote.dto.UserResponse
import edu.final_year.webmmobile.data.safeApiCall

class AuthRepository(private val api: ApiService, private val tokenStore: TokenStore) {

    suspend fun signup(email: String, password: String): ApiResult<UserResponse> =
        safeApiCall { api.signup(SignupRequest(email, password)) }

    suspend fun login(email: String, password: String): ApiResult<LoginResponse> {
        val result = safeApiCall { api.login(LoginRequest(email, password)) }
        if (result is ApiResult.Success) {
            tokenStore.save(result.data.accessToken, result.data.refreshToken)
        }
        return result
    }

    suspend fun logout(): ApiResult<Unit> {
        val result = safeApiCall { api.logout() }
        // Clear locally regardless: even if the network call failed, we don't want
        // a stale token that's now (or about to be) revoked lingering on the device.
        tokenStore.clear()
        return result
    }
}
