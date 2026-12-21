package com.lrhsoft.shifterclone.ui.screens

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lrhsoft.shifterclone.alarm.AlarmScheduler
import com.lrhsoft.shifterclone.alarm.PlannedShiftAlarm
import com.lrhsoft.shifterclone.alarm.ShiftAlarmLogic
import com.lrhsoft.shifterclone.data.BackupLogic
import com.lrhsoft.shifterclone.data.CarteleraPdf
import com.lrhsoft.shifterclone.data.CarteleraParser
import com.lrhsoft.shifterclone.data.PayrollCalculator
import com.lrhsoft.shifterclone.data.ShiftRepository
import com.lrhsoft.shifterclone.data.StatsCalculator
import com.lrhsoft.shifterclone.export.CalendarExporter
import com.lrhsoft.shifterclone.export.DeviceCalendar
import com.lrhsoft.shifterclone.model.DayAssignment
import com.lrhsoft.shifterclone.model.DayNote
import com.lrhsoft.shifterclone.model.PayrollEstimate
import com.lrhsoft.shifterclone.model.SavedPattern
import com.lrhsoft.shifterclone.model.Shift
import com.lrhsoft.shifterclone.model.StatsSummary
import com.lrhsoft.shifterclone.model.UserProfile
import com.lrhsoft.shifterclone.model.WorkContract
import com.lrhsoft.shifterclone.ui.components.CarteleraPreviewState
import com.lrhsoft.shifterclone.ui.components.ExportRange
import com.lrhsoft.shifterclone.ui.components.StatsPeriod
import com.lrhsoft.shifterclone.widget.WidgetUpdater
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.io.File
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class EditMode { VIEW, PAINT, EDIT }
enum class TopTab { MONTH, YEAR, SUMMARY }

data class DateRange(val start: LocalDate, val end: LocalDate) {
    fun contains(date: LocalDate): Boolean = !date.isBefore(start) && !date.isAfter(end)
    fun days(): List<LocalDate> {
        val list = mutableListOf<LocalDate>()
        var d = start
        while (!d.isAfter(end)) { list.add(d); d = d.plusDays(1) }
        return list
    }
    val size: Int get() = days().size
}

data class CalendarUiState(
    val currentMonth: YearMonth = YearMonth.now(),
    val selectedCenter: String = "Basurto",
    val shifts: List<Shift> = emptyList(),
    val assignments: Map<String, DayAssignment> = emptyMap(),
    val notes: Map<String, DayNote> = emptyMap(),
    val selectedShiftId: String? = null,
    val isEraserSelected: Boolean = false,
    val editMode: EditMode = EditMode.VIEW,
    val rangeStart: LocalDate? = null,
    val rangeEnd: LocalDate? = null,
    val showShiftEditor: Boolean = false,
    val editingShift: Shift? = null,
    val showShiftsManager: Boolean = false,
    val detailDate: LocalDate? = null,
    val showStats: Boolean = false,
    val statsPeriod: StatsPeriod = StatsPeriod.MONTH,
    val statsYearMonth: YearMonth = YearMonth.now(),
    val showExport: Boolean = false,
    val exportCalendars: List<DeviceCalendar> = emptyList(),
    val selectedCalendarId: Long? = null,
    val exportRange: ExportRange = ExportRange.CURRENT_MONTH,
    val exportIncludeRest: Boolean = false,
    val exportLoading: Boolean = false,
    val exportMessage: String? = null,
    val topTab: TopTab = TopTab.MONTH,
    val yearViewYear: Int = java.time.Year.now().value,
    val showPatternBuilder: Boolean = false,
    val patternAwaitingStart: Boolean = false,
    val pendingPattern: List<String?> = emptyList(),
    val patternStartDate: LocalDate? = null,
    val showApplyPattern: Boolean = false
) {
    val selectedRange: DateRange?
        get() {
            val s = rangeStart ?: return null
            val e = rangeEnd ?: return DateRange(s, s)
            return if (s.isBefore(e) || s == e) DateRange(s, e) else DateRange(e, s)
        }
    fun noteFor(date: LocalDate): DayNote? =
        notes[DayNote.key(date.year, date.monthValue, date.dayOfMonth)]
}

class CalendarViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = ShiftRepository(application)
    private val alarmScheduler = AlarmScheduler(application)

    init {
        viewModelScope.launch {
            repo.ensureDefaults()
            // Al abrir, deja las alarmas de turno al día (p. ej. tras
            // conceder el permiso de alarma exacta en Ajustes).
            resyncShiftAlarms()
            refreshWidgets()
        }
    }

    /** Confirmación visible de la próxima alarma programada (toast). */
    private val _alarmToast = MutableStateFlow<String?>(null)
    val alarmToast: StateFlow<String?> = _alarmToast
    fun clearAlarmToast() { _alarmToast.value = null }

    private fun refreshWidgets() { WidgetUpdater.refreshAll(getApplication()) }

    /** Reprograma las alarmas de turno desde lo guardado (centro seleccionado). */
    private suspend fun resyncShiftAlarms(): List<PlannedShiftAlarm> {
        val center = repo.selectedCenterFlow.first()
        return alarmScheduler.resyncShiftAlarms(
            center = center,
            assignments = repo.assignmentsByCenterFlow.first()[center] ?: emptyMap(),
            shifts = repo.shiftsFlow.first()
        )
    }

    /** Tras pintar/editar/borrar: widgets y alarmas reflejan lo guardado. */
    private suspend fun syncAfterChange(): List<PlannedShiftAlarm> {
        refreshWidgets()
        return resyncShiftAlarms()
    }

    private val _currentMonth = MutableStateFlow(YearMonth.now())
    private val _selectedShiftId = MutableStateFlow<String?>(null)
    private val _isEraserSelected = MutableStateFlow(false)
    private val _editMode = MutableStateFlow(EditMode.VIEW)
    private val _rangeStart = MutableStateFlow<LocalDate?>(null)
    private val _rangeEnd = MutableStateFlow<LocalDate?>(null)
    private val _showShiftEditor = MutableStateFlow(false)
    private val _editingShift = MutableStateFlow<Shift?>(null)
    private val _showShiftsManager = MutableStateFlow(false)
    private val _detailDate = MutableStateFlow<LocalDate?>(null)
    private val _showStats = MutableStateFlow(false)
    private val _statsPeriod = MutableStateFlow(StatsPeriod.MONTH)
    private val _statsYearMonth = MutableStateFlow(YearMonth.now())
    private val _showExport = MutableStateFlow(false)
    private val _exportCalendars = MutableStateFlow<List<DeviceCalendar>>(emptyList())
    private val _selectedCalendarId = MutableStateFlow<Long?>(null)
    private val _exportRange = MutableStateFlow(ExportRange.CURRENT_MONTH)
    private val _exportIncludeRest = MutableStateFlow(false)
    private val _exportLoading = MutableStateFlow(false)
    private val _exportMessage = MutableStateFlow<String?>(null)
    private val _topTab = MutableStateFlow(TopTab.MONTH)
    private val _yearViewYear = MutableStateFlow(java.time.Year.now().value)
    private val _showPatternBuilder = MutableStateFlow(false)
    private val _showPatternsList = MutableStateFlow(false)
    private val _patternAwaitingStart = MutableStateFlow(false)
    private val _pendingPattern = MutableStateFlow<List<String?>>(emptyList())
    private val _patternStartDate = MutableStateFlow<LocalDate?>(null)
    private val _showApplyPattern = MutableStateFlow(false)
    private val _showPatternConfirmBar = MutableStateFlow(false)
    private val _patternUndoSnapshot = MutableStateFlow<Map<String, List<String>>>(emptyMap())
    private val _showProfile = MutableStateFlow(false)
    private val _showContracts = MutableStateFlow(false)
    private val _showCentersPicker = MutableStateFlow(false)
    private val _focusedContractId = MutableStateFlow<String?>(null)

    private data class ModeState(
        val selectedShiftId: String?, val isEraserSelected: Boolean, val editMode: EditMode,
        val rangeStart: LocalDate?, val rangeEnd: LocalDate?, val showShiftsManager: Boolean
    )
    private data class CoreState(
        val month: YearMonth, val shifts: List<Shift>,
        val assignments: Map<String, DayAssignment>, val notes: Map<String, DayNote>,
        val selectedCenter: String
    )

    val uiState: StateFlow<CalendarUiState> = combine(
        combine(
            _currentMonth,
            repo.shiftsFlow,
            repo.assignmentsByCenterFlow,
            repo.notesFlow,
            repo.selectedCenterFlow
        ) { month, shifts, byCenter, notes, center ->
            val assignments = byCenter[center] ?: emptyMap()
            CoreState(month, shifts, assignments, notes, center)
        },
        combine(
            combine(_selectedShiftId, _isEraserSelected, _editMode) { a, b, c -> Triple(a, b, c) },
            combine(_rangeStart, _rangeEnd, _showShiftsManager) { a, b, c -> Triple(a, b, c) }
        ) { t1, t2 -> ModeState(t1.first, t1.second, t1.third, t2.first, t2.second, t2.third) },
        combine(
            combine(_showShiftEditor, _editingShift, _detailDate) { show, editing, detail -> Triple(show, editing, detail) },
            combine(_showStats, _statsPeriod, _statsYearMonth) { showStats, period, ym -> Triple(showStats, period, ym) },
            combine(
                combine(_showExport, _exportCalendars, _selectedCalendarId) { a, b, c -> Triple(a, b, c) },
                combine(_exportRange, _exportIncludeRest, _exportLoading, _exportMessage) { r, ir, l, m -> listOf(r, ir, l, m) }
            ) { t, extra -> t to extra }
        ) { editor, stats, exportPack -> Triple(editor, stats, exportPack) },
        combine(
            combine(_topTab, _yearViewYear) { tab, year -> tab to year },
            combine(
                combine(_showPatternBuilder, _patternAwaitingStart, _pendingPattern) { a, b, c -> Triple(a, b, c) },
                combine(_patternStartDate, _showApplyPattern) { d, e -> d to e }
            ) { t, p -> t to p }
        ) { tabYear, patternPack -> tabYear to patternPack }
    ) { core, modeState, pack, tabPattern ->
        val tabYear = tabPattern.first
        val patternPack = tabPattern.second
        val (showBuilder, awaitingStart, pending) = patternPack.first
        val (patternStart, showApply) = patternPack.second
        val (editor, stats, exportPack) = pack
        val (showEditor, editing, detail) = editor
        val (showStats, period, statsYm) = stats
        val (exportTriple, exportExtra) = exportPack
        val (showExport, calendars, selectedCalId) = exportTriple
        val exportRange = exportExtra[0] as ExportRange
        val includeRest = exportExtra[1] as Boolean
        val exportLoading = exportExtra[2] as Boolean
        val exportMessage = exportExtra[3] as String?
        CalendarUiState(
            currentMonth = core.month, selectedCenter = core.selectedCenter, shifts = core.shifts, assignments = core.assignments, notes = core.notes,
            selectedShiftId = modeState.selectedShiftId ?: core.shifts.firstOrNull()?.id,
            isEraserSelected = modeState.isEraserSelected, editMode = modeState.editMode,
            rangeStart = modeState.rangeStart, rangeEnd = modeState.rangeEnd,
            showShiftEditor = showEditor, editingShift = editing, showShiftsManager = modeState.showShiftsManager,
            detailDate = detail, showStats = showStats, statsPeriod = period, statsYearMonth = statsYm,
            showExport = showExport, exportCalendars = calendars, selectedCalendarId = selectedCalId,
            exportRange = exportRange, exportIncludeRest = includeRest, exportLoading = exportLoading,
            exportMessage = exportMessage, topTab = tabYear.first, yearViewYear = tabYear.second,
            showPatternBuilder = showBuilder, patternAwaitingStart = awaitingStart, pendingPattern = pending,
            patternStartDate = patternStart, showApplyPattern = showApply
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CalendarUiState())

    val userProfile: StateFlow<UserProfile> = repo.profileFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserProfile())
    val contracts: StateFlow<List<WorkContract>> = repo.contractsFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val showProfile: StateFlow<Boolean> = _showProfile
    val showContracts: StateFlow<Boolean> = _showContracts
    val showCentersPicker: StateFlow<Boolean> = _showCentersPicker
    val centerNames: StateFlow<List<String>> = repo.centerNamesFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000),
        listOf("Basurto", "Cruces", "Sin nombre", "Sin nombre", "Sin nombre")
    )
    val focusedContractId: StateFlow<String?> = _focusedContractId
    val savedPatterns: StateFlow<List<SavedPattern>> = repo.patternsFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val showPatternsList: StateFlow<Boolean> = _showPatternsList
    val showPatternConfirmBar: StateFlow<Boolean> = _showPatternConfirmBar

    fun openProfile() { _showProfile.value = true }
    fun dismissProfile() { _showProfile.value = false }
    fun openContracts() { _showContracts.value = true }
    fun dismissContracts() { _showContracts.value = false }
    fun openCentersPicker() { _showCentersPicker.value = true }
    fun dismissCentersPicker() { _showCentersPicker.value = false }
    fun renameCenter(index: Int, newName: String) {
        viewModelScope.launch { repo.renameCenter(index, newName); syncAfterChange() }
    }
    fun clearFocusedContract() { _focusedContractId.value = null }
    fun focusContract(contract: WorkContract) {
        try {
            val start = LocalDate.parse(contract.startDate)
            _currentMonth.value = YearMonth.from(start)
        } catch (_: Exception) { }
        _focusedContractId.value = contract.id
        _topTab.value = TopTab.MONTH
        _showContracts.value = false
    }
    fun saveProfile(profile: UserProfile) { viewModelScope.launch { repo.saveProfile(profile) } }
    fun saveContracts(list: List<WorkContract>) { viewModelScope.launch { repo.saveContracts(list) } }

    fun estimatePayroll(
        yearMonth: YearMonth = uiState.value.currentMonth,
        state: CalendarUiState = uiState.value
    ): PayrollEstimate = PayrollCalculator.estimateMonth(
        yearMonth = yearMonth,
        profile = userProfile.value,
        assignments = state.assignments,
        shifts = state.shifts,
        contracts = contracts.value
    )

    fun previousMonth() { _currentMonth.value = _currentMonth.value.minusMonths(1) }
    fun nextMonth() { _currentMonth.value = _currentMonth.value.plusMonths(1) }
    fun setSelectedCenter(center: String) {
        viewModelScope.launch { repo.setSelectedCenter(center); syncAfterChange() }
    }

    fun goToToday() { _currentMonth.value = YearMonth.now() }

    fun setTopTab(tab: TopTab) {
        if ((tab == TopTab.YEAR || tab == TopTab.SUMMARY) && _topTab.value == TopTab.MONTH) {
            _yearViewYear.value = _currentMonth.value.year
        }
        _topTab.value = tab
    }
    fun setYearViewYear(year: Int) { _yearViewYear.value = year }
    fun previousYearView() { _yearViewYear.value = _yearViewYear.value - 1 }
    fun nextYearView() { _yearViewYear.value = _yearViewYear.value + 1 }
    fun openMonthFromYear(year: Int, month: Int) {
        _currentMonth.value = YearMonth.of(year, month); _topTab.value = TopTab.MONTH
    }

    fun selectShift(shiftId: String) { _selectedShiftId.value = shiftId; _isEraserSelected.value = false }
    fun selectEraser() { _isEraserSelected.value = true; _selectedShiftId.value = null }
    fun setEditMode(mode: EditMode) { _editMode.value = mode; if (mode != EditMode.EDIT) clearRange() }

    fun togglePaintMode() {
        if (_editMode.value == EditMode.PAINT) _editMode.value = EditMode.VIEW
        else { _editMode.value = EditMode.PAINT; clearRange() }
    }
    fun toggleEditMode() {
        if (_editMode.value == EditMode.EDIT) { _editMode.value = EditMode.VIEW; clearRange() }
        else _editMode.value = EditMode.EDIT
    }

    fun openShiftsManager() { _showShiftsManager.value = true }
    fun dismissShiftsManager() { _showShiftsManager.value = false }

    fun onDayClicked(year: Int, month: Int, day: Int) {
        val date = LocalDate.of(year, month, day)
        if (_patternAwaitingStart.value) {
            _patternStartDate.value = date; _patternAwaitingStart.value = false; _showApplyPattern.value = true; return
        }
        when (_editMode.value) {
            EditMode.PAINT -> paintDay(date)
            EditMode.EDIT -> selectRangeDay(date)
            EditMode.VIEW -> _detailDate.value = date
        }
    }
    fun onDayLongPressed(year: Int, month: Int, day: Int) { _detailDate.value = LocalDate.of(year, month, day) }
    fun dismissDayDetail() { _detailDate.value = null }

    private fun paintDay(date: LocalDate) {
        val center = uiState.value.selectedCenter
        if (_isEraserSelected.value) {
            viewModelScope.launch {
                repo.setShiftOnDay(date.year, date.monthValue, date.dayOfMonth, null, center = center)
                syncAfterChange()
            }; return
        }
        val selectedId = _selectedShiftId.value ?: return
        val wasPainted = uiState.value.assignments[
            DayAssignment.key(date.year, date.monthValue, date.dayOfMonth)
        ]?.shiftIds?.contains(selectedId) == true
        viewModelScope.launch {
            // Dos turnos por día: añade el segundo, quita el ya pintado
            // o sustituye el segundo (ver DayPaintLogic).
            repo.toggleShiftOnDay(date.year, date.monthValue, date.dayOfMonth, selectedId, center = center)
            val planned = syncAfterChange()
            // Confirmación con la fecha real si esta pintada programa alarma.
            if (!wasPainted) {
                planned.firstOrNull {
                    it.date == date && it.shift.id == selectedId &&
                        ShiftAlarmLogic.shouldShowAlarmToast(it.shift)
                }?.let { _alarmToast.value = ShiftAlarmLogic.toastLabel(it) }
            }
        }
    }

    private fun selectRangeDay(date: LocalDate) {
        val start = _rangeStart.value; val end = _rangeEnd.value
        when {
            start == null -> { _rangeStart.value = date; _rangeEnd.value = null }
            end == null -> _rangeEnd.value = date
            else -> { _rangeStart.value = date; _rangeEnd.value = null }
        }
    }
    fun clearRange() { _rangeStart.value = null; _rangeEnd.value = null }

    fun applyShiftToRange() {
        val range = uiState.value.selectedRange ?: return
        val shiftId = _selectedShiftId.value ?: return
        viewModelScope.launch {
            repo.applyBulk(range.days().associate { d -> Triple(d.year, d.monthValue, d.dayOfMonth) to listOf(shiftId) }, center = uiState.value.selectedCenter)
            syncAfterChange()
        }
    }
    fun clearRangeShifts() {
        val range = uiState.value.selectedRange ?: return
        viewModelScope.launch {
            repo.applyBulk(range.days().associate { d -> Triple(d.year, d.monthValue, d.dayOfMonth) to emptyList() }, center = uiState.value.selectedCenter)
            syncAfterChange()
        }
    }

    fun repeatPattern(cycles: Int = -1) {
        val range = uiState.value.selectedRange ?: return
        val state = uiState.value
        val patternDays = range.days(); if (patternDays.isEmpty()) return
        val pattern = patternDays.map { d ->
            state.assignments[DayAssignment.key(d.year, d.monthValue, d.dayOfMonth)]?.shiftIds ?: emptyList()
        }
        val patternLen = pattern.size
        val startAfter = range.end.plusDays(1)
        val endDate = if (cycles < 0) YearMonth.from(range.end).atEndOfMonth()
        else startAfter.plusDays((patternLen * cycles).toLong() - 1)
        if (startAfter.isAfter(endDate)) return
        viewModelScope.launch {
            val updates = mutableMapOf<Triple<Int, Int, Int>, List<String>>()
            var cursor = startAfter; var index = 0
            while (!cursor.isAfter(endDate)) {
                updates[Triple(cursor.year, cursor.monthValue, cursor.dayOfMonth)] = pattern[index % patternLen]
                cursor = cursor.plusDays(1); index++
            }
            if (updates.isNotEmpty()) repo.applyBulk(updates, center = uiState.value.selectedCenter)
            syncAfterChange()
        }
    }

    fun saveNote(note: DayNote) {
        viewModelScope.launch {
            repo.saveNote(note)
            if (note.hasAlarm) alarmScheduler.schedule(note) else alarmScheduler.cancel(note)
            dismissDayDetail()
        }
    }
    fun deleteNote(year: Int, month: Int, day: Int) {
        viewModelScope.launch {
            alarmScheduler.cancel(DayNote.key(year, month, day))
            repo.deleteNote(year, month, day); dismissDayDetail()
        }
    }

    fun openCreateShift() { _editingShift.value = null; _showShiftEditor.value = true }
    fun openEditShift(shift: Shift) { _editingShift.value = shift; _showShiftEditor.value = true }
    fun dismissShiftEditor() { _showShiftEditor.value = false; _editingShift.value = null }

    fun saveShift(shift: Shift) {
        viewModelScope.launch {
            val current = uiState.value.shifts.toMutableList()
            val index = current.indexOfFirst { it.id == shift.id }
            if (index >= 0) current[index] = shift else current.add(shift)
            repo.saveShifts(current)
            val planned = syncAfterChange()
            if (ShiftAlarmLogic.shouldShowAlarmToast(shift)) {
                planned.firstOrNull { it.shift.id == shift.id }
                    ?.let { _alarmToast.value = ShiftAlarmLogic.toastLabel(it) }
            }
            if (index < 0) _selectedShiftId.value = shift.id
            dismissShiftEditor()
        }
    }
    fun deleteShift(shift: Shift) {
        viewModelScope.launch {
            val current = uiState.value.shifts.filter { it.id != shift.id }
            repo.saveShifts(current); syncAfterChange()
            if (_selectedShiftId.value == shift.id) _selectedShiftId.value = current.firstOrNull()?.id
            dismissShiftEditor()
        }
    }
    fun duplicateShift(shift: Shift) {
        val copy = shift.copy(id = java.util.UUID.randomUUID().toString(), name = "${shift.name} (copia)")
        viewModelScope.launch { repo.saveShifts(uiState.value.shifts + copy); syncAfterChange() }
    }

    fun openPatternBuilder() {
        _editMode.value = EditMode.VIEW
        clearRange()
        _topTab.value = TopTab.MONTH
        _showPatternsList.value = true
    }
    fun dismissPatternsList() { _showPatternsList.value = false }
    fun dismissPatternBuilder() { _showPatternBuilder.value = false }
    fun confirmPatternSequence(sequence: List<String?>) {
        if (sequence.isEmpty()) return
        _pendingPattern.value = sequence
        _showPatternBuilder.value = false
        _showPatternsList.value = false
        _patternAwaitingStart.value = true
        _topTab.value = TopTab.MONTH
    }
    fun savePatterns(list: List<SavedPattern>) {
        viewModelScope.launch { repo.savePatterns(list) }
    }
    fun applySavedPattern(pattern: SavedPattern) {
        if (pattern.sequence.isEmpty()) return
        _pendingPattern.value = pattern.sequence
        _showPatternsList.value = false
        _showPatternBuilder.value = false
        _patternAwaitingStart.value = true
        _topTab.value = TopTab.MONTH
    }
    fun cancelPatternAwaiting() {
        _patternAwaitingStart.value = false; _pendingPattern.value = emptyList()
        _patternStartDate.value = null; _showApplyPattern.value = false
    }
    fun dismissApplyPattern() {
        _showApplyPattern.value = false; _pendingPattern.value = emptyList(); _patternStartDate.value = null
    }
    fun applyPendingPattern(mode: String, count: Int, untilDate: LocalDate?) {
        val pattern = _pendingPattern.value; if (pattern.isEmpty()) return
        val startDate: LocalDate = _patternStartDate.value ?: return
        val endDate: LocalDate = when (mode) {
            "END_OF_MONTH" -> YearMonth.from(startDate).atEndOfMonth()
            "CYCLES" -> startDate.plusDays((pattern.size * count.coerceAtLeast(1)).toLong() - 1)
            "MONTHS" -> startDate.plusMonths(count.coerceAtLeast(1).toLong()).minusDays(1)
            "UNTIL_DATE" -> untilDate ?: return
            else -> YearMonth.from(startDate).atEndOfMonth()
        }
        if (endDate.isBefore(startDate)) return
        val currentAssignments = uiState.value.assignments
        viewModelScope.launch {
            val updates = mutableMapOf<Triple<Int, Int, Int>, List<String>>()
            val snapshot = mutableMapOf<String, List<String>>()
            var cursor = startDate; var index = 0
            while (!cursor.isAfter(endDate)) {
                val key = DayAssignment.key(cursor.year, cursor.monthValue, cursor.dayOfMonth)
                snapshot[key] = currentAssignments[key]?.shiftIds ?: emptyList()
                val shiftId = pattern[index % pattern.size]
                updates[Triple(cursor.year, cursor.monthValue, cursor.dayOfMonth)] =
                    if (shiftId == null) emptyList() else listOf(shiftId)
                cursor = cursor.plusDays(1); index++
            }
            if (updates.isNotEmpty()) {
                repo.applyBulk(updates, center = uiState.value.selectedCenter)
                _patternUndoSnapshot.value = snapshot
                _showPatternConfirmBar.value = true
                syncAfterChange()
            }
        }
        _showApplyPattern.value = false; _pendingPattern.value = emptyList()
        _patternStartDate.value = null; _patternAwaitingStart.value = false
    }

    fun acceptPatternApply() {
        _patternUndoSnapshot.value = emptyMap()
        _showPatternConfirmBar.value = false
    }

    fun undoPatternApply() {
        val snapshot = _patternUndoSnapshot.value
        if (snapshot.isEmpty()) {
            _showPatternConfirmBar.value = false
            return
        }
        viewModelScope.launch {
            val updates = snapshot.mapKeys { (key, _) ->
                val parts = key.split("-")
                Triple(parts[0].toInt(), parts[1].toInt(), parts[2].toInt())
            }
            repo.applyBulk(updates, center = uiState.value.selectedCenter)
            _patternUndoSnapshot.value = emptyMap()
            _showPatternConfirmBar.value = false
            syncAfterChange()
        }
    }

    fun openStats() { _statsYearMonth.value = _currentMonth.value; _showStats.value = true }
    fun dismissStats() { _showStats.value = false }
    fun setStatsPeriod(period: StatsPeriod) { _statsPeriod.value = period }
    fun statsPrevious() {
        val ym = _statsYearMonth.value
        _statsYearMonth.value = if (_statsPeriod.value == StatsPeriod.MONTH) ym.minusMonths(1) else ym.minusYears(1)
    }
    fun statsNext() {
        val ym = _statsYearMonth.value
        _statsYearMonth.value = if (_statsPeriod.value == StatsPeriod.MONTH) ym.plusMonths(1) else ym.plusYears(1)
    }
    fun computeStats(state: CalendarUiState = uiState.value): StatsSummary {
        val ym = state.statsYearMonth
        val (from, to) = if (state.statsPeriod == StatsPeriod.MONTH) ym.atDay(1) to ym.atEndOfMonth()
        else LocalDate.of(ym.year, 1, 1) to LocalDate.of(ym.year, 12, 31)
        return StatsCalculator.calculate(from, to, state.assignments, state.shifts)
    }

    fun openExport() { _exportMessage.value = null; _showExport.value = true; refreshCalendarList() }
    fun dismissExport() { _showExport.value = false; _exportMessage.value = null; _exportLoading.value = false }
    fun refreshCalendarList() {
        viewModelScope.launch {
            val list = CalendarExporter(getApplication()).listCalendars()
            _exportCalendars.value = list
            if (_selectedCalendarId.value == null) _selectedCalendarId.value = list.firstOrNull()?.id
        }
    }
    fun selectExportCalendar(id: Long) { _selectedCalendarId.value = id }
    fun setExportRange(range: ExportRange) { _exportRange.value = range }
    fun setExportIncludeRest(include: Boolean) { _exportIncludeRest.value = include }
    fun setExportMessage(message: String?) { _exportMessage.value = message }

    private fun exportBounds(): Pair<LocalDate, LocalDate> {
        val ym = uiState.value.currentMonth
        return when (_exportRange.value) {
            ExportRange.CURRENT_MONTH -> ym.atDay(1) to ym.atEndOfMonth()
            ExportRange.CURRENT_YEAR -> LocalDate.of(ym.year, 1, 1) to LocalDate.of(ym.year, 12, 31)
        }
    }

    fun exportToDeviceCalendar() {
        val calId = _selectedCalendarId.value ?: return
        val state = uiState.value
        viewModelScope.launch {
            _exportLoading.value = true; _exportMessage.value = null
            try {
                val (from, to) = exportBounds()
                val result = CalendarExporter(getApplication()).exportToCalendar(
                    calId, from, to, state.assignments, state.shifts, _exportIncludeRest.value
                )
                _exportMessage.value = result.message
            } catch (e: Exception) {
                _exportMessage.value = "Error: ${e.message}"
            } finally { _exportLoading.value = false }
        }
    }

    fun buildIcsShareIntent(): Intent? {
        val state = uiState.value
        return try {
            val (from, to) = exportBounds()
            CalendarExporter(getApplication()).createIcsShareIntent(
                from, to, state.assignments, state.shifts, _exportIncludeRest.value
            )
        } catch (e: Exception) {
            _exportMessage.value = "Error al crear .ics: ${e.message}"
            null
        }
    }

    // --- Copia de seguridad (opción A, ver BackupLogic) -----------------

    /** Vista previa pendiente de confirmar: copia validada + conteos. */
    data class BackupPreview(
        val backup: BackupLogic.Backup,
        val currentCounts: BackupLogic.Counts,
        val isPreviousRestore: Boolean
    )

    private val _showBackup = MutableStateFlow(false)
    val showBackup: StateFlow<Boolean> = _showBackup
    private val _backupCurrentCounts = MutableStateFlow<BackupLogic.Counts?>(null)
    val backupCurrentCounts: StateFlow<BackupLogic.Counts?> = _backupCurrentCounts
    private val _previousBackupLabel = MutableStateFlow<String?>(null)
    val previousBackupLabel: StateFlow<String?> = _previousBackupLabel
    private val _backupMessage = MutableStateFlow<String?>(null)
    val backupMessage: StateFlow<String?> = _backupMessage
    private val _backupError = MutableStateFlow<String?>(null)
    val backupError: StateFlow<String?> = _backupError
    private val _backupPreview = MutableStateFlow<BackupPreview?>(null)
    val backupPreview: StateFlow<BackupPreview?> = _backupPreview

    private fun previousBackupFile(): File =
        File(getApplication<Application>().filesDir, "backup-previo.json")

    fun openBackup() {
        _backupMessage.value = null
        _backupError.value = null
        _showBackup.value = true
        viewModelScope.launch { refreshBackupInfo() }
    }

    fun dismissBackup() {
        _showBackup.value = false
        _backupPreview.value = null
    }

    private suspend fun refreshBackupInfo() {
        _backupCurrentCounts.value =
            BackupLogic.countsOf(repo.snapshotBackupData())
        val previous = readPreviousBackup()
        _previousBackupLabel.value = previous?.let { formatExportedAt(it.exportedAt) }
    }

    private fun readPreviousBackup(): BackupLogic.Backup? {
        val file = previousBackupFile()
        if (!file.exists()) return null
        val text = runCatching { file.readText() }.getOrNull() ?: return null
        return (BackupLogic.parse(text) as? BackupLogic.ParseResult.Ok)?.backup
    }

    private fun nowStamp(): String =
        LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)

    /** Fecha legible de una copia: «16 de diciembre de 2026, 15:30». */
    fun formatExportedAt(exportedAt: String): String = try {
        LocalDateTime.parse(exportedAt).format(
            DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy, HH:mm", Locale("es", "ES"))
        )
    } catch (e: Exception) {
        exportedAt.ifBlank { "fecha desconocida" }
    }

    /** Genera el fichero de copia y devuelve el Intent para compartirlo. */
    fun buildBackupShareIntent(onReady: (Intent?) -> Unit) {
        viewModelScope.launch {
            try {
                val app = getApplication<Application>()
                val envelope = BackupLogic.buildEnvelope(
                    repo.snapshotBackupData(), nowStamp()
                )
                val dir = File(app.cacheDir, "exports").apply { mkdirs() }
                val fileName = "txandaka-backup-${LocalDate.now()}.json"
                val file = File(dir, fileName)
                file.writeText(envelope)
                val uri = FileProvider.getUriForFile(
                    app, "${app.packageName}.fileprovider", file
                )
                onReady(
                    Intent(Intent.ACTION_SEND).apply {
                        type = "application/json"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_SUBJECT, "Copia de seguridad Txandaka")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                )
            } catch (e: Exception) {
                _backupError.value = "No se pudo crear la copia: ${e.message}"
                onReady(null)
            }
        }
    }

    /** Lee y valida el fichero elegido; si vale, deja la vista previa. */
    fun onBackupFilePicked(uri: Uri) {
        viewModelScope.launch {
            _backupError.value = null
            _backupMessage.value = null
            val text = try {
                getApplication<Application>().contentResolver
                    .openInputStream(uri)?.bufferedReader()?.readText()
            } catch (e: Exception) {
                null
            }
            if (text == null) {
                _backupError.value = "No se pudo leer ese fichero."
                return@launch
            }
            when (val result = BackupLogic.parse(text)) {
                is BackupLogic.ParseResult.Error ->
                    _backupError.value = result.message
                is BackupLogic.ParseResult.Ok -> _backupPreview.value = BackupPreview(
                    backup = result.backup,
                    currentCounts = BackupLogic.countsOf(repo.snapshotBackupData()),
                    isPreviousRestore = false
                )
            }
        }
    }

    /** Vista previa de la copia previa automática, para deshacer. */
    fun requestRestorePrevious() {
        viewModelScope.launch {
            _backupError.value = null
            _backupMessage.value = null
            val previous = readPreviousBackup()
            if (previous == null) {
                _backupError.value = "No hay copia previa guardada."
                refreshBackupInfo()
                return@launch
            }
            _backupPreview.value = BackupPreview(
                backup = previous,
                currentCounts = BackupLogic.countsOf(repo.snapshotBackupData()),
                isPreviousRestore = true
            )
        }
    }

    fun cancelBackupPreview() { _backupPreview.value = null }

    // --- Importar cartelera desde PDF (ver CarteleraParser) ------------

    private val _showCartelera = MutableStateFlow(false)
    val showCartelera: StateFlow<Boolean> = _showCartelera
    private val _carteleraLoading = MutableStateFlow(false)
    val carteleraLoading: StateFlow<Boolean> = _carteleraLoading
    private val _carteleraError = MutableStateFlow<String?>(null)
    val carteleraError: StateFlow<String?> = _carteleraError
    private val _carteleraPreview = MutableStateFlow<CarteleraPreviewState?>(null)
    val carteleraPreview: StateFlow<CarteleraPreviewState?> = _carteleraPreview
    private val _showCarteleraConfirmBar = MutableStateFlow(false)
    val showCarteleraConfirmBar: StateFlow<Boolean> = _showCarteleraConfirmBar
    private val _carteleraUndo = MutableStateFlow<Pair<String, Map<String, List<String>>>?>(null)

    fun openCartelera() {
        _carteleraError.value = null
        _carteleraPreview.value = null
        _showCartelera.value = true
    }

    fun dismissCartelera() {
        if (_carteleraLoading.value) return
        _showCartelera.value = false
        _carteleraPreview.value = null
        _carteleraError.value = null
    }

    /** Texto del PDF en el móvil + parser: éxito deja la previa. */
    fun onCarteleraPdfPicked(uri: Uri) {
        viewModelScope.launch {
            _carteleraLoading.value = true
            _carteleraError.value = null
            try {
                when (val result = CarteleraPdf.read(getApplication(), uri)) {
                    is CarteleraPdf.Result.Error ->
                        _carteleraError.value = result.message
                    is CarteleraPdf.Result.Ok ->
                        _carteleraPreview.value = CarteleraPreviewState(
                            yearMonth = result.parsed.yearMonth,
                            center = uiState.value.selectedCenter,
                            cells = result.parsed.cells,
                            sourceNote = listOfNotNull(
                                if (result.monthsFound > 1) {
                                    "El PDF trae ${result.monthsFound} meses: " +
                                        "se importa el primero. Importa el " +
                                        "PDF de nuevo para los demás."
                                } else {
                                    null
                                },
                                result.parsed.debug.ifBlank { null }
                            ).joinToString(" ").ifBlank { null }
                        )
                }
            } catch (e: Exception) {
                _carteleraError.value =
                    "No se pudo leer ese PDF (${e.message}). " +
                        "Comprueba que es el PDF de la cartelera."
            } finally {
                _carteleraLoading.value = false
            }
        }
    }

    /** Tocar un día de la previa cicla M → Tarde → BT → Libre → vacío. */
    fun cycleCarteleraDay(day: Int) {
        val preview = _carteleraPreview.value ?: return
        _carteleraPreview.value = preview.copy(
            cells = preview.cells.map { cell ->
                if (cell.day != day) cell
                else cell.copy(
                    code = CarteleraParser.nextCode(cell.code),
                    doubtful = false
                )
            }
        )
    }

    fun cancelCarteleraPreview() { _carteleraPreview.value = null }

    /**
     * Elección explícita en la previa cuando falta el turno BT:
     * crearlo o dejar los días BT vacíos. Nunca se recrea solo.
     */
    fun setCarteleraCreateMissingBt(create: Boolean) {
        val preview = _carteleraPreview.value ?: return
        _carteleraPreview.value = preview.copy(createMissingBt = create)
    }

    /**
     * Pinta el mes de la previa en su centro, sustituyendo esos días
     * (vacío = sin turno). Crea antes el turno que falte desde su
     * plantilla (BT solo si se eligió en la previa), guarda
     * snapshot para deshacer y resincroniza
     * alarmas de turno y widgets.
     */
    fun confirmCartelera() {
        val preview = _carteleraPreview.value ?: return
        viewModelScope.launch {
            try {
                var shifts = repo.shiftsFlow.first()
                // BT borrado no resucita: sin elección explícita en
                // la previa, los días BT se pintan vacíos.
                val needed = preview.cells.mapNotNull { cell ->
                    CarteleraParser.effectiveCode(
                        cell.code, shifts, preview.createMissingBt
                    )
                }.distinct()
                val missing = needed.filter {
                    CarteleraParser.resolveShift(it, shifts) == null
                }
                if (missing.isNotEmpty()) {
                    val created = missing.map { code ->
                        val template = CarteleraParser.defaultShiftFor(code)
                        if (shifts.any { it.id == template.id }) {
                            template.copy(id = java.util.UUID.randomUUID().toString())
                        } else {
                            template
                        }
                    }
                    shifts = shifts + created
                    repo.saveShifts(shifts)
                }
                val ym = preview.yearMonth
                val current = repo.assignmentsByCenterFlow.first()[preview.center]
                    ?: emptyMap()
                val snapshot = preview.cells.associate { cell ->
                    val key = DayAssignment.key(ym.year, ym.monthValue, cell.day)
                    key to (current[key]?.shiftIds ?: emptyList())
                }
                val updates = preview.cells.associate { cell ->
                    val shiftId = CarteleraParser.effectiveCode(
                        cell.code, shifts, preview.createMissingBt
                    )?.let {
                        CarteleraParser.resolveShift(it, shifts)?.id
                    }
                    Triple(ym.year, ym.monthValue, cell.day) to
                        (shiftId?.let { listOf(it) } ?: emptyList())
                }
                repo.applyBulk(updates, center = preview.center)
                _carteleraUndo.value = preview.center to snapshot
                _showCarteleraConfirmBar.value = true
                _carteleraPreview.value = null
                _showCartelera.value = false
                _currentMonth.value = ym
                _topTab.value = TopTab.MONTH
                syncAfterChange()
            } catch (e: Exception) {
                _carteleraError.value =
                    "No se pudo pintar la cartelera: ${e.message}. " +
                        "Tus días no se han tocado."
                _carteleraPreview.value = null
            }
        }
    }

    fun acceptCarteleraApply() {
        _carteleraUndo.value = null
        _showCarteleraConfirmBar.value = false
    }

    fun undoCarteleraApply() {
        val undo = _carteleraUndo.value
        _carteleraUndo.value = null
        _showCarteleraConfirmBar.value = false
        if (undo == null) return
        val (center, snapshot) = undo
        viewModelScope.launch {
            val updates = snapshot.mapKeys { (key, _) ->
                val parts = key.split("-")
                Triple(parts[0].toInt(), parts[1].toInt(), parts[2].toInt())
            }
            repo.applyBulk(updates, center = center)
            syncAfterChange()
        }
    }

    /**
     * Aplica la copia de la vista previa. Antes guarda lo actual como
     * copia previa (si se está restaurando la previa, se intercambian:
     * lo actual pasa a ser la previa, para poder deshacer también eso).
     * Después: alarmas de notas y de turno y widgets al día.
     */
    fun confirmBackupImport() {
        val preview = _backupPreview.value ?: return
        viewModelScope.launch {
            try {
                val oldNoteKeys = repo.notesFlow.first().keys
                val currentEnvelope = BackupLogic.buildEnvelope(
                    repo.snapshotBackupData(), nowStamp()
                )
                previousBackupFile().writeText(currentEnvelope)
                repo.applyBackupData(preview.backup.data)
                // Una copia antigua puede no traer BT: se añade una
                // sola vez si esta instalación aún no lo había hecho.
                repo.ensureDefaults()
                // Alarmas de notas: fuera las que ya no existen, y las
                // nuevas programadas. Las de turno se resincronizan solas
                // cancelando las obsoletas (ver resyncShiftAlarms).
                val newNotes = repo.notesFlow.first()
                (oldNoteKeys - newNotes.keys).forEach { alarmScheduler.cancel(it) }
                alarmScheduler.rescheduleAll(newNotes.values)
                syncAfterChange()
                _backupPreview.value = null
                _backupError.value = null
                _backupMessage.value = if (preview.isPreviousRestore) {
                    "Copia previa restaurada. Lo que tenías queda guardado " +
                        "como copia previa, por si quieres volver."
                } else {
                    "Copia importada. Lo que tenías antes queda guardado " +
                        "como copia previa, por si quieres deshacerlo."
                }
                refreshBackupInfo()
            } catch (e: Exception) {
                _backupError.value =
                    "No se pudo importar la copia: ${e.message}. " +
                        "Tus datos no se han tocado."
            }
        }
    }
}
