package com.lrhsoft.shifterclone.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lrhsoft.shifterclone.model.Shift
import com.lrhsoft.shifterclone.ui.theme.LocalTxandakaColors
import com.lrhsoft.shifterclone.ui.theme.shiftTint
import com.lrhsoft.shifterclone.ui.theme.shiftOnTint
import com.lrhsoft.shifterclone.ui.theme.shiftBarColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShiftsManagerScreen(
    shifts: List<Shift>,
    onDismiss: () -> Unit,
    onEdit: (Shift) -> Unit,
    onDuplicate: (Shift) -> Unit,
    onDelete: (Shift) -> Unit,
    onCreate: () -> Unit
 ) {
    val scheme = MaterialTheme.colorScheme
    val extra = LocalTxandakaColors.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = scheme.background,
            contentColor = scheme.onBackground,
            topBar = {
                TopAppBar(
                    title = {
                        Text("Turnos", fontWeight = FontWeight.Bold, color = extra.onHeader)
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Cerrar")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = extra.header,
                        titleContentColor = extra.onHeader,
                        navigationIconContentColor = extra.onHeader
                    )
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = onCreate,
                    containerColor = extra.header,
                    contentColor = extra.onHeader
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Nuevo turno", tint = extra.onHeader)
                }
            }
        ) { padding ->
            if (shifts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "No hay turnos. Pulsa + para crear uno.",
                        color = scheme.onSurfaceVariant,
                        fontSize = 15.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(shifts, key = { it.id }) { shift ->
                        ShiftManagerRow(
                            shift = shift,
                            onEdit = { onEdit(shift) },
                            onDuplicate = { onDuplicate(shift) },
                            onDelete = { onDelete(shift) }
                        )
                    }
                    item { Spacer(Modifier.height(72.dp)) }
                }
            }
        }
    }
}

@Composable
private fun ShiftManagerRow(
    shift: Shift,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val dark = LocalTxandakaColors.current.darkTheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(scheme.surface)
            .border(1.dp, scheme.outlineVariant, RoundedCornerShape(16.dp))
            .clickable(onClick = onEdit)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(shiftTint(shift.toComposeColor(), dark))
                .border(1.dp, shiftBarColor(shift.toComposeColor(), dark), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = shift.abbreviation,
                color = shiftOnTint(shift.toComposeColor(), dark),
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = shift.name,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp
            )
            val schedule = buildString {
                if (shift.startHour != null && shift.endHour != null) {
                    val sm = (shift.startMinute ?: 0).toString().padStart(2, '0')
                    val em = (shift.endMinute ?: 0).toString().padStart(2, '0')
                    append("${shift.startHour}:$sm – ${shift.endHour}:$em")
                }
                if (shift.isRest) {
                    if (isNotEmpty()) append(" · ")
                    append("Descanso")
                }
                if (shift.hourlyRate != null) {
                    if (isNotEmpty()) append(" · ")
                    append("${shift.hourlyRate} €/h")
                }
            }
            if (schedule.isNotEmpty()) {
                Text(text = schedule, fontSize = 12.sp, color = scheme.onSurfaceVariant)
            }
        }

        IconButton(onClick = onEdit) {
            Icon(Icons.Default.Edit, contentDescription = "Editar", tint = scheme.onSurfaceVariant)
        }
        IconButton(onClick = onDuplicate) {
            Icon(Icons.Default.ContentCopy, contentDescription = "Duplicar", tint = scheme.onSurfaceVariant)
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Default.Delete, contentDescription = "Borrar", tint = scheme.error)
        }
    }
}
