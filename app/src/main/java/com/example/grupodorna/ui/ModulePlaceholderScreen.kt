package com.example.grupodorna.ui

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.components.DornaCard
import com.example.grupodorna.core.ui.components.DornaContent
import com.example.grupodorna.core.ui.components.DornaEmptyState
import com.example.grupodorna.navigation.AppDestination

@Composable
internal fun ModulePlaceholderScreen(destination: AppDestination, modifier: Modifier = Modifier, onHome: (() -> Unit)? = null) {
    DornaContent(modifier.verticalScroll(rememberScrollState())) {
        DornaCard {
            DornaEmptyState(stringResource(destination.titleRes), stringResource(R.string.module_pending))
            onHome?.let { home -> TextButton(onClick = home) { Text(stringResource(R.string.action_home)) } }
        }
    }
}
