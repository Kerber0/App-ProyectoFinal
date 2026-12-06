package com.example.grupodorna.ui.settings

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.example.grupodorna.BuildConfig
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.components.*
import com.example.grupodorna.domain.model.ThemeMode

@Composable
internal fun SettingsScreen(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    onProfile: () -> Unit,
    onHome: () -> Unit
) {
    DornaContent(Modifier.testTag("settings_screen").verticalScroll(rememberScrollState())) {
        DornaCard {
            DornaSectionHeader(stringResource(R.string.settings_about))
            Text(stringResource(R.string.app_name))
            Text(stringResource(R.string.settings_description))
            Text(stringResource(R.string.settings_version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE))
        }
        DornaCard {
            DornaSectionHeader(stringResource(R.string.settings_preferences))
            Text(stringResource(R.string.settings_theme_title), style = MaterialTheme.typography.titleMedium)
            DornaFilterRow {
                ThemeMode.entries.forEach { mode ->
                    DornaFilterChip(
                        label = stringResource(mode.labelRes()),
                        selected = themeMode == mode,
                        onClick = { onThemeModeChange(mode) },
                        modifier = Modifier.testTag("settings_theme_${mode.name}")
                    )
                }
            }
            Text(stringResource(themeMode.descriptionRes()), style = MaterialTheme.typography.bodySmall)
            Text(stringResource(R.string.settings_connection_unknown))
        }
        OutlinedButton(onClick = onProfile) { Text(stringResource(R.string.nav_profile)) }
        TextButton(onClick = onHome) { Text(stringResource(R.string.action_home)) }
    }
}

private fun ThemeMode.labelRes(): Int = when (this) {
    ThemeMode.SYSTEM -> R.string.settings_theme_system
    ThemeMode.LIGHT -> R.string.settings_theme_light
    ThemeMode.DARK -> R.string.settings_theme_dark
}

private fun ThemeMode.descriptionRes(): Int = when (this) {
    ThemeMode.SYSTEM -> R.string.settings_theme_system_description
    ThemeMode.LIGHT -> R.string.settings_theme_light_description
    ThemeMode.DARK -> R.string.settings_theme_dark_description
}
