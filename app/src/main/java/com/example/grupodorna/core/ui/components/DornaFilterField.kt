package com.example.grupodorna.core.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType

/** Presentation only; the owner supplies validation, messages and query behavior. */
@Composable
fun DornaFilterField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    enabled: Boolean,
    isError: Boolean,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    errorMessage: String? = null
) {
    OutlinedTextField(value, onValueChange, modifier.fillMaxWidth(), enabled = enabled, singleLine = true,
        label = { Text(label) }, isError = isError,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        supportingText = if (isError && errorMessage != null) ({ Text(errorMessage) }) else null)
}
