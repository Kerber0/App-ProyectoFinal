package com.example.grupodorna.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.style.TextAlign
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.theme.DornaDimensions

@Composable
fun DornaLoadingState(
    modifier: Modifier = Modifier,
    message: String = stringResource(R.string.state_loading)
) {
    Column(
        modifier.fillMaxWidth().padding(DornaDimensions.spacingLarge)
            .semantics(mergeDescendants = true) {
                liveRegion = LiveRegionMode.Polite
                progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DornaDimensions.spacingMedium)
    ) {
        CircularProgressIndicator(Modifier.clearAndSetSemantics {})
        Text(message, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
    }
}

@Composable
fun DornaEmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier.fillMaxWidth().padding(DornaDimensions.spacingLarge),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DornaDimensions.spacingSmall)
    ) {
        Text(title, modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Text(message, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

/** Access is decided by the owner. This component only presents its confirmed outcome. */
@Composable
fun DornaAccessState(
    modifier: Modifier = Modifier,
    expiredSession: Boolean = false,
    message: String? = null
) {
    DornaEmptyState(
        title = stringResource(if (expiredSession) R.string.state_session_expired_title else R.string.navigation_unavailable_title),
        message = message ?: stringResource(if (expiredSession) R.string.network_unauthorized else R.string.navigation_unavailable_message),
        modifier = modifier
    )
}

@Composable
fun DornaErrorState(
    message: String,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null
) {
    Column(
        modifier.fillMaxWidth().padding(DornaDimensions.spacingLarge)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DornaDimensions.spacingMedium)
    ) {
        Text(stringResource(R.string.state_error_title), style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
            color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
        Text(message, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        if (onRetry != null) {
            OutlinedButton(onClick = onRetry) { Text(stringResource(R.string.action_retry)) }
        }
    }
}
