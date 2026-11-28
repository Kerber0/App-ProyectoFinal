package com.example.grupodorna.ui.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
internal fun LoginRoute(viewModel: AuthViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedCompanyName by rememberSaveable { mutableStateOf<String?>(null) }

    if (selectedCompanyName == null) {
        CompanySelectionScreen(
            onSelectCompany = { preselected ->
                selectedCompanyName = preselected.name
            }
        )
    } else {
        LoginScreen(
            state = state,
            onUsernameChange = viewModel::updateUsername,
            onSubmit = viewModel::login,
            companyName = selectedCompanyName ?: "GRUPO DORNA",
            onChangeCompany = { selectedCompanyName = null }
        )
    }
}
