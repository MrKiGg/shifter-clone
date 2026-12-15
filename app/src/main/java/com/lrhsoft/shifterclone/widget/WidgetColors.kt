package com.lrhsoft.shifterclone.widget

import androidx.compose.ui.graphics.Color
import androidx.glance.unit.ColorProvider
import com.lrhsoft.shifterclone.R
import com.lrhsoft.shifterclone.model.Shift
import com.lrhsoft.shifterclone.ui.theme.TxandakaColors
import com.lrhsoft.shifterclone.ui.theme.shiftTint as themeShiftTint
import com.lrhsoft.shifterclone.ui.theme.shiftOnTint as themeShiftOnTint
import com.lrhsoft.shifterclone.ui.theme.shiftBarColor as themeShiftBarColor

/**
 * Colores de widget Txandaka (fase 2 visual). La base sale de
 * recursos day/night (values/colors.xml y values-night/colors.xml)
 * para seguir el tema del sistema; los tintes de turno usan
 * ColorProvider(day, night) con los mismos helpers que la celda
 * del calendario (shiftTint/shiftOnTint/shiftBarColor).
 */
object WidgetColors {
    val background = ColorProvider(R.color.widget_bg)
    val onSurface = ColorProvider(R.color.widget_on_surface)
    val muted = ColorProvider(R.color.widget_muted)
    val primary = ColorProvider(R.color.widget_primary)
    val header = ColorProvider(R.color.widget_header)
    val onHeader = ColorProvider(R.color.widget_on_header)
    val onHeaderMuted = ColorProvider(R.color.widget_on_header_muted)
    val surfaceVariant = ColorProvider(R.color.widget_surface_variant)
    val outline = ColorProvider(R.color.widget_outline)
    val note = ColorProvider(R.color.widget_note)

    /** Pastilla de hoy: índigo en claro, menta en oscuro. */
    val todayPill = ColorProvider(
        day = TxandakaColors.Indigo,
        night = TxandakaColors.Mint
    )
    val onTodayPill = ColorProvider(
        day = Color.White,
        night = TxandakaColors.IndigoDeep
    )

    fun shiftTint(shift: Shift): ColorProvider = ColorProvider(
        day = themeShiftTint(Color(shift.color), darkTheme = false),
        night = themeShiftTint(Color(shift.color), darkTheme = true)
    )

    fun shiftOnTint(shift: Shift): ColorProvider = ColorProvider(
        day = themeShiftOnTint(Color(shift.color), darkTheme = false),
        night = themeShiftOnTint(Color(shift.color), darkTheme = true)
    )

    fun shiftBar(shift: Shift): ColorProvider = ColorProvider(
        day = themeShiftBarColor(Color(shift.color), darkTheme = false),
        night = themeShiftBarColor(Color(shift.color), darkTheme = true)
    )
}
