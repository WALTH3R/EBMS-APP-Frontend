package edu.final_year.webmmobile.data

import edu.final_year.webmmobile.data.remote.dto.ErrorResponse
import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import retrofit2.Response
import java.io.IOException

sealed class ApiResult<out T> {
    data class Success<out T>(val data: T) : ApiResult<T>()
    data class Error(val message: String, val fieldErrors: Map<String, String>? = null) : ApiResult<Nothing>()
}

private val errorJson = Json { ignoreUnknownKeys = true }

// Spring Boot's own default error body for exceptions GlobalExceptionHandler doesn't map
// (e.g. an uncaught 500, a malformed request body) - a different shape from ErrorResponse,
// with no "message" field unless the server explicitly opts in.
@Serializable
private data class SpringDefaultErrorBody(val status: Int? = null, val error: String? = null)

/**
 * Runs a Retrofit call and turns it into an [ApiResult], parsing the backend's
 * {message, fieldErrors} error body (see GlobalExceptionHandler) on failure, or falling back
 * to a plain-language message by HTTP status so the UI never has to show a raw status code.
 */
suspend fun <T> safeApiCall(call: suspend () -> Response<T>): ApiResult<T> {
    return try {
        val response = call()
        if (response.isSuccessful) {
            @Suppress("UNCHECKED_CAST")
            ApiResult.Success(response.body() as T)
        } else {
            val (message, fieldErrors) = errorResultFrom(response)
            ApiResult.Error(message, fieldErrors)
        }
    } catch (e: IOException) {
        ApiResult.Error("Could not reach the server. Check that it's running and reachable.")
    } catch (e: SerializationException) {
        ApiResult.Error("Got an unexpected response from the server. Please try again.")
    } catch (e: Exception) {
        ApiResult.Error("Something went wrong. Please try again.")
    }
}

/**
 * Turns a failed Retrofit [response] into a plain-language message + field errors, for callers
 * that can't go through [safeApiCall] directly (e.g. a streamed download response).
 */
fun errorResultFrom(response: Response<*>): Pair<String, Map<String, String>?> {
    val rawError = response.errorBody()?.string()
    val parsed = rawError?.let { runCatching { errorJson.decodeFromString<ErrorResponse>(it) }.getOrNull() }
    val springError = if (parsed == null) {
        rawError?.let { runCatching { errorJson.decodeFromString<SpringDefaultErrorBody>(it) }.getOrNull() }
    } else null

    return (parsed?.message ?: fallbackMessageFor(response.code(), springError?.error)) to parsed?.fieldErrors
}

// AuthInterceptor already retries once after a silent token refresh, so a 401/403 reaching
// here means the refresh token itself was rejected - the session's really over.
private fun fallbackMessageFor(code: Int, springError: String?): String = when (code) {
    400 -> "That request wasn't valid. Please check the details and try again."
    401, 403 -> "Your session expired. Please log in again."
    404 -> "We couldn't find what you were looking for."
    405 -> "That action isn't supported."
    408 -> "The server took too long to respond. Please try again."
    409 -> "That conflicts with something that already exists."
    422 -> "That information couldn't be processed."
    429 -> "Too many requests. Please wait a moment and try again."
    in 500..599 -> "Something went wrong on the server. Please try again shortly."
    else -> springError?.let { "$it (HTTP $code)" } ?: "Request failed (HTTP $code)."
}
