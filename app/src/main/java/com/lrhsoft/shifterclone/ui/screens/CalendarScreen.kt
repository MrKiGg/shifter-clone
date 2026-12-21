package com.lrhsoft.shifterclone.ui.screens

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lrhsoft.shifterclone.alarm.AlarmScheduler
import com.lrhsoft.shifterclone.data.LaborRightsCalculator
import com.lrhsoft.shifterclone.data.StatsCalculator
import com.lrhsoft.shifterclone.model.Shift
import com.lrhsoft.shifterclone.ui.components.ApplyPatternDialog
import com.lrhsoft.shifterclone.ui.components.BackupPreviewContent
import com.lrhsoft.shifterclone.ui.components.BackupSheet
import com.lrhsoft.shifterclone.ui.components.CarteleraImportSheet
import com.lrhsoft.shifterclone.ui.components.CentersPickerSheet
import com.lrhsoft.shifterclone.ui.components.ContractsSheet
import com.lrhsoft.shifterclone.ui.components.DayDetailSheet
import com.lrhsoft.shifterclone.ui.components.ExportSheet
import com.lrhsoft.shifterclone.ui.components.PatternBuilderDialog
import com.lrhsoft.shifterclone.ui.components.PatternPickStartBanner
import com.lrhsoft.shifterclone.ui.components.PatternsManagerSheet
import com.lrhsoft.shifterclone.ui.components.ProfileSheet
import com.lrhsoft.shifterclone.ui.components.ShiftEditorDialog
import com.lrhsoft.shifterclone.ui.components.ShareMonthCapture
import com.lrhsoft.shifterclone.ui.components.ShareMonthRequest
import com.lrhsoft.shifterclone.ui.components.ShiftsManagerScreen
import com.lrhsoft.shifterclone.ui.components.buildShareMonthIntent
import com.lrhsoft.shifterclone.ui.components.StatsPeriod
import com.lrhsoft.shifterclone.ui.components.StatsSheet
import com.lrhsoft.shifterclone.ui.components.YearOverview
import com.lrhsoft.shifterclone.ui.components.YearSummary
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.lrhsoft.shifterclone.ui.theme.LocalTxandakaColors
import com.lrhsoft.shifterclone.ui.theme.shiftTint
import com.lrhsoft.shifterclone.ui.theme.shiftOnTint
import com.lrhsoft.shifterclone.ui.theme.shiftBarColor

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun CalendarScreen(viewModel: CalendarViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsState()
    val showProfile by viewModel.showProfile.collectAsState()
    val showContracts by viewModel.showContracts.collectAsState()
    val showCentersPicker by viewModel.showCentersPicker.collectAsState()
    val centerNames by viewModel.centerNames.collectAsState()
    val userProfile by viewModel.userProfile.collectAsState()
    val contracts by viewModel.contracts.collectAsState()
    val showPatternsList by viewModel.showPatternsList.collectAsState()
    val savedPatterns by viewModel.savedPatterns.collectAsState()
    val showPatternConfirmBar by viewModel.showPatternConfirmBar.collectAsState()

    // --- Transición de mes con parallax (opción B) ---
    // El estado vive aquí para que flechas y título de la cabecera
    // animen lo mismo que el arrastre en MonthPane.
    val monthTransition = rememberMonthTransitionState(state.currentMonth)
    val transitionScope = rememberCoroutineScope()
    val context = LocalContext.current
    // «Reducir animaciones» del sistema: escala de animador a 0 =
    // cambio de mes instantáneo, sin deslizamiento.
    val animationsEnabled = remember {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) != 0f
    }
    LaunchedEffect(state.currentMonth) {
        monthTransition.syncExternal(state.currentMonth)
    }
    fun animateMonth(direction: Int) {
        transitionScope.launch {
            monthTransition.animateDirection(direction, animationsEnabled) {
                if (it > 0) viewModel.nextMonth() else viewModel.previousMonth()
            }
        }
    }

    // --- Permisos en tiempo de ejecución, pedidos cuando se necesitan ---
    fun calendarPermissionGranted(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED
    var hasCalendarPermission by remember { mutableStateOf(calendarPermissionGranted()) }
    var showExactAlarmDialog by remember { mutableStateOf(false) }
    var showNotificationSettingsDialog by remember { mutableStateOf(false) }

    // Denegación permanente: ya se pidió alguna vez y Android ya no
    // muestra el diálogo (rationale = false). Sin esto, pulsar
    // «Conceder permiso» tras cancelar no hacía nada visible: el
    // launcher volvía denegado al instante. La salida es Ajustes.
    val permissionPrefs = remember {
        context.getSharedPreferences("txandaka_permissions", android.content.Context.MODE_PRIVATE)
    }
    fun wasRequested(key: String): Boolean = permissionPrefs.getBoolean(key, false)
    fun markRequested(key: String) {
        permissionPrefs.edit().putBoolean(key, true).apply()
    }
    fun permanentlyDenied(key: String, vararg permissions: String): Boolean {
        val activity = context as? Activity ?: return false
        return wasRequested(key) && permissions.none {
            ActivityCompat.shouldShowRequestPermissionRationale(activity, it)
        }
    }
    var calendarNeedsSettings by remember {
        mutableStateOf(
            permanentlyDenied(
                "calendar_requested",
                Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR
            )
        )
    }

    fun openAppSettings() {
        try {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
            )
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(
                context,
                "Busca Txandaka en Ajustes > Aplicaciones para conceder el permiso",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        markRequested("calendar_requested")
        hasCalendarPermission = calendarPermissionGranted()
        calendarNeedsSettings = !hasCalendarPermission && permanentlyDenied(
            "calendar_requested",
            Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR
        )
        if (hasCalendarPermission) {
            viewModel.setExportMessage(null)
            viewModel.refreshCalendarList()
        } else {
            viewModel.setExportMessage(
                "Sin permiso de calendario no puedo exportar ahí; " +
                    "puedes compartir el archivo .ics, que no necesita permisos."
            )
        }
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        markRequested("notifications_requested")
        if (!granted) {
            if (permanentlyDenied(
                    "notifications_requested", Manifest.permission.POST_NOTIFICATIONS
                )
            ) {
                showNotificationSettingsDialog = true
            } else {
                Toast.makeText(
                    context,
                    "Sin permiso de notificaciones, las alarmas no se mostrarán. " +
                        "Puedes concederlo en Ajustes > Aplicaciones > Txandaka.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
    // Al crear una alarma (nota o turno): notificaciones en Android 13+ y,
    // si falta el permiso de alarma exacta, aviso con salida a Ajustes
    // (mientras tanto la alarma queda programada como inexacta). Con
    // USE_EXACT_ALARM en el manifest, canScheduleExact suele ser true y
    // no hay diálogo que pedir; si las notificaciones ya están
    // concedidas tampoco se pide nada, que es lo correcto.
    fun ensureAlarmPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            if (permanentlyDenied(
                    "notifications_requested", Manifest.permission.POST_NOTIFICATIONS
                )
            ) {
                showNotificationSettingsDialog = true
            } else {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (!AlarmScheduler(context).canScheduleExact()) {
            showExactAlarmDialog = true
        }
    }

    // Confirmación de la alarma programada al pintar/guardar turno.
    val alarmToast by viewModel.alarmToast.collectAsState()
    LaunchedEffect(alarmToast) {
        alarmToast?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.clearAlarmToast()
        }
    }
    // --- Compartir el mes como imagen: foto de datos al pulsar ---
    var shareMonthRequest by remember { mutableStateOf<ShareMonthRequest?>(null) }
    // --- Copia de seguridad: selector de fichero sin permisos ---
    val showBackup by viewModel.showBackup.collectAsState()
    val backupCurrentCounts by viewModel.backupCurrentCounts.collectAsState()
    val previousBackupLabel by viewModel.previousBackupLabel.collectAsState()
    val backupMessage by viewModel.backupMessage.collectAsState()
    val backupError by viewModel.backupError.collectAsState()
    val backupPreview by viewModel.backupPreview.collectAsState()
    val backupFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.onBackupFilePicked(uri)
    }
    // --- Importar cartelera desde foto: galería sin permisos y
    // cámara delegada a la app de cámara (sin permiso CAMERA) ---
    val showCartelera by viewModel.showCartelera.collectAsState()
    val carteleraLoading by viewModel.carteleraLoading.collectAsState()
    val carteleraError by viewModel.carteleraError.collectAsState()
    val carteleraPreview by viewModel.carteleraPreview.collectAsState()
    val showCarteleraConfirmBar by viewModel.showCarteleraConfirmBar.collectAsState()
    val carteleraGalleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.onCarteleraImagePicked(uri)
    }
    // La URI se guarda como String en estado salvable: con remember
    // a secas, girar el móvil recrea la actividad, la URI se pierde
    // y la foto de la cámara se ignoraba en silencio.
    var carteleraPhotoUri by rememberSaveable { mutableStateOf<String?>(null) }
    val carteleraCameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = carteleraPhotoUri?.let { Uri.parse(it) }
        carteleraPhotoUri = null
        when {
            success && uri != null -> viewModel.onCarteleraImagePicked(uri)
            success -> viewModel.onCarteleraCameraPhotoLost()
            // Cancelada por el usuario: sin mensaje, vuelve a la hoja.
        }
    }
    LaunchedEffect(state.showExport) {
        if (state.showExport) {
            hasCalendarPermission = calendarPermissionGranted()
            calendarNeedsSettings = !hasCalendarPermission && permanentlyDenied(
                "calendar_requested",
                Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR
            )
            if (hasCalendarPermission) viewModel.refreshCalendarList()
        }
    }

    val locale = Locale("es", "ES")
    fun monthTitle(yearMonth: YearMonth): String {
        val monthName = yearMonth.month
            .getDisplayName(TextStyle.FULL, locale)
            .replaceFirstChar { it.uppercase() }
        return "$monthName ${yearMonth.year}"
    }
    // En Mes, el título sigue al mes en reposo de la transición y
    // funde hacia el entrante durante el gesto (ver TxandakaHeader).
    val headerTitle = when (state.topTab) {
        TopTab.MONTH -> monthTitle(monthTransition.baseMonth)
        TopTab.YEAR -> state.yearViewYear.toString()
        TopTab.SUMMARY -> "Resumen ${state.yearViewYear}"
    }
    val headerSubtitle = todaySubtitle(state)

    Scaffold(
        topBar = {
            TxandakaHeader(
                selectedCenter = state.selectedCenter,
                title = headerTitle,
                subtitle = headerSubtitle,
                titleProgress = if (state.topTab == TopTab.MONTH) {
                    { monthTransition.progress.value }
                } else {
                    null
                },
                titleNext = monthTitle(monthTransition.baseMonth.plusMonths(1)),
                titlePrevious = monthTitle(monthTransition.baseMonth.minusMonths(1)),
                onCenterClick = { viewModel.openCentersPicker() },
                onPrevious = {
                    if (state.topTab == TopTab.MONTH) {
                        animateMonth(-1)
                    } else {
                        viewModel.previousYearView()
                    }
                },
                onNext = {
                    if (state.topTab == TopTab.MONTH) {
                        animateMonth(1)
                    } else {
                        viewModel.nextYearView()
                    }
                },
                onProfile = { viewModel.openProfile() },
                onContracts = { viewModel.openContracts() },
                onStats = { viewModel.openStats() },
                onExport = { viewModel.openExport() },
                onBackup = { viewModel.openBackup() },
                onImportCartelera = { viewModel.openCartelera() },
                onShareMonth = {
                    if (!monthTransition.isActive) {
                        shareMonthRequest = ShareMonthRequest(
                            yearMonth = state.currentMonth,
                            center = state.selectedCenter,
                            assignments = state.assignments,
                            shifts = state.shifts,
                            notes = state.notes
                        )
                    }
                },
                onToday = { if (!monthTransition.isActive) viewModel.goToToday() }
            )
        },
        bottomBar = {
            if (state.topTab == TopTab.MONTH) Column {
                if (state.editMode == EditMode.PAINT) {
                    PaintPaletteBar(
                        shifts = state.shifts,
                        selectedId = state.selectedShiftId,
                        isEraser = state.isEraserSelected,
                        onSelectShift = { viewModel.selectShift(it) },
                        onSelectEraser = { viewModel.selectEraser() }
                    )
                }
                if (state.editMode == EditMode.EDIT) {
                    RangeActions(
                        hasRange = state.selectedRange != null,
                        rangeSize = state.selectedRange?.size ?: 0,
                        onApply = { viewModel.applyShiftToRange() },
                        onClear = { viewModel.clearRangeShifts() },
                        onRepeat = { viewModel.repeatPattern() },
                        onClearSelection = { viewModel.clearRange() }
                    )
                }
                BottomModeBar(
                    mode = state.editMode,
                    patternActive = state.patternAwaitingStart || state.showPatternBuilder || showPatternsList,
                    onPaint = { viewModel.togglePaintMode() },
                    onEdit = { viewModel.toggleEditMode() },
                    onPattern = { viewModel.openPatternBuilder() },
                    onShifts = { viewModel.openShiftsManager() }
                )
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).background(MaterialTheme.colorScheme.background)) {
            TopTabBar(
                selected = state.topTab,
                onSelect = { viewModel.setTopTab(it) }
            )
            if (state.patternAwaitingStart) {
                PatternPickStartBanner(
                    patternLength = state.pendingPattern.size,
                    onCancel = { viewModel.cancelPatternAwaiting() }
                )
            }
            if (showPatternConfirmBar) {
                PatternApplyConfirmBar(
                    onAccept = { viewModel.acceptPatternApply() },
                    onUndo = { viewModel.undoPatternApply() }
                )
            }
            if (showCarteleraConfirmBar) {
                PatternApplyConfirmBar(
                    text = "Cartelera aplicada",
                    onAccept = { viewModel.acceptCarteleraApply() },
                    onUndo = { viewModel.undoCarteleraApply() }
                )
            }
            when (state.topTab) {
                TopTab.MONTH -> MonthPane(
                    state = state,
                    viewModel = viewModel,
                    transition = monthTransition,
                    transitionScope = transitionScope,
                    animationsEnabled = animationsEnabled,
                    modifier = Modifier.weight(1f),
                    onPaintShiftWithAlarm = { ensureAlarmPermissions() }
                )
                TopTab.YEAR -> YearOverview(
                    year = state.yearViewYear,
                    assignments = state.assignments,
                    shifts = state.shifts,
                    onPreviousYear = { viewModel.previousYearView() },
                    onNextYear = { viewModel.nextYearView() },
                    onMonthClick = { y, m -> viewModel.openMonthFromYear(y, m) },
                    modifier = Modifier.weight(1f)
                )
                TopTab.SUMMARY -> {
                    val from = LocalDate.of(state.yearViewYear, 1, 1)
                    val to = LocalDate.of(state.yearViewYear, 12, 31)
                    val summary = StatsCalculator.calculate(from, to, state.assignments, state.shifts)
                    YearSummary(
                        year = state.yearViewYear,
                        summary = summary,
                        onPreviousYear = { viewModel.previousYearView() },
                        onNextYear = { viewModel.nextYearView() },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    shareMonthRequest?.let { request ->
        ShareMonthCapture(
            request = request,
            onCaptured = { bitmap ->
                shareMonthRequest = null
                transitionScope.launch {
                    try {
                        val intent = withContext(Dispatchers.IO) {
                            buildShareMonthIntent(context, bitmap, request)
                        }
                        context.startActivity(
                            Intent.createChooser(intent, "Compartir mes como imagen")
                        )
                    } catch (_: ActivityNotFoundException) {
                        Toast.makeText(
                            context,
                            "No hay ninguna app para compartir la imagen",
                            Toast.LENGTH_LONG
                        ).show()
                    } catch (e: Exception) {
                        Toast.makeText(
                            context,
                            "No se pudo crear la imagen: ${e.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            },
            onError = { message ->
                shareMonthRequest = null
                Toast.makeText(
                    context,
                    "No se pudo crear la imagen: $message",
                    Toast.LENGTH_LONG
                ).show()
            }
        )
    }
    if (state.showShiftsManager) {
        ShiftsManagerScreen(
            shifts = state.shifts,
            onDismiss = { viewModel.dismissShiftsManager() },
            onEdit = { viewModel.openEditShift(it) },
            onDuplicate = { viewModel.duplicateShift(it) },
            onDelete = { viewModel.deleteShift(it) },
            onCreate = { viewModel.openCreateShift() }
        )
    }
    if (state.showShiftEditor) {
        ShiftEditorDialog(
            shift = state.editingShift,
            onDismiss = { viewModel.dismissShiftEditor() },
            onSave = { shift ->
                if (shift.autoAlarm) ensureAlarmPermissions()
                viewModel.saveShift(shift)
            },
            onDelete = if (state.editingShift != null) {
                { shift: Shift -> viewModel.deleteShift(shift) }
            } else null
        )
    }
    state.detailDate?.let { date ->
        val note = state.noteFor(date)
        val dayShifts = state.assignments["${date.year}-${date.monthValue}-${date.dayOfMonth}"]
            ?.shiftIds?.mapNotNull { id -> state.shifts.find { it.id == id } }.orEmpty()
        val dayContracts = contracts.filter { it.contains(date) }
        DayDetailSheet(
            date = date,
            shifts = dayShifts,
            note = note,
            contracts = dayContracts,
            onDismiss = { viewModel.dismissDayDetail() },
            onSave = { note ->
                if (note.hasAlarm) ensureAlarmPermissions()
                viewModel.saveNote(note)
            },
            onDelete = { viewModel.deleteNote(date.year, date.monthValue, date.dayOfMonth) },
            onContractClick = { viewModel.focusContract(it) }
        )
    }
    if (state.showStats) {
        val summary = viewModel.computeStats(state)
        val payroll = if (state.statsPeriod == StatsPeriod.MONTH) {
            viewModel.estimatePayroll(state.statsYearMonth, state)
        } else null
        val laborRights = LaborRightsCalculator.summarize(
            contracts = contracts,
            assignments = state.assignments,
            shifts = state.shifts
        )
        StatsSheet(
            summary = summary,
            period = state.statsPeriod,
            yearMonth = state.statsYearMonth,
            payroll = payroll,
            laborRights = laborRights,
            assignments = state.assignments,
            shifts = state.shifts,
            selectedCenter = state.selectedCenter,
            onPeriodChange = { viewModel.setStatsPeriod(it) },
            onPrevious = { viewModel.statsPrevious() },
            onNext = { viewModel.statsNext() },
            onDismiss = { viewModel.dismissStats() }
        )
    }
    if (state.showExport) {
        ExportSheet(
            calendars = state.exportCalendars,
            selectedCalendarId = state.selectedCalendarId,
            range = state.exportRange,
            yearMonth = state.currentMonth,
            includeRest = state.exportIncludeRest,
            isLoading = state.exportLoading,
            statusMessage = state.exportMessage,
            hasCalendarPermission = hasCalendarPermission,
            calendarPermissionNeedsSettings = calendarNeedsSettings,
            onSelectCalendar = { viewModel.selectExportCalendar(it) },
            onRangeChange = { viewModel.setExportRange(it) },
            onIncludeRestChange = { viewModel.setExportIncludeRest(it) },
            onRequestPermission = {
                // Cada pulsación relanza la petición mientras Android la
                // muestre; si la denegación ya es permanente, a Ajustes.
                if (calendarNeedsSettings) {
                    openAppSettings()
                } else {
                    calendarPermissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.READ_CALENDAR,
                            Manifest.permission.WRITE_CALENDAR
                        )
                    )
                }
            },
            onExportToCalendar = { viewModel.exportToDeviceCalendar() },
            onShareIcs = {
                val intent = viewModel.buildIcsShareIntent()
                if (intent != null) {
                    try {
                        context.startActivity(
                            Intent.createChooser(intent, "Compartir turnos (.ics)")
                        )
                    } catch (_: ActivityNotFoundException) {
                        Toast.makeText(
                            context,
                            "No hay ninguna app para compartir el .ics",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            },
            onDismiss = { viewModel.dismissExport() }
        )
    }
    if (showBackup) {
        BackupSheet(
            currentCounts = backupCurrentCounts,
            previousBackupLabel = previousBackupLabel,
            statusMessage = backupMessage,
            errorMessage = backupError,
            onExport = {
                viewModel.buildBackupShareIntent { intent ->
                    if (intent != null) {
                        try {
                            context.startActivity(
                                Intent.createChooser(intent, "Guardar copia de Txandaka")
                            )
                        } catch (_: ActivityNotFoundException) {
                            Toast.makeText(
                                context,
                                "No hay ninguna app para guardar la copia",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
            },
            onImport = {
                // Sin filtro estricto de tipo: algunos gestores sirven el
                // JSON como octet-stream; la validación ya rechaza lo que
                // no sea una copia de Txandaka sin tocar nada.
                backupFileLauncher.launch(arrayOf("*/*"))
            },
            onRestorePrevious = { viewModel.requestRestorePrevious() },
            onDismiss = { viewModel.dismissBackup() }
        )
    }
    if (showCartelera) {
        CarteleraImportSheet(
            loading = carteleraLoading,
            errorMessage = carteleraError,
            preview = carteleraPreview,
            shifts = state.shifts,
            onPickGallery = {
                carteleraGalleryLauncher.launch(
                    PickVisualMediaRequest(
                        ActivityResultContracts.PickVisualMedia.ImageOnly
                    )
                )
            },
            onTakePhoto = {
                try {
                    val dir = java.io.File(context.cacheDir, "cartelera")
                        .apply { mkdirs() }
                    val file = java.io.File(dir, "cartelera-foto.jpg")
                    val uri = FileProvider.getUriForFile(
                        context, "${context.packageName}.fileprovider", file
                    )
                    carteleraPhotoUri = uri.toString()
                    carteleraCameraLauncher.launch(uri)
                } catch (e: Exception) {
                    Toast.makeText(
                        context,
                        "No se pudo abrir la cámara: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            },
            onCycleDay = { viewModel.cycleCarteleraDay(it) },
            onConfirm = {
                if (state.shifts.any { it.autoAlarm }) ensureAlarmPermissions()
                viewModel.confirmCartelera()
            },
            onCancelPreview = { viewModel.cancelCarteleraPreview() },
            onDismiss = { viewModel.dismissCartelera() },
            onSetCreateMissingBt = { viewModel.setCarteleraCreateMissingBt(it) }
        )
    }
    backupPreview?.let { preview ->
        AlertDialog(
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            onDismissRequest = { viewModel.cancelBackupPreview() },
            title = null,
            text = {
                BackupPreviewContent(
                    exportedAtLabel = viewModel.formatExportedAt(preview.backup.exportedAt),
                    incoming = preview.backup.counts,
                    current = preview.currentCounts,
                    isPreviousRestore = preview.isPreviousRestore,
                    onConfirm = { viewModel.confirmBackupImport() },
                    onCancel = { viewModel.cancelBackupPreview() }
                )
            },
            confirmButton = {}
        )
    }
    if (showPatternsList) {
        PatternsManagerSheet(
            patterns = savedPatterns,
            shifts = state.shifts,
            onDismiss = { viewModel.dismissPatternsList() },
            onSavePatterns = { viewModel.savePatterns(it) },
            onApplyPattern = { viewModel.applySavedPattern(it) }
        )
    }
    if (state.showPatternBuilder) {
        PatternBuilderDialog(
            shifts = state.shifts,
            onDismiss = { viewModel.dismissPatternBuilder() },
            onConfirm = { viewModel.confirmPatternSequence(it) }
        )
    }
    if (state.showApplyPattern && state.patternStartDate != null) {
        ApplyPatternDialog(
            startDate = state.patternStartDate!!,
            patternLength = state.pendingPattern.size,
            onDismiss = { viewModel.dismissApplyPattern() },
            onApply = { mode, count, until -> viewModel.applyPendingPattern(mode.name, count, until) }
        )
    }
    if (showProfile) {
        ProfileSheet(
            profile = userProfile,
            onSaveProfile = { viewModel.saveProfile(it) },
            onDismiss = { viewModel.dismissProfile() }
        )
    }
    if (showCentersPicker) {
        CentersPickerSheet(
            centers = centerNames,
            selectedCenter = state.selectedCenter,
            onSelect = { viewModel.setSelectedCenter(it) },
            onRename = { index, name -> viewModel.renameCenter(index, name) },
            onDismiss = { viewModel.dismissCentersPicker() }
        )
    }
    if (showContracts) {
        ContractsSheet(
            contracts = contracts,
            defaultYearMonth = state.currentMonth,
            onSaveContracts = { viewModel.saveContracts(it) },
            onOpenContract = { viewModel.focusContract(it) },
            onDismiss = { viewModel.dismissContracts() }
        )
    }
    if (showExactAlarmDialog) {
        AlertDialog(
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            onDismissRequest = { showExactAlarmDialog = false },
            title = { Text("Alarmas exactas desactivadas") },
            text = {
                Text(
                    "Android no deja a Txandaka programar alarmas exactas, así que " +
                        "sonarán cerca de la hora elegida, pero puede que unos minutos " +
                        "después. Puedes conceder el permiso en Ajustes."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showExactAlarmDialog = false
                    try {
                        context.startActivity(
                            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                        )
                    } catch (_: ActivityNotFoundException) {
                        Toast.makeText(
                            context,
                            "Busca «Alarmas y recordatorios» en Ajustes > Aplicaciones > Txandaka",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }) { Text("Abrir Ajustes") }
            },
            dismissButton = {
                TextButton(onClick = { showExactAlarmDialog = false }) {
                    Text("Ahora no")
                }
            }
        )
    }
    if (showNotificationSettingsDialog) {
        AlertDialog(
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            onDismissRequest = { showNotificationSettingsDialog = false },
            title = { Text("Notificaciones desactivadas") },
            text = {
                Text(
                    "Android ya no muestra el diálogo de permiso porque se " +
                        "denegó antes, y sin notificaciones las alarmas de " +
                        "turno no se verán. Puedes concederlo en Ajustes > " +
                        "Aplicaciones > Txandaka > Notificaciones."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showNotificationSettingsDialog = false
                    openAppSettings()
                }) { Text("Abrir Ajustes") }
            },
            dismissButton = {
                TextButton(onClick = { showNotificationSettingsDialog = false }) {
                    Text("Ahora no")
                }
            }
        )
    }
}

/**
 * Cabecera Txandaka (opción B): marca, selector de centro en pastilla,
 * menú de desbordamiento con las acciones de siempre, título grande
 * del mes/año/resumen con flechas y subtítulo con el turno de hoy.
 * Stateless para poder reutilizarla en las capturas de CI.
 */
@Composable
internal fun TxandakaHeader(
    selectedCenter: String,
    title: String,
    subtitle: String,
    // Transición de mes con parallax: progreso del gesto y títulos
    // vecinos para fundir el título sin parpadeos. Null fuera de Mes.
    titleProgress: (() -> Float)? = null,
    titleNext: String = title,
    titlePrevious: String = title,
    onCenterClick: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onProfile: () -> Unit,
    onContracts: () -> Unit,
    onStats: () -> Unit,
    onExport: () -> Unit,
    onBackup: () -> Unit = {},
    onImportCartelera: () -> Unit = {},
    onShareMonth: () -> Unit = {},
    onToday: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalTxandakaColors.current
    var menuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(extra.header)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "TXANDAKA",
                color = extra.onHeader,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                letterSpacing = 2.sp
            )
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(extra.onHeader.copy(alpha = 0.14f))
                    .border(
                        1.dp,
                        extra.onHeader.copy(alpha = 0.28f),
                        RoundedCornerShape(999.dp)
                    )
                    .clickable { onCenterClick() }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = selectedCenter,
                    color = extra.onHeader,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    Icons.Default.KeyboardArrowDown,
                    contentDescription = "Elegir centro",
                    tint = extra.onHeader,
                    modifier = Modifier.size(18.dp)
                )
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        Icons.Default.MoreVert,
                        contentDescription = "Más acciones",
                        tint = extra.onHeader
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Perfil") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        onClick = { menuExpanded = false; onProfile() }
                    )
                    DropdownMenuItem(
                        text = { Text("Contratos") },
                        leadingIcon = { Icon(Icons.Default.Work, contentDescription = null) },
                        onClick = { menuExpanded = false; onContracts() }
                    )
                    DropdownMenuItem(
                        text = { Text("Estadísticas") },
                        leadingIcon = { Icon(Icons.Default.BarChart, contentDescription = null) },
                        onClick = { menuExpanded = false; onStats() }
                    )
                    DropdownMenuItem(
                        text = { Text("Exportar") },
                        leadingIcon = { Icon(Icons.Default.Upload, contentDescription = null) },
                        onClick = { menuExpanded = false; onExport() }
                    )
                    DropdownMenuItem(
                        text = { Text("Copia de seguridad") },
                        leadingIcon = { Icon(Icons.Default.Backup, contentDescription = null) },
                        onClick = { menuExpanded = false; onBackup() }
                    )
                    DropdownMenuItem(
                        text = { Text("Importar cartelera desde foto") },
                        leadingIcon = { Icon(Icons.Default.PhotoCamera, contentDescription = null) },
                        onClick = { menuExpanded = false; onImportCartelera() }
                    )
                    DropdownMenuItem(
                        text = { Text("Compartir mes como imagen") },
                        leadingIcon = { Icon(Icons.Default.Image, contentDescription = null) },
                        onClick = { menuExpanded = false; onShareMonth() }
                    )
                    DropdownMenuItem(
                        text = { Text("Hoy") },
                        leadingIcon = { Icon(Icons.Default.Today, contentDescription = null) },
                        onClick = { menuExpanded = false; onToday() }
                    )
                }
            }
        }
        Row(
            modifier = Modifier.padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Título con fundido corto sincronizado con el parallax:
            // el saliente se desplaza con el gesto y se atenúa, el
            // entrante aparece desde el lado contrario. El progreso
            // se lee aquí dentro para no recomponer el resto.
            Box(modifier = Modifier.weight(1f)) {
                val progress = titleProgress?.invoke() ?: 0f
                if (progress == 0f) {
                    Text(
                        text = title,
                        color = extra.onHeader,
                        fontWeight = FontWeight.Bold,
                        fontSize = 27.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    // Un solo título que se atenúa hasta casi
                    // desaparecer a mitad de gesto y reaparece ya
                    // como el mes entrante: fundir los dos textos a
                    // la vez los solapaba ilegibles en el punto medio.
                    val fraction = kotlin.math.abs(progress).coerceIn(0f, 1f)
                    val direction = if (progress < 0f) 1f else -1f
                    val incoming = fraction >= 0.5f
                    Text(
                        text = if (!incoming) {
                            title
                        } else if (direction > 0f) {
                            titleNext
                        } else {
                            titlePrevious
                        },
                        color = extra.onHeader,
                        fontWeight = FontWeight.Bold,
                        fontSize = 27.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.graphicsLayer {
                            translationX = if (!incoming) {
                                -direction * fraction * 28.dp.toPx()
                            } else {
                                direction * (1f - fraction) * 28.dp.toPx()
                            }
                            alpha = kotlin.math.abs(fraction - 0.5f) * 2f
                        }
                    )
                }
            }
            IconButton(onClick = onPrevious) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Anterior",
                    tint = extra.onHeader
                )
            }
            IconButton(onClick = onNext) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Siguiente",
                    tint = extra.onHeader
                )
            }
        }
        Text(
            text = subtitle,
            color = extra.onHeaderMuted,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(bottom = 4.dp)
        )
    }
}

/** Subtítulo de cabecera: turno(s) de hoy en el centro seleccionado. */
private fun todaySubtitle(state: CalendarUiState, today: LocalDate = LocalDate.now()): String {
    val key = "${today.year}-${today.monthValue}-${today.dayOfMonth}"
    val todayShifts = state.assignments[key]?.shiftIds
        ?.mapNotNull { id -> state.shifts.find { it.id == id } }
        .orEmpty()
    if (todayShifts.isEmpty()) return "Hoy sin turno asignado"
    val parts = todayShifts.map { shift ->
        val startHour = shift.startHour
        val endHour = shift.endHour
        if (startHour != null && endHour != null) {
            val start = "%02d:%02d".format(startHour, shift.startMinute ?: 0)
            val end = "%02d:%02d".format(endHour, shift.endMinute ?: 0)
            "${shift.name} $start–$end"
        } else {
            shift.name
        }
    }
    return "Hoy: " + parts.joinToString(" + ")
}

@Composable
internal fun PatternApplyConfirmBar(
    onAccept: () -> Unit,
    onUndo: () -> Unit,
    text: String = "Patrón aplicado"
) {
    val extra = LocalTxandakaColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(extra.header)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text,
            color = extra.onHeader,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onUndo) {
            Icon(
                Icons.Default.Undo,
                contentDescription = "Revertir patrón",
                tint = extra.onHeaderMuted
            )
        }
        IconButton(onClick = onAccept) {
            Icon(
                Icons.Default.Check,
                contentDescription = "Aceptar",
                tint = extra.onHeaderMuted
            )
        }
    }
}

@Composable
internal fun BottomModeBar(
    mode: EditMode, patternActive: Boolean = false,
    onPaint: () -> Unit, onEdit: () -> Unit, onPattern: () -> Unit, onShifts: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val itemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = scheme.primary,
        selectedTextColor = scheme.primary,
        unselectedIconColor = scheme.onSurfaceVariant,
        unselectedTextColor = scheme.onSurfaceVariant,
        indicatorColor = scheme.primaryContainer
    )
    NavigationBar(containerColor = scheme.surface, tonalElevation = 4.dp) {
        NavigationBarItem(
            selected = mode == EditMode.PAINT, onClick = onPaint,
            icon = { Icon(Icons.Default.Brush, contentDescription = null) },
            label = { Text("Pintar", fontWeight = FontWeight.Bold, fontSize = 11.sp) },
            colors = itemColors
        )
        NavigationBarItem(
            selected = mode == EditMode.EDIT, onClick = onEdit,
            icon = { Icon(Icons.Default.Edit, contentDescription = null) },
            label = { Text("Editar", fontWeight = FontWeight.Bold, fontSize = 11.sp) },
            colors = itemColors
        )
        NavigationBarItem(
            selected = patternActive, onClick = onPattern,
            icon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
            label = { Text("Patrón", fontWeight = FontWeight.Bold, fontSize = 11.sp) },
            colors = itemColors
        )
        NavigationBarItem(
            selected = false, onClick = onShifts,
            icon = { Icon(Icons.Default.List, contentDescription = null) },
            label = { Text("Turnos", fontWeight = FontWeight.Bold, fontSize = 11.sp) },
            colors = itemColors
        )
    }
}

@Composable
internal fun PaintPaletteBar(
    shifts: List<Shift>, selectedId: String?, isEraser: Boolean,
    onSelectShift: (String) -> Unit, onSelectEraser: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val dark = LocalTxandakaColors.current.darkTheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(scheme.background)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PaletteChip(
            label = "Borrar",
            container = scheme.surfaceVariant,
            content = scheme.onSurfaceVariant,
            bar = null,
            selected = isEraser,
            onClick = onSelectEraser
        )
        shifts.forEach { shift ->
            val selected = !isEraser && shift.id == selectedId
            PaletteChip(
                label = "${shift.abbreviation} · ${shift.name}",
                container = shiftTint(shift.toComposeColor(), dark),
                content = shiftOnTint(shift.toComposeColor(), dark),
                bar = shiftBarColor(shift.toComposeColor(), dark),
                selected = selected,
                onClick = { onSelectShift(shift.id) }
            )
        }
    }
}

@Composable
private fun PaletteChip(
    label: String,
    container: androidx.compose.ui.graphics.Color,
    content: androidx.compose.ui.graphics.Color,
    bar: androidx.compose.ui.graphics.Color?,
    selected: Boolean,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(container)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) scheme.primary else scheme.outlineVariant,
                shape = RoundedCornerShape(999.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (selected) {
            Icon(
                Icons.Default.Check,
                contentDescription = "Seleccionado",
                tint = scheme.primary,
                modifier = Modifier.size(15.dp)
            )
        } else if (bar != null) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(bar)
            )
        }
        Text(
            text = label,
            color = content,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun RangeActions(
    hasRange: Boolean, rangeSize: Int,
    onApply: () -> Unit, onClear: () -> Unit, onRepeat: () -> Unit, onClearSelection: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(scheme.background)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        if (hasRange) {
            Text(
                "$rangeSize día(s) seleccionado(s)",
                style = MaterialTheme.typography.labelMedium,
                color = scheme.primary,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(onClick = onApply, enabled = hasRange, modifier = Modifier.weight(1f)) {
                Text("Aplicar", fontSize = 12.sp)
            }
            OutlinedButton(onClick = onClear, enabled = hasRange, modifier = Modifier.weight(1f)) {
                Text("Borrar", fontSize = 12.sp)
            }
            OutlinedButton(onClick = onRepeat, enabled = hasRange, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.ContentCopy, null, Modifier.size(14.dp))
                Spacer(Modifier.width(2.dp))
                Text("Repetir", fontSize = 12.sp)
            }
            IconButton(onClick = onClearSelection, enabled = hasRange) {
                Icon(Icons.Default.Clear, contentDescription = "Quitar selección")
            }
        }
    }
}
