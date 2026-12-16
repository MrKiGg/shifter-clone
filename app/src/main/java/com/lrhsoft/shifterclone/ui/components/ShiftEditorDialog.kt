package com.lrhsoft.shifterclone.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lrhsoft.shifterclone.model.Shift
import com.lrhsoft.shifterclone.ui.theme.TxandakaColors
import com.lrhsoft.shifterclone.ui.theme.readableOn
import java.util.UUID
import kotlin.math.roundToInt
import com.lrhsoft.shifterclone.ui.theme.LocalTxandakaColors

private val PRESET_COLORS = listOf(
    0xFF4CAF50, 0xFFFF9800, 0xFF3F51B5, 0xFF9E9E9E, 0xFF00BCD4,
    0xFFE91E63, 0xFF9C27B0, 0xFFF44336, 0xFF795548, 0xFF607D8B,
    0xFF8BC34A, 0xFFFFEB3B, 0xFF2196F3, 0xFFFF5722, 0xFF000000, 0xFFFFFFFF
)

/**
 * Estado del editor de turno (fase 2 visual). Mismos campos y misma
 * lógica de guardado que antes; solo cambia la presentación: vista
 * previa con la celda real del calendario, chips de color con anillo
 * y selectores de hora Material3.
 */
internal class ShiftEditorState(shift: Shift?) {
    var name by mutableStateOf(shift?.name ?: "")
    var abbreviation by mutableStateOf(shift?.abbreviation ?: "")
    var color by mutableLongStateOf(shift?.color ?: 0xFF4CAF50)
    var textColor by mutableLongStateOf(shift?.textColor ?: 0xFFFFFFFF)
    var startHour by mutableStateOf(shift?.startHour?.toString() ?: "")
    var startMinute by mutableStateOf(shift?.startMinute?.toString()?.padStart(2, '0') ?: "")
    var endHour by mutableStateOf(shift?.endHour?.toString() ?: "")
    var endMinute by mutableStateOf(shift?.endMinute?.toString()?.padStart(2, '0') ?: "")
    var isRest by mutableStateOf(shift?.isRest ?: false)
    var hourlyRate by mutableStateOf(
        shift?.hourlyRate?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: ""
    )
    var autoAlarm by mutableStateOf(shift?.autoAlarm ?: false)
    var alarmHour by mutableStateOf(shift?.alarmHour?.toString() ?: "6")
    var alarmMinute by mutableStateOf(shift?.alarmMinute?.toString()?.padStart(2, '0') ?: "30")
    var alarmDayBefore by mutableStateOf(shift?.alarmDayBefore ?: false)
    var alarmToastEnabled by mutableStateOf(shift?.alarmToastEnabled ?: false)

    val alarmTimeValid: Boolean
        get() = alarmHour.toIntOrNull() in 0..23 && alarmMinute.toIntOrNull() in 0..59
    val isValid: Boolean
        get() = name.isNotBlank() && abbreviation.isNotBlank() &&
            (!autoAlarm || isRest || alarmTimeValid)

    fun toShift(original: Shift?): Shift = Shift(
        id = original?.id ?: UUID.randomUUID().toString(),
        name = name.trim(),
        abbreviation = abbreviation.trim().uppercase(),
        color = color,
        textColor = textColor,
        startHour = startHour.toIntOrNull()?.coerceIn(0, 23),
        startMinute = startMinute.toIntOrNull()?.coerceIn(0, 59),
        endHour = endHour.toIntOrNull()?.coerceIn(0, 23),
        endMinute = endMinute.toIntOrNull()?.coerceIn(0, 59),
        isRest = isRest,
        hourlyRate = if (isRest) null else hourlyRate.toDoubleOrNull(),
        autoAlarm = autoAlarm && !isRest,
        alarmHour = if (autoAlarm && !isRest) alarmHour.toIntOrNull()?.coerceIn(0, 23) else original?.alarmHour,
        alarmMinute = if (autoAlarm && !isRest) alarmMinute.toIntOrNull()?.coerceIn(0, 59) else original?.alarmMinute,
        alarmDayBefore = alarmDayBefore,
        // Se conserva aunque la alarma esté apagada: al reactivarla,
        // la opción sigue como la dejó el usuario.
        alarmToastEnabled = alarmToastEnabled
    )

