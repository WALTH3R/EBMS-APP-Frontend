package edu.final_year.webmmobile.ui.auditlog

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import edu.final_year.webmmobile.data.ApiResult
import edu.final_year.webmmobile.data.remote.dto.AuditLogResponse
import edu.final_year.webmmobile.data.repository.AuditLogRepository
import kotlinx.coroutines.launch

data class AuditLogUiState(
    val entries: List<AuditLogResponse> = emptyList(),
    val page: Int = 0,
    val totalPages: Int = 1,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null
) {
    val canLoadMore: Boolean get() = page + 1 < totalPages
}

class AuditLogViewModel(
    private val auditLogRepository: AuditLogRepository,
    private val storeId: String
) : ViewModel() {

    var uiState by mutableStateOf(AuditLogUiState())
        private set

    fun loadAuditLogs() {
        uiState = uiState.copy(isLoading = true, errorMessage = null)
        viewModelScope.launch {
            when (val result = auditLogRepository.listAuditLogs(storeId, action = null, page = 0)) {
                is ApiResult.Success -> uiState = uiState.copy(
                    entries = result.data.entries,
                    page = result.data.page,
                    totalPages = result.data.totalPages,
                    isLoading = false
                )
                is ApiResult.Error -> uiState = uiState.copy(isLoading = false, errorMessage = result.message)
            }
        }
    }

    fun loadMore() {
        if (!uiState.canLoadMore || uiState.isLoadingMore) return
        uiState = uiState.copy(isLoadingMore = true)
        viewModelScope.launch {
            val nextPage = uiState.page + 1
            when (val result = auditLogRepository.listAuditLogs(storeId, action = null, page = nextPage)) {
                is ApiResult.Success -> uiState = uiState.copy(
                    entries = uiState.entries + result.data.entries,
                    page = result.data.page,
                    totalPages = result.data.totalPages,
                    isLoadingMore = false
                )
                is ApiResult.Error -> uiState = uiState.copy(isLoadingMore = false, errorMessage = result.message)
            }
        }
    }

}

class AuditLogViewModelFactory(
    private val auditLogRepository: AuditLogRepository,
    private val storeId: String
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return AuditLogViewModel(auditLogRepository, storeId) as T
    }
}
