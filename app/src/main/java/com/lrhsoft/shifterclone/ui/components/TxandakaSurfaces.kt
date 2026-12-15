package com.lrhsoft.shifterclone.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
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
import com.lrhsoft.shifterclone.ui.theme.LocalTxandakaColors

/**
 * Superficies compartidas de la fase 2 visual: todas las hojas y
 * diálogos hablan el mismo lenguaje Txandaka (índigo/menta, esquinas
 * redondeadas, oscuro real vía tokens de Material3).
 */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TxandakaModalBottomSheet(
    onDismissRequest: () -> Unit,
    sheetState: SheetState,
    content: @Composable () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = MaterialTheme.colorScheme.outlineVariant
            )
        }
    ) {
        content()
    }
}

/** Cabecera de hoja: acento menta, título grande y cierre opcional. */
@Composable
fun TxandakaSheetHeader(
    title: String,
    subtitle: String? = null,
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val extra = LocalTxandakaColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(36.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(extra.onHeaderMuted)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (onClose != null) {
            IconButton(onClick = onClose) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Cerrar",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Tarjeta Txandaka: superficie, borde suave y esquinas de 16dp. */
@Composable
fun TxandakaCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        content()
    }
}

/** Pastilla pequeña (estado, centro, etc.) con tokens. */
@Composable
fun TxandakaPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(containerColor)
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = contentColor
        )
    }
}

/**
 * Campo de hora Material3: pastilla tocable con la hora en grande que
 * abre un TimePicker en diálogo (24 h). Sustituye a los campos de
 * texto H/M sin cambiar el dato guardado (hora/minuto como texto).
 * Si [allowClear], el diálogo permite dejar la hora vacía.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TxandakaTimeField(
    label: String,
    hour: String,
    minute: String,
    onTimeChange: (hour: String, minute: String) -> Unit,
    modifier: Modifier = Modifier,
    allowClear: Boolean = false,
    enabled: Boolean = true
) {
    var showPicker by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    val hasValue = hour.isNotBlank() || minute.isNotBlank()
    val display = if (hasValue) {
        val h = hour.toIntOrNull()?.coerceIn(0, 23) ?: 0
        val m = minute.toIntOrNull()?.coerceIn(0, 59) ?: 0
        "%d:%02d".format(h, m)
    } else {
        "--:--"
    }

    Column(modifier = modifier) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = scheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (hasValue) scheme.primaryContainer
                    else scheme.surfaceVariant.copy(alpha = 0.6f)
                )
                .border(
                    1.dp,
                    if (hasValue) scheme.primary.copy(alpha = 0.45f)
                    else scheme.outlineVariant,
                    RoundedCornerShape(12.dp)
                )
                .clickable(enabled = enabled) { showPicker = true }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = display,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = when {
                    !enabled -> scheme.onSurfaceVariant.copy(alpha = 0.5f)
                    hasValue -> scheme.onPrimaryContainer
                    else -> scheme.onSurfaceVariant
                }
            )
        }
    }

    if (showPicker) {
        val initialHour = hour.toIntOrNull()?.coerceIn(0, 23) ?: 7
        val initialMinute = minute.toIntOrNull()?.coerceIn(0, 59) ?: 0
        val state = rememberTimePickerState(
            initialHour = initialHour,
            initialMinute = initialMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showPicker = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = scheme.surface,
            titleContentColor = scheme.onSurface,
            title = { Text(label, fontWeight = FontWeight.Bold) },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TimePicker(state = state)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onTimeChange(
                        state.hour.toString(),
                        state.minute.toString().padStart(2, '0')
                    )
                    showPicker = false
                }) { Text("Aceptar") }
            },
            dismissButton = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (allowClear && hasValue) {
                        TextButton(onClick = {
                            onTimeChange("", "")
                            showPicker = false
                        }) { Text("Borrar") }
                    }
                    OutlinedButton(onClick = { showPicker = false }) {
                        Text("Cancelar")
                    }
                }
            }
        )
    }
}

/** Punto de nota ámbar, como en la celda del calendario. */
@Composable
fun TxandakaNoteDot(modifier: Modifier = Modifier) {
    val extra = LocalTxandakaColors.current
    Box(
        modifier = modifier
            .size(7.dp)
            .clip(CircleShape)
            .background(extra.noteDot)
    )
}
