package com.example.grupodorna.ui.works

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.error
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.components.DornaSectionHeader
import com.example.grupodorna.core.ui.theme.GrupoDornaTheme
import com.example.grupodorna.core.ui.theme.DornaDimensions
import com.example.grupodorna.core.error.NetworkError
import com.example.grupodorna.core.ui.messageRes

/** Controlled presentation. Its owner supplies effective access and online state. */
@Composable
fun ObservationFormScreen(companyName: String, workId: Long, state: ObservationFormState,
    authorized: Boolean, online: Boolean, writeAvailable: Boolean,
    onTextChange: (String) -> Unit, onSubmit: () -> Unit, onBack: () -> Unit,
    error: NetworkError? = null, retryAfterSeconds: Long = 0) {
    BackHandler(onBack = onBack)
    Box(Modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = DornaDimensions.formMaxWidth).fillMaxWidth()
            .verticalScroll(rememberScrollState()).testTag("observation_form").padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            TextButton(onClick = onBack) { Text(stringResource(R.string.observation_back)) }
            DornaSectionHeader(stringResource(if (state.mode == ObservationFormMode.CREATE)
                R.string.observation_form_create else R.string.observation_form_resolve), subtitle = companyName)
            Text(stringResource(R.string.observation_work, workId))
            if (!authorized) {
                Text(stringResource(R.string.observation_denied))
                return@Column
            }
            error?.let { Text(stringResource(it.messageRes()),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
            if (retryAfterSeconds > 0) Text(stringResource(R.string.observation_form_wait, retryAfterSeconds))
            val validationError = if (state.attempted && state.submission != ObservationSubmission.COMPLETE) state.error else null
            val validationMessage = stringResource(when (validationError) {
                ObservationTextError.REQUIRED -> R.string.observation_form_required
                ObservationTextError.TOO_LONG -> R.string.observation_form_length
                ObservationTextError.INVALID_CHARACTER -> R.string.observation_form_characters
                null -> R.string.observation_form_count
            }, state.text.codePointCount(0, state.text.length))
            OutlinedTextField(value = state.text, onValueChange = onTextChange,
                modifier = Modifier.fillMaxWidth().semantics {
                    if (validationError != null) error(validationMessage)
                }, minLines = 4, enabled = state.editable,
                label = { Text(stringResource(if (state.mode == ObservationFormMode.CREATE)
                    R.string.observation_text else R.string.observation_resolution)) },
                isError = validationError != null, supportingText = { Text(validationMessage) })
            if (!writeAvailable) Text(stringResource(R.string.observation_form_pending))
            if (!online) Text(stringResource(R.string.observation_form_offline))
            if (state.submission == ObservationSubmission.UNCERTAIN)
                Text(stringResource(R.string.observation_form_uncertain),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            if (state.submission == ObservationSubmission.COMPLETE)
                Text(stringResource(R.string.observation_form_complete),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            Button(onClick = onSubmit, enabled = writeAvailable && online && state.editable && retryAfterSeconds == 0L) {
                Text(stringResource(if (state.submission == ObservationSubmission.SUBMITTING)
                    R.string.observation_form_sending else R.string.observation_form_submit))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ObservationFormPreview() {
    GrupoDornaTheme {
        ObservationFormScreen("Vista previa", 7, ObservationFormState(ObservationFormMode.CREATE),
            authorized = true, online = true, writeAvailable = false, onTextChange = {}, onSubmit = {}, onBack = {})
    }
}
