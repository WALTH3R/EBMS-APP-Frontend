package edu.final_year.webmmobile.ui.store

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import edu.final_year.webmmobile.data.ApiResult
import edu.final_year.webmmobile.data.remote.dto.CommuneResponse
import edu.final_year.webmmobile.data.remote.dto.Currency
import edu.final_year.webmmobile.data.remote.dto.ProvinceResponse
import edu.final_year.webmmobile.data.remote.dto.StoreResponse
import edu.final_year.webmmobile.data.remote.dto.UpdateStoreFiscalDetailsRequest
import edu.final_year.webmmobile.data.repository.StoreRepository
import kotlinx.coroutines.launch

private const val TAG = "StoreViewModel"

sealed class StoreUiState {
    data object Idle : StoreUiState()
    data object Loading : StoreUiState()
    data class Success(val store: StoreResponse) : StoreUiState()
    data class Error(val message: String, val fieldErrors: Map<String, String>? = null) : StoreUiState()
}

class StoreViewModel(private val repository: StoreRepository) : ViewModel() {

    var uiState by mutableStateOf<StoreUiState>(StoreUiState.Idle)
        private set

    var provinces by mutableStateOf<List<ProvinceResponse>>(emptyList())
        private set

    var communes by mutableStateOf<List<CommuneResponse>>(emptyList())
        private set

    var currentStore by mutableStateOf<StoreResponse?>(null)
        private set

    var fiscalDetailsState by mutableStateOf<StoreUiState>(StoreUiState.Idle)
        private set

    init {
        loadProvinces()
        Log.d(TAG, "Currencies loaded locally (no endpoint, static enum) -> ${Currency.entries.size} currencies: ${Currency.entries}")
    }

    fun loadProvinces() {
        viewModelScope.launch {
            Log.d(TAG, "Calling GET api/provinces")
            when (val result = repository.listProvinces()) {
                is ApiResult.Success -> {
                    provinces = result.data
                    Log.d(TAG, "GET api/provinces succeeded -> ${result.data.size} provinces")
                }
                is ApiResult.Error -> Log.e(TAG, "GET api/provinces failed -> ${result.message}")
            }
        }
    }

    fun loadCommunes(provinceId: String) {
        communes = emptyList()
        viewModelScope.launch {
            Log.d(TAG, "Calling GET api/provinces/$provinceId/communes")
            when (val result = repository.listCommunes(provinceId)) {
                is ApiResult.Success -> {
                    communes = result.data
                    Log.d(TAG, "GET api/provinces/$provinceId/communes succeeded -> ${result.data.size} communes")
                }
                is ApiResult.Error -> Log.e(TAG, "GET api/provinces/$provinceId/communes failed -> ${result.message}")
            }
        }
    }

    fun createStore(
        name: String,
        nif: String,
        communeId: String,
        phone: String,
        currency: Currency,
        obrUsername: String? = null,
        obrPassword: String? = null
    ) {
        uiState = StoreUiState.Loading
        viewModelScope.launch {
            uiState = when (
                val result = repository.createStore(name, nif, communeId, phone, currency, obrUsername, obrPassword)
            ) {
                is ApiResult.Success -> StoreUiState.Success(result.data)
                is ApiResult.Error -> StoreUiState.Error(result.message, result.fieldErrors)
            }
        }
    }

    fun reset() {
        uiState = StoreUiState.Idle
    }

    /** Looks up the caller's existing store, if any, so login can resume straight to its dashboard. */
    fun checkForExistingStore(onResult: (StoreResponse?) -> Unit) {
        viewModelScope.launch {
            when (val result = repository.listStores()) {
                is ApiResult.Success -> onResult(result.data.firstOrNull())
                is ApiResult.Error -> {
                    Log.e(TAG, "GET api/stores failed -> ${result.message}")
                    onResult(null)
                }
            }
        }
    }

    fun loadStore(storeId: String) {
        viewModelScope.launch {
            when (val result = repository.listStores()) {
                is ApiResult.Success -> currentStore = result.data.find { it.id == storeId }
                is ApiResult.Error -> Log.e(TAG, "GET api/stores failed -> ${result.message}")
            }
        }
    }

    fun updateFiscalDetails(storeId: String, request: UpdateStoreFiscalDetailsRequest) {
        fiscalDetailsState = StoreUiState.Loading
        viewModelScope.launch {
            fiscalDetailsState = when (val result = repository.updateFiscalDetails(storeId, request)) {
                is ApiResult.Success -> {
                    currentStore = result.data
                    StoreUiState.Success(result.data)
                }
                is ApiResult.Error -> StoreUiState.Error(result.message, result.fieldErrors)
            }
        }
    }

    fun resetFiscalDetailsState() {
        fiscalDetailsState = StoreUiState.Idle
    }
}

class StoreViewModelFactory(private val repository: StoreRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return StoreViewModel(repository) as T
    }
}
