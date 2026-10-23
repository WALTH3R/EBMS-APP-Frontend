package edu.final_year.webmmobile.data.repository

import edu.final_year.webmmobile.data.ApiResult
import edu.final_year.webmmobile.data.remote.ApiService
import edu.final_year.webmmobile.data.remote.dto.CategoryResponse
import edu.final_year.webmmobile.data.remote.dto.CreateCategoryRequest
import edu.final_year.webmmobile.data.remote.dto.ProductRequest
import edu.final_year.webmmobile.data.remote.dto.ProductResponse
import edu.final_year.webmmobile.data.remote.dto.TvaResponse
import edu.final_year.webmmobile.data.safeApiCall

class InventoryRepository(private val api: ApiService) {

    suspend fun listTva(): ApiResult<List<TvaResponse>> =
        safeApiCall { api.listTva() }

    suspend fun createCategory(storeId: String, name: String): ApiResult<CategoryResponse> =
        safeApiCall { api.createCategory(storeId, CreateCategoryRequest(name)) }

    suspend fun listCategories(storeId: String): ApiResult<List<CategoryResponse>> =
        safeApiCall { api.listCategories(storeId) }

    suspend fun updateCategory(storeId: String, categoryId: String, name: String): ApiResult<CategoryResponse> =
        safeApiCall { api.updateCategory(storeId, categoryId, CreateCategoryRequest(name)) }

    suspend fun deleteCategory(storeId: String, categoryId: String, reassignToCategoryId: String?): ApiResult<Unit> =
        safeApiCall { api.deleteCategory(storeId, categoryId, reassignToCategoryId) }

    suspend fun createProduct(storeId: String, request: ProductRequest): ApiResult<ProductResponse> =
        safeApiCall { api.createProduct(storeId, request) }

    suspend fun listProducts(storeId: String): ApiResult<List<ProductResponse>> =
        safeApiCall { api.listProducts(storeId) }

    suspend fun updateProduct(storeId: String, productId: String, request: ProductRequest): ApiResult<ProductResponse> =
        safeApiCall { api.updateProduct(storeId, productId, request) }

    suspend fun deleteProduct(storeId: String, productId: String): ApiResult<Unit> =
        safeApiCall { api.deleteProduct(storeId, productId) }
}
