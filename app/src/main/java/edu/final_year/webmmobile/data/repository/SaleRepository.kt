package edu.final_year.webmmobile.data.repository

import edu.final_year.webmmobile.data.ApiResult
import edu.final_year.webmmobile.data.errorResultFrom
import edu.final_year.webmmobile.data.remote.ApiService
import edu.final_year.webmmobile.data.remote.dto.ApplyDiscountRequest
import edu.final_year.webmmobile.data.remote.dto.CancelObrSubmissionRequest
import edu.final_year.webmmobile.data.remote.dto.CreateSaleRequest
import edu.final_year.webmmobile.data.remote.dto.CreditNoteItemRequest
import edu.final_year.webmmobile.data.remote.dto.IssueCreditNoteRequest
import edu.final_year.webmmobile.data.remote.dto.SaleResponse
import edu.final_year.webmmobile.data.safeApiCall
import java.io.File
import java.io.IOException

class SaleRepository(private val api: ApiService) {

    suspend fun createSale(storeId: String, request: CreateSaleRequest): ApiResult<SaleResponse> =
        safeApiCall { api.createSale(storeId, request) }

    suspend fun listSales(storeId: String): ApiResult<List<SaleResponse>> =
        safeApiCall { api.listSales(storeId) }

    suspend fun submitToObr(storeId: String, saleId: String): ApiResult<SaleResponse> =
        safeApiCall { api.submitToObr(storeId, saleId) }

    suspend fun cancelObrSubmission(storeId: String, saleId: String, motif: String?): ApiResult<SaleResponse> =
        safeApiCall { api.cancelObrSubmission(storeId, saleId, CancelObrSubmissionRequest(motif)) }

    suspend fun issueCreditNote(
        storeId: String,
        saleId: String,
        motif: String?,
        items: List<CreditNoteItemRequest>?
    ): ApiResult<SaleResponse> =
        safeApiCall { api.issueCreditNote(storeId, saleId, IssueCreditNoteRequest(motif, items)) }

    suspend fun applyDiscount(
        storeId: String,
        saleId: String,
        percentage: Double,
        motif: String?
    ): ApiResult<SaleResponse> =
        safeApiCall { api.applyDiscount(storeId, saleId, ApplyDiscountRequest(percentage, motif)) }

    suspend fun downloadReceipt(storeId: String, saleId: String, cacheDir: File): ApiResult<File> {
        return try {
            val response = api.downloadReceipt(storeId, saleId)
            if (!response.isSuccessful) {
                val (message, _) = errorResultFrom(response)
                return ApiResult.Error(message)
            }
            val body = response.body() ?: return ApiResult.Error("The receipt came back empty. Please try again.")
            val receiptsDir = File(cacheDir, "receipts").apply { mkdirs() }
            val file = File(receiptsDir, "receipt-$saleId.pdf")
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

    suspend fun downloadCreditNoteReceipt(storeId: String, saleId: String, cacheDir: File): ApiResult<File> {
        return try {
            val response = api.downloadCreditNoteReceipt(storeId, saleId)
            if (!response.isSuccessful) {
                val (message, _) = errorResultFrom(response)
                return ApiResult.Error(message)
            }
            val body = response.body() ?: return ApiResult.Error("The credit note came back empty. Please try again.")
            val receiptsDir = File(cacheDir, "receipts").apply { mkdirs() }
            val file = File(receiptsDir, "credit-note-$saleId.pdf")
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
