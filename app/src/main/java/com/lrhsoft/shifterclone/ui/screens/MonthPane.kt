package com.lrhsoft.shifterclone.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lrhsoft.shifterclone.data.HolidayCalendar
import com.lrhsoft.shifterclone.model.DayAssignment
import com.lrhsoft.shifterclone.model.DayNote
import com.lrhsoft.shifterclone.model.Shift
import com.lrhsoft.shifterclone.model.WorkContract
import com.lrhsoft.shifterclone.ui.components.CalendarDayCell
import com.lrhsoft.shifterclone.ui.components.MonthSheetWithSpiral
import com.lrhsoft.shifterclone.ui.theme.LocalTxandakaColors
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
fun MonthPane(
    state: CalendarUiState,
    viewModel: CalendarViewModel,
    transition: MonthTransitionState,
    transitionScope: CoroutineScope,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now(),
    // Se avisa antes de pintar un turno con alarma automática, para
    // poder pedir los permisos de notificación/alarma exacta a tiempo.
    onPaintShiftWithAlarm: () -> Unit = {}
) {
    val contracts by viewModel.contracts.collectAsState()
    val focusedContractId by viewModel.focusedContractId.collectAsState()
    val extra = LocalTxandakaColors.current
    var paneWidthPx by remember { mutableFloatStateOf(1f) }
    // Solo booleanos derivados: el progreso en sí se lee en
    // graphicsLayer y no recompone las celdas en cada frame.
    val showIncoming by remember {
        derivedStateOf {
            transition.progress.value != 0f || transition.flipDirection != 0
        }
    }
    // Cara de la hoja del flip: solo cambia al pasar los 90°.
    val flipShowBack by remember {
        derivedStateOf {
            MonthFlipLogic.showBack(
                MonthFlipLogic.angleDegrees(
                    transition.flipProgress.value,
                    transition.flipDirection
                )
            )
        }
    }
    val incomingMonth by remember {
        derivedStateOf { transition.incomingMonth() }
    }

    fun commit(direction: Int) {
        if (direction > 0) viewModel.nextMonth() else viewModel.previousMonth()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .onSizeChanged { paneWidthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(transition, animationsEnabled) {
                val velocityTracker = VelocityTracker()
                detectHorizontalDragGestures(
                    onDragStart = { velocityTracker.resetTracking() },
                    onDragEnd = {
                        val velocity = velocityTracker.calculateVelocity().x / paneWidthPx
                        transitionScope.launch {
                            transition.settle(velocity, animationsEnabled, ::commit)
                        }
                    },
                    onDragCancel = {
                        transitionScope.launch {
                            transition.settle(0f, animationsEnabled, ::commit)
                        }
                    },
                    onHorizontalDrag = { change, amount ->
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        if (!transition.settling) {
                            val target = transition.progress.value + amount / paneWidthPx
                            transitionScope.launch { transition.dragTo(target) }
                        }
                    }
                )
            }
    ) {
        val focused = focusedContractId?.let { id -> contracts.find { it.id == id } }
        if (focused != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(extra.contractBanner)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        focused.name,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = extra.onContractBanner
                    )
                    val place = focused.center.ifBlank { "-" }
                    Text(
                        "${focused.startDate} -> ${focused.endDate ?: "abierto"} · $place",
                        fontSize = 11.sp,
                        color = extra.onContractBanner.copy(alpha = 0.8f)
                    )
                }
                Text(
                    "Cerrar",
                    color = extra.onContractBanner,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clickable { viewModel.clearFocusedContract() }
                        .padding(8.dp)
                )
            }
        }
        // Deslizamiento con parallax: el mes entrante se renderiza de
        // verdad detrás (turnos, notas, festivos y su contorno) y solo
        // mientras dura el gesto o el muelle de cierre.
        @Composable
        fun grid(yearMonth: YearMonth, interactive: Boolean) {
            MonthGrid(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 4.dp),
                yearMonth = yearMonth,
                assignments = state.assignments,
                shifts = state.shifts,
                notes = state.notes,
                selectedRange = if (interactive) state.selectedRange else null,
                contracts = contracts,
                focusedContractId = focusedContractId,
                selectedCenter = state.selectedCenter,
                today = today,
                onDayClick = { y, m, d ->
                    // Durante el arrastre/cierre no se pinta: el toque
                    // que aterriza al final del gesto no debe pintar.
                    if (interactive && !transition.isActive) {
                        if (state.editMode == EditMode.PAINT && !state.isEraserSelected &&
                            state.shifts.find { it.id == state.selectedShiftId }?.autoAlarm == true
                        ) onPaintShiftWithAlarm()
                        viewModel.onDayClicked(y, m, d)
                    }
                },
                onDayLongClick = { y, m, d ->
                    if (interactive && !transition.isActive) {
                        viewModel.onDayLongPressed(y, m, d)
                    }
                }
            )
        }
        // Espiral metálica fija sobre el borde superior de la
        // hoja: es el eje del flip y la hoja se desliza bajo ella
        // en el parallax. Solo vista Mes.
        MonthSheetWithSpiral(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (transition.flipDirection != 0) {
                // Flechas: paso de hoja. Al ir al siguiente gira la hoja
                // actual y revela el entrante debajo; al ir al anterior
                // baja la hoja del mes anterior sobre el actual.
                val direction = transition.flipDirection
                MonthFlipLayers(
                    progress = { transition.flipProgress.value },
                    direction = direction,
                    showBack = flipShowBack,
                    modifier = Modifier.fillMaxSize(),
                    below = {
                        grid(
                            if (direction > 0) incomingMonth else transition.baseMonth,
                            interactive = false
                        )
                    },
                    sheet = {
                        grid(
                            if (direction > 0) transition.baseMonth else incomingMonth,
                            interactive = false
                        )
                    }
                )
            } else {
                MonthParallaxLayers(
                    progress = { transition.progress.value },
                    showIncoming = showIncoming,
                    modifier = Modifier.fillMaxSize(),
                    incoming = { grid(incomingMonth, interactive = false) },
                    current = { grid(transition.baseMonth, interactive = true) }
                )
            }
        }
    }
}

