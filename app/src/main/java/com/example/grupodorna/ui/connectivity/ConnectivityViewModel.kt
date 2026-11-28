package com.example.grupodorna.ui.connectivity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.grupodorna.domain.repository.ConnectivityObserver
import com.example.grupodorna.domain.repository.ConnectivityStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class ConnectivityViewModel @Inject constructor(observer: ConnectivityObserver) : ViewModel() {
    val status = observer.status.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(stopTimeoutMillis = 5000, replayExpirationMillis = 0),
        ConnectivityStatus.UNKNOWN
    )

    private val _validatedDismissed = MutableStateFlow(false)
    val validatedDismissed = _validatedDismissed.asStateFlow()

    fun dismissValidated() {
        _validatedDismissed.value = true
    }

    fun resetSession() {
        _validatedDismissed.value = false
    }
}
