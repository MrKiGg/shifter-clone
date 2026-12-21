package com.lrhsoft.shifterclone.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.withFrameNanos
import androidx.core.content.FileProvider
import com.lrhsoft.shifterclone.export.ShareMonthLogic
import com.lrhsoft.shifterclone.model.DayAssignment
import com.lrhsoft.shifterclone.model.DayNote
import com.lrhsoft.shifterclone.model.Shift
import com.lrhsoft.shifterclone.ui.screens.MonthGrid
import com.lrhsoft.shifterclone.ui.theme.LocalTxandakaColors
import com.lrhsoft.shifterclone.ui.theme.ShifterTheme
import com.lrhsoft.shifterclone.ui.theme.shiftBarColor
import com.lrhsoft.shifterclone.ui.theme.shiftOnTint
import com.lrhsoft.shifterclone.ui.theme.shiftTint
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.YearMonth

/** Foto de los datos a compartir, tomada al pulsar la opción del menú. */
data class ShareMonthRequest(
    val yearMonth: YearMonth,
    val center: String,
    val assignments: Map<String, DayAssignment>,
    val shifts: List<Shift>,
    val notes: Map<String, DayNote>,
    val today: LocalDate = LocalDate.now()
) {
    val legend: List<Shift>
        get() = ShareMonthLogic.legendShifts(yearMonth, assignments, shifts)

    val hasNotesInMonth: Boolean
        get() = notes.values.any {
            it.year == yearMonth.year && it.month == yearMonth.monthValue && it.hasText
        }
}

/**
 * Renderiza [ShareMonthImageContent] fuera de pantalla y entrega el
 * bitmap. La vía es un GraphicsLayer de Compose: el contenido se
 * compone de verdad (misma rejilla y celdas que en pantalla) dentro
 * de una caja de 1dp con tamaño requerido de 360dp, se graba en la
 * capa sin dibujarla en pantalla y se convierte con toImageBitmap.
 * Con densidad forzada a 3 la imagen sale a 1080px de ancho sea cual
 * sea el móvil, para que no se vea borrosa al ampliarla en el chat.
 */
@Composable
fun ShareMonthCapture(
    request: ShareMonthRequest,
    onCaptured: (ImageBitmap) -> Unit,
    onError: (String) -> Unit
) {
    val layer = rememberGraphicsLayer()
    val heightDp = remember(request) {
        ShareMonthLogic.imageHeightDp(request.legend.size, request.hasNotesInMonth)
    }
    Box(
        modifier = Modifier
            .size(1.dp)
            .clearAndSetSemantics { }
    ) {
        CompositionLocalProvider(
            LocalDensity provides Density(
                density = ShareMonthLogic.IMAGE_DENSITY,
                fontScale = 1f
            )
        ) {
            Box(
                modifier = Modifier
                    .requiredSize(
                        width = ShareMonthLogic.IMAGE_WIDTH_DP.dp,
                        height = heightDp.dp
                    )
                    .drawWithContent {
                        // Graba en la capa y no dibuja en pantalla:
                        // invisible para el usuario, sin parpadeo.
                        layer.record { this@drawWithContent.drawContent() }
                    }
            ) {
                ShareMonthImageContent(request)
            }
        }
    }
    LaunchedEffect(request) {
        // Dos frames: composición/medida y grabación en la capa.
        withFrameNanos { }
        withFrameNanos { }
        try {
            onCaptured(layer.toImageBitmap())
        } catch (e: Exception) {
            onError(e.message ?: "error desconocido")
        }
    }
}

/**
 * La imagen que se comparte: cabecera índigo, rejilla del mes con el
 * mismo lenguaje visual de la app y leyenda de los turnos presentes.
 *
 * Decisiones: siempre en claro (se lee mejor en chats y al imprimir,
 * aunque la app esté en oscuro) y sin el texto de las notas, que es
 * personal; el día con nota solo lleva el punto ámbar.
 */
@Composable
fun ShareMonthImageContent(request: ShareMonthRequest) {
    ShifterTheme(darkTheme = false) {
        val extra = LocalTxandakaColors.current
        val legend = request.legend
        val heightDp = ShareMonthLogic.imageHeightDp(
            legend.size, request.hasNotesInMonth
        )
        Column(
            modifier = Modifier
                .testTag("share-month-image")
                .requiredSize(
                    width = ShareMonthLogic.IMAGE_WIDTH_DP.dp,
                    height = heightDp.dp
                )
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Cabecera índigo: marca, centro y mes en grande.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .background(extra.header)
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "TXANDAKA",
                        color = extra.onHeaderMuted,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        letterSpacing = 2.sp
                    )
                    Spacer(Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(extra.onHeader.copy(alpha = 0.14f))
                            .border(
                                1.dp,
                                extra.onHeader.copy(alpha = 0.28f),
                                RoundedCornerShape(999.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = request.center,
                            color = extra.onHeader,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = ShareMonthLogic.monthTitle(request.yearMonth),
                    color = extra.onHeader,
                    fontWeight = FontWeight.Bold,
                    fontSize = 30.sp,
                    maxLines = 1,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            // La misma rejilla de la app, estática y sin texto de notas.
            MonthGrid(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(500.dp),
                yearMonth = request.yearMonth,
                assignments = request.assignments,
                shifts = request.shifts,
                notes = request.notes,
                selectedRange = null,
                selectedCenter = request.center,
                today = request.today,
                showNoteText = false,
                compact = false,
                onDayClick = { _, _, _ -> },
                onDayLongClick = { _, _, _ -> }
            )
            // Leyenda: solo los turnos que aparecen ese mes.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                if (legend.isNotEmpty()) {
                    Text(
                        text = "Turnos",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.height(28.dp)
                    )
                    legend.chunked(2).forEach { row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            row.forEach { shift ->
                                LegendChip(shift, Modifier.weight(1f))
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
                if (request.hasNotesInMonth) {
                    Row(
                        modifier = Modifier.height(22.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(extra.noteDot)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Día con nota (el texto no se comparte)",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendChip(shift: Shift, modifier: Modifier = Modifier) {
    val dark = false // la imagen siempre va en claro
    val schedule = ShareMonthLogic.scheduleLabel(shift)
    Row(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(shiftTint(shift.toComposeColor(), dark))
            .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(22.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(shiftBarColor(shift.toComposeColor(), dark))
        )
        Spacer(Modifier.width(8.dp))
        Column {
            Text(
                text = "${shift.abbreviation} · ${shift.name}",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = shiftOnTint(shift.toComposeColor(), dark),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (schedule != null) {
                Text(
                    text = schedule,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Escribe el PNG en cache/exports y devuelve el Intent ACTION_SEND
 * image/png vía FileProvider, mismo camino que el .ics y la copia.
 * Llamar fuera del hilo principal (escribe a disco).
 */
fun buildShareMonthIntent(
    context: Context,
    bitmap: ImageBitmap,
    request: ShareMonthRequest
): Intent {
    val dir = File(context.cacheDir, "exports").apply { mkdirs() }
    val file = File(
        dir,
        ShareMonthLogic.fileName(request.yearMonth, request.center)
    )
    FileOutputStream(file).use { out ->
        bitmap.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, out)
    }
    val uri = FileProvider.getUriForFile(
        context, "${context.packageName}.fileprovider", file
    )
    return Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(
            Intent.EXTRA_SUBJECT,
            "Turnos ${request.center} · ${ShareMonthLogic.monthTitle(request.yearMonth)}"
        )
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}
