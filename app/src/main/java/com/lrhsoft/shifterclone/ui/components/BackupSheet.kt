package com.lrhsoft.shifterclone.ui.components

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lrhsoft.shifterclone.data.BackupLogic

/**
 * Hoja de copia de seguridad (opción A): exportar, importar con vista
 * previa y restaurar la copia previa automática. El contenido es
 * stateless para poder capturarlo en CI con datos deterministas.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupSheet(
    currentCounts: BackupLogic.Counts?,
    previousBackupLabel: String?,
    statusMessage: String?,
    errorMessage: String?,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onRestorePrevious: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    TxandakaModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        BackupSheetContent(
            currentCounts = currentCounts,
            previousBackupLabel = previousBackupLabel,
            statusMessage = statusMessage,
            errorMessage = errorMessage,
            onExport = onExport,
            onImport = onImport,
            onRestorePrevious = onRestorePrevious,
            onClose = onDismiss
        )
    }
}

@Composable
fun BackupSheetContent(
    currentCounts: BackupLogic.Counts?,
    previousBackupLabel: String?,
    statusMessage: String?,
    errorMessage: String?,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onRestorePrevious: () -> Unit,
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 32.dp)
            .verticalScroll(rememberScrollState())
    ) {
        TxandakaSheetHeader(
            title = "Copia de seguridad",
            subtitle = "Todos tus datos en un fichero JSON",
            onClose = onClose
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = "La copia guarda turnos, días pintados de todos los centros, " +
                "notas, perfil, contratos y patrones. Guárdala donde quieras " +
                "(Drive, correo…) y podrás restaurarla en este móvil o en otro.",
            fontSize = 13.sp,
            color = scheme.onSurfaceVariant
        )
        if (currentCounts != null) {
            Spacer(Modifier.height(12.dp))
            TxandakaCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Ahora mismo tienes",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = scheme.onSurface
                    )
                    Spacer(Modifier.height(6.dp))
                    CountsLines(counts = currentCounts)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        BackupActionButton(
            icon = Icons.Default.Upload,
            title = "Exportar copia",
            subtitle = "Crea txandaka-backup con la fecha de hoy y compártelo",
            primary = true,
            onClick = onExport
        )
        Spacer(Modifier.height(10.dp))
        BackupActionButton(
            icon = Icons.Default.Download,
            title = "Importar copia",
            subtitle = "Elige un fichero; verás qué trae antes de confirmar",
            primary = false,
            onClick = onImport
        )
        if (previousBackupLabel != null) {
            Spacer(Modifier.height(10.dp))
            BackupActionButton(
                icon = Icons.Default.History,
                title = "Restaurar copia previa",
                subtitle = "Lo que tenías antes de la última importación · $previousBackupLabel",
                primary = false,
                onClick = onRestorePrevious
            )
        }
        if (errorMessage != null) {
            Spacer(Modifier.height(14.dp))
            MessageCard(text = errorMessage, isError = true)
        }
        if (statusMessage != null) {
            Spacer(Modifier.height(14.dp))
            MessageCard(text = statusMessage, isError = false)
        }
    }
}

/**
 * Vista previa de importación: lo que entra frente a lo actual, con el
 * aviso de sustitución completa. Stateless para capturas de CI.
 */
@Composable
fun BackupPreviewContent(
    exportedAtLabel: String,
    incoming: BackupLogic.Counts,
    current: BackupLogic.Counts,
    isPreviousRestore: Boolean,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = if (isPreviousRestore) {
                "Restaurar la copia previa"
            } else {
                "Importar esta copia"
            },
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = scheme.onSurface
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Copia del $exportedAtLabel. Sustituirá todos los datos " +
                "actuales; antes de hacerlo, Txandaka guarda una copia " +
                "automática de lo que tienes ahora por si te equivocas.",
            fontSize = 13.sp,
            color = scheme.onSurfaceVariant
        )
        Spacer(Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Entra",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = scheme.primary
                )
                Spacer(Modifier.height(6.dp))
                CountsLines(counts = incoming)
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Ahora tienes",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = scheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                CountsLines(counts = current)
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                Text("Cancelar")
            }
            Spacer(Modifier.width(10.dp))
            Button(onClick = onConfirm, modifier = Modifier.weight(1f)) {
                Text(if (isPreviousRestore) "Restaurar" else "Importar")
            }
        }
    }
}

@Composable
private fun CountsLines(counts: BackupLogic.Counts) {
    val scheme = MaterialTheme.colorScheme
    val lines = mutableListOf<String>()
    lines += "${counts.shifts} turnos"
    if (counts.paintedDaysByCenter.isEmpty()) {
        lines += "0 días pintados"
    } else {
        counts.paintedDaysByCenter.entries
            .sortedByDescending { it.value }
            .forEach { (center, days) -> lines += "$days días en $center" }
    }
    lines += "${counts.notes} notas"
    lines += "${counts.contracts} contratos"
    lines += "${counts.patterns} patrones"
    Column {
        lines.forEach { line ->
            Text(text = "· $line", fontSize = 13.sp, color = scheme.onSurface)
        }
    }
}

@Composable
private fun BackupActionButton(
    icon: ImageVector,
    title: String,
    subtitle: String,
    primary: Boolean,
    onClick: () -> Unit
) {
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(text = subtitle, fontSize = 12.sp)
            }
        }
    }
    if (primary) {
        Button(
            onClick = onClick,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) { content() }
    } else {
        OutlinedButton(
            onClick = onClick,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) { content() }
    }
}

@Composable
private fun MessageCard(text: String, isError: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val container = if (isError) scheme.errorContainer else scheme.primaryContainer
    val content = if (isError) scheme.onErrorContainer else scheme.onPrimaryContainer
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(container)
            .padding(14.dp)
    ) {
        Text(text = text, fontSize = 13.sp, color = content)
    }
}
