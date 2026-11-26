package edu.final_year.webmmobile.ui.supplier

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import edu.final_year.webmmobile.data.ApiResult
import edu.final_year.webmmobile.data.remote.dto.SupplierRequest
import edu.final_year.webmmobile.data.remote.dto.SupplierResponse
import edu.final_year.webmmobile.data.repository.SupplierRepository
import edu.final_year.webmmobile.ui.inventory.FormState
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject

data class SupplierUiState(
    val suppliers: List<SupplierResponse> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

sealed class SupplierTinCheckState {
    data object Idle : SupplierTinCheckState()
    data object Loading : SupplierTinCheckState()
    data class Resolved(val nif: String, val fiscalName: String) : SupplierTinCheckState()
    data class Error(val message: String) : SupplierTinCheckState()
}

class SupplierViewModel(
    private val repository: SupplierRepository,
    private val storeId: String
) : ViewModel() {

    var uiState by mutableStateOf(SupplierUiState())
        private set

    var formState by mutableStateOf<FormState>(FormState.Idle)
        private set

    var tinCheckState by mutableStateOf<SupplierTinCheckState>(SupplierTinCheckState.Idle)
        private set

    init {
        loadSuppliers()
    }

    fun loadSuppliers() {
        uiState = uiState.copy(isLoading = true, errorMessage = null)
        viewModelScope.launch {
            when (val result = repository.listSuppliers(storeId)) {
                is ApiResult.Success -> uiState = uiState.copy(suppliers = result.data, isLoading = false)
                is ApiResult.Error -> uiState = uiState.copy(isLoading = false, errorMessage = result.message)
            }
        }
    }

    fun checkTin(nif: String) {
        tinCheckState = SupplierTinCheckState.Loading
        viewModelScope.launch {
            when (val result = repository.checkTin(storeId, nif)) {
                is ApiResult.Success -> tinCheckState = SupplierTinCheckState.Resolved(result.data.nif, result.data.fiscalName)
                is ApiResult.Error -> tinCheckState = SupplierTinCheckState.Error(result.message)
            }
        }
    }

    fun resetTinCheck() {
        tinCheckState = SupplierTinCheckState.Idle
    }

    fun createSupplier(request: SupplierRequest) {
        formState = FormState.Loading
        viewModelScope.launch {
            when (val result = repository.createSupplier(storeId, request)) {
                is ApiResult.Success -> {
                    formState = FormState.Idle
                    uiState = uiState.copy(
                        suppliers = uiState.suppliers.filterNot { it.id == result.data.id } + result.data
                    )
                }
                is ApiResult.Error -> formState = FormState.Error(result.message)
            }
        }
    }

    fun updateSupplier(supplierId: String, patch: JsonObject) {
        formState = FormState.Loading
        viewModelScope.launch {
            when (val result = repository.updateSupplier(storeId, supplierId, patch)) {
                is ApiResult.Success -> {
                    formState = FormState.Idle
                    uiState = uiState.copy(suppliers = uiState.suppliers.map { if (it.id == supplierId) result.data else it })
                }
                is ApiResult.Error -> formState = FormState.Error(result.message)
            }
        }
    }

    fun deleteSupplier(supplierId: String) {
        formState = FormState.Loading
        viewModelScope.launch {
            when (val result = repository.deleteSupplier(storeId, supplierId)) {
                is ApiResult.Success -> {
                    formState = FormState.Idle
                    uiState = uiState.copy(suppliers = uiState.suppliers.filterNot { it.id == supplierId })
                }
                is ApiResult.Error -> formState = FormState.Error(result.message)
            }
        }
    }

    fun resetFormState() {
        formState = FormState.Idle
    }
}

class SupplierViewModelFactory(
    private val repository: SupplierRepository,
    private val storeId: String
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return SupplierViewModel(repository, storeId) as T
    }
}
