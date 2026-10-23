package edu.final_year.webmmobile.ui.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import edu.final_year.webmmobile.data.ApiResult
import edu.final_year.webmmobile.data.repository.AuthRepository
import kotlinx.coroutines.launch

sealed class AuthUiState {
    data object Idle : AuthUiState()
    data object Loading : AuthUiState()
    data class Error(val message: String, val fieldErrors: Map<String, String>? = null) : AuthUiState()
}

class AuthViewModel(private val repository: AuthRepository) : ViewModel() {

    var uiState by mutableStateOf<AuthUiState>(AuthUiState.Idle)
        private set

    // Signup only creates the account; it doesn't return tokens. Store creation requires
    // an authenticated session, so we log in with the same credentials right after.
    fun signup(email: String, password: String, onSuccess: () -> Unit) {
        if (uiState is AuthUiState.Loading) return
        uiState = AuthUiState.Loading
        viewModelScope.launch {
            when (val result = repository.signup(email, password)) {
                is ApiResult.Success -> {
                    when (val loginResult = repository.login(email, password)) {
                        is ApiResult.Success -> {
                            uiState = AuthUiState.Idle
                            onSuccess()
                        }
                        is ApiResult.Error -> uiState = AuthUiState.Error(loginResult.message, loginResult.fieldErrors)
                    }
                }
                is ApiResult.Error -> uiState = AuthUiState.Error(result.message, result.fieldErrors)
            }
        }
    }

    fun login(email: String, password: String, onSuccess: () -> Unit) {
        if (uiState is AuthUiState.Loading) return
        uiState = AuthUiState.Loading
        viewModelScope.launch {
            when (val result = repository.login(email, password)) {
                is ApiResult.Success -> {
                    uiState = AuthUiState.Idle
                    onSuccess()
                }
                is ApiResult.Error -> uiState = AuthUiState.Error(result.message, result.fieldErrors)
            }
        }
    }

    fun logout(onDone: () -> Unit) {
        viewModelScope.launch {
            repository.logout()
            uiState = AuthUiState.Idle
            onDone()
        }
    }
}

class AuthViewModelFactory(private val repository: AuthRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return AuthViewModel(repository) as T
    }
}
