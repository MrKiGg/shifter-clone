package com.lrhsoft.shifterclone.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lrhsoft.shifterclone.model.Shift
import com.lrhsoft.shifterclone.ui.theme.LocalTxandakaColors
import com.lrhsoft.shifterclone.ui.theme.shiftBarColor
import com.lrhsoft.shifterclone.ui.theme.shiftOnTint
import com.lrhsoft.shifterclone.ui.theme.shiftTint

/**
 * Celda de día Txandaka (opción B).
 *
 * Anatomía: fondo en tinte suave del turno, barra lateral de color,
 * abreviatura abajo a la izquierda y número arriba a la derecha.
 * Hoy lleva anillo índigo y el número en pastilla; el festivo pinta
 * el número en rojo. La nota, como en Shifter, ocupa casi toda la
 * celda: capa de superficie semitransparente sobre el tinte y la
 * barra del turno (se siguen percibiendo debajo) con el texto dentro;
 * número, abreviatura(s) y alarma se dibujan sobre la capa para que
 * sigan leyéndose. Con dos turnos la celda se parte en horizontal,
 * una mitad por turno, y la capa va sobre la celda partida.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CalendarDayCell(
    dayNumber: Int?,
    isToday: Boolean,
    isCurrentMonth: Boolean,
    isInRange: Boolean = false,
    isRangeEndpoint: Boolean = false,
    isInActiveContract: Boolean = false,
    hasNote: Boolean = false,
    hasAlarm: Boolean = false,
    noteText: String? = null,
    isHoliday: Boolean = false,
    dateLabel: String? = null,
    shifts: List<Shift>,
    // false solo en la imagen compartida, que mantiene el diseño
    // anterior (vecinos sin turno y esquinas más redondeadas).
    compact: Boolean = true,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val extra = LocalTxandakaColors.current
    val dark = extra.darkTheme
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(if (compact) 7.dp else 12.dp)
    // Vecinos visibles: muestran su turno atenuado y se pueden
    // pintar/editar sin saltar de mes (decisión de Jefe, 2026-12-21).
    val visibleShifts = shifts.take(2)
    val note = noteText?.trim()?.takeIf { it.isNotEmpty() }
    val showNote = note != null
    val showNoteDot = !showNote && hasNote
    val showAlarm = hasAlarm

    val description = buildString {
        append(dateLabel ?: dayNumber?.toString().orEmpty())
        if (isToday) append(", hoy")
        if (isHoliday) append(", festivo")
        if (visibleShifts.isNotEmpty()) {
            append(", ")
            append(visibleShifts.joinToString(" y ") { it.name })
        }
        if (note != null) append(", nota: $note")
        else if (hasNote) append(", con nota")
        if (showAlarm) append(", con alarma")
        if (!isCurrentMonth) append(", fuera del mes")
    }

    val borderWidth = when {
        isToday -> 2.5.dp
        isRangeEndpoint -> 2.dp
        isInRange -> 1.5.dp
        isInActiveContract -> 1.5.dp
        else -> 1.dp
    }
    val borderColor = when {
        isToday -> extra.monthOutline
        isRangeEndpoint -> scheme.primary
        isInRange -> scheme.primary.copy(alpha = 0.65f)
        isInActiveContract -> scheme.secondary
        isCurrentMonth -> scheme.outlineVariant
        else -> scheme.outlineVariant.copy(alpha = 0.5f)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .semantics(mergeDescendants = true) { contentDescription = description }
            .clip(shape)
            .background(
                when {
                    visibleShifts.size == 1 -> shiftTint(visibleShifts.first().toComposeColor(), dark)
                    !isCurrentMonth -> scheme.surfaceVariant.copy(alpha = 0.45f)
                    visibleShifts.size >= 2 -> scheme.surface
                    isInActiveContract -> extra.contractBanner.copy(alpha = 0.35f)
                    else -> scheme.surface
                }
            )
            .border(borderWidth, borderColor, shape)
            .combinedClickable(
                enabled = dayNumber != null,
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        if (visibleShifts.size >= 2) {
            Column(modifier = Modifier.fillMaxSize()) {
                ShiftHalf(visibleShifts[0], dark, Modifier.weight(1f), showAbbreviation = !showNote)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(scheme.outlineVariant)
                )
                ShiftHalf(visibleShifts[1], dark, Modifier.weight(1f), showAbbreviation = !showNote)
            }
        } else if (visibleShifts.size == 1) {
            val shift = visibleShifts.first()
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(vertical = 10.dp)
                    .width(4.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                    .background(shiftBarColor(shift.toComposeColor(), dark))
            )
        }

        if (!isCurrentMonth && visibleShifts.isNotEmpty()) {
            // Velo sobre el tinte del vecino: se lee su turno, pero
            // queda fuera del bloque del mes.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(scheme.surface.copy(alpha = 0.42f))
            )
        }

        if (note != null) {
            // Capa de nota estilo Shifter: casi toda la celda, fondo de
            // superficie semitransparente para que el tinte y la barra
            // del turno se perciban debajo. Fuera de mes, atenuada.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (compact) 2.dp else 3.dp)
                    .alpha(if (isCurrentMonth) 1f else 0.55f)
                    .clip(RoundedCornerShape(if (compact) 5.dp else 9.dp))
                    .background(scheme.surface.copy(alpha = if (dark) 0.58f else 0.55f))
                    .border(
                        1.dp,
                        scheme.outlineVariant.copy(alpha = 0.55f),
                        RoundedCornerShape(if (compact) 5.dp else 9.dp)
                    )
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = null,
                    tint = extra.noteDot,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 4.dp, top = 3.dp)
                        .size(11.dp)
                )
                Text(
                    text = note,
                    fontSize = 8.5.sp,
                    lineHeight = 10.5.sp,
                    letterSpacing = (-0.2).sp,
                    fontWeight = FontWeight.Medium,
                    color = scheme.onSurface,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxSize()
                        // Hueco arriba para iconos/número y abajo para
                        // la abreviatura del turno.
                        .padding(
                            start = 6.dp,
                            // Hoy: texto bajo la pastilla del número.
                            top = if (isToday) 28.dp else 17.dp,
                            // Dos turnos: hueco a la derecha para
                            // las abreviaturas de cada mitad.
                            end = if (visibleShifts.size >= 2) 17.dp else 4.dp,
                            bottom = 21.dp
                        )
                )
            }
        }

        // Abreviatura(s) sobre la capa de nota, para que se sigan
        // leyendo; sin nota quedan igual que antes.
        if (visibleShifts.size == 1) {
            val shift = visibleShifts.first()
            Text(
                text = shift.abbreviation,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = shiftOnTint(shift.toComposeColor(), dark),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 10.dp, bottom = 6.dp, end = 14.dp)
                    .alpha(if (isCurrentMonth) 1f else 0.6f)
            )
        } else if (visibleShifts.size >= 2 && showNote) {
            Column(modifier = Modifier.fillMaxSize()) {
                visibleShifts.take(2).forEach { shift ->
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        Text(
                            text = shift.abbreviation,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = shiftOnTint(shift.toComposeColor(), dark),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 6.dp)
                        )
                    }
                }
            }
        }

        if (isInRange) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        scheme.primary.copy(alpha = if (isRangeEndpoint) 0.22f else 0.13f)
                    )
            )
        }

        if (showAlarm) {
            Icon(
                imageVector = Icons.Default.Alarm,
                contentDescription = null,
                tint = scheme.onSurfaceVariant,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = if (showNote) 19.dp else 7.dp, top = 5.dp)
                    .size(12.dp)
            )
        }

        if (dayNumber != null) {
            if (isToday) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 4.dp, end = 4.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (isHoliday) extra.holiday else extra.monthOutline),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = dayNumber.toString(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (dark) extra.header else Color.White,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Text(
                    text = dayNumber.toString(),
                    fontSize = 12.sp,
                    fontWeight = if (isHoliday) {
                        FontWeight.Bold
                    } else {
                        FontWeight.Medium
                    },
                    color = when {
                        !isCurrentMonth -> scheme.onSurfaceVariant
                        isHoliday -> extra.holiday
                        isRangeEndpoint -> scheme.primary
                        else -> scheme.onSurfaceVariant
                    },
                    textAlign = TextAlign.End,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 5.dp, end = 7.dp)
                        .alpha(if (isCurrentMonth) 1f else 0.55f)
                )
            }
        }

        if (showNoteDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-7).dp, y = (-7).dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(extra.noteDot)
                    .border(1.dp, scheme.surface, CircleShape)
            )
        }
    }
}

/** Mitad de una celda partida con dos turnos. */
@Composable
private fun ShiftHalf(
    shift: Shift,
    dark: Boolean,
    modifier: Modifier = Modifier,
    showAbbreviation: Boolean = true
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(shiftTint(shift.toComposeColor(), dark))
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(vertical = 5.dp)
                .width(4.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                .background(shiftBarColor(shift.toComposeColor(), dark))
        )
        if (showAbbreviation) Text(
            text = shift.abbreviation,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = shiftOnTint(shift.toComposeColor(), dark),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 10.dp, end = 6.dp)
        )
    }
}
