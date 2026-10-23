package edu.final_year.webmmobile.data.remote

import edu.final_year.webmmobile.data.local.TokenStore
import edu.final_year.webmmobile.data.remote.dto.RefreshRequest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response

private val NO_AUTH_PATHS = setOf("api/auth/signup", "api/auth/login", "api/auth/refresh")

/**
 * Attaches "Authorization: Bearer <token>" to every request when a token is stored.
 *
 * Also transparently refreshes an expired access token: this backend's Spring Security config
 * has no explicit AuthenticationEntryPoint, so an unauthenticated request comes back as 403 (the
 * framework default), not 401 - we treat both the same way. On either, it refreshes once via
 * [refreshApi] (a client with no [AuthInterceptor] of its own, to avoid recursing into itself)
 * and retries the original request. If the refresh token is also rejected, it clears both
 * tokens and lets the original failure surface instead of looping.
 */
class AuthInterceptor(
    private val tokenStore: TokenStore,
    private val refreshApi: ApiService
) : Interceptor {

    private val refreshMutex = Mutex()

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        if (original.url.encodedPath.trimStart('/') in NO_AUTH_PATHS) {
            return chain.proceed(original)
        }

        val token = runBlocking { tokenStore.accessToken.first() }
        val response = chain.proceed(attachAuth(original, token))

        if (response.code != 401 && response.code != 403) {
            return response
        }

        val newToken = runBlocking { refreshAccessToken(token) }
        if (newToken == null || newToken == token) {
            return response
        }

        response.close()
        return chain.proceed(attachAuth(original, newToken))
    }

    private suspend fun refreshAccessToken(staleToken: String?): String? = refreshMutex.withLock {
        // Another request may have already refreshed while this one was waiting for the lock.
        val currentToken = tokenStore.accessToken.first()
        if (currentToken != null && currentToken != staleToken) {
            return@withLock currentToken
        }

        val refreshToken = tokenStore.refreshToken.first() ?: return@withLock null
        val result = runCatching { refreshApi.refresh(RefreshRequest(refreshToken)) }.getOrNull()
        val body = result?.takeIf { it.isSuccessful }?.body()
        if (body == null) {
            tokenStore.clear()
            return@withLock null
        }

        tokenStore.save(body.accessToken, body.refreshToken)
        body.accessToken
    }

    private fun attachAuth(request: Request, token: String?): Request =
        if (token != null) request.newBuilder().addHeader("Authorization", "Bearer $token").build() else request
}
