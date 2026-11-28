package com.example.grupodorna.core.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.theme.*

/**
 * Top App Header:
 * Subtitle on top, large bold title below.
 */
@Composable
fun DornaFigmaHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            if (!subtitle.isNullOrEmpty()) {
                Text(
                    text = subtitle,
                    color = dornaTextSecondary(),
                    fontSize = 12.sp,
                    maxLines = 1
                )
            }
            Text(
                text = title,
                color = dornaTextPrimary(),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
                maxLines = 1
            )
        }
    }
}

/**
 * Common card container with adaptive surface and subtle border.
 */
@Composable
fun DornaFigmaCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    val cardModifier = if (onClick != null) {
        modifier
            .clip(shape)
            .background(dornaCardBg())
            .border(1.dp, dornaCardBorder(), shape)
            .clickable(onClick = onClick)
            .padding(14.dp)
    } else {
        modifier
            .clip(shape)
            .background(dornaCardBg())
            .border(1.dp, dornaCardBorder(), shape)
            .padding(14.dp)
    }
    Column(modifier = cardModifier, content = content)
}

/**
 * Status badge pill for dark and light modes.
 */
@Composable
fun DornaFigmaStatusBadge(
    status: String,
    modifier: Modifier = Modifier
) {
    val isDark = dornaIsDark()
    val norm = status.lowercase().trim()
    val (bgColor, textColor) = when {
        norm.contains("vencid") || norm.contains("riesgo") -> {
            if (isDark) DornaFigmaRedBg to DornaFigmaRed
            else Color(0xFFFFF0F1) to Color(0xFFDC3545)
        }
        norm.contains("pendient") || norm.contains("curso") || norm.contains("planific") || norm.contains("proxim") -> {
            if (isDark) DornaFigmaOrangeBg to DornaFigmaOrange
            else Color(0xFFFFF5E5) to Color(0xFFD97706)
        }
        norm.contains("programad") || norm.contains("al día") || norm.contains("al dia") -> {
            if (isDark) DornaFigmaBlueBg to DornaFigmaLightBlue
            else Color(0xFFEDF4FF) to Color(0xFF2563EB)
        }
        norm.contains("cobrad") || norm.contains("activ") || norm.contains("complet") -> {
            if (isDark) DornaFigmaGreenBg to DornaFigmaGreen
            else Color(0xFFE5F7F0) to Color(0xFF11845B)
        }
        else -> {
            if (isDark) DornaFigmaCardBg to DornaFigmaTextSecondary
            else Color(0xFFEBF0F4) to Color(0xFF3E4C5E)
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = status,
            color = textColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

/**
 * Trend percentage pill (e.g., +8,4%, +12,6%).
 */
@Composable
fun DornaFigmaTrendBadge(
    trend: String,
    positive: Boolean = true,
    modifier: Modifier = Modifier
) {
    val isDark = dornaIsDark()
    val (bgColor, textColor) = if (positive) {
        if (isDark) DornaFigmaGreenBg to DornaFigmaGreen
        else Color(0xFFE4F5EF) to Color(0xFF11845B)
    } else {
        if (isDark) DornaFigmaRedBg to DornaFigmaRed
        else Color(0xFFFFF0F1) to Color(0xFFDC3545)
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = trend,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

/**
 * Search bar with integrated "Filtros" button.
 */
@Composable
fun DornaFigmaSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    onFiltersClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isDark = dornaIsDark()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(dornaCardBg())
            .border(1.dp, dornaCardBorder(), RoundedCornerShape(11.dp))
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_search),
            contentDescription = "Buscar",
            tint = dornaTextMuted(),
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        androidx.compose.foundation.text.BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .weight(1f)
                .testTag("figma_search_input"),
            singleLine = true,
            textStyle = LocalTextStyle.current.copy(
                color = dornaTextPrimary(),
                fontSize = 13.sp
            ),
            decorationBox = { innerTextField ->
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = dornaTextMuted(),
                        fontSize = 13.sp
                    )
                }
                innerTextField()
            }
        )
        if (onFiltersClick != null) {
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .background(if (isDark) Color(0xFF162C4E) else Color(0xFFEDF4FF))
                    .clickable(onClick = onFiltersClick)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("figma_filters_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Filtros",
                    color = dornaAccentBlue(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * 2-Tab Segmented Control (e.g. "Por cobrar" / "Por pagar" or "Semanal" / "Mensual").
 */
@Composable
fun DornaFigmaSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = dornaIsDark()
    val trackBg = if (isDark) Color(0xFF131C28) else Color(0xFFE8EDF3)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(trackBg)
            .padding(3.dp)
    ) {
        options.forEachIndexed { index, option ->
            val isSelected = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isSelected) dornaCardBg() else Color.Transparent)
                    .clickable { onSelectIndex(index) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = option,
                    color = if (isSelected) dornaTextPrimary() else dornaTextSecondary(),
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}

/**
 * Compact collapsed trigger bar with magnifying-glass icon to toggle search & filter panels.
 */
@Composable
fun DornaSearchTriggerBar(
    expanded: Boolean,
    onToggle: () -> Unit,
    query: String = "",
    activeFilterCount: Int = 0,
    enabled: Boolean = true,
    onClear: (() -> Unit)? = null,
    toggleTag: String = "search_toggle",
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = expanded) { onToggle() }
    val hasActive = query.isNotBlank() || activeFilterCount > 0
    val statusText = when {
        expanded -> "Buscar y filtrar"
        query.isNotBlank() && activeFilterCount > 0 -> "«${query.take(16)}» · $activeFilterCount filtro(s)"
        query.isNotBlank() -> "Búsqueda: «${query.take(20)}»"
        activeFilterCount > 0 -> "Filtros activos ($activeFilterCount)"
        else -> "Buscar y filtrar"
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(dornaCardBg())
            .border(1.dp, if (hasActive || expanded) DornaFigmaBlue else dornaCardBorder(), RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onToggle)
            .padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 6.dp)
            .testTag(toggleTag)
            .semantics {
                stateDescription = if (expanded) "Panel de búsqueda abierto" else "Panel de búsqueda cerrado"
            },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_search),
                contentDescription = if (expanded) "Cerrar búsqueda y filtros" else "Buscar y filtrar",
                tint = if (hasActive || expanded) dornaAccentBlue() else dornaTextSecondary(),
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = statusText,
                color = if (hasActive || expanded) dornaTextPrimary() else dornaTextSecondary(),
                fontSize = 13.sp,
                fontWeight = if (hasActive || expanded) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (!expanded && hasActive && onClear != null) {
                TextButton(
                    onClick = onClear,
                    enabled = enabled,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text("Limpiar", color = dornaAccentBlue(), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (expanded) dornaCardBorder().copy(alpha = 0.5f) else if (dornaIsDark()) DornaFigmaBlueBg else Color(0xFFEDF4FF))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (expanded) "Cerrar" else "Buscar",
                    color = if (expanded) dornaTextPrimary() else dornaAccentBlue(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
