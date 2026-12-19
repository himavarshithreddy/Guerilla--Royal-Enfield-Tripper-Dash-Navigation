package com.reau.app.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// ── Guerilla Roadster Instrument Palette ────────────────────────────────────────────────────────────────────────────
// Matte carbon, soft chalk ink, and understated muted rust — calm in the dark, legible in sunlight, never flashing.

// Matte Carbon (Dark)
val NightCanvas = Color(0xFF0E0E0D)
val NightElevated = Color(0xFF171715)
val NightSubtle = Color(0xFF22211E)
val NightInk = Color(0xFFECEAE4)
val NightStone = Color(0xFF949088)
val NightRule = Color(0xFF282723)
val NightTerracotta = Color(0xFFAD4D3F)
val NightTerracottaWash = Color(0xFF231816)
val NightSage = Color(0xFF529966)
val NightOchre = Color(0xFFC79136)
val NightRust = Color(0xFFC4524E)

// Crisp Chalk (Light)
val PaperCanvas = Color(0xFFF2EFE9)
val PaperElevated = Color(0xFFFAF8F4)
val PaperSubtle = Color(0xFFE6E2D9)
val PaperInk = Color(0xFF141413)
val PaperStone = Color(0xFF605D56)
val PaperRule = Color(0xFFD0CCC2)
val PaperTerracotta = Color(0xFF8F3B2E)
val PaperTerracottaWash = Color(0xFFF2E2DF)
val PaperSage = Color(0xFF256D39)
val PaperOchre = Color(0xFF8C5608)
val PaperRust = Color(0xFFA02E24)

// Compatibility aliases mapped cleanly to the Guerilla palette
val DeepGraphite = NightCanvas
val InstrumentSlate = NightElevated
val Gunmetal = NightSubtle
val TextPrimaryDark = NightInk
val TextSecondaryDark = NightStone
val HairlineDark = NightRule

val WarmAlabaster = PaperCanvas
val LightSurface = PaperElevated
val LightSubtle = PaperSubtle
val TextPrimaryLight = PaperInk
val TextSecondaryLight = PaperStone
val HairlineLight = PaperRule

val TachometerRed = NightTerracotta
val TachometerRedLight = PaperTerracotta
val TachometerRedMuted = NightTerracottaWash

val SignalGreen = NightSage
val SignalGreenLight = PaperSage
val SignalAmber = NightOchre
val SignalAmberLight = PaperOchre
val SignalRed = NightRust
val SignalRedLight = PaperRust

val Ouro = NightTerracotta
val OuroSuave = NightStone
val Carvao = NightElevated
val Grafite = NightCanvas
val Marfim = NightInk
val StatusErro = NightRust
val StatusSucesso = NightSage
val StatusAtencao = NightOchre
val StatusInfo = Color(0xFF5D92B8)
val ErroTextoNoEscuro = NightRust
val ErroTextoNoClaro = PaperRust
val SucessoTextoNoEscuro = NightSage
val AtencaoTextoNoEscuro = NightOchre
val InfoTextoNoEscuro = Color(0xFF7CB0D6)
val ChuvaTextoNoClaro = Color(0xFF285F8A)
val ChuvaFundoNoEscuro = Color(0xFF18222B)
val ChuvaFundoNoClaro = Color(0xFFDCE4EB)

val REauDark = darkColorScheme(
    primary = NightTerracotta,
    onPrimary = Color(0xFFF6F4EF),
    primaryContainer = NightTerracottaWash,
    onPrimaryContainer = Color(0xFFFFD8CF),
    secondary = NightStone,
    onSecondary = NightCanvas,
    background = NightCanvas,
    onBackground = NightInk,
    surface = NightCanvas,
    onSurface = NightInk,
    surfaceVariant = NightElevated,
    onSurfaceVariant = NightStone,
    surfaceContainerLowest = NightCanvas,
    surfaceContainerLow = NightElevated,
    surfaceContainer = NightElevated,
    surfaceContainerHigh = NightSubtle,
    surfaceContainerHighest = NightSubtle,
    outline = NightStone,
    outlineVariant = NightRule,
    error = NightRust,
    onError = Color(0xFF140706),
    inverseSurface = NightInk,
    inverseOnSurface = NightCanvas,
    inversePrimary = PaperTerracotta,
)

val REauLight = lightColorScheme(
    primary = PaperTerracotta,
    onPrimary = Color(0xFFFAF8F4),
    primaryContainer = PaperTerracottaWash,
    onPrimaryContainer = PaperTerracotta,
    secondary = PaperStone,
    onSecondary = PaperElevated,
    background = PaperCanvas,
    onBackground = PaperInk,
    surface = PaperCanvas,
    onSurface = PaperInk,
    surfaceVariant = PaperElevated,
    onSurfaceVariant = PaperStone,
    surfaceContainerLowest = PaperElevated,
    surfaceContainerLow = PaperCanvas,
    surfaceContainer = PaperElevated,
    surfaceContainerHigh = PaperSubtle,
    surfaceContainerHighest = NightElevated,
    outline = PaperStone,
    outlineVariant = PaperRule,
    error = PaperRust,
    onError = PaperElevated,
    inverseSurface = PaperInk,
    inverseOnSurface = PaperCanvas,
    inversePrimary = NightTerracotta,
)

@Immutable
data class REauStatusColors(
    val error: Color,
    val success: Color,
    val warning: Color,
    val info: Color,
    val errorText: Color,
    val successText: Color,
    val warningText: Color,
    val infoText: Color,
    val idle: Color,
    val chrome: Color,
    val onChrome: Color,
    val rainText: Color,
    val rainChip: Color,
)

val REauStatusDark = REauStatusColors(
    error = NightRust,
    success = NightSage,
    warning = NightOchre,
    info = StatusInfo,
    errorText = NightRust,
    successText = NightSage,
    warningText = NightOchre,
    infoText = InfoTextoNoEscuro,
    idle = NightStone,
    chrome = NightElevated,
    onChrome = NightInk,
    rainText = InfoTextoNoEscuro,
    rainChip = ChuvaFundoNoEscuro,
)

val REauStatusLight = REauStatusColors(
    error = PaperRust,
    success = PaperSage,
    warning = PaperOchre,
    info = ChuvaTextoNoClaro,
    errorText = PaperRust,
    successText = PaperSage,
    warningText = PaperOchre,
    infoText = ChuvaTextoNoClaro,
    idle = PaperStone,
    chrome = PaperCanvas,
    onChrome = PaperInk,
    rainText = ChuvaTextoNoClaro,
    rainChip = ChuvaFundoNoClaro,
)

val LocalREauStatus = staticCompositionLocalOf { REauStatusDark }
