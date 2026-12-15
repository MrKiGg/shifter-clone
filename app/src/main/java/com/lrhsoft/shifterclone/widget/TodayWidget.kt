package com.lrhsoft.shifterclone.widget

import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.lrhsoft.shifterclone.MainActivity
import java.time.LocalDate
import java.time.format.TextStyle as DateTextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * Widget de hoy Txandaka (fase 2): cabecera índigo con acento menta,
 * chip en tinte del turno, nota de hoy y próximo turno de trabajo
 * («Mañana · M 07:00») con los datos ya cargados por centro.
 */
class TodayWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = WidgetDataLoader.load(context)
        val today = LocalDate.now()
        val shifts = snapshot.shiftsFor(today)
        val first = shifts.firstOrNull()
        val dayName = today.dayOfWeek
            .getDisplayName(DateTextStyle.FULL, Locale("es", "ES"))
            .replaceFirstChar { it.uppercase() }
        val monthName = today.month
            .getDisplayName(DateTextStyle.FULL, Locale("es", "ES"))

        val title = if (shifts.isEmpty()) {
            "Libre / sin turno"
        } else {
            shifts.joinToString(" · ") { it.name }
        }
        val schedule = shifts.mapNotNull { s ->
            if (s.startHour != null && s.endHour != null) {
                val sm = (s.startMinute ?: 0).toString().padStart(2, '0')
                val em = (s.endMinute ?: 0).toString().padStart(2, '0')
                "${s.startHour}:$sm–${s.endHour}:$em"
            } else null
        }.joinToString(" · ")

        val noteText = snapshot.noteFor(today)?.text?.trim().orEmpty()

        val next = snapshot.nextWorkShift(today)
        val nextLabel = next?.let { (date, shift) ->
            val days = ChronoUnit.DAYS.between(today, date)
            val whenLabel = when (days) {
                1L -> "Mañana"
                else -> {
                    val name = date.dayOfWeek
                        .getDisplayName(DateTextStyle.SHORT, Locale("es", "ES"))
                        .replaceFirstChar { it.uppercase() }
                    "$name ${date.dayOfMonth}/${date.monthValue} (en $days días)"
                }
            }
            val start = if (shift.startHour != null) {
                val sm = (shift.startMinute ?: 0).toString().padStart(2, '0')
                " ${shift.startHour}:$sm"
            } else ""
            "Próximo: $whenLabel · ${shift.abbreviation}$start"
        }

        provideContent {
            GlanceTheme {
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(WidgetColors.header)
                        .cornerRadius(16.dp)
                        .padding(14.dp)
                        .clickable(actionStartActivity<MainActivity>()),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = buildString {
                            append("$dayName, ${today.dayOfMonth} de $monthName")
                            if (snapshot.center.isNotBlank()) {
                                append(" · ${snapshot.center}")
                            }
                        },
                        style = TextStyle(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = WidgetColors.onHeaderMuted
                        )
                    )
                    Spacer(GlanceModifier.height(6.dp))
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (first != null) {
                            Box(
                                modifier = GlanceModifier
                                    .background(
                                        WidgetColors.shiftTint(first),
                                        cornerRadius = 12.dp
                                    )
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = shifts.joinToString("+") { it.abbreviation },
                                    style = TextStyle(
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = WidgetColors.shiftOnTint(first)
                                    )
                                )
                            }
                            Spacer(GlanceModifier.width(10.dp))
                        }
                        Column {
                            Text(
                                text = title,
                                style = TextStyle(
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = WidgetColors.onHeader
                                ),
                                maxLines = 1
                            )
                            if (schedule.isNotEmpty()) {
                                Text(
                                    text = schedule,
                                    style = TextStyle(
                                        fontSize = 13.sp,
                                        color = WidgetColors.onHeaderMuted
                                    )
                                )
                            }
                        }
                    }
                    if (noteText.isNotEmpty()) {
                        Spacer(GlanceModifier.height(6.dp))
                        Text(
                            text = "✎ $noteText",
                            style = TextStyle(
                                fontSize = 12.sp,
                                color = WidgetColors.onHeader
                            ),
                            maxLines = 1
                        )
                    }
                    if (nextLabel != null) {
                        Spacer(GlanceModifier.height(6.dp))
                        Text(
                            text = nextLabel,
                            style = TextStyle(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = WidgetColors.onHeaderMuted
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

class TodayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayWidget()
}
