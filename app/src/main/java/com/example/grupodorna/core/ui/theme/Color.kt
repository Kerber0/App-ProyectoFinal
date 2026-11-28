package com.example.grupodorna.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

// Base colors preserved for backward compatibility
internal val DornaBlue = Color(0xFF164F63)
internal val DornaBlueLight = Color(0xFF9DD1E3)
internal val DornaInk = Color(0xFF17212B)
internal val DornaPaper = Color(0xFFF5F7FA)
internal val DornaNight = Color(0xFF0B0F17)

// Dark Corporate Financial Tokens
val DornaFigmaNavy = Color(0xFF102A43)
val DornaFigmaDarkBg = Color(0xFF0B0F17)
val DornaFigmaCardBg = Color(0xFF161F2E)
val DornaFigmaCardBorder = Color(0xFF222E3F)
val DornaFigmaCardBorderLight = Color(0xFF2B3A4F)
val DornaFigmaBlue = Color(0xFF2563EB)
val DornaFigmaLightBlue = Color(0xFF3B82F6)
val DornaFigmaEyebrowBlue = Color(0xFF74ADFF)

// Status Badges & Trends
val DornaFigmaGreen = Color(0xFF10B981)
val DornaFigmaGreenBg = Color(0xFF0D3327)
val DornaFigmaOrange = Color(0xFFF59E0B)
val DornaFigmaOrangeBg = Color(0xFF3B280E)
val DornaFigmaRed = Color(0xFFEF4444)
val DornaFigmaRedBg = Color(0xFF3B1419)
val DornaFigmaBlueBg = Color(0xFF162C4E)

// Text Tokens
val DornaFigmaTextPrimary = Color(0xFFFFFFFF)
val DornaFigmaTextSecondary = Color(0xFF94A3B8)
val DornaFigmaTextMuted = Color(0xFF64748B)

// Gradients
val DornaHeroGradientStart = Color(0xFF0C1E36)
val DornaHeroGradientEnd = Color(0xFF13365C)
val DornaHeroGradient = listOf(DornaHeroGradientStart, DornaHeroGradientEnd)

/**
 * Responsive Theme Token Resolvers that adapt automatically between Dark and Light Corporate themes.
 */
@Composable
@ReadOnlyComposable
fun dornaIsDark(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

@Composable
@ReadOnlyComposable
fun dornaBg(): Color = if (dornaIsDark()) DornaFigmaDarkBg else Color(0xFFF5F7FA)

@Composable
@ReadOnlyComposable
fun dornaCardBg(): Color = if (dornaIsDark()) DornaFigmaCardBg else Color.White

@Composable
@ReadOnlyComposable
fun dornaCardBorder(): Color = if (dornaIsDark()) DornaFigmaCardBorder else Color(0xFFD0DAE5)

@Composable
@ReadOnlyComposable
fun dornaTextPrimary(): Color = if (dornaIsDark()) Color.White else DornaFigmaNavy

@Composable
@ReadOnlyComposable
fun dornaTextSecondary(): Color = if (dornaIsDark()) DornaFigmaTextSecondary else Color(0xFF3E4C5E)

@Composable
@ReadOnlyComposable
fun dornaTextMuted(): Color = if (dornaIsDark()) DornaFigmaTextMuted else Color(0xFF526275)

@Composable
@ReadOnlyComposable
fun dornaDivider(): Color = if (dornaIsDark()) Color(0xFF1E2B3C) else Color(0xFFD8E1EB)

@Composable
@ReadOnlyComposable
fun dornaAccentBlue(): Color = if (dornaIsDark()) DornaFigmaLightBlue else Color(0xFF1D4ED8)

@Composable
@ReadOnlyComposable
fun dornaNavBg(): Color = if (dornaIsDark()) DornaFigmaDarkBg else Color.White

@Composable
@ReadOnlyComposable
fun dornaNavBorder(): Color = if (dornaIsDark()) Color(0xFF1B2433) else Color(0xFFD0DAE5)
