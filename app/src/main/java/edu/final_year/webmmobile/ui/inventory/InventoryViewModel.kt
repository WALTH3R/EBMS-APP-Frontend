package edu.final_year.webmmobile.ui.inventory

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import edu.final_year.webmmobile.data.ApiResult
import edu.final_year.webmmobile.data.remote.dto.CategoryResponse
import edu.final_year.webmmobile.data.remote.dto.ProductRequest
import edu.final_year.webmmobile.data.remote.dto.ProductResponse
import edu.final_year.webmmobile.data.remote.dto.TvaResponse
import edu.final_year.webmmobile.data.repository.InventoryRepository
import edu.final_year.webmmobile.data.repository.StoreRepository
import kotlinx.coroutines.launch

data class InventoryUiState(
    val categories: List<CategoryResponse> = emptyList(),
    val products: List<ProductResponse> = emptyList(),
    val tvaOptions: List<TvaResponse> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val storeCurrency: String = ""
)

sealed class FormState {
    data object Idle : FormState()
    data object Loading : FormState()
    data class Error(val message: String) : FormState()
}

class InventoryViewModel(
    private val repository: InventoryRepository,
    private val storeRepository: StoreRepository,
    private val storeId: String
) : ViewModel() {

    var uiState by mutableStateOf(InventoryUiState())
        private set

    var formState by mutableStateOf<FormState>(FormState.Idle)
        private set

    init {
        loadAll()
        loadStoreCurrency()
    }

    fun refresh() = loadAll()

    private fun loadStoreCurrency() {
        viewModelScope.launch {
            val result = storeRepository.listStores()
            val store = (result as? ApiResult.Success)?.data?.find { it.id == storeId }
            if (store != null) {
                uiState = uiState.copy(storeCurrency = store.currency)
            }
        }
    }

    private fun loadAll() {
        uiState = uiState.copy(isLoading = true, errorMessage = null)
        viewModelScope.launch {
            val categoriesResult = repository.listCategories(storeId)
            val productsResult = repository.listProducts(storeId)
            val tvaResult = repository.listTva()

            val error = (categoriesResult as? ApiResult.Error)?.message
                ?: (productsResult as? ApiResult.Error)?.message
                ?: (tvaResult as? ApiResult.Error)?.message

            uiState = uiState.copy(
                categories = (categoriesResult as? ApiResult.Success)?.data ?: uiState.categories,
                products = (productsResult as? ApiResult.Success)?.data ?: uiState.products,
                tvaOptions = (tvaResult as? ApiResult.Success)?.data ?: uiState.tvaOptions,
                isLoading = false,
                errorMessage = error
            )
        }
    }

    fun createCategory(name: String) {
        formState = FormState.Loading
        viewModelScope.launch {
            when (val result = repository.createCategory(storeId, name)) {
                is ApiResult.Success -> {
                    formState = FormState.Idle
                    uiState = uiState.copy(categories = uiState.categories + result.data)
                }
                is ApiResult.Error -> formState = FormState.Error(result.message)
            }
        }
    }

    fun updateCategory(categoryId: String, name: String) {
        formState = FormState.Loading
        viewModelScope.launch {
            when (val result = repository.updateCategory(storeId, categoryId, name)) {
                is ApiResult.Success -> {
                    formState = FormState.Idle
                    uiState = uiState.copy(categories = uiState.categories.map { if (it.id == categoryId) result.data else it })
                }
                is ApiResult.Error -> formState = FormState.Error(result.message)
            }
        }
    }

    fun deleteCategory(categoryId: String, reassignToCategoryId: String?) {
        formState = FormState.Loading
        viewModelScope.launch {
            when (val result = repository.deleteCategory(storeId, categoryId, reassignToCategoryId)) {
                is ApiResult.Success -> {
                    formState = FormState.Idle
                    loadAll()
                }
                is ApiResult.Error -> formState = FormState.Error(result.message)
            }
        }
    }

    fun createProduct(request: ProductRequest) {
        formState = FormState.Loading
        viewModelScope.launch {
            when (val result = repository.createProduct(storeId, request)) {
                is ApiResult.Success -> {
                    formState = FormState.Idle
                    uiState = uiState.copy(products = uiState.products + result.data)
                }
                is ApiResult.Error -> formState = FormState.Error(result.message)
            }
        }
    }

    fun updateProduct(productId: String, request: ProductRequest) {
        formState = FormState.Loading
        viewModelScope.launch {
            when (val result = repository.updateProduct(storeId, productId, request)) {
                is ApiResult.Success -> {
                    formState = FormState.Idle
                    uiState = uiState.copy(products = uiState.products.map { if (it.id == productId) result.data else it })
                }
                is ApiResult.Error -> formState = FormState.Error(result.message)
            }
        }
    }

    fun deleteProduct(productId: String) {
        formState = FormState.Loading
        viewModelScope.launch {
            when (val result = repository.deleteProduct(storeId, productId)) {
                is ApiResult.Success -> {
                    formState = FormState.Idle
                    uiState = uiState.copy(products = uiState.products.filterNot { it.id == productId })
                }
                is ApiResult.Error -> formState = FormState.Error(result.message)
            }
        }
    }

    fun resetFormState() {
        formState = FormState.Idle
    }
}

class InventoryViewModelFactory(
    private val repository: InventoryRepository,
    private val storeRepository: StoreRepository,
    private val storeId: String
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return InventoryViewModel(repository, storeRepository, storeId) as T
    }
}
