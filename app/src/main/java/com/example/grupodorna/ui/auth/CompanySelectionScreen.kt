package com.example.grupodorna.ui.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.theme.*

data class PreselectedCompany(
    val id: Long,
    val name: String,
    val description: String,
    val initials: String,
    val isAnrod: Boolean = false,
    val isKeltor: Boolean = false
)

val availableCompanies = listOf(
    PreselectedCompany(0L, "Grupo Dorna", "Vista consolidada", "GD"),
    PreselectedCompany(1L, "Dorna Metal", "Estructuras y metal", "DM"),
    PreselectedCompany(2L, "Dorna Solution", "Soluciones constructivas", "DS"),
    PreselectedCompany(3L, "Anrod Latem", "Construcción técnica", "AL", isAnrod = true),
    PreselectedCompany(4L, "Keltor", "Proyectos y obras", "KT", isKeltor = true)
)

@Composable
fun CompanySelectionScreen(
    onSelectCompany: (PreselectedCompany) -> Unit,
    modifier: Modifier = Modifier
) {
    DornaDarkStatusBarEffect()
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(dornaBg())
            .testTag("unauthenticated_company_selection")
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Hero Block
            item(span = { GridItemSpan(maxLineSpan) }) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                        .background(DornaFigmaNavy)
                        .statusBarsPadding()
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

            // Section title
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
                        text = "${availableCompanies.size} accesos",
                        color = dornaTextMuted(),
                        fontSize = 11.sp
                    )
                }
            }

            // 5 Company Cards in 2 columns
            items(availableCompanies, key = { it.id }) { company ->
                UnauthenticatedCompanyCard(
                    company = company,
                    onClick = { onSelectCompany(company) },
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

@Composable
private fun UnauthenticatedCompanyCard(
    company: PreselectedCompany,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(14.dp))
            .background(dornaCardBg())
            .border(1.dp, dornaCardBorder(), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
            .testTag("company_card_${company.id}"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            when {
                company.isAnrod -> {
                    Box(
                        modifier = Modifier
                            .width(88.dp)
                            .height(54.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White)
                            .padding(4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.anrod_latem),
                            contentDescription = "Anrod Latem",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                company.isKeltor -> {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF3B280E))
                            .border(1.dp, Color(0xFF5A3E15), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "KT",
                            color = DornaFigmaOrange,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .padding(4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.dorna_logo),
                            contentDescription = company.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = company.name,
                color = dornaTextPrimary(),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1
            )

            Spacer(Modifier.height(3.dp))

            Text(
                text = company.description,
                color = dornaTextMuted(),
                fontSize = 10.sp,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}
