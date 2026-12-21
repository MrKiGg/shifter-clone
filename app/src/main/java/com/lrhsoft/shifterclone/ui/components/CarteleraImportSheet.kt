package com.lrhsoft.shifterclone.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lrhsoft.shifterclone.data.CarteleraParser
import com.lrhsoft.shifterclone.model.Shift
import com.lrhsoft.shifterclone.ui.theme.LocalTxandakaColors
import com.lrhsoft.shifterclone.ui.theme.shiftOnTint
import com.lrhsoft.shifterclone.ui.theme.shiftTint
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/**
 * Importar cartelera desde foto: elegir galería/cámara y, tras el
 * OCR en el móvil, vista previa editable del Plan real antes de
 * pintar. Contenidos stateless para capturas de CI.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CarteleraImportSheet(
    loading: Boolean,
    errorMessage: String?,
    preview: CarteleraPreviewState?,
    shifts: List<Shift>,
    onPickGallery: () -> Unit,
    onTakePhoto: () -> Unit,
    onCycleDay: (Int) -> Unit,
    onConfirm: () -> Unit,
    onCancelPreview: () -> Unit,
    onDismiss: () -> Unit,
    onSetCreateMissingBt: (Boolean) -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    TxandakaModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        if (preview == null) {
            CarteleraSourceContent(
                loading = loading,
                errorMessage = errorMessage,
                onPickGallery = onPickGallery,
                onTakePhoto = onTakePhoto,
                onClose = onDismiss
            )
        } else {
            CarteleraPreviewContent(
                preview = preview,
                shifts = shifts,
                onCycleDay = onCycleDay,
                onConfirm = onConfirm,
                onCancel = onCancelPreview,
                onSetCreateMissingBt = onSetCreateMissingBt
            )
        }
    }
}

/** Lo que la previa necesita: mes, centro y celdas ya traducidas. */
data class CarteleraPreviewState(
    val yearMonth: YearMonth,
    val center: String,
    val cells: List<CarteleraParser.Cell>,
    /**
     * Solo si no existe turno BT y la cartelera trae días BT: true
     * si el usuario elige en la previa crear BT explícitamente.
     * Por defecto false: importar nunca resucita un BT borrado.
     */
    val createMissingBt: Boolean = false
)

@Composable
fun CarteleraSourceContent(
    loading: Boolean,
    errorMessage: String?,
    onPickGallery: () -> Unit,
    onTakePhoto: () -> Unit,
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 32.dp)
    ) {
        TxandakaSheetHeader(
            title = "Importar cartelera desde foto",
            subtitle = "Solo se pinta la fila Plan real",
            onClose = onClose
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = "Haz una foto de la cartelera o elige una de la galería. " +
                "La lectura se hace en tu móvil, sin subir la foto a " +
                "ningún servidor, y antes de pintar verás el mes entero " +
                "para corregir lo que haga falta. M es Mañana, IG es " +
                "Tarde, BT es el turno BT y D es descanso.",
            fontSize = 13.sp,
            color = scheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))
        if (loading) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp))
                Spacer(Modifier.size(12.dp))
                Text("Leyendo la cartelera…", fontSize = 14.sp, color = scheme.onSurface)
            }
        } else {
            Button(
                onClick = onPickGallery,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                Spacer(Modifier.size(10.dp))
                Text("Elegir foto de la galería", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onTakePhoto,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.CameraAlt, contentDescription = null)
                Spacer(Modifier.size(10.dp))
                Text("Hacer foto con la cámara", fontWeight = FontWeight.Bold)
            }
        }
        if (errorMessage != null) {
            Spacer(Modifier.height(14.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(scheme.errorContainer)
                    .padding(14.dp)
            ) {
                Text(errorMessage, fontSize = 13.sp, color = scheme.onErrorContainer)
            }
        }
    }
}

