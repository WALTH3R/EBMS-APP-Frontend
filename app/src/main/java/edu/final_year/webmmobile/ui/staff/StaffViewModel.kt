package edu.final_year.webmmobile.ui.staff

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import edu.final_year.webmmobile.data.ApiResult
import edu.final_year.webmmobile.data.remote.dto.StaffRequest
import edu.final_year.webmmobile.data.remote.dto.StaffResponse
import edu.final_year.webmmobile.data.repository.StaffRepository
import edu.final_year.webmmobile.ui.inventory.FormState
import kotlinx.coroutines.launch

data class StaffUiState(
    val staff: List<StaffResponse> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class StaffViewModel(
    private val repository: StaffRepository,
    private val storeId: String
) : ViewModel() {

    var uiState by mutableStateOf(StaffUiState())
        private set

    var formState by mutableStateOf<FormState>(FormState.Idle)
        private set

    init {
        loadStaff()
    }

    private fun loadStaff() {
        uiState = uiState.copy(isLoading = true, errorMessage = null)
        viewModelScope.launch {
            when (val result = repository.listStaff(storeId)) {
                is ApiResult.Success -> uiState = uiState.copy(staff = result.data, isLoading = false)
                is ApiResult.Error -> uiState = uiState.copy(isLoading = false, errorMessage = result.message)
            }
        }
    }

    fun createStaff(request: StaffRequest) {
        formState = FormState.Loading
        viewModelScope.launch {
            when (val result = repository.createStaff(storeId, request)) {
                is ApiResult.Success -> {
                    formState = FormState.Idle
                    uiState = uiState.copy(staff = uiState.staff + result.data)
                }
                is ApiResult.Error -> formState = FormState.Error(result.message)
            }
        }
    }

    fun updateStaff(staffId: String, request: StaffRequest) {
        formState = FormState.Loading
        viewModelScope.launch {
            when (val result = repository.updateStaff(storeId, staffId, request)) {
                is ApiResult.Success -> {
                    formState = FormState.Idle
                    uiState = uiState.copy(staff = uiState.staff.map { if (it.id == staffId) result.data else it })
                }
                is ApiResult.Error -> formState = FormState.Error(result.message)
            }
        }
    }

    fun deleteStaff(staffId: String) {
        formState = FormState.Loading
        viewModelScope.launch {
            when (val result = repository.deleteStaff(storeId, staffId)) {
                is ApiResult.Success -> {
                    formState = FormState.Idle
                    uiState = uiState.copy(staff = uiState.staff.filterNot { it.id == staffId })
                }
                is ApiResult.Error -> formState = FormState.Error(result.message)
            }
        }
    }

    fun resetFormState() {
        formState = FormState.Idle
    }
}

class StaffViewModelFactory(
    private val repository: StaffRepository,
    private val storeId: String
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return StaffViewModel(repository, storeId) as T
    }
}
