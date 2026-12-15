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
import java.time.YearMonth
import java.time.format.TextStyle as DateTextStyle
import java.util.Locale

/**
 * Widget de mes Txandaka (fase 2): fondo de superficie según tema del
 * sistema, celdas en tinte de turno con abreviatura, hoy en pastilla
 * índigo/menta, días vecinos atenuados y punto ámbar si hay nota.
 * Datos del centro seleccionado, como en la fase P0.
 */
class MonthCalendarWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = WidgetDataLoader.load(context)
        val yearMonth = YearMonth.now()
        val today = LocalDate.now()
        val cells = monthCells(yearMonth)
        val monthName = yearMonth.month
            .getDisplayName(DateTextStyle.FULL, Locale("es", "ES"))
            .replaceFirstChar { it.uppercase() }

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
                        modifier = GlanceModifier.fillMaxWidth().padding(bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$monthName ${yearMonth.year}",
                            style = TextStyle(
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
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
                        listOf("L", "M", "X", "J", "V", "S", "D").forEach { d ->
                            Text(
                                text = d,
                                style = TextStyle(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    color = WidgetColors.muted
                                ),
                                modifier = GlanceModifier.defaultWeight()
                            )
                        }
                    }

                    Spacer(GlanceModifier.height(4.dp))

                    cells.chunked(7).forEach { week ->
                        Row(modifier = GlanceModifier.fillMaxWidth()) {
                            week.forEach { date ->
                                MonthDayCell(
                                    date = date,
                                    currentMonth = yearMonth,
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
}

@Composable
private fun MonthDayCell(
    date: LocalDate?,
    currentMonth: YearMonth,
    today: LocalDate,
    snapshot: WidgetSnapshot,
    modifier: GlanceModifier
) {
    if (date == null) {
        Spacer(modifier = modifier.height(34.dp))
        return
    }
    val inMonth = YearMonth.from(date) == currentMonth
    val shifts = if (inMonth) snapshot.shiftsFor(date) else emptyList()
    val first = shifts.firstOrNull()
    val isToday = date == today && inMonth
    val hasNote = inMonth && snapshot.noteFor(date) != null
    val abbr = shifts.joinToString("+") { it.abbreviation }

    Column(
        modifier = modifier
            .padding(1.dp)
            .background(
                when {
                    first != null -> WidgetColors.shiftTint(first)
                    inMonth -> WidgetColors.surfaceVariant
                    else -> WidgetColors.background
                },
                cornerRadius = 8.dp
            )
            .padding(vertical = 3.dp, horizontal = 1.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (isToday) {
            Box(
                modifier = GlanceModifier
                    .background(WidgetColors.todayPill, cornerRadius = 999.dp)
                    .padding(horizontal = 6.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = date.dayOfMonth.toString(),
                    style = TextStyle(
                        fontSize = 11.sp,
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
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = when {
                        !inMonth -> WidgetColors.muted
                        first != null -> WidgetColors.shiftOnTint(first)
                        else -> WidgetColors.onSurface
                    },
                    textAlign = TextAlign.Center
                )
            )
        }
        Text(
            text = when {
                abbr.isNotEmpty() && hasNote -> "$abbr •"
                abbr.isNotEmpty() -> abbr
                hasNote -> "•"
                else -> " "
            },
            style = TextStyle(
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = when {
                    first != null -> WidgetColors.shiftOnTint(first)
                    else -> WidgetColors.note
                },
                textAlign = TextAlign.Center
            ),
            maxLines = 1
        )
    }
}

class MonthCalendarWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MonthCalendarWidget()
}
