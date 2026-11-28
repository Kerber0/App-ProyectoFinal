package com.example.grupodorna.ui.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.grupodorna.core.error.NetworkError
import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.domain.model.*
import com.example.grupodorna.domain.repository.SessionStateProvider
import com.example.grupodorna.domain.repository.UserCompanyRepository
import com.example.grupodorna.domain.repository.SessionAuthorizationClock
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

data class CompanySessionUiState(
    val isLoading: Boolean = true,
    val directory: SessionDirectory? = null,
    val session: CompanySession? = null,
    val error: NetworkError? = null
)

@HiltViewModel
class CompanySessionViewModel @Inject constructor(
    private val repository: UserCompanyRepository,
    private val provider: SessionStateProvider,
    private val authorizationClock: SessionAuthorizationClock
) : ViewModel() {
    private val state = MutableStateFlow(CompanySessionUiState())
    val uiState = state.asStateFlow()
    private var request: Job? = null
    private var generation = 0L
    private var signedIn = false

    init {
        viewModelScope.launch {
            provider.sessionState.collectLatest { session ->
                signedIn = session == SessionState.SIGNED_IN
                invalidate()
                if (session == SessionState.SIGNED_IN) reload()
            }
        }
    }

    // No preferences or cache: each new authenticated session reloads its own authorization.
    fun reload() {
        if (!signedIn) return
        invalidate()
        val expected = generation
        request = viewModelScope.launch {
            val result = safely { repository.directory() }
            if (!current(expected)) return@launch
            when (result) {
                is ApiResult.Success -> {
                    state.value = CompanySessionUiState(isLoading = false, directory = result.data)
                    if (result.data.companies.size == 1) {
                        state.value = CompanySessionUiState(directory = result.data)
                        loadPermissions(result.data, result.data.companies.single(), expected)
                    }
                }
                else -> state.value = CompanySessionUiState(isLoading = false, error = error(result))
            }
        }
    }

    fun changeCompany() {
        val directory = state.value.directory ?: return
        if (!signedIn) return
        invalidate()
        state.value = CompanySessionUiState(isLoading = false, directory = directory)
    }

    fun selectCompany(companyId: Long) {
        if (!signedIn) return
        val directory = state.value.directory ?: return
        val company = directory.companies.singleOrNull { it.id == companyId } ?: return
        invalidate()
        val expected = generation
        // Remove the previous company's data and permissions before starting another request.
        state.value = CompanySessionUiState(directory = directory)
        request = viewModelScope.launch {
            loadPermissions(directory, company, expected)
        }
    }

    private suspend fun loadPermissions(directory: SessionDirectory, company: Company, expected: Long) {
            val result = safely { repository.permissions(company.id) }
            if (!current(expected)) return
            val permissions = (result as? ApiResult.Success)?.data
            val authorized = permissions?.any { it.name == "EMPRESA" } == true
            state.value = if (authorized) {
                CompanySessionUiState(false, directory, CompanySession(directory.user, company, permissions!!,
                    permissionsConfirmedElapsedMillis=authorizationClock.elapsedMillis()))
            } else {
                CompanySessionUiState(false, directory, error = if (permissions != null)
                    NetworkError(NetworkError.Kind.FORBIDDEN) else error(result))
            }
    }

    private fun invalidate() {
        generation++
        request?.cancel()
        request = null
        state.value = CompanySessionUiState()
    }

    private fun current(expected: Long) = generation == expected && signedIn

    private suspend fun <T> safely(call: suspend () -> ApiResult<T>): ApiResult<T> = try {
        call()
    } catch (exception: CancellationException) {
        throw exception
    } catch (_: Exception) {
        ApiResult.Failure(NetworkError(NetworkError.Kind.UNEXPECTED))
    }

    private fun error(result: ApiResult<*>) = (result as? ApiResult.Failure)?.error
        ?: NetworkError(NetworkError.Kind.INVALID_RESPONSE)
}
