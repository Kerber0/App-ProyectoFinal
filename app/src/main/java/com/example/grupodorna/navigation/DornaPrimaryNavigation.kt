package com.example.grupodorna.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.theme.*

@Composable
internal fun DornaPrimaryNavigation(
    current: AppDestination,
    allowed: Set<AppDestination>,
    expanded: Boolean,
    onNavigate: (AppDestination) -> Unit
) {
    val selected = ModuleNavigation.selectedShortcut(current, allowed)
    Box(Modifier.testTag("main_navigation")) {
        if (expanded) {
            NavigationRail(
                modifier = Modifier
                    .testTag("navigation_rail")
                    .verticalScroll(rememberScrollState()),
                containerColor = dornaNavBg(),
                contentColor = dornaTextSecondary()
            ) {
                ModuleNavigation.shortcuts(allowed).forEach { destination ->
                    val isSelected = selected == destination
                    NavigationRailItem(
                        selected = isSelected,
                        modifier = Modifier.testTag("main_${destination.route}"),
                        onClick = { onNavigate(destination) },
                        icon = { DestinationIcon(destination, isSelected) },
                        label = {
                            Text(
                                stringResource(destination.titleRes),
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = NavigationRailItemDefaults.colors(
                            selectedIconColor = dornaAccentBlue(),
                            selectedTextColor = dornaAccentBlue(),
                            unselectedIconColor = dornaTextMuted(),
                            unselectedTextColor = dornaTextMuted(),
                            indicatorColor = Color.Transparent
                        )
                    )
                }
            }
        } else {
            NavigationBar(
                modifier = Modifier
                    .testTag("navigation_bar")
                    .height(68.dp)
                    .border(width = 1.dp, color = dornaNavBorder()),
                containerColor = dornaNavBg(),
                contentColor = dornaTextSecondary(),
                tonalElevation = 0.dp
            ) {
                ModuleNavigation.shortcuts(allowed).forEach { destination ->
                    val isSelected = selected == destination
                    NavigationBarItem(
                        selected = isSelected,
                        modifier = Modifier.testTag("main_${destination.route}"),
                        onClick = { onNavigate(destination) },
                        icon = {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .width(28.dp)
                                            .height(2.5.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(DornaFigmaBlue)
                                    )
                                } else {
                                    Spacer(modifier = Modifier.height(2.5.dp))
                                }
                                DestinationIcon(destination, isSelected)
                            }
                        },
                        label = {
                            Text(
                                stringResource(destination.titleRes),
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = dornaAccentBlue(),
                            selectedTextColor = dornaAccentBlue(),
                            unselectedIconColor = dornaTextMuted(),
                            unselectedTextColor = dornaTextMuted(),
                            indicatorColor = Color.Transparent
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun DestinationIcon(destination: AppDestination, selected: Boolean) {
    Icon(
        painter = painterResource(
            when (destination) {
                AppDestination.DASHBOARD -> R.drawable.ic_home
                AppDestination.OBRAS -> R.drawable.ic_building
                AppDestination.FACTURAS -> R.drawable.ic_invoice
                AppDestination.EMPLEADOS -> R.drawable.ic_users
                AppDestination.INFORMES -> R.drawable.ic_reports
                else -> R.drawable.ic_more_dots
            }
        ),
        contentDescription = null,
        modifier = Modifier.size(20.dp),
        tint = if (selected) dornaAccentBlue() else dornaTextMuted()
    )
}
