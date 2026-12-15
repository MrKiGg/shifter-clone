package com.lrhsoft.shifterclone.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lrhsoft.shifterclone.model.DayNote
import com.lrhsoft.shifterclone.model.Shift
import com.lrhsoft.shifterclone.model.WorkContract
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import com.lrhsoft.shifterclone.ui.theme.LocalTxandakaColors
import com.lrhsoft.shifterclone.ui.theme.shiftTint
import com.lrhsoft.shifterclone.ui.theme.shiftOnTint

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayDetailSheet(
    date: LocalDate,
    shifts: List<Shift>,
    note: DayNote?,
    contracts: List<WorkContract> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (DayNote) -> Unit,
    onDelete: () -> Unit,
    onContractClick: (WorkContract) -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var text by remember { mutableStateOf(note?.text ?: "") }
    var alarmEnabled by remember { mutableStateOf(note?.hasAlarm == true) }
    var alarmHour by remember { mutableStateOf(note?.alarmHour?.toString() ?: "7") }
    var alarmMinute by remember { mutableStateOf(note?.alarmMinute?.toString()?.padStart(2, '0') ?: "00") }
    var dayBefore by remember { mutableStateOf(note?.alarmDayBefore ?: false) }

    val scheme = MaterialTheme.colorScheme
    val dark = LocalTxandakaColors.current.darkTheme
    val dayName = date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale("es", "ES")).replaceFirstChar { it.uppercase() }
    val monthName = date.month.getDisplayName(TextStyle.FULL, Locale("es", "ES"))

    TxandakaModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 32.dp).verticalScroll(rememberScrollState())
        ) {
            TxandakaSheetHeader(
                title = "$dayName, ${date.dayOfMonth} de $monthName",
                subtitle = if (shifts.isEmpty()) "Sin turno pintado" else null
            )

            if (shifts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    shifts.forEach { shift ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(shiftTint(shift.toComposeColor(), dark))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "${shift.abbreviation} · ${shift.name}",
                                color = shiftOnTint(shift.toComposeColor(), dark),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            if (contracts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                contracts.forEach { c ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(scheme.primaryContainer.copy(alpha = 0.65f))
                            .clickable {
                                onContractClick(c)
                                onDismiss()
                            }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Work, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(text = c.name, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = scheme.onPrimaryContainer)
                            Text(text = "${c.startDate} -> ${c.endDate ?: "abierto"}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (c.center.isNotBlank()) {
                                Text(text = c.center, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                text = "Pulsa para ver el rango en el calendario",
                                fontSize = 11.sp,
                                color = scheme.primary.copy(alpha = 0.85f),
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(16.dp))

            Text("Nota", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.fillMaxWidth().height(120.dp),
                placeholder = { Text("Escribe una nota o recordatorio...") },
                maxLines = 6
            )

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(scheme.primaryContainer.copy(alpha = 0.55f))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Default.Alarm, contentDescription = null, tint = scheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Alarma", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Spacer(modifier = Modifier.weight(1f))
                Switch(checked = alarmEnabled, onCheckedChange = { alarmEnabled = it })
            }

            if (alarmEnabled) {
                Spacer(modifier = Modifier.height(12.dp))
                TxandakaTimeField(
                    label = "Hora de la alarma",
                    hour = alarmHour,
                    minute = alarmMinute,
                    onTimeChange = { h, m -> alarmHour = h; alarmMinute = m },
                    modifier = Modifier.width(150.dp)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = dayBefore, onCheckedChange = { dayBefore = it })
                    Text("Avisar el dia anterior", fontSize = 13.sp)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = {
                    val h = alarmHour.toIntOrNull()?.coerceIn(0, 23)
                    val m = alarmMinute.toIntOrNull()?.coerceIn(0, 59)
                    onSave(
                        DayNote(
                            year = date.year, month = date.monthValue, day = date.dayOfMonth,
                            text = text.trim(),
                            alarmHour = if (alarmEnabled) h else null,
                            alarmMinute = if (alarmEnabled) m else null,
                            alarmDayBefore = dayBefore,
                            enabled = true
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Guardar") }

            if (note != null && (note.hasText || note.hasAlarm)) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(onClick = onDelete, modifier = Modifier.fillMaxWidth(), colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(contentColor = scheme.error)) {
                    Icon(Icons.Default.Delete, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Eliminar nota / alarma")
                }
            }
        }
    }
}
