package edu.final_year.webmmobile.data.remote

import edu.final_year.webmmobile.data.remote.dto.AuditAction
import edu.final_year.webmmobile.data.remote.dto.AuditLogPageResponse
import edu.final_year.webmmobile.data.remote.dto.CategoryResponse
import edu.final_year.webmmobile.data.remote.dto.ClientRequest
import edu.final_year.webmmobile.data.remote.dto.ClientResponse
import edu.final_year.webmmobile.data.remote.dto.ClientSyncResponse
import edu.final_year.webmmobile.data.remote.dto.TinCheckResponse
import edu.final_year.webmmobile.data.remote.dto.ApplyDiscountRequest
import edu.final_year.webmmobile.data.remote.dto.CancelObrSubmissionRequest
import edu.final_year.webmmobile.data.remote.dto.IssueCreditNoteRequest
import edu.final_year.webmmobile.data.remote.dto.CreateCategoryRequest
import edu.final_year.webmmobile.data.remote.dto.CreateSaleRequest
import edu.final_year.webmmobile.data.remote.dto.CreateStoreRequest
import edu.final_year.webmmobile.data.remote.dto.LoginRequest
import edu.final_year.webmmobile.data.remote.dto.LoginResponse
import edu.final_year.webmmobile.data.remote.dto.CommuneResponse
import edu.final_year.webmmobile.data.remote.dto.ProductRequest
import edu.final_year.webmmobile.data.remote.dto.ProductResponse
import edu.final_year.webmmobile.data.remote.dto.ProvinceResponse
import edu.final_year.webmmobile.data.remote.dto.CancelProFormaRequest
import edu.final_year.webmmobile.data.remote.dto.ConvertProFormaRequest
import edu.final_year.webmmobile.data.remote.dto.CreateProFormaRequest
import edu.final_year.webmmobile.data.remote.dto.CreatePurchaseRequest
import edu.final_year.webmmobile.data.remote.dto.ProFormaResponse
import edu.final_year.webmmobile.data.remote.dto.PurchaseResponse
import edu.final_year.webmmobile.data.remote.dto.RefreshRequest
import edu.final_year.webmmobile.data.remote.dto.SaleResponse
import edu.final_year.webmmobile.data.remote.dto.SignupRequest
import edu.final_year.webmmobile.data.remote.dto.StaffRequest
import edu.final_year.webmmobile.data.remote.dto.StaffResponse
import edu.final_year.webmmobile.data.remote.dto.StockMovementResponse
import edu.final_year.webmmobile.data.remote.dto.CreateStockMovementRequest
import edu.final_year.webmmobile.data.remote.dto.StoreResponse
import edu.final_year.webmmobile.data.remote.dto.SupplierRequest
import edu.final_year.webmmobile.data.remote.dto.SupplierResponse
import edu.final_year.webmmobile.data.remote.dto.SupplierSyncResponse
import edu.final_year.webmmobile.data.remote.dto.TvaResponse
import edu.final_year.webmmobile.data.remote.dto.UpdateStoreFiscalDetailsRequest
import edu.final_year.webmmobile.data.remote.dto.UserResponse
import kotlinx.serialization.json.JsonObject
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming

interface ApiService {

    @POST("api/auth/signup")
    suspend fun signup(@Body request: SignupRequest): Response<UserResponse>

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @POST("api/auth/refresh")
    suspend fun refresh(@Body request: RefreshRequest): Response<LoginResponse>

    @POST("api/auth/logout")
    suspend fun logout(): Response<Unit>

    @POST("api/stores")
    suspend fun createStore(@Body request: CreateStoreRequest): Response<StoreResponse>

    @GET("api/stores")
    suspend fun listStores(): Response<List<StoreResponse>>

    @PATCH("api/stores/{storeId}/fiscal-details")
    suspend fun updateStoreFiscalDetails(
        @Path("storeId") storeId: String,
        @Body request: UpdateStoreFiscalDetailsRequest
    ): Response<StoreResponse>

    @GET("api/provinces")
    suspend fun listProvinces(): Response<List<ProvinceResponse>>

    @GET("api/provinces/{provinceId}/communes")
    suspend fun listCommunes(@Path("provinceId") provinceId: String): Response<List<CommuneResponse>>

    @GET("api/tva")
    suspend fun listTva(): Response<List<TvaResponse>>

    @POST("api/stores/{storeId}/categories")
    suspend fun createCategory(
        @Path("storeId") storeId: String,
        @Body request: CreateCategoryRequest
    ): Response<CategoryResponse>

