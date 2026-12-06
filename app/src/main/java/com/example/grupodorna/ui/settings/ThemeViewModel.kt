package com.example.grupodorna.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.grupodorna.domain.model.ThemeMode
import com.example.grupodorna.domain.repository.ThemePreferenceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class ThemeViewModel @Inject constructor(
    private val preferences: ThemePreferenceRepository
) : ViewModel() {
    val mode: StateFlow<ThemeMode> = preferences.mode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = ThemeMode.SYSTEM
    )

    fun setMode(mode: ThemeMode) {
        viewModelScope.launch { preferences.setMode(mode) }
    }
}
