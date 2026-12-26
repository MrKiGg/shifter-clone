package com.lrhsoft.shifterclone.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

/**
 * Tokens visuales Txandaka (opción B, índigo).
 *
 * La identidad sale del icono de la app: índigo profundo y menta.
 * Ver docs/DESIGN_TXANDAKA.md para la regla del contorno del mes
 * y la anatomía de la celda.
 */
object TxandakaColors {
    val Indigo = Color(0xFF1B1464)
    val IndigoDeep = Color(0xFF120E45)
    val IndigoTint = Color(0xFFE2E6FA)
    val IndigoLight = Color(0xFFAEB6E8)
    val Mint = Color(0xFFB8D4C8)

    /**
     * Azul Osakidetza oficial: Pantone 273, RGB 40-33-130, según
     * el Manual de Identidad Gráfica Corporativa de Osakidetza.
     * Solo se usa el color (banda del mini calendario de la
     * cabecera), nunca su logo: Txandaka no es una app oficial.
     */
    val OsakidetzaBlue = Color(0xFF282182)
    val MintDark = Color(0xFF2F6B57)
    val Holiday = Color(0xFFC62828)
    val HolidayDark = Color(0xFFEF9A9A)
    val NoteAmber = Color(0xFFF9A825)

    val BackgroundLight = Color(0xFFF6F7FB)
    val SurfaceLight = Color.White
    val SurfaceVariantLight = Color(0xFFE8EAF6)
    val OnSurfaceLight = Color(0xFF1A1A2E)
    val OnSurfaceVariantLight = Color(0xFF5A5F7A)
    val OutlineLight = Color(0xFFD6D9EA)

    // Espiral metálica del borde superior de la hoja del mes:
    // degradado plateado (borde oscuro, cuerpo, brillo) y ojal.
    // En oscuro el metal va más apagado para no brillar de más.
    val SpiralMetalDarkLight = Color(0xFF565C6B)
    val SpiralMetalMidLight = Color(0xFFA9B0BF)
    val SpiralMetalLightLight = Color(0xFFE9ECF2)
    val SpiralHoleLight = Color(0xFF343947)
    val SpiralMetalDarkDark = Color(0xFF272C3B)
    val SpiralMetalMidDark = Color(0xFF677082)
    val SpiralMetalLightDark = Color(0xFFA7AFBF)
    val SpiralHoleDark = Color(0xFF04060E)

    val BackgroundDark = Color(0xFF0D1021)
    val SurfaceDark = Color(0xFF171B33)
    val SurfaceVariantDark = Color(0xFF232B63)
    val OnSurfaceDark = Color(0xFFE8EAF6)
    val OnSurfaceVariantDark = Color(0xFFA6ABC4)
    val OutlineDark = Color(0xFF333A6B)
}

/**
 * Colores que Material3 no cubre: cabecera índigo en ambos temas,
 * contorno del mes actual, festivo y punto de nota.
 */
data class TxandakaExtraColors(
    val darkTheme: Boolean,
    val header: Color,
    val onHeader: Color,
    val onHeaderMuted: Color,
    val monthOutline: Color,
    val holiday: Color,
    val noteDot: Color,
    val contractBanner: Color,
    val onContractBanner: Color,
    /** Importes/balances positivos: menta oscura en claro, menta en oscuro. */
    val positive: Color,
    /** Degradado del alambre de la espiral: oscuro → cuerpo → brillo. */
    val spiralMetalDark: Color,
    val spiralMetalMid: Color,
    val spiralMetalLight: Color,
    /** Ojal oscuro de la hoja por el que entra cada anilla. */
    val spiralHole: Color
)

val LocalTxandakaColors = staticCompositionLocalOf {
    TxandakaExtraColors(
        darkTheme = false,
        header = TxandakaColors.Indigo,
        onHeader = Color.White,
        onHeaderMuted = TxandakaColors.Mint,
        monthOutline = TxandakaColors.Indigo,
        holiday = TxandakaColors.Holiday,
        noteDot = TxandakaColors.NoteAmber,
        contractBanner = TxandakaColors.Mint.copy(alpha = 0.45f),
        onContractBanner = TxandakaColors.Indigo,
        positive = TxandakaColors.MintDark,
        spiralMetalDark = TxandakaColors.SpiralMetalDarkLight,
        spiralMetalMid = TxandakaColors.SpiralMetalMidLight,
        spiralMetalLight = TxandakaColors.SpiralMetalLightLight,
        spiralHole = TxandakaColors.SpiralHoleLight
    )
}

