package com.lrhsoft.shifterclone.widget

import androidx.compose.ui.graphics.Color
import androidx.glance.color.ColorProvider
import androidx.glance.unit.ColorProvider as GlanceColorProvider
import com.lrhsoft.shifterclone.model.Shift
import com.lrhsoft.shifterclone.ui.theme.TxandakaColors
import com.lrhsoft.shifterclone.ui.theme.shiftTint as themeShiftTint
import com.lrhsoft.shifterclone.ui.theme.shiftOnTint as themeShiftOnTint
import com.lrhsoft.shifterclone.ui.theme.shiftBarColor as themeShiftBarColor

/**
 * Colores de widget Txandaka (fase 2 visual). Todo va como
 * ColorProvider(day, night) de Glance para seguir el tema del
 * sistema, con los tokens de Theme.kt y los mismos helpers que la
 * celda del calendario (shiftTint/shiftOnTint/shiftBarColor).
 */
object WidgetColors {
    val background = ColorProvider(
        day = TxandakaColors.SurfaceLight,
        night = TxandakaColors.SurfaceDark
    )
    val onSurface = ColorProvider(
        day = TxandakaColors.OnSurfaceLight,
        night = TxandakaColors.OnSurfaceDark
    )
    val muted = ColorProvider(
        day = TxandakaColors.OnSurfaceVariantLight,
        night = TxandakaColors.OnSurfaceVariantDark
    )
    val primary = ColorProvider(
        day = TxandakaColors.Indigo,
        night = TxandakaColors.IndigoLight
    )
    val header = ColorProvider(
        day = TxandakaColors.Indigo,
        night = TxandakaColors.IndigoDeep
    )
    val onHeader = ColorProvider(day = Color.White, night = Color.White)
    val onHeaderMuted = ColorProvider(
        day = TxandakaColors.Mint,
        night = TxandakaColors.Mint
    )
    val surfaceVariant = ColorProvider(
        day = TxandakaColors.SurfaceVariantLight,
        night = TxandakaColors.SurfaceVariantDark
    )
    val outline = ColorProvider(
        day = TxandakaColors.OutlineLight,
        night = TxandakaColors.OutlineDark
    )
    val note = ColorProvider(
        day = TxandakaColors.NoteAmber,
        night = TxandakaColors.NoteAmber
    )

    /** Pastilla de hoy: índigo en claro, menta en oscuro. */
    val todayPill = ColorProvider(
        day = TxandakaColors.Indigo,
        night = TxandakaColors.Mint
    )
    val onTodayPill = ColorProvider(
        day = Color.White,
        night = TxandakaColors.IndigoDeep
    )

    fun shiftTint(shift: Shift): GlanceColorProvider = ColorProvider(
        day = themeShiftTint(Color(shift.color), darkTheme = false),
        night = themeShiftTint(Color(shift.color), darkTheme = true)
    )

    fun shiftOnTint(shift: Shift): GlanceColorProvider = ColorProvider(
        day = themeShiftOnTint(Color(shift.color), darkTheme = false),
        night = themeShiftOnTint(Color(shift.color), darkTheme = true)
    )

    fun shiftBar(shift: Shift): GlanceColorProvider = ColorProvider(
        day = themeShiftBarColor(Color(shift.color), darkTheme = false),
        night = themeShiftBarColor(Color(shift.color), darkTheme = true)
    )
}
