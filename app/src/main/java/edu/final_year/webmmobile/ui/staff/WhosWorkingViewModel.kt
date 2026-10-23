package edu.final_year.webmmobile.ui.staff

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import edu.final_year.webmmobile.data.ApiResult
import edu.final_year.webmmobile.data.remote.dto.StaffResponse
import edu.final_year.webmmobile.data.repository.StaffRepository
import kotlinx.coroutines.launch

data class WhosWorkingUiState(
    val staff: List<StaffResponse> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class WhosWorkingViewModel(
    private val repository: StaffRepository,
    private val storeId: String
) : ViewModel() {

    var uiState by mutableStateOf(WhosWorkingUiState())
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

    fun verifyPin(staffId: String, pin: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            onResult(repository.verifyPin(staffId, pin))
        }
    }
}

class WhosWorkingViewModelFactory(
    private val repository: StaffRepository,
    private val storeId: String
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return WhosWorkingViewModel(repository, storeId) as T
    }
}
