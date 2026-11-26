package edu.final_year.webmmobile.data.repository

import edu.final_year.webmmobile.data.ApiResult
import edu.final_year.webmmobile.data.errorResultFrom
import edu.final_year.webmmobile.data.remote.ApiService
import edu.final_year.webmmobile.data.remote.dto.CancelProFormaRequest
import edu.final_year.webmmobile.data.remote.dto.ConvertProFormaRequest
import edu.final_year.webmmobile.data.remote.dto.CreateProFormaRequest
import edu.final_year.webmmobile.data.remote.dto.PaymentRequest
import edu.final_year.webmmobile.data.remote.dto.ProFormaResponse
import edu.final_year.webmmobile.data.safeApiCall
import java.io.File
import java.io.IOException

class ProFormaRepository(private val api: ApiService) {

    suspend fun createProForma(storeId: String, request: CreateProFormaRequest): ApiResult<ProFormaResponse> =
        safeApiCall { api.createProForma(storeId, request) }

    suspend fun listProFormas(storeId: String): ApiResult<List<ProFormaResponse>> =
        safeApiCall { api.listProFormas(storeId) }

    suspend fun getProForma(storeId: String, proFormaId: String): ApiResult<ProFormaResponse> =
        safeApiCall { api.getProForma(storeId, proFormaId) }

    suspend fun cancelProForma(storeId: String, proFormaId: String, reason: String?): ApiResult<ProFormaResponse> =
        safeApiCall { api.cancelProForma(storeId, proFormaId, CancelProFormaRequest(reason)) }

    suspend fun convertProForma(storeId: String, proFormaId: String, payment: PaymentRequest): ApiResult<ProFormaResponse> =
        safeApiCall { api.convertProForma(storeId, proFormaId, ConvertProFormaRequest(payment)) }

    suspend fun downloadReceipt(storeId: String, proFormaId: String, cacheDir: File): ApiResult<File> {
        return try {
            val response = api.downloadProFormaReceipt(storeId, proFormaId)
            if (!response.isSuccessful) {
                val (message, _) = errorResultFrom(response)
                return ApiResult.Error(message)
            }
            val body = response.body() ?: return ApiResult.Error("The pro forma came back empty. Please try again.")
            val receiptsDir = File(cacheDir, "receipts").apply { mkdirs() }
            val file = File(receiptsDir, "proforma-$proFormaId.pdf")
            body.byteStream().use { input ->
                file.outputStream().use { output -> input.copyTo(output) }
            }
            ApiResult.Success(file)
        } catch (e: IOException) {
            ApiResult.Error("Server not responding.")
        } catch (e: Exception) {
            ApiResult.Error("Something went wrong. Please try again.")
        }
    }
}
