package com.example.grupodorna.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.grupodorna.domain.model.SessionState
import com.example.grupodorna.domain.repository.SessionStateProvider
import com.example.grupodorna.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AppNavigationViewModel @Inject constructor(
    provider: SessionStateProvider,
    private val auth: AuthRepository
) : ViewModel() {
    private val state = MutableStateFlow(SessionState.CHECKING)
    val sessionState = state.asStateFlow()
    val sessionFailure = auth.sessionFailure
    init {
        viewModelScope.launch {
            auth.restore()
            provider.sessionState.collect { state.value = it }
        }
    }
    fun logout() { viewModelScope.launch { auth.logout() } }
}