private fun extraColors(darkTheme: Boolean): TxandakaExtraColors =
    if (darkTheme) {
        TxandakaExtraColors(
            darkTheme = true,
            header = TxandakaColors.IndigoDeep,
            onHeader = Color.White,
            onHeaderMuted = TxandakaColors.Mint,
            // En oscuro el contorno del mes va en menta (opción C),
            // el índigo se perdería sobre el fondo.
            monthOutline = TxandakaColors.Mint,
            holiday = TxandakaColors.HolidayDark,
            noteDot = TxandakaColors.NoteAmber,
            contractBanner = TxandakaColors.MintDark.copy(alpha = 0.35f),
            onContractBanner = TxandakaColors.Mint,
            positive = TxandakaColors.Mint,
            spiralMetalDark = TxandakaColors.SpiralMetalDarkDark,
            spiralMetalMid = TxandakaColors.SpiralMetalMidDark,
            spiralMetalLight = TxandakaColors.SpiralMetalLightDark,
            spiralHole = TxandakaColors.SpiralHoleDark
        )
    } else {
        TxandakaExtraColors(
            darkTheme = false,
            header = TxandakaColors.Indigo,
            onHeader = Color.White,
            onHeaderMuted = TxandakaColors.Mint,
            monthOutline = TxandakaColors.Indigo,
            holiday = TxandakaColors.Holiday,
            noteDot = TxandakaColors.NoteAmber,
            contractBanner = TxandakaColors.Mint.copy(alpha = 0.45f),
            onContractBanner = TxandakaColors.Indigo,
            positive = TxandakaColors.MintDark,
            spiralMetalDark = TxandakaColors.SpiralMetalDarkLight,
            spiralMetalMid = TxandakaColors.SpiralMetalMidLight,
            spiralMetalLight = TxandakaColors.SpiralMetalLightLight,
            spiralHole = TxandakaColors.SpiralHoleLight
        )
    }

private val LightColors = lightColorScheme(
    primary = TxandakaColors.Indigo,
    onPrimary = Color.White,
    primaryContainer = TxandakaColors.IndigoTint,
    onPrimaryContainer = TxandakaColors.Indigo,
    secondary = TxandakaColors.MintDark,
    onSecondary = Color.White,
    secondaryContainer = TxandakaColors.Mint.copy(alpha = 0.45f),
    onSecondaryContainer = TxandakaColors.Indigo,
    tertiary = TxandakaColors.NoteAmber,
    background = TxandakaColors.BackgroundLight,
    onBackground = TxandakaColors.OnSurfaceLight,
    surface = TxandakaColors.SurfaceLight,
    onSurface = TxandakaColors.OnSurfaceLight,
    surfaceVariant = TxandakaColors.SurfaceVariantLight,
    onSurfaceVariant = TxandakaColors.OnSurfaceVariantLight,
    outline = TxandakaColors.OutlineLight,
    outlineVariant = TxandakaColors.OutlineLight,
    error = TxandakaColors.Holiday,
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = TxandakaColors.IndigoLight,
    onPrimary = TxandakaColors.IndigoDeep,
    primaryContainer = TxandakaColors.SurfaceVariantDark,
    onPrimaryContainer = TxandakaColors.IndigoTint,
    secondary = TxandakaColors.Mint,
    onSecondary = TxandakaColors.IndigoDeep,
    secondaryContainer = TxandakaColors.MintDark.copy(alpha = 0.35f),
    onSecondaryContainer = TxandakaColors.Mint,
    tertiary = TxandakaColors.NoteAmber,
    background = TxandakaColors.BackgroundDark,
    onBackground = TxandakaColors.OnSurfaceDark,
    surface = TxandakaColors.SurfaceDark,
    onSurface = TxandakaColors.OnSurfaceDark,
    surfaceVariant = TxandakaColors.SurfaceVariantDark,
    onSurfaceVariant = TxandakaColors.OnSurfaceVariantDark,
    outline = TxandakaColors.OutlineDark,
    outlineVariant = TxandakaColors.OutlineDark,
    error = TxandakaColors.HolidayDark,
    onError = Color(0xFF3B0A0A)
)

private val TxandakaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

/**
 * Tinte suave de un turno para el fondo de celda/chip.
 * En claro se aclara hacia blanco; en oscuro se mezcla con la
 * superficie oscura para que el color se siga reconociendo.
 */
fun shiftTint(color: Color, darkTheme: Boolean): Color =
    if (darkTheme) {
        lerp(TxandakaColors.SurfaceDark, color, 0.42f)
    } else {
        lerp(Color.White, color, 0.30f)
    }

/**
 * Color legible para la abreviatura sobre [shiftTint]:
 * el color del turno oscurecido en claro y aclarado en oscuro.
 */
fun shiftOnTint(color: Color, darkTheme: Boolean): Color =
    if (darkTheme) {
        lerp(color, Color.White, 0.45f)
    } else {
        lerp(color, Color.Black, 0.45f)
    }

/** Color de la barra lateral del turno, algo más vivo que el tinte. */
fun shiftBarColor(color: Color, darkTheme: Boolean): Color =
    if (darkTheme) {
        lerp(color, Color.White, 0.18f)
    } else {
        lerp(color, Color.Black, 0.12f)
    }

/** true si el esquema actual es oscuro (útil en capturas forzadas). */
@Composable
fun isTxandakaDarkTheme(): Boolean = LocalTxandakaColors.current.darkTheme

/** Texto legible sobre un color arbitrario elegido por el usuario. */
fun readableOn(color: Color): Color =
    if (color.luminance() > 0.45f) TxandakaColors.OnSurfaceLight else Color.White

@Composable
fun ShifterTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalTxandakaColors provides extraColors(darkTheme)) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            shapes = TxandakaShapes,
            content = content
        )
    }
}
