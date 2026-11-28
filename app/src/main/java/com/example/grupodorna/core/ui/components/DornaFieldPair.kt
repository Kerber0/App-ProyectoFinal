package com.example.grupodorna.core.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/** Keeps the same field compositions when available width changes, including inside a pane. */
@Composable
internal fun DornaFieldPair(
    modifier: Modifier = Modifier,
    first: @Composable () -> Unit,
    second: @Composable () -> Unit
) {
    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val firstField = remember(first) { movableContentOf { first() } }
    val secondField = remember(second) { movableContentOf { second() } }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        if (maxWidth >= 567.3.dp * fontScale) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(Modifier.weight(1f)) { firstField() }
                Box(Modifier.weight(1f)) { secondField() }
            }
        } else {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.fillMaxWidth()) { firstField() }
                Box(Modifier.fillMaxWidth()) { secondField() }
            }
        }
    }
}