    @GET("api/stores/{storeId}/categories")
    suspend fun listCategories(@Path("storeId") storeId: String): Response<List<CategoryResponse>>

    @PUT("api/stores/{storeId}/categories/{categoryId}")
    suspend fun updateCategory(
        @Path("storeId") storeId: String,
        @Path("categoryId") categoryId: String,
        @Body request: CreateCategoryRequest
    ): Response<CategoryResponse>

    @DELETE("api/stores/{storeId}/categories/{categoryId}")
    suspend fun deleteCategory(
        @Path("storeId") storeId: String,
        @Path("categoryId") categoryId: String,
        @Query("reassignToCategoryId") reassignToCategoryId: String?
    ): Response<Unit>

    @POST("api/stores/{storeId}/products")
    suspend fun createProduct(
        @Path("storeId") storeId: String,
        @Body request: ProductRequest
    ): Response<ProductResponse>

    @GET("api/stores/{storeId}/products")
    suspend fun listProducts(@Path("storeId") storeId: String): Response<List<ProductResponse>>

    @PUT("api/stores/{storeId}/products/{productId}")
    suspend fun updateProduct(
        @Path("storeId") storeId: String,
        @Path("productId") productId: String,
        @Body request: ProductRequest
    ): Response<ProductResponse>

    @DELETE("api/stores/{storeId}/products/{productId}")
    suspend fun deleteProduct(
        @Path("storeId") storeId: String,
        @Path("productId") productId: String
    ): Response<Unit>

    @GET("api/stores/{storeId}/clients/tin-check")
    suspend fun checkTin(
        @Path("storeId") storeId: String,
        @Query("nif") nif: String
    ): Response<TinCheckResponse>

    @POST("api/stores/{storeId}/clients")
    suspend fun createClient(
        @Path("storeId") storeId: String,
        @Body request: ClientRequest
    ): Response<ClientResponse>

    @GET("api/stores/{storeId}/clients")
    suspend fun listClients(
        @Path("storeId") storeId: String,
        @Query("page") page: Int,
        @Query("size") size: Int
    ): Response<ClientSyncResponse>

    @PATCH("api/stores/{storeId}/clients/{clientId}")
    suspend fun updateClient(
        @Path("storeId") storeId: String,
        @Path("clientId") clientId: String,
        @Body patch: JsonObject
    ): Response<ClientResponse>

    @DELETE("api/stores/{storeId}/clients/{clientId}")
    suspend fun deleteClient(
        @Path("storeId") storeId: String,
        @Path("clientId") clientId: String
    ): Response<Unit>

    @POST("api/stores/{storeId}/staff")
    suspend fun createStaff(
        @Path("storeId") storeId: String,
        @Body request: StaffRequest
    ): Response<StaffResponse>

    @GET("api/stores/{storeId}/staff")
    suspend fun listStaff(@Path("storeId") storeId: String): Response<List<StaffResponse>>

    @PUT("api/stores/{storeId}/staff/{staffId}")
    suspend fun updateStaff(
        @Path("storeId") storeId: String,
        @Path("staffId") staffId: String,
        @Body request: StaffRequest
    ): Response<StaffResponse>

    @DELETE("api/stores/{storeId}/staff/{staffId}")
    suspend fun deleteStaff(
        @Path("storeId") storeId: String,
        @Path("staffId") staffId: String
    ): Response<Unit>

    @POST("api/stores/{storeId}/sales")
    suspend fun createSale(
        @Path("storeId") storeId: String,
        @Body request: CreateSaleRequest
    ): Response<SaleResponse>

    @GET("api/stores/{storeId}/sales")
    suspend fun listSales(@Path("storeId") storeId: String): Response<List<SaleResponse>>

    @POST("api/stores/{storeId}/sales/{saleId}/submit-to-obr")
    suspend fun submitToObr(
        @Path("storeId") storeId: String,
        @Path("saleId") saleId: String
    ): Response<SaleResponse>

    @POST("api/stores/{storeId}/sales/{saleId}/cancel-obr-submission")
    suspend fun cancelObrSubmission(
        @Path("storeId") storeId: String,
        @Path("saleId") saleId: String,
        @Body request: CancelObrSubmissionRequest
    ): Response<SaleResponse>

    @POST("api/stores/{storeId}/sales/{saleId}/credit-note")
    suspend fun issueCreditNote(
        @Path("storeId") storeId: String,
        @Path("saleId") saleId: String,
        @Body request: IssueCreditNoteRequest
    ): Response<SaleResponse>

