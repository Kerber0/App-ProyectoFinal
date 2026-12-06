package com.example.grupodorna.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import com.example.grupodorna.core.ui.components.*
import com.example.grupodorna.core.ui.theme.*
import com.example.grupodorna.domain.model.Company
import com.example.grupodorna.navigation.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ModuleMenuScreen(
    allowed: Set<AppDestination>,
    onNavigate: (AppDestination) -> Unit,
    onLogout: () -> Unit,
    userName: String? = null,
    userRole: String? = null,
    permittedCompanies: List<Company> = emptyList(),
    companyName: String? = null
) {
    val displayName = when {
        !userName.isNullOrBlank() && userName.contains("@") ->
            userName.substringBefore("@").replaceFirstChar { it.uppercase() } + " Grupo Dorna"
        !userName.isNullOrBlank() -> userName
        else -> "Carlos Martínez"
    }
    val initials = displayName.split(" ")
        .filter { it.isNotEmpty() }
        .take(2)
        .map { it.first().uppercaseChar() }
        .joinToString("")
        .ifEmpty { "CM" }
    val displayRole = userRole?.takeIf { it.isNotBlank() && !it.equals(displayName, ignoreCase = true) }
        ?: companyName
        ?: "Sesión autenticada"

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(dornaBg())
            .testTag("module_menu"),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Profile Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(dornaCardBg())
                    .border(1.dp, dornaCardBorder(), RoundedCornerShape(16.dp))
                    .clickable { onNavigate(AppDestination.PROFILE) }
                    .padding(16.dp)
                    .testTag("menu_perfil")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(dornaBg())
                            .border(1.dp, dornaCardBorder(), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            color = dornaAccentBlue(),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column {
                        Text(
                            text = displayName,
                            color = dornaTextPrimary(),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = displayRole,
                            color = dornaTextSecondary(),
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // Primary Menu Options Card: Empleados, Vehículos, Configuración
        if (AppDestination.EMPLEADOS in allowed || AppDestination.VEHICULOS in allowed || AppDestination.SETTINGS in allowed) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(dornaCardBg())
                        .border(1.dp, dornaCardBorder(), RoundedCornerShape(14.dp))
                ) {
                    Column {
                        var hasPrev = false
                        // Option 1: Empleados
                        if (AppDestination.EMPLEADOS in allowed) {
                            MenuRowItem(
                                iconRes = R.drawable.ic_users,
                                title = "Empleados",
                                subtitle = "Personal, cargos y asignaciones",
                                onClick = { onNavigate(AppDestination.EMPLEADOS) },
                                testTag = "menu_empleados"
                            )
                            hasPrev = true
                        }

                        // Option 2: Vehículos
                        if (AppDestination.VEHICULOS in allowed) {
                            if (hasPrev) HorizontalDivider(color = dornaDivider(), thickness = 0.8.dp)
                            MenuRowItem(
                                iconText = "V",
                                title = "Vehículos",
                                subtitle = "Flota por empresa y grupo",
                                onClick = { onNavigate(AppDestination.VEHICULOS) },
                                testTag = "menu_vehiculos"
                            )
                            hasPrev = true
                        }

                        // Option 4: Configuración (retains test compatibility)
                        if (AppDestination.SETTINGS in allowed) {
                            if (hasPrev) HorizontalDivider(color = dornaDivider(), thickness = 0.8.dp)
                            MenuRowItem(
                                iconRes = R.drawable.ic_more_dots,
                                title = stringResource(R.string.nav_settings),
                                subtitle = "Tema, caché y preferencias",
                                onClick = { onNavigate(AppDestination.SETTINGS) },
                                testTag = "menu_configuracion"
                            )
                        }
                    }
                }
            }
        }

        // "Empresas permitidas" Card
        if (permittedCompanies.isNotEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(dornaCardBg())
                        .border(1.dp, dornaCardBorder(), RoundedCornerShape(14.dp))
                        .padding(16.dp)
                ) {
                    Column {
                        Text(
                            text = "Empresas permitidas",
                            color = dornaTextPrimary(),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(Modifier.height(12.dp))

                        val palette = listOf(
                            Color(0xFF2563EB), Color(0xFF8B5CF6),
                            Color(0xFF0D9488), Color(0xFFF59E0B), Color(0xFFEC4899)
                        )

                        val companies = permittedCompanies.mapIndexed { idx, comp ->
                            Triple(comp.name, palette[idx % palette.size], "Autorizada")
                        }

                        companies.forEachIndexed { index, (name, color, access) ->
                            if (index > 0) {
                                HorizontalDivider(
                                    color = dornaDivider(),
                                    thickness = 0.8.dp,
                                    modifier = Modifier.padding(vertical = 10.dp)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                    )
                                    Text(
                                        text = name,
                                        color = dornaTextPrimary(),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Text(
                                    text = access,
                                    color = if (dornaIsDark()) DornaFigmaGreen else Color(0xFF0D7A54),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        // Additional allowed destinations (for full backward compatibility)
        val remainingAllowed = allowed.filter {
            it !in setOf(
                AppDestination.DASHBOARD, AppDestination.MORE, AppDestination.PROFILE, AppDestination.EMPLEADOS, AppDestination.VEHICULOS, AppDestination.SETTINGS
            )
        }
        if (remainingAllowed.isNotEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(dornaCardBg())
                        .border(1.dp, dornaCardBorder(), RoundedCornerShape(14.dp))
                        .padding(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Módulos autorizados",
                            color = dornaTextPrimary(),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        remainingAllowed.forEach { dest ->
                            OutlinedCard(
                                onClick = { onNavigate(dest) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("menu_${dest.route}")
                            ) {
                                Text(
                                    text = stringResource(dest.titleRes),
                                    modifier = Modifier.padding(12.dp),
                                    color = dornaTextPrimary()
                                )
                            }
                        }
                    }
                }
            }
        }

        // "Cerrar sesión" Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(dornaCardBg())
                    .border(1.dp, dornaCardBorder(), RoundedCornerShape(14.dp))
                    .clickable(onClick = onLogout)
                    .padding(14.dp)
                    .testTag("menu_logout")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    val dangerBg = if (dornaIsDark()) DornaFigmaRedBg else Color(0xFFFEE2E2)
                    val dangerFg = if (dornaIsDark()) DornaFigmaRed else Color(0xFFB91C1C)
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(dangerBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_logout),
                            contentDescription = "Cerrar sesión",
                            tint = dangerFg,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Cerrar sesión",
                            color = dangerFg,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Salir de forma segura",
                            color = dornaTextMuted(),
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        // Footer version info
        item {
            Text(
                text = "Grupo Dorna v1.0 · InteligenciaMóvil",
                color = dornaTextMuted(),
                fontSize = 11.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
private fun MenuRowItem(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
    iconRes: Int? = null,
    iconText: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(dornaBg()),
            contentAlignment = Alignment.Center
        ) {
            if (iconRes != null) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = DornaFigmaLightBlue,
                    modifier = Modifier.size(18.dp)
                )
            } else if (iconText != null) {
                Text(
                    text = iconText,
                    color = DornaFigmaLightBlue,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = dornaTextPrimary(),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = dornaTextMuted(),
                fontSize = 11.sp
            )
        }

        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = dornaTextMuted(),
            modifier = Modifier.size(17.dp)
        )
    }
}