@Composable
fun CarteleraPreviewContent(
    preview: CarteleraPreviewState,
    shifts: List<Shift>,
    onCycleDay: (Int) -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    onSetCreateMissingBt: (Boolean) -> Unit = {}
) {
    val scheme = MaterialTheme.colorScheme
    val btMissing = preview.cells.any { it.code == CarteleraParser.Code.BT } &&
        CarteleraParser.resolveShift(CarteleraParser.Code.BT, shifts) == null
    val btUnresolved = btMissing && !preview.createMissingBt
    val doubtfulCount = preview.cells.count {
        it.doubtful || (btUnresolved && it.code == CarteleraParser.Code.BT)
    }
    // BT no se crea en silencio: tiene su propia elección abajo.
    val missing = preview.cells.mapNotNull { it.code }.distinct()
        .filter { it != CarteleraParser.Code.BT }
        .filter { CarteleraParser.resolveShift(it, shifts) == null }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("cartelera-preview")
            .padding(horizontal = 20.dp)
            .padding(bottom = 32.dp)
            .verticalScroll(rememberScrollState())
    ) {
        TxandakaSheetHeader(
            title = "Cartelera de ${monthLabel(preview.yearMonth)}",
            subtitle = "Plan real · centro ${preview.center}",
            onClose = onCancel
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Toca un día para cambiarlo: Mañana → Tarde → BT → " +
                "Libre → vacío. Al confirmar se pinta este mes en " +
                "${preview.center}, sustituyendo lo que hubiera esos " +
                "días; podrás deshacerlo.",
            fontSize = 13.sp,
            color = scheme.onSurfaceVariant
        )
        if (doubtfulCount > 0) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "⚠ $doubtfulCount día(s) con borde ámbar no se " +
                    "leyeron con seguridad: revísalos antes de pintar.",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onSurface
            )
        }
        if (missing.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Se creará el turno que falta (" +
                    missing.joinToString(", ") {
                        CarteleraParser.defaultShiftFor(it).name
                    } + ") con su horario por defecto.",
                fontSize = 13.sp,
                color = scheme.onSurfaceVariant
            )
        }
        if (btMissing) {
            Spacer(Modifier.height(10.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(scheme.errorContainer)
                    .padding(14.dp)
            ) {
                Text(
                    text = "No tienes turno BT (¿lo borraste?) y la " +
                        "cartelera trae días BT, marcados en ámbar. " +
                        "No se recreará en silencio: elige crear el " +
                        "turno BT 7:30–14:30 o dejar esos días vacíos.",
                    fontSize = 13.sp,
                    color = scheme.onErrorContainer
                )
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    if (preview.createMissingBt) {
                        Button(
                            onClick = { onSetCreateMissingBt(true) },
                            modifier = Modifier.weight(1f)
                        ) { Text("Crear turno BT", fontWeight = FontWeight.Bold) }
                    } else {
                        OutlinedButton(
                            onClick = { onSetCreateMissingBt(true) },
                            modifier = Modifier.weight(1f)
                        ) { Text("Crear turno BT") }
                    }
                    Spacer(Modifier.size(10.dp))
                    if (!preview.createMissingBt) {
                        Button(
                            onClick = { onSetCreateMissingBt(false) },
                            modifier = Modifier.weight(1f)
                        ) { Text("Dejar BT vacío", fontWeight = FontWeight.Bold) }
                    } else {
                        OutlinedButton(
                            onClick = { onSetCreateMissingBt(false) },
                            modifier = Modifier.weight(1f)
                        ) { Text("Dejar BT vacío") }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        // Rejilla de días en filas de 7, como la tira de la cartelera.
        preview.cells.chunked(7).forEach { week ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                week.forEach { cell ->
                    CarteleraDayCell(
                        cell = if (btUnresolved &&
                            cell.code == CarteleraParser.Code.BT
                        ) cell.copy(doubtful = true) else cell,
                        shift = cell.code?.let {
                            CarteleraParser.resolveShift(it, shifts)
                                ?: CarteleraParser.defaultShiftFor(it)
                        },
                        onClick = { onCycleDay(cell.day) },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
            }
            Spacer(Modifier.height(6.dp))
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                Text("Cancelar")
            }
            Spacer(Modifier.size(10.dp))
            Button(onClick = onConfirm, modifier = Modifier.weight(1f)) {
                Text("Pintar mes", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun CarteleraDayCell(
    cell: CarteleraParser.Cell,
    shift: Shift?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val extra = LocalTxandakaColors.current
    val dark = extra.darkTheme
    val container = if (shift != null) {
        shiftTint(shift.toComposeColor(), dark)
    } else {
        scheme.surfaceVariant.copy(alpha = 0.55f)
    }
    val content = if (shift != null) {
        shiftOnTint(shift.toComposeColor(), dark)
    } else {
        scheme.onSurfaceVariant
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(container)
            .border(
                width = if (cell.doubtful) 2.dp else 1.dp,
                color = if (cell.doubtful) extra.noteDot else scheme.outlineVariant,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable { onClick() }
            .padding(vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = cell.day.toString(),
                fontSize = 10.sp,
                color = content.copy(alpha = 0.75f)
            )
            Text(
                text = shift?.abbreviation ?: "—",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = content,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
            if (cell.doubtful) {
                Box(
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(extra.noteDot)
                )
            }
        }
    }
}

private fun monthLabel(yearMonth: YearMonth): String {
    val name = yearMonth.month
        .getDisplayName(TextStyle.FULL, Locale("es", "ES"))
    return "$name de ${yearMonth.year}"
}
