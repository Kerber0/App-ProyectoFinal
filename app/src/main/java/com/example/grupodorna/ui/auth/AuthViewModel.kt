package com.example.grupodorna.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.grupodorna.domain.model.AuthFailure
import com.example.grupodorna.domain.model.AuthResult
import com.example.grupodorna.domain.model.LoginCredentials
import com.example.grupodorna.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class AuthViewModel @Inject constructor(private val repository: AuthRepository) : ViewModel() {
    private val state = MutableStateFlow(AuthUiState(isLoginAvailable = repository.isLoginAvailable))
    val uiState = state.asStateFlow()

    fun updateUsername(username: String) {
        if (state.value.isSubmitting || !state.value.isLoginAvailable) return
        state.update { it.copy(username = username, usernameMissing = false, failure = null) }
    }

    fun login(password: String) {
        val current = state.value
        if (current.isSubmitting) return
        if (!current.isLoginAvailable) {
            state.update { it.copy(failure = AuthFailure.INTEGRATION_PENDING) }
            return
        }
        val username = current.username.trim()
        if (username.isEmpty() || password.isEmpty()) {
            state.update { it.copy(usernameMissing = username.isEmpty(), passwordMissing = password.isEmpty(), failure = null) }
            return
        }
        state.update { it.copy(isSubmitting = true, usernameMissing = false, passwordMissing = false, failure = null) }
        viewModelScope.launch {
            try {
                val result = repository.login(LoginCredentials(username, password))
                state.update { it.copy(failure = (result as? AuthResult.Failure)?.reason) }
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                state.update { it.copy(failure = AuthFailure.UNEXPECTED) }
            } finally {
                state.update { it.copy(isSubmitting = false) }
            }
        }
    }
}
