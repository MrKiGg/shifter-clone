package com.lrhsoft.shifterclone.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lrhsoft.shifterclone.model.WorkContract
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.DateTimeParseException
import java.time.format.TextStyle
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContractsSheet(
    contracts: List<WorkContract>,
    /** Mes visible en el calendario → filtro y fechas por defecto del formulario */
    defaultYearMonth: YearMonth = YearMonth.now(),
    onSaveContracts: (List<WorkContract>) -> Unit,
    onOpenContract: (WorkContract) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    TxandakaModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        ContractsContent(
            contracts = contracts,
            defaultYearMonth = defaultYearMonth,
            onSaveContracts = onSaveContracts,
            onOpenContract = onOpenContract,
            onDismiss = onDismiss
        )
    }
}

/** Contenido de contratos, reutilizable en las capturas de CI. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ContractsContent(
    contracts: List<WorkContract>,
    defaultYearMonth: YearMonth = YearMonth.now(),
    today: LocalDate = LocalDate.now(),
    initialFilterMonth: Int? = null,
    onSaveContracts: (List<WorkContract>) -> Unit,
    onOpenContract: (WorkContract) -> Unit,
    onDismiss: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    var local by remember { mutableStateOf(contracts) }
    var editing by remember { mutableStateOf<WorkContract?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var filterYear by remember(defaultYearMonth) { mutableIntStateOf(defaultYearMonth.year) }
    var filterMonth by remember(defaultYearMonth) { mutableIntStateOf(initialFilterMonth ?: defaultYearMonth.monthValue) }
    var yearExpanded by remember { mutableStateOf(false) }
    var monthExpanded by remember { mutableStateOf(false) }

    val years = remember(local, defaultYearMonth) {
        val ys = mutableSetOf(defaultYearMonth.year, defaultYearMonth.year - 1, defaultYearMonth.year + 1)
        local.forEach { c ->
            try {
                ys.add(LocalDate.parse(c.startDate).year)
                c.endDate?.let { ys.add(LocalDate.parse(it).year) }
            } catch (_: Exception) {}
        }
        ys.sortedDescending()
    }

    val monthNames = remember {
        (1..12).map { m ->
            java.time.Month.of(m).getDisplayName(TextStyle.FULL, Locale("es", "ES")).replaceFirstChar { it.uppercase() }
        }
    }

    val filtered = remember(local, filterYear, filterMonth) {
        if (filterMonth == 0) {
            local.filter { c ->
                try {
                    val start = LocalDate.parse(c.startDate)
                    val end = c.endDate?.let { LocalDate.parse(it) }
                    start.year == filterYear || (end != null && end.year == filterYear) ||
                        (start.year < filterYear && (end == null || end.year >= filterYear))
                } catch (_: Exception) { false }
            }
        } else {
            val ym = YearMonth.of(filterYear, filterMonth)
            val monthStart = ym.atDay(1)
            val monthEnd = ym.atEndOfMonth()
            local.filter { c ->
                try {
                    val start = LocalDate.parse(c.startDate)
                    val end = c.endDate?.let { LocalDate.parse(it) }
                    !start.isAfter(monthEnd) && (end == null || !end.isBefore(monthStart))
                } catch (_: Exception) { false }
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
            TxandakaSheetHeader(
                title = "Contratos",
                subtitle = "Filtra por mes. Pulsa el nombre para verlo en el calendario, o Editar para cambiarlo.",
                onClose = onDismiss
            )
            Spacer(Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExposedDropdownMenuBox(expanded = yearExpanded, onExpandedChange = { yearExpanded = it }, modifier = Modifier.weight(1f)) {
                    OutlinedTextField(
                        value = filterYear.toString(), onValueChange = {}, readOnly = true, label = { Text("Ano") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(yearExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor()
                    )
                    ExposedDropdownMenu(expanded = yearExpanded, onDismissRequest = { yearExpanded = false }) {
                        years.forEach { y -> DropdownMenuItem(text = { Text(y.toString()) }, onClick = { filterYear = y; yearExpanded = false }) }
                    }
                }
                ExposedDropdownMenuBox(expanded = monthExpanded, onExpandedChange = { monthExpanded = it }, modifier = Modifier.weight(1.4f)) {
                    val monthLabel = if (filterMonth == 0) "Todos" else monthNames[filterMonth - 1]
                    OutlinedTextField(
                        value = monthLabel, onValueChange = {}, readOnly = true, label = { Text("Mes") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(monthExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor()
                    )
                    ExposedDropdownMenu(expanded = monthExpanded, onDismissRequest = { monthExpanded = false }) {
                        DropdownMenuItem(text = { Text("Todos") }, onClick = { filterMonth = 0; monthExpanded = false })
                        monthNames.forEachIndexed { idx, name ->
                            DropdownMenuItem(text = { Text(name) }, onClick = { filterMonth = idx + 1; monthExpanded = false })
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                when {
                    filterMonth == 0 -> "${filtered.size} contrato(s) en $filterYear"
                    else -> "${filtered.size} contrato(s) en ${monthNames[filterMonth - 1]} $filterYear"
                },
                fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(8.dp))

            if (filtered.isEmpty() && !showForm) {
                Text("No hay contratos en este periodo.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 12.dp))
            }

            if (!showForm) {
                // Línea temporal: periodos ordenados por inicio, el
                // vigente destacado en índigo/menta.
                val ordered = filtered.sortedBy { it.startDate }
                ordered.forEachIndexed { index, c ->
                    val vigente = try {
                        val st = LocalDate.parse(c.startDate)
                        val en = c.endDate?.let { LocalDate.parse(it) }
                        !today.isBefore(st) && (en == null || !today.isAfter(en))
                    } catch (_: Exception) { false }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max)
                    ) {
                        Column(
                            modifier = Modifier.width(24.dp).fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Spacer(Modifier.height(16.dp))
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(if (vigente) scheme.primary else scheme.surface)
                                    .border(
                                        2.dp,
                                        if (vigente) scheme.primary else scheme.outlineVariant,
                                        CircleShape
                                    )
                            )
                            if (index < ordered.lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .weight(1f)
                                        .background(scheme.outlineVariant)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 6.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (vigente) scheme.primaryContainer.copy(alpha = 0.65f)
                                    else scheme.surface
                                )
                                .border(
                                    1.dp,
                                    if (vigente) scheme.primary.copy(alpha = 0.5f)
                                    else scheme.outlineVariant,
                                    RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    onSaveContracts(local)
                                    onOpenContract(c)
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Work,
                                    contentDescription = null,
                                    tint = scheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    c.name,
                                    fontWeight = FontWeight.Bold,
                                    color = if (vigente) scheme.onPrimaryContainer else scheme.onSurface,
                                    fontSize = 16.sp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(start = 10.dp)
                                )
                                if (vigente) {
                                    TxandakaPill(
                                        text = "Vigente",
                                        containerColor = scheme.secondaryContainer,
                                        contentColor = scheme.onSecondaryContainer
                                    )
                                }
                            }
                            Text(
                                "${formatContractDate(c.startDate)} → ${c.endDate?.let { formatContractDate(it) } ?: "abierto"}",
                                fontSize = 13.sp,
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp, start = 32.dp)
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(top = 6.dp, start = 32.dp)
                            ) {
                                if (c.center.isNotBlank()) {
                                    TxandakaPill(
                                        text = c.center,
                                        containerColor = scheme.surfaceVariant,
                                        contentColor = scheme.onSurfaceVariant
                                    )
                                }
                                if (c.hasTurnicidad) {
                                    TxandakaPill(
                                        text = "Turnicidad",
                                        containerColor = scheme.surfaceVariant,
                                        contentColor = scheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(top = 4.dp, start = 20.dp)
                            ) {
                                TextButton(onClick = { editing = c; showForm = true }) { Text("Editar") }
                                TextButton(
                                    onClick = { local = local.filter { it.id != c.id } },
                                    colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                                        contentColor = scheme.error
                                    )
                                ) { Text("Borrar") }
                                TextButton(onClick = { onSaveContracts(local); onOpenContract(c) }) { Text("Ver en calendario") }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            if (!showForm) {
                Button(onClick = { editing = null; showForm = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("+ Anadir contrato")
                }
            } else {
                Text(if (editing != null) "Editar contrato" else "Nuevo contrato", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Spacer(Modifier.height(6.dp))
                ContractForm(
                    initial = editing,
                    defaultYearMonth = defaultYearMonth,
                    onCancel = { showForm = false; editing = null },
                    onSave = { contract ->
                        local = if (editing != null) local.map { if (it.id == contract.id) contract else it } else local + contract
                        showForm = false
                        editing = null
                    }
                )
            }

            Spacer(Modifier.height(16.dp))
            if (!showForm) {
                Button(onClick = { onSaveContracts(local); onDismiss() }, modifier = Modifier.fillMaxWidth()) {
                    Text("Guardar contratos")
                }
            }
            Spacer(Modifier.height(24.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ContractForm(
    initial: WorkContract?,
    defaultYearMonth: YearMonth,
    onCancel: () -> Unit,
    onSave: (WorkContract) -> Unit
) {
    val defaultStart = defaultYearMonth.atDay(1).toString()
    val defaultEnd = defaultYearMonth.atEndOfMonth().toString()
    var name by remember { mutableStateOf(initial?.name ?: "Contrato") }
    var start by remember(initial, defaultYearMonth) {
        mutableStateOf(initial?.startDate ?: defaultStart)
    }
    var end by remember(initial, defaultYearMonth) {
        mutableStateOf(initial?.endDate ?: defaultEnd)
    }
    var center by remember {
        mutableStateOf(initial?.center?.takeIf { it.isNotBlank() } ?: "Basurto")
    }
    var centerExpanded by remember { mutableStateOf(false) }
    var turnicidad by remember { mutableStateOf(initial?.hasTurnicidad ?: true) }
    var pickStart by remember { mutableStateOf(false) }
    var pickEnd by remember { mutableStateOf(false) }
    val centerOptions = listOf("Basurto", "Cruces")

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        ExposedDropdownMenuBox(expanded = centerExpanded, onExpandedChange = { centerExpanded = it }) {
            OutlinedTextField(
                value = center,
                onValueChange = {},
                readOnly = true,
                label = { Text("Centro") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(centerExpanded) },
                modifier = Modifier.fillMaxWidth().menuAnchor()
            )
            ExposedDropdownMenu(expanded = centerExpanded, onDismissRequest = { centerExpanded = false }) {
                centerOptions.forEach { opt ->
                    DropdownMenuItem(
                        text = { Text(opt) },
                        onClick = { center = opt; centerExpanded = false }
                    )
                }
            }
        }
        DateField("Inicio", start, { start = it }) { pickStart = true }
        DateField("Fin (vacio = abierto)", end, { end = it }) { pickEnd = true }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Turnicidad en este contrato", modifier = Modifier.weight(1f))
            Switch(checked = turnicidad, onCheckedChange = { turnicidad = it })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onCancel) { Text("Cancelar") }
            Button(onClick = {
                if (name.isBlank() || !isValidDate(start)) return@Button
                if (end.isNotBlank() && !isValidDate(end)) return@Button
                onSave(
                    WorkContract(
                        id = initial?.id ?: UUID.randomUUID().toString(),
                        name = name.trim(),
                        startDate = start.trim(),
                        endDate = end.trim().ifBlank { null },
                        center = center.trim(),
                        hasTurnicidad = turnicidad,
                        notes = initial?.notes ?: ""
                    )
                )
            }) { Text(if (initial != null) "Guardar cambios" else "Anadir") }
        }
    }

    if (pickStart) DatePickDialog(parseDateOrToday(start), { pickStart = false }) { start = it.toString(); pickStart = false }
    if (pickEnd) DatePickDialog(parseDateOrToday(end.ifBlank { start }), { pickEnd = false }) { end = it.toString(); pickEnd = false }
}

@Composable
private fun DateField(label: String, value: String, onValueChange: (String) -> Unit, onOpenPicker: () -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = onValueChange, label = { Text("$label (aaaa-mm-dd)") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
        trailingIcon = { IconButton(onClick = onOpenPicker) { Icon(Icons.Default.DateRange, contentDescription = "Calendario") } },
        supportingText = { if (value.isNotBlank() && !isValidDate(value)) Text("Fecha no valida", color = MaterialTheme.colorScheme.error) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DatePickDialog(initial: LocalDate, onDismiss: () -> Unit, onConfirm: (LocalDate) -> Unit) {
    val millis = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    val state = rememberDatePickerState(initialSelectedDateMillis = millis)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val selected = state.selectedDateMillis ?: return@TextButton
                onConfirm(Instant.ofEpochMilli(selected).atZone(ZoneOffset.UTC).toLocalDate())
            }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    ) { DatePicker(state = state) }
}

private fun isValidDate(s: String): Boolean = try { LocalDate.parse(s.trim()); true } catch (_: DateTimeParseException) { false }
private fun parseDateOrToday(s: String): LocalDate = try { LocalDate.parse(s.trim()) } catch (_: Exception) { LocalDate.now() }

/** Fecha ISO a texto corto en español; si no parsea, tal cual. */
private fun formatContractDate(iso: String): String = try {
    val d = LocalDate.parse(iso.trim())
    val month = d.month.getDisplayName(TextStyle.SHORT, Locale("es", "ES"))
    "${d.dayOfMonth} $month ${d.year}"
} catch (_: Exception) {
    iso
}
