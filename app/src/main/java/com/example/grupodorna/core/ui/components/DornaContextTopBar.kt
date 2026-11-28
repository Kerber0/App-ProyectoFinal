package com.example.grupodorna.core.ui.components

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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.theme.*

@Composable
fun DornaContextTopBar(
    screenTitle: String,
    companyName: String?,
    canChangeCompany: Boolean,
    onChangeCompany: () -> Unit,
    onProfile: () -> Unit,
    onLogout: () -> Unit,
    profileEnabled: Boolean,
    onBack: (() -> Unit)? = null,
    isDarkTheme: Boolean = false,
    onToggleTheme: (() -> Unit)? = null,
    screenSubtitle: String? = null
) {
    Surface(
        color = dornaBg(),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 18.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: Back button (if present) + Title/Subtitle
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onBack != null) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_back),
                                contentDescription = stringResource(R.string.action_back),
                                tint = dornaTextSecondary(),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        val effectiveCompany = companyName ?: stringResource(R.string.company_not_selected)
                        val sub = if (screenSubtitle != null && !screenSubtitle.contains(effectiveCompany)) {
                            "$effectiveCompany · $screenSubtitle"
                        } else screenSubtitle ?: effectiveCompany

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Grupo Dorna",
                                color = dornaTextSecondary(),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "·",
                                color = dornaTextMuted(),
                                fontSize = 11.sp
                            )
                            Text(
                                text = sub,
                                color = dornaTextSecondary(),
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = screenTitle,
                            color = dornaTextPrimary(),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(dornaCardBg())
                            .border(1.dp, dornaCardBorder(), RoundedCornerShape(12.dp))
                            .clickable { onToggleTheme?.invoke() }
                            .testTag("theme_toggle_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(if (isDarkTheme) R.drawable.ic_sun else R.drawable.ic_moon),
                            contentDescription = if (isDarkTheme) "Cambiar a tema claro" else "Cambiar a tema oscuro",
                            tint = if (isDarkTheme) DornaFigmaOrange else DornaFigmaBlue,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    IconButton(
                        onClick = onProfile,
                        enabled = profileEnabled,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_profile),
                            contentDescription = stringResource(R.string.nav_profile),
                            tint = dornaTextSecondary(),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = onLogout,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_logout),
                            contentDescription = stringResource(R.string.action_logout),
                            tint = dornaTextSecondary(),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    if (companyName != null && canChangeCompany) {
                        IconButton(
                            onClick = onChangeCompany,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_company_switch),
                                contentDescription = stringResource(R.string.company_change),
                                tint = dornaTextSecondary(),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
