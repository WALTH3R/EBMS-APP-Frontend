package edu.final_year.webmmobile.ui.client

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import edu.final_year.webmmobile.data.ApiResult
import edu.final_year.webmmobile.data.remote.dto.ClientRequest
import edu.final_year.webmmobile.data.remote.dto.ClientResponse
import edu.final_year.webmmobile.data.repository.ClientRepository
import edu.final_year.webmmobile.ui.inventory.FormState
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject

data class ClientUiState(
    val clients: List<ClientResponse> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

sealed class TinCheckState {
    data object Idle : TinCheckState()
    data object Loading : TinCheckState()
    data class Resolved(val nif: String, val fiscalName: String) : TinCheckState()
    data class Error(val message: String) : TinCheckState()
}

class ClientViewModel(
    private val repository: ClientRepository,
    private val storeId: String
) : ViewModel() {

    var uiState by mutableStateOf(ClientUiState())
        private set

    var formState by mutableStateOf<FormState>(FormState.Idle)
        private set

    var tinCheckState by mutableStateOf<TinCheckState>(TinCheckState.Idle)
        private set

    init {
        loadClients()
    }

    private fun loadClients() {
        uiState = uiState.copy(isLoading = true, errorMessage = null)
        viewModelScope.launch {
            when (val result = repository.listClients(storeId)) {
                is ApiResult.Success -> uiState = uiState.copy(clients = result.data, isLoading = false)
                is ApiResult.Error -> uiState = uiState.copy(isLoading = false, errorMessage = result.message)
            }
        }
    }

    fun checkTin(nif: String) {
        tinCheckState = TinCheckState.Loading
        viewModelScope.launch {
            when (val result = repository.checkTin(storeId, nif)) {
                is ApiResult.Success -> tinCheckState = TinCheckState.Resolved(result.data.nif, result.data.fiscalName)
                is ApiResult.Error -> tinCheckState = TinCheckState.Error(result.message)
            }
        }
    }

    fun resetTinCheck() {
        tinCheckState = TinCheckState.Idle
    }

    fun createClient(request: ClientRequest) {
        formState = FormState.Loading
        viewModelScope.launch {
            when (val result = repository.createClient(storeId, request)) {
                is ApiResult.Success -> {
                    formState = FormState.Idle
                    uiState = uiState.copy(
                        clients = uiState.clients.filterNot { it.id == result.data.id } + result.data
                    )
                }
                is ApiResult.Error -> formState = FormState.Error(result.message)
            }
        }
    }

    fun updateClient(clientId: String, patch: JsonObject) {
        formState = FormState.Loading
        viewModelScope.launch {
            when (val result = repository.updateClient(storeId, clientId, patch)) {
                is ApiResult.Success -> {
                    formState = FormState.Idle
                    uiState = uiState.copy(clients = uiState.clients.map { if (it.id == clientId) result.data else it })
                }
                is ApiResult.Error -> formState = FormState.Error(result.message)
            }
        }
    }

    fun deleteClient(clientId: String) {
        formState = FormState.Loading
        viewModelScope.launch {
            when (val result = repository.deleteClient(storeId, clientId)) {
                is ApiResult.Success -> {
                    formState = FormState.Idle
                    uiState = uiState.copy(clients = uiState.clients.filterNot { it.id == clientId })
                }
                is ApiResult.Error -> formState = FormState.Error(result.message)
            }
        }
    }

    fun resetFormState() {
        formState = FormState.Idle
    }
}

class ClientViewModelFactory(
    private val repository: ClientRepository,
    private val storeId: String
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return ClientViewModel(repository, storeId) as T
    }
}
