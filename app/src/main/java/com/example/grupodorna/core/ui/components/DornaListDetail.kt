package com.example.grupodorna.core.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/** Uses the destination's available space; selection and authorization remain with its owner. */
@Composable
internal fun DornaListDetail(
    selectedId: Long?,
    list: @Composable () -> Unit,
    detail: @Composable () -> Unit
) {
    val savedList = rememberSaveableStateHolder()
    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val split = selectedId != null && maxWidth >= 840.dp * fontScale
        Row(Modifier.fillMaxSize().testTag(if (split) "list_detail_split" else "list_detail_single")) {
            if (split || selectedId == null) key("list") {
                Box(Modifier.weight(if (split) .4f else 1f).fillMaxHeight().testTag("list_pane")) {
                    savedList.SaveableStateProvider("list", list)
                }
            }
            if (split) VerticalDivider()
            if (selectedId != null) key("detail", selectedId) {
                Box(Modifier.weight(if (split) .6f else 1f).fillMaxHeight().testTag("detail_pane")) {
                    detail()
                }
            }
        }
    }
}
