package com.example.grupodorna.core.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.theme.DornaFigmaBlue

@Composable
fun DornaSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = stringResource(R.string.search_label),
    enabled: Boolean = true,
    onSearch: () -> Unit = {},
    onToggleFilters: (() -> Unit)? = null,
    filtersExpanded: Boolean = false,
    activeFilterCount: Int = 0,
    filterToggleTag: String? = null
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val hasTrailing = query.isNotEmpty() || onToggleFilters != null
    val expandedDesc = if (filtersExpanded) "Filtros visibles" else "Filtros ocultos"
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        label = { Text(label) },
        singleLine = true,
        leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
        trailingIcon = if (hasTrailing) {
            {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }, enabled = enabled) {
                            Icon(
                                painterResource(R.drawable.ic_close),
                                contentDescription = stringResource(R.string.action_clear_search)
                            )
                        }
                    }
                    if (onToggleFilters != null) {
                        val actionText = if (activeFilterCount > 0) {
                            "${stringResource(R.string.action_filters)} ($activeFilterCount)"
                        } else {
                            stringResource(R.string.action_filters)
                        }
                        Text(
                            text = actionText,
                            color = DornaFigmaBlue,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .then(if (filterToggleTag != null) Modifier.testTag(filterToggleTag) else Modifier)
                                .semantics { stateDescription = expandedDesc }
                                .clickable(role = Role.Button, onClick = onToggleFilters)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        } else null,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = {
            onSearch()
            keyboard?.hide()
        })
    )
}
