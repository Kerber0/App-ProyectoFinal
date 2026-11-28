package com.example.grupodorna.ui.auth

import com.example.grupodorna.domain.model.AuthFailure

data class AuthUiState(
    val username: String = "",
    val isLoginAvailable: Boolean = false,
    val isSubmitting: Boolean = false,
    val usernameMissing: Boolean = false,
    val passwordMissing: Boolean = false,
    val failure: AuthFailure? = null
) {
    override fun toString(): String = "AuthUiState(available=$isLoginAvailable, submitting=$isSubmitting, failure=$failure)"
}