@Composable
internal fun MonthGrid(
    yearMonth: YearMonth,
    assignments: Map<String, DayAssignment>,
    shifts: List<Shift>,
    notes: Map<String, DayNote>,
    selectedRange: DateRange?,
    contracts: List<WorkContract> = emptyList(),
    focusedContractId: String? = null,
    selectedCenter: String? = null,
    today: LocalDate = LocalDate.now(),
    // false al compartir el mes como imagen: la nota es personal y
    // solo queda el punto ámbar, sin texto ni icono de alarma.
    showNoteText: Boolean = true,
    // false al compartir como imagen: vecinos sin turno, márgenes
    // y huecos del diseño anterior.
    compact: Boolean = true,
    onDayClick: (Int, Int, Int) -> Unit,
    onDayLongClick: (Int, Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val shiftMap = shifts.associateBy { it.id }
    val holidays = remember(selectedCenter) { HolidayCalendar.holidaysFor(selectedCenter) }
    val monthStart = yearMonth.atDay(1)
    val monthEnd = yearMonth.atEndOfMonth()
    val contractsInMonth = contracts.filter { contract ->
        try {
            val start = LocalDate.parse(contract.startDate)
            val end = contract.endDate?.let { LocalDate.parse(it) }
            !start.isAfter(monthEnd) && (end == null || !end.isBefore(monthStart))
        } catch (_: Exception) {
            false
        }
    }
    val focused = focusedContractId?.let { id -> contracts.find { it.id == id } }
    val showContractHighlight = focused != null || contractsInMonth.size > 1
    val activeContract = focused
        ?: if (contractsInMonth.size > 1) {
            contractsInMonth.firstOrNull { it.contains(today) }
                ?: contractsInMonth.firstOrNull { it.contains(monthStart) }
                ?: contractsInMonth.firstOrNull()
        } else {
            null
        }

    val first = yearMonth.atDay(1)
    val startOffset = (first.dayOfWeek.value - 1) % 7
    val daysInMonth = yearMonth.lengthOfMonth()
    val cells = mutableListOf<LocalDate>()
    val prev = yearMonth.minusMonths(1)
    val daysInPrev = prev.lengthOfMonth()
    for (i in startOffset downTo 1) cells.add(prev.atDay(daysInPrev - i + 1))
    for (d in 1..daysInMonth) cells.add(yearMonth.atDay(d))
    val remaining = (7 - cells.size % 7) % 7
    for (d in 1..remaining) cells.add(yearMonth.plusMonths(1).atDay(d))
    val weeks = cells.chunked(7)
    val weekDays = listOf("LUN", "MAR", "MIÉ", "JUE", "VIE", "SÁB", "DOM")
    val locale = Locale("es", "ES")

    Column(modifier = modifier.padding(horizontal = if (compact) 5.dp else 14.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = if (compact) 4.dp else 8.dp, bottom = if (compact) 2.dp else 4.dp),
            horizontalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp)
        ) {
            weekDays.forEachIndexed { index, day ->
                Text(
                    text = day,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (compact) 9.5.sp else 10.sp,
                    letterSpacing = 1.sp,
                    color = if (index >= 5) {
                        LocalTxandakaColors.current.holiday
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            Column(
                // Aire mínimo para que el contorno del mes no se recorte.
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (compact) 2.dp else 4.dp),
                verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp)
            ) {
                weeks.forEach { week ->
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp)
                    ) {
                        week.forEach { date ->
                            val inMonth = date.year == yearMonth.year &&
                                date.month == yearMonth.month
                            val key = "${date.year}-${date.monthValue}-${date.dayOfMonth}"
                            // Vecinos con su turno visible (atenuado en
                            // la celda); en la imagen compartida, no.
                            val dayShifts = if (inMonth || compact) {
                                assignments[key]?.shiftIds
                                    ?.mapNotNull { shiftMap[it] }
                                    .orEmpty()
                            } else {
                                emptyList()
                            }
                            val note = notes[key]
                            val isInRange = selectedRange?.contains(date) == true
                            val isEndpoint = date == selectedRange?.start ||
                                date == selectedRange?.end
                            val inActiveContract = showContractHighlight &&
                                activeContract?.contains(date) == true
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            ) {
                                CalendarDayCell(
                                    dayNumber = date.dayOfMonth,
                                    isToday = date == today,
                                    isCurrentMonth = inMonth,
                                    isInRange = isInRange,
                                    isRangeEndpoint = isEndpoint,
                                    isInActiveContract = inActiveContract,
                                    hasNote = note?.hasText == true,
                                    hasAlarm = showNoteText && note?.hasAlarm == true,
                                    noteText = if (showNoteText) {
                                        note?.text?.takeIf { it.isNotBlank() }
                                    } else {
                                        null
                                    },
                                    isHoliday = date in holidays,
                                    dateLabel = "${date.dayOfMonth} de " +
                                        date.month.getDisplayName(TextStyle.FULL, locale) +
                                        " de ${date.year}",
                                    shifts = dayShifts,
                                    compact = compact,
                                    // Pintar/editar también en vecinos,
                                    // sin cambiar el mes mostrado: el
                                    // ViewModel trabaja por fecha.
                                    onClick = {
                                        if (inMonth || compact) {
                                            onDayClick(
                                                date.year,
                                                date.monthValue,
                                                date.dayOfMonth
                                            )
                                        }
                                    },
                                    onLongClick = {
                                        if (inMonth || compact) {
                                            onDayLongClick(
                                                date.year,
                                                date.monthValue,
                                                date.dayOfMonth
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
            MonthOutline(
                weeks = weeks,
                yearMonth = yearMonth,
                gap = if (compact) 2.dp else 4.dp,
                inset = if (compact) 2.dp else 4.dp,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * Contorno escalonado que resalta el bloque del mes actual.
 *
 * Recorre las celdas del mes y dibuja el borde exterior de su unión,
 * siguiendo la forma real (la primera y la última semana suelen ser
 * parciales). Los días de los meses vecinos quedan fuera y atenuados.
 * Es la regla visual pedida por admin; ver docs/DESIGN_TXANDAKA.md.
 */
@Composable
private fun MonthOutline(
    weeks: List<List<LocalDate>>,
    yearMonth: YearMonth,
    gap: androidx.compose.ui.unit.Dp = 4.dp,
    inset: androidx.compose.ui.unit.Dp = 4.dp,
    modifier: Modifier = Modifier
) {
    val outlineColor = LocalTxandakaColors.current.monthOutline
    val inMonthCells = remember(weeks, yearMonth) {
        val set = mutableSetOf<Pair<Int, Int>>()
        weeks.forEachIndexed { row, week ->
            week.forEachIndexed { col, date ->
                if (date.year == yearMonth.year && date.month == yearMonth.month) {
                    set.add(row to col)
                }
            }
        }
        set
    }
    Canvas(modifier = modifier) {
        val rows = weeks.size
        if (rows == 0) return@Canvas
        val gap = gap.toPx()
        val inset = inset.toPx()
        val pad = gap / 2f
        val cellWidth = (size.width - inset * 2 - gap * 6) / 7f
        val cellHeight = (size.height - inset * 2 - gap * (rows - 1)) / rows
        val stroke = 3.dp.toPx()

        fun left(col: Int) = inset + col * (cellWidth + gap) - pad
        fun right(col: Int) = inset + col * (cellWidth + gap) + cellWidth + pad
        fun top(row: Int) = inset + row * (cellHeight + gap) - pad
        fun bottom(row: Int) = inset + row * (cellHeight + gap) + cellHeight + pad

        inMonthCells.forEach { (row, col) ->
            if ((row - 1 to col) !in inMonthCells) {
                drawLine(
                    color = outlineColor,
                    start = Offset(left(col), top(row)),
                    end = Offset(right(col), top(row)),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
            }
            if ((row + 1 to col) !in inMonthCells) {
                drawLine(
                    color = outlineColor,
                    start = Offset(left(col), bottom(row)),
                    end = Offset(right(col), bottom(row)),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
            }
            if ((row to col - 1) !in inMonthCells) {
                drawLine(
                    color = outlineColor,
                    start = Offset(left(col), top(row)),
                    end = Offset(left(col), bottom(row)),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
            }
            if ((row to col + 1) !in inMonthCells) {
                drawLine(
                    color = outlineColor,
                    start = Offset(right(col), top(row)),
                    end = Offset(right(col), bottom(row)),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}
