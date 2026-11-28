package com.example.grupodorna.core.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.theme.GrupoDornaTheme

@Preview(name = "Componentes", widthDp = 360, heightDp = 1400, showBackground = true)
@Preview(name = "Componentes oscuros", widthDp = 360, heightDp = 1400,
    uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Preview(name = "Componentes tablet", widthDp = 1000, heightDp = 1400, showBackground = true)
@Preview(name = "Componentes texto grande", widthDp = 320, heightDp = 1800,
    fontScale = 2f, showBackground = true)
@Composable
private fun DornaComponentsPreview() {
    var query by rememberSaveable { mutableStateOf("") }
    var activeOnly by rememberSaveable { mutableStateOf(false) }
    GrupoDornaTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            DornaContent(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                DornaSectionHeader(stringResource(R.string.preview_components))
                DornaCard {
                    DornaSearchField(query = query, onQueryChange = { query = it })
                    DornaSectionHeader(stringResource(R.string.preview_filters))
                    DornaFilterRow {
                        DornaFilterChip(stringResource(R.string.preview_all), !activeOnly,
                            onClick = { activeOnly = false })
                        DornaFilterChip(stringResource(R.string.preview_active), activeOnly,
                            onClick = { activeOnly = true })
                    }
                }
                DornaSectionHeader(stringResource(R.string.preview_states))
                DornaCard { DornaLoadingState() }
                DornaCard {
                    DornaEmptyState(stringResource(R.string.preview_empty_title),
                        stringResource(R.string.preview_empty_message))
                }
                DornaCard {
                    DornaErrorState(stringResource(R.string.preview_error_message), onRetry = {})
                }
            }
        }
    }
}