    @POST("api/stores/{storeId}/sales/{saleId}/apply-discount")
    suspend fun applyDiscount(
        @Path("storeId") storeId: String,
        @Path("saleId") saleId: String,
        @Body request: ApplyDiscountRequest
    ): Response<SaleResponse>

    @Streaming
    @GET("api/stores/{storeId}/sales/{saleId}/receipt")
    suspend fun downloadReceipt(
        @Path("storeId") storeId: String,
        @Path("saleId") saleId: String
    ): Response<ResponseBody>

    @Streaming
    @GET("api/stores/{storeId}/sales/{saleId}/credit-note-receipt")
    suspend fun downloadCreditNoteReceipt(
        @Path("storeId") storeId: String,
        @Path("saleId") saleId: String
    ): Response<ResponseBody>

    @POST("api/stores/{storeId}/proformas")
    suspend fun createProForma(
        @Path("storeId") storeId: String,
        @Body request: CreateProFormaRequest
    ): Response<ProFormaResponse>

    @GET("api/stores/{storeId}/proformas")
    suspend fun listProFormas(@Path("storeId") storeId: String): Response<List<ProFormaResponse>>

    @GET("api/stores/{storeId}/proformas/{proFormaId}")
    suspend fun getProForma(
        @Path("storeId") storeId: String,
        @Path("proFormaId") proFormaId: String
    ): Response<ProFormaResponse>

    @POST("api/stores/{storeId}/proformas/{proFormaId}/cancel")
    suspend fun cancelProForma(
        @Path("storeId") storeId: String,
        @Path("proFormaId") proFormaId: String,
        @Body request: CancelProFormaRequest
    ): Response<ProFormaResponse>

    @POST("api/stores/{storeId}/proformas/{proFormaId}/convert")
    suspend fun convertProForma(
        @Path("storeId") storeId: String,
        @Path("proFormaId") proFormaId: String,
        @Body request: ConvertProFormaRequest
    ): Response<ProFormaResponse>

    @Streaming
    @GET("api/stores/{storeId}/proformas/{proFormaId}/receipt")
    suspend fun downloadProFormaReceipt(
        @Path("storeId") storeId: String,
        @Path("proFormaId") proFormaId: String
    ): Response<ResponseBody>

    @POST("api/stores/{storeId}/stock-movements")
    suspend fun createStockMovement(
        @Path("storeId") storeId: String,
        @Body request: CreateStockMovementRequest
    ): Response<StockMovementResponse>

    @GET("api/stores/{storeId}/stock-movements")
    suspend fun listStockMovements(@Path("storeId") storeId: String): Response<List<StockMovementResponse>>

    @GET("api/stores/{storeId}/suppliers/tin-check")
    suspend fun checkSupplierTin(
        @Path("storeId") storeId: String,
        @Query("nif") nif: String
    ): Response<TinCheckResponse>

    @POST("api/stores/{storeId}/suppliers")
    suspend fun createSupplier(
        @Path("storeId") storeId: String,
        @Body request: SupplierRequest
    ): Response<SupplierResponse>

    @GET("api/stores/{storeId}/suppliers")
    suspend fun listSuppliers(
        @Path("storeId") storeId: String,
        @Query("page") page: Int,
        @Query("size") size: Int
    ): Response<SupplierSyncResponse>

    @PATCH("api/stores/{storeId}/suppliers/{supplierId}")
    suspend fun updateSupplier(
        @Path("storeId") storeId: String,
        @Path("supplierId") supplierId: String,
        @Body patch: JsonObject
    ): Response<SupplierResponse>

    @DELETE("api/stores/{storeId}/suppliers/{supplierId}")
    suspend fun deleteSupplier(
        @Path("storeId") storeId: String,
        @Path("supplierId") supplierId: String
    ): Response<Unit>

    @POST("api/stores/{storeId}/purchases")
    suspend fun createPurchase(
        @Path("storeId") storeId: String,
        @Body request: CreatePurchaseRequest
    ): Response<PurchaseResponse>

    @GET("api/stores/{storeId}/purchases")
    suspend fun listPurchases(@Path("storeId") storeId: String): Response<List<PurchaseResponse>>

    @GET("api/stores/{storeId}/audit-logs")
    suspend fun listAuditLogs(
        @Path("storeId") storeId: String,
        @Query("action") action: AuditAction?,
        @Query("page") page: Int,
        @Query("size") size: Int
    ): Response<AuditLogPageResponse>

}
