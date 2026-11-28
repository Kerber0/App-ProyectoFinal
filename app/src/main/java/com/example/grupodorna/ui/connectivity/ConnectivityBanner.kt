package com.example.grupodorna.ui.connectivity

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.theme.*
import com.example.grupodorna.domain.repository.ConnectivityStatus
import kotlinx.coroutines.delay

@Composable
internal fun ConnectivityBanner(
    status: ConnectivityStatus,
    validatedDismissed: Boolean = false,
    onDismissValidated: () -> Unit = {}
) {
    var timerDismissed by remember(status, validatedDismissed) { mutableStateOf(false) }

    LaunchedEffect(status, validatedDismissed) {
        if (status == ConnectivityStatus.VALIDATED && !validatedDismissed) {
            delay(2000L)
            timerDismissed = true
            onDismissValidated()
        }
    }

    val isVisible = when (status) {
        ConnectivityStatus.VALIDATED -> !validatedDismissed && !timerDismissed
        else -> true
    }

    AnimatedVisibility(
        visible = isVisible,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut()
    ) {
        Surface(
            color = when (status) {
                ConnectivityStatus.VALIDATED -> DornaFigmaGreen.copy(alpha = 0.12f)
                ConnectivityStatus.UNAVAILABLE -> MaterialTheme.colorScheme.errorContainer
                else -> MaterialTheme.colorScheme.surfaceVariant
            }
        ) {
            Text(
                text = stringResource(
                    when (status) {
                        ConnectivityStatus.UNKNOWN -> R.string.connectivity_unknown
                        ConnectivityStatus.UNAVAILABLE -> R.string.connectivity_unavailable
                        ConnectivityStatus.LOCAL_ONLY, ConnectivityStatus.UNVALIDATED -> R.string.connectivity_unvalidated
                        ConnectivityStatus.VALIDATED -> R.string.connectivity_validated
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("connectivity_status"),
                style = MaterialTheme.typography.bodySmall,
                color = when (status) {
                    ConnectivityStatus.VALIDATED -> DornaFigmaGreen
                    ConnectivityStatus.UNAVAILABLE -> MaterialTheme.colorScheme.onErrorContainer
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}
