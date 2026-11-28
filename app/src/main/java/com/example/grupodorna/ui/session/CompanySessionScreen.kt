package com.example.grupodorna.ui.session

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.components.*
import com.example.grupodorna.core.ui.messageRes
import com.example.grupodorna.core.ui.theme.*
import com.example.grupodorna.domain.model.Company

@Composable
internal fun CompanySessionScreen(
    state: CompanySessionUiState,
    onSelect: (Long) -> Unit,
    onChange: () -> Unit,
    onRetry: () -> Unit,
    showContextHeader: Boolean = true,
    content: @Composable () -> Unit
) {
    if (state.session != null) {
        // Active company session: delegate to destination content
        if (!showContextHeader) {
            Box(Modifier.fillMaxSize()) { content() }
        } else {
            Column(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = state.session.company.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = dornaTextPrimary()
                    )
                    if ((state.directory?.companies?.size ?: 0) > 1) {
                        TextButton(onClick = onChange) {
                            Text(stringResource(R.string.company_change))
                        }
                    }
                }
                Box(Modifier.weight(1f).fillMaxWidth()) { content() }
            }
        }
        return
    }

    // Company picker or session gate screen
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(dornaBg())
    ) {
        when {
            state.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    DornaLoadingState()
                }
            }
            state.error != null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    DornaErrorState(
                        message = stringResource(state.error.messageRes()),
                        onRetry = onRetry
                    )
                }
            }
            state.directory?.companies.isNullOrEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    DornaEmptyState(
                        title = stringResource(R.string.company_empty_title),
                        message = stringResource(R.string.company_empty_message)
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(containerColor = DornaFigmaBlue)
                    ) {
                        Text(stringResource(R.string.action_retry))
                    }
                }
            }
            else -> {
                val companies = state.directory!!.companies
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("company_picker_grid"),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Top Hero block
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                                .background(DornaFigmaNavy)
                                .padding(horizontal = 24.dp, vertical = 32.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color.White)
                                            .padding(4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Image(
                                            painter = painterResource(R.drawable.dorna_logo),
                                            contentDescription = "Logo Dorna",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "GRUPO DORNA",
                                            color = Color.White,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.sp
                                        )
                                        Text(
                                            text = "Gestión empresarial",
                                            color = Color(0xFFB4C4D4),
                                            fontSize = 11.sp
                                        )
                                    }
                                }

                                Spacer(Modifier.height(28.dp))

                                Text(
                                    text = "ACCESO EMPRESARIAL",
                                    color = DornaFigmaEyebrowBlue,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.2.sp
                                )

                                Spacer(Modifier.height(8.dp))

                                Text(
                                    text = "¿A qué empresa quieres entrar?",
                                    color = Color.White,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.4).sp
                                )

                                Spacer(Modifier.height(8.dp))

                                Text(
                                    text = "Selecciona una empresa para acceder con tus credenciales.",
                                    color = Color(0xFFBDCCDA),
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }

                    // Section title row
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Empresas disponibles",
                                color = dornaTextPrimary(),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${companies.size} accesos",
                                color = dornaTextMuted(),
                                fontSize = 11.sp
                            )
                        }
                    }

                    // 2-Column Company Cards
                    items(companies, key = { it.id }) { company ->
                        CompanyCard(
                            company = company,
                            onClick = { onSelect(company.id) },
                            modifier = Modifier.padding(horizontal = 10.dp)
                        )
                    }

                    // Footer
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 24.dp, bottom = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Desarrollado por",
                                color = dornaTextMuted(),
                                fontSize = 11.sp
                            )
                            Text(
                                text = "InteligenciaMóvil",
                                color = dornaTextPrimary(),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Gestión empresarial · Acceso seguro",
                                color = dornaTextMuted(),
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompanyCard(
    company: Company,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val name = company.name
    val lower = name.lowercase()
    val subtitle = when {
        lower.contains("metal") -> "Estructuras y metal"
        lower.contains("solution") -> "Soluciones constructivas"
        lower.contains("anrod") || lower.contains("latem") -> "Construcción técnica"
        lower.contains("keltor") -> "Proyectos y obras"
        lower.contains("grupo") -> "Vista consolidada"
        else -> "Gestión empresarial"
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(14.dp))
            .background(dornaCardBg())
            .border(1.dp, dornaCardBorder(), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(12.dp)
            .testTag("company_card_${company.id}"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            when {
                lower.contains("anrod") || lower.contains("latem") -> {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White)
                            .padding(6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.anrod_latem),
                            contentDescription = name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                lower.contains("keltor") -> {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF3B280E)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "KT",
                            color = DornaFigmaOrange,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White)
                            .padding(6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.dorna_logo),
                            contentDescription = name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = name,
                color = dornaTextPrimary(),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1
            )

            Spacer(Modifier.height(3.dp))

            Text(
                text = subtitle,
                color = dornaTextSecondary(),
                fontSize = 10.sp,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}