    /** Turno tal como se verá pintado en el calendario. */
    fun previewShift(): Shift = Shift(
        id = "preview",
        name = name.ifBlank { "Turno" },
        abbreviation = abbreviation.ifBlank { "?" },
        color = color,
        textColor = textColor,
        startHour = startHour.toIntOrNull(),
        startMinute = startMinute.toIntOrNull(),
        endHour = endHour.toIntOrNull(),
        endMinute = endMinute.toIntOrNull(),
        isRest = isRest,
        autoAlarm = autoAlarm && !isRest
    )
}

@Composable
fun ShiftEditorDialog(
    shift: Shift?,
    onDismiss: () -> Unit,
    onSave: (Shift) -> Unit,
    onDelete: ((Shift) -> Unit)? = null
) {
    val isEdit = shift != null
    val state = remember { ShiftEditorState(shift) }

    AlertDialog(
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isEdit) "Editar turno" else "Nuevo turno",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                ShiftEditorForm(state = state)
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(state.toShift(shift)) },
                enabled = state.isValid
            ) {
                Text(if (isEdit) "Guardar" else "Crear")
            }
        },
        dismissButton = {
            Row {
                if (isEdit && onDelete != null) {
                    TextButton(
                        onClick = { onDelete(shift!!) },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text("Eliminar")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }
                OutlinedButton(onClick = onDismiss) {
                    Text("Cancelar")
                }
            }
        }
    )
}

/** Formulario del editor, reutilizable en las capturas de CI. */
@Composable
internal fun ShiftEditorForm(state: ShiftEditorState) {
    val scheme = MaterialTheme.colorScheme
    var showBgColorPicker by remember { mutableStateOf(false) }
    var showTextColorPicker by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ShiftPreview(state = state)

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            OutlinedTextField(
                value = state.name,
                onValueChange = { state.name = it },
                label = { Text("Nombre") },
                singleLine = true,
                modifier = Modifier.weight(1.6f)
            )
            OutlinedTextField(
                value = state.abbreviation,
                onValueChange = { if (it.length <= 3) state.abbreviation = it.uppercase() },
                label = { Text("Abrev. (máx 3)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        Text("Color del turno", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = scheme.primary)
        ColorPickerRow(
            colors = PRESET_COLORS,
            selected = state.color,
            onSelect = { state.color = it },
            onCustomClick = { showBgColorPicker = true }
        )

        Text("Color del texto", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = scheme.primary)
        ColorPickerRow(
            colors = listOf(0xFFFFFFFF, 0xFF000000, 0xFFFFEB3B, 0xFFE91E63),
            selected = state.textColor,
            onSelect = { state.textColor = it },
            onCustomClick = { showTextColorPicker = true }
        )

        Text("Horario (opcional)", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = scheme.primary)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TxandakaTimeField(
                label = "Inicio",
                hour = state.startHour,
                minute = state.startMinute,
                onTimeChange = { h, m -> state.startHour = h; state.startMinute = m },
                modifier = Modifier.weight(1f),
                allowClear = true
            )
            Text(
                "→",
                fontWeight = FontWeight.Bold,
                color = scheme.primary,
                modifier = Modifier.padding(top = 18.dp)
            )
            TxandakaTimeField(
                label = "Fin",
                hour = state.endHour,
                minute = state.endMinute,
                onTimeChange = { h, m -> state.endHour = h; state.endMinute = m },
                modifier = Modifier.weight(1f),
                allowClear = true
            )
        }

        OutlinedTextField(
            value = state.hourlyRate,
            onValueChange = {
                state.hourlyRate = it.filter { c -> c.isDigit() || c == '.' || c == ',' }
                    .replace(',', '.')
            },
            label = { Text("Tarifa €/hora (opcional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            enabled = !state.isRest
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(scheme.surfaceVariant.copy(alpha = 0.55f))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Checkbox(
                checked = state.isRest,
                onCheckedChange = { state.isRest = it }
            )
            Text("Es día de descanso / libre")
        }

        // Alarma automática: al pintar este turno se programa sola.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(scheme.primaryContainer.copy(alpha = 0.7f))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Alarma automática",
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onPrimaryContainer
                    )
                    Text(
                        "Suena al pintar este turno en el calendario",
                        fontSize = 12.sp,
                        color = scheme.onPrimaryContainer.copy(alpha = 0.75f)
                    )
                }
                Switch(
                    checked = state.autoAlarm && !state.isRest,
                    onCheckedChange = { state.autoAlarm = it },
                    enabled = !state.isRest
                )
            }
            if (state.autoAlarm && !state.isRest) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TxandakaTimeField(
                        label = "Hora de la alarma",
                        hour = state.alarmHour,
                        minute = state.alarmMinute,
                        onTimeChange = { h, m -> state.alarmHour = h; state.alarmMinute = m },
                        modifier = Modifier.width(150.dp)
                    )
                    Checkbox(
                        checked = state.alarmDayBefore,
                        onCheckedChange = { state.alarmDayBefore = it }
                    )
                    Text(
                        "Día anterior",
                        fontSize = 14.sp,
                        color = scheme.onPrimaryContainer
                    )
                }
                if (!state.alarmTimeValid) {
                    Text(
                        "Pon una hora válida (0-23 : 00-59)",
                        fontSize = 12.sp,
                        color = scheme.error
                    )
                }
                // Aviso al pintar: apagado por defecto, la alarma se
                // programa igual pero sin mensaje.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Avisar al pintar",
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onPrimaryContainer
                        )
                        Text(
                            "Muestra un mensaje con el día y la hora de la alarma al pintar este turno",
                            fontSize = 12.sp,
                            color = scheme.onPrimaryContainer.copy(alpha = 0.75f)
                        )
                    }
                    Switch(
                        checked = state.alarmToastEnabled,
                        onCheckedChange = { state.alarmToastEnabled = it }
                    )
                }
            }
        }
    }

    if (showBgColorPicker) {
        RgbColorPickerDialog(
            initialColor = state.color,
            title = "Color del turno",
            onDismiss = { showBgColorPicker = false },
            onConfirm = {
                state.color = it
                showBgColorPicker = false
            }
        )
    }

    if (showTextColorPicker) {
        RgbColorPickerDialog(
            initialColor = state.textColor,
            title = "Color del texto",
            onDismiss = { showTextColorPicker = false },
            onConfirm = {
                state.textColor = it
                showTextColorPicker = false
            }
        )
    }
}

