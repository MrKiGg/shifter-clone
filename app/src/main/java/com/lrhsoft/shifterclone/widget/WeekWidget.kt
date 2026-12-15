package com.lrhsoft.shifterclone.widget

import android.content.Context
import androidx.compose.runtime.Composable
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
import androidx.glance.layout.defaultWeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.lrhsoft.shifterclone.MainActivity
import java.time.LocalDate
import java.time.format.TextStyle as DateTextStyle
import java.util.Locale

/**
 * Widget de semana Txandaka (fase 2): mismo lenguaje que el de mes,
 * con hoy en pastilla y punto de nota.
 */
class WeekWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = WidgetDataLoader.load(context)
        val today = LocalDate.now()
        val days = weekDaysAround(today)

        provideContent {
            GlanceTheme {
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(WidgetColors.background)
                        .cornerRadius(16.dp)
                        .padding(10.dp)
                        .clickable(actionStartActivity<MainActivity>())
                ) {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth().padding(bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Esta semana",
                            style = TextStyle(
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = WidgetColors.primary
                            ),
                            modifier = GlanceModifier.defaultWeight()
                        )
                        if (snapshot.center.isNotBlank()) {
                            Text(
                                text = snapshot.center,
                                style = TextStyle(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = WidgetColors.muted
                                )
                            )
                        }
                    }

                    Row(modifier = GlanceModifier.fillMaxWidth()) {
                        days.forEach { date ->
                            WeekDayCell(
                                date = date,
                                today = today,
                                snapshot = snapshot,
                                modifier = GlanceModifier.defaultWeight()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekDayCell(
    date: LocalDate,
    today: LocalDate,
    snapshot: WidgetSnapshot,
    modifier: GlanceModifier
) {
    val shifts = snapshot.shiftsFor(date)
    val first = shifts.firstOrNull()
    val isToday = date == today
    val hasNote = snapshot.noteFor(date) != null
    val dayLabel = date.dayOfWeek
        .getDisplayName(DateTextStyle.NARROW, Locale("es", "ES"))
        .uppercase(Locale("es", "ES"))
    val abbr = if (shifts.isEmpty()) "—" else shifts.joinToString("+") { it.abbreviation }
    val fg = if (first != null) WidgetColors.shiftOnTint(first) else WidgetColors.onSurface

    Column(
        modifier = modifier
            .padding(horizontal = 2.dp)
            .background(
                if (first != null) WidgetColors.shiftTint(first)
                else WidgetColors.surfaceVariant,
                cornerRadius = 12.dp
            )
            .padding(vertical = 8.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = dayLabel,
            style = TextStyle(
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = if (first != null) fg else WidgetColors.muted,
                textAlign = TextAlign.Center
            )
        )
        Spacer(GlanceModifier.height(2.dp))
        if (isToday) {
            Box(
                modifier = GlanceModifier
                    .background(WidgetColors.todayPill, cornerRadius = 999.dp)
                    .padding(horizontal = 7.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = date.dayOfMonth.toString(),
                    style = TextStyle(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = WidgetColors.onTodayPill,
                        textAlign = TextAlign.Center
                    )
                )
            }
        } else {
            Text(
                text = date.dayOfMonth.toString(),
                style = TextStyle(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = fg,
                    textAlign = TextAlign.Center
                )
            )
        }
        Spacer(GlanceModifier.height(2.dp))
        Text(
            text = if (hasNote) "$abbr •" else abbr,
            style = TextStyle(
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = fg,
                textAlign = TextAlign.Center
            ),
            maxLines = 1
        )
    }
}

class WeekWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WeekWidget()
}
