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
 * el número en rojo; la nota es un punto ámbar y la alarma un icono
 * pequeño, sin tapar la letra del turno. Con dos turnos la celda se
 * parte en horizontal, una mitad por turno.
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
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val extra = LocalTxandakaColors.current
    val dark = extra.darkTheme
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    val visibleShifts = if (isCurrentMonth) shifts.take(2) else emptyList()
    val showNote = isCurrentMonth && (hasNote || !noteText.isNullOrBlank())
    val showAlarm = isCurrentMonth && hasAlarm

    val description = buildString {
        append(dateLabel ?: dayNumber?.toString().orEmpty())
        if (isToday) append(", hoy")
        if (isHoliday && isCurrentMonth) append(", festivo")
        if (visibleShifts.isNotEmpty()) {
            append(", ")
            append(visibleShifts.joinToString(" y ") { it.name })
        }
        if (showNote) append(", con nota")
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
                    !isCurrentMonth -> scheme.surfaceVariant.copy(alpha = 0.45f)
                    visibleShifts.size == 1 -> shiftTint(visibleShifts.first().toComposeColor(), dark)
                    visibleShifts.size >= 2 -> scheme.surface
                    isInActiveContract -> extra.contractBanner.copy(alpha = 0.35f)
                    else -> scheme.surface
                }
            )
            .border(borderWidth, borderColor, shape)
            .combinedClickable(
                enabled = dayNumber != null && isCurrentMonth,
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        if (visibleShifts.size >= 2) {
            Column(modifier = Modifier.fillMaxSize()) {
                ShiftHalf(visibleShifts[0], dark, Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(scheme.outlineVariant)
                )
                ShiftHalf(visibleShifts[1], dark, Modifier.weight(1f))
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
            )
        }

        if (isInRange && isCurrentMonth) {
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
                    .padding(start = 7.dp, top = 5.dp)
                    .size(12.dp)
            )
        }

        if (dayNumber != null) {
            if (isToday && isCurrentMonth) {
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
                    fontWeight = if (isHoliday && isCurrentMonth) {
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

        if (showNote) {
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
private fun ShiftHalf(shift: Shift, dark: Boolean, modifier: Modifier = Modifier) {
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
        Text(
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