/**
 * Vista previa en vivo: la celda real del calendario (tinte, barra,
 * abreviatura, anillo de hoy y alarma) con los valores del formulario.
 */
@Composable
private fun ShiftPreview(state: ShiftEditorState) {
    val scheme = MaterialTheme.colorScheme
    val preview = state.previewShift()
    val schedule = if (preview.startHour != null && preview.endHour != null) {
        val sm = (preview.startMinute ?: 0).toString().padStart(2, '0')
        val em = (preview.endMinute ?: 0).toString().padStart(2, '0')
        "${preview.startHour}:$sm–${preview.endHour}:$em"
    } else {
        "Sin horario"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(scheme.surfaceVariant.copy(alpha = 0.5f))
            .border(1.dp, scheme.outlineVariant, RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(modifier = Modifier.size(84.dp)) {
            CalendarDayCell(
                dayNumber = 14,
                isToday = true,
                isCurrentMonth = true,
                hasAlarm = state.autoAlarm && !state.isRest,
                shifts = listOf(preview),
                onClick = {}
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = state.name.ifBlank { "Nuevo turno" },
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface
            )
            Text(
                text = schedule,
                fontSize = 14.sp,
                color = scheme.onSurfaceVariant
            )
            Text(
                text = when {
                    state.isRest -> "Día de descanso / libre"
                    state.autoAlarm -> {
                        val m = state.alarmMinute.padStart(2, '0')
                        "Alarma ${state.alarmHour}:$m" +
                            if (state.alarmDayBefore) " (día anterior)" else ""
                    }
                    else -> "Sin alarma automática"
                },
                fontSize = 13.sp,
                color = scheme.primary,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "Así se verá en el calendario",
                fontSize = 11.sp,
                color = scheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorPickerRow(
    colors: List<Long>,
    selected: Long,
    onSelect: (Long) -> Unit,
    onCustomClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val extra = LocalTxandakaColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            colors.forEach { c ->
                val isSelected = c == selected
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(c))
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) extra.monthOutline else scheme.outlineVariant,
                            shape = CircleShape
                        )
                        .clickable { onSelect(c) },
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = "Seleccionado",
                            tint = readableOn(Color(c)),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color(selected))
                    .border(2.dp, extra.monthOutline, CircleShape)
            )
            OutlinedButton(onClick = onCustomClick) {
                Text("Personalizado…")
            }
            Text(
                text = "#${selected.toString(16).uppercase().padStart(8, '0').takeLast(6)}",
                fontSize = 12.sp,
                color = scheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun RgbColorPickerDialog(
    initialColor: Long,
    title: String,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val init = Color(initialColor)
    val (ih, isat, iv) = rgbToHsv(init.red, init.green, init.blue)

    var hue by remember { mutableFloatStateOf(ih) }
    var saturation by remember { mutableFloatStateOf(isat) }
    var value by remember { mutableFloatStateOf(iv) }

    val current = hsvToColor(hue, saturation, value)
    val argb = (0xFF000000L or (current.toArgb().toLong() and 0xFFFFFFL))

    val r = (current.red * 255).roundToInt()
    val g = (current.green * 255).roundToInt()
    val b = (current.blue * 255).roundToInt()

    AlertDialog(
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(current)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "#${argb.toString(16).uppercase().padStart(8, '0').takeLast(6)}  ·  RGB($r, $g, $b)",
                        color = readableOn(current),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                }

                Text("Matiz (ruleta)", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                HueBar(
                    hue = hue,
                    onHueChange = { hue = it }
                )

                Text("Saturación", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                Slider(
                    value = saturation,
                    onValueChange = { saturation = it },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = current,
                        activeTrackColor = current
                    )
                )

                Text("Brillo", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                Slider(
                    value = value,
                    onValueChange = { value = it },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = current,
                        activeTrackColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )

                Text("RGB", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                RgbSlider("R", r, MaterialTheme.colorScheme.error) { nr ->
                    val (nh, ns, nv) = rgbToHsv(nr / 255f, g / 255f, b / 255f)
                    hue = nh; saturation = ns; value = nv
                }
                RgbSlider("G", g, LocalTxandakaColors.current.positive) { ng ->
                    val (nh, ns, nv) = rgbToHsv(r / 255f, ng / 255f, b / 255f)
                    hue = nh; saturation = ns; value = nv
                }
                RgbSlider("B", b, MaterialTheme.colorScheme.primary) { nb ->
                    val (nh, ns, nv) = rgbToHsv(r / 255f, g / 255f, nb / 255f)
                    hue = nh; saturation = ns; value = nv
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(argb) }) {
                Text("Usar color")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
private fun RgbSlider(
    label: String,
    value: Int,
    tint: Color,
    onChange: (Int) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(label, modifier = Modifier.width(20.dp), fontWeight = FontWeight.Bold)
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.roundToInt().coerceIn(0, 255)) },
            valueRange = 0f..255f,
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(
                thumbColor = tint,
                activeTrackColor = tint
            )
        )
        Text(
            text = value.toString().padStart(3, ' '),
            modifier = Modifier.width(36.dp),
            fontSize = 13.sp
        )
    }
}

@Composable
private fun HueBar(
    hue: Float,
    onHueChange: (Float) -> Unit
) {
    val spectrum = remember {
        listOf(
            Color.Red, Color.Yellow, Color.Green,
            Color.Cyan, Color.Blue, Color.Magenta, Color.Red
        )
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(36.dp)
            .clip(RoundedCornerShape(8.dp))
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val h = (offset.x / size.width).coerceIn(0f, 1f) * 360f
                    onHueChange(h)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val h = (change.position.x / size.width).coerceIn(0f, 1f) * 360f
                    onHueChange(h)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(36.dp)) {
            drawRect(brush = Brush.horizontalGradient(spectrum))
            val x = (hue / 360f) * size.width
            drawCircle(
                color = Color.White,
                radius = 10.dp.toPx(),
                center = Offset(x, size.height / 2f)
            )
            drawCircle(
                color = TxandakaColors.Indigo,
                radius = 10.dp.toPx(),
                center = Offset(x, size.height / 2f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
            )
            drawCircle(
                color = hsvToColor(hue, 1f, 1f),
                radius = 6.dp.toPx(),
                center = Offset(x, size.height / 2f)
            )
        }
    }
}

private fun hsvToColor(h: Float, s: Float, v: Float): Color {
    val hue = ((h % 360f) + 360f) % 360f
    val c = v * s
    val x = c * (1f - kotlin.math.abs((hue / 60f) % 2f - 1f))
    val m = v - c
    val (rp, gp, bp) = when {
        hue < 60f -> Triple(c, x, 0f)
        hue < 120f -> Triple(x, c, 0f)
        hue < 180f -> Triple(0f, c, x)
        hue < 240f -> Triple(0f, x, c)
        hue < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return Color(red = rp + m, green = gp + m, blue = bp + m)
}

private fun rgbToHsv(r: Float, g: Float, b: Float): Triple<Float, Float, Float> {
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val delta = max - min
    val h = when {
        delta == 0f -> 0f
        max == r -> 60f * (((g - b) / delta) % 6f)
        max == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }.let { if (it < 0f) it + 360f else it }
    val s = if (max == 0f) 0f else delta / max
    return Triple(h, s, max)
}
