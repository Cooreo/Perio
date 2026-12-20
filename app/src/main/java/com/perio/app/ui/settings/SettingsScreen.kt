package com.perio.app.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.perio.app.BuildConfig
import com.perio.app.data.DateFormatters
import com.perio.app.ui.components.DashedPill
import com.perio.app.ui.components.PerioDatePickerDialog
import com.perio.app.ui.components.PerioIcons
import com.perio.app.ui.theme.InstrumentSerifFontFamily
import com.perio.app.ui.theme.InterFontFamily
import com.perio.app.ui.theme.PerioThemeTokens
import com.perio.app.ui.theme.ThemeMode
import com.perio.app.ui.theme.serifHeadline
import com.perio.domain.model.PeriodRecord
import com.perio.domain.prediction.CyclePredictor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Composable
fun SettingsScreen(
    today: LocalDate,
    records: List<PeriodRecord>,
    manualCycleLength: Int?,
    computedCycleLength: Int,
    periodPromptEnabled: Boolean,
    themeMode: ThemeMode,
    updateCheckMessage: String?,
    isCheckingUpdates: Boolean,
    onSetManualCycleLength: (Int?) -> Unit,
    onSetPeriodPromptEnabled: (Boolean) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onUpsertRecord: (PeriodRecord) -> Unit,
    onDeleteRecord: (Long) -> Unit,
    onExportJson: suspend () -> String,
    onDeleteAllData: () -> Unit,
    onCheckForUpdates: () -> Unit,
) {
    val colors = PerioThemeTokens.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showEditPeriodsDialog by remember { mutableStateOf(false) }
    var showManualCycleDialog by remember { mutableStateOf(false) }
    var showDeleteAllDialog by remember { mutableStateOf(false) }
    var exportStatus by remember { mutableStateOf<String?>(null) }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        val json = onExportJson()
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("Unable to open destination file")
                    }
                }
                exportStatus = if (result.isSuccess) {
                    "Data exported to JSON"
                } else {
                    "Export failed"
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.screenBackground)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .navigationBarsPadding()
            .padding(bottom = 104.dp),
    ) {
        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = serifHeadline(prefix = "", italicAccent = "Settings"),
            color = colors.textPrimary,
            fontFamily = InstrumentSerifFontFamily,
            fontSize = 34.sp,
            lineHeight = 38.sp,
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "Private and stored only on this device.",
            color = colors.textSecondary,
            fontFamily = InterFontFamily,
            fontSize = 14.sp,
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Group 1: Cycle & Prompt
        SectionLabel("CYCLE")
        GroupedSurfaceCard {
            SettingsRow(
                title = "Edit past periods",
                subtitle = "${records.size} ${if (records.size == 1) "period" else "periods"} logged",
                onClick = { showEditPeriodsDialog = true },
            )
            GroupDivider()
            SettingsRow(
                title = "Average cycle length",
                subtitle = if (manualCycleLength != null) {
                    "$manualCycleLength days (manual)"
                } else {
                    "$computedCycleLength days (automatic)"
                },
                onClick = { showManualCycleDialog = true },
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        SectionLabel("REMINDERS AND PROMPTS")
        GroupedSurfaceCard {
            SettingsToggleRow(
                title = "Daily period check-in",
                subtitle = "Ask once a day while an open period is being tracked",
                checked = periodPromptEnabled,
                onCheckedChange = onSetPeriodPromptEnabled,
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Group 2: Appearance
        SectionLabel("APPEARANCE")
        GroupedSurfaceCard {
            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                Text(
                    text = "Theme",
                    color = colors.textPrimary,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.sp,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ThemeMode.entries.forEach { mode ->
                        DashedPill(
                            text = mode.label,
                            selected = themeMode == mode,
                            onGradient = false,
                            onClick = { onSetThemeMode(mode) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Group 3: Data
        SectionLabel("DATA")
        GroupedSurfaceCard {
            SettingsRow(
                title = "Export data",
                subtitle = exportStatus ?: "Save your cycle history as JSON",
                onClick = {
                    createDocumentLauncher.launch("perio-backup-$today.json")
                },
            )
            GroupDivider()
            SettingsRow(
                title = "Delete all data",
                subtitle = "Permanently erase everything on this device",
                isDestructive = true,
                onClick = { showDeleteAllDialog = true },
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Group 4: About & Updates
        SectionLabel("ABOUT")
        GroupedSurfaceCard {
            SettingsRow(
                title = "App version",
                trailingValue = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                onClick = null,
            )
            GroupDivider()
            SettingsRow(
                title = "Check for updates",
                subtitle = when {
                    isCheckingUpdates -> "Checking…"
                    !updateCheckMessage.isNullOrBlank() -> updateCheckMessage
                    else -> "Checks GitHub releases folder over HTTPS"
                },
                onClick = if (isCheckingUpdates) null else onCheckForUpdates,
            )
        }
    }

    if (showEditPeriodsDialog) {
        EditPastPeriodsDialog(
            today = today,
            records = records,
            onUpsert = onUpsertRecord,
            onDelete = onDeleteRecord,
            onDismiss = { showEditPeriodsDialog = false },
        )
    }

    if (showManualCycleDialog) {
        ManualCycleLengthDialog(
            currentManual = manualCycleLength,
            computedCycleLength = computedCycleLength,
            onSave = { value ->
                onSetManualCycleLength(value)
                showManualCycleDialog = false
            },
            onDismiss = { showManualCycleDialog = false },
        )
    }

    if (showDeleteAllDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAllDialog = false },
            title = {
                Text(
                    text = "Delete all data?",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                )
            },
            text = {
                Text(
                    text = "This permanently removes all logged periods and preferences from this device. This cannot be undone.",
                    fontFamily = InterFontFamily,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteAllDialog = false
                        onDeleteAllData()
                    },
                ) {
                    Text("Delete", color = colors.periodRose, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAllDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    val colors = PerioThemeTokens.colors
    Text(
        text = text,
        color = colors.textSecondary,
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(start = 6.dp, bottom = 8.dp),
    )
}

@Composable
private fun GroupedSurfaceCard(
    content: @Composable () -> Unit,
) {
    val colors = PerioThemeTokens.colors
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.cardBorder, shape),
    ) {
        content()
    }
}

@Composable
private fun GroupDivider() {
    val colors = PerioThemeTokens.colors
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 18.dp),
        thickness = 1.dp,
        color = colors.cardBorder,
    )
}

@Composable
private fun SettingsRow(
    title: String,
    subtitle: String? = null,
    trailingValue: String? = null,
    isDestructive: Boolean = false,
    onClick: (() -> Unit)?,
) {
    val colors = PerioThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clickable(role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (isDestructive) colors.periodRose else colors.textPrimary,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = colors.textSecondary,
                    fontFamily = InterFontFamily,
                    fontSize = 13.sp,
                )
            }
        }
        if (trailingValue != null) {
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = trailingValue,
                color = colors.textSecondary,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
            )
        } else if (onClick != null) {
            Spacer(modifier = Modifier.width(12.dp))
            Icon(
                imageVector = PerioIcons.ChevronRight,
                contentDescription = null,
                tint = colors.textSecondary.copy(alpha = 0.65f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = PerioThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = colors.textPrimary,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = colors.textSecondary,
                fontFamily = InterFontFamily,
                fontSize = 13.sp,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = colors.gradientTop,
            ),
        )
    }
}

@Composable
private fun ManualCycleLengthDialog(
    currentManual: Int?,
    computedCycleLength: Int,
    onSave: (Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = PerioThemeTokens.colors
    var useAuto by remember { mutableStateOf(currentManual == null) }
    var days by remember { mutableIntStateOf(currentManual ?: computedCycleLength) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Average cycle length",
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DashedPill(
                        text = "Automatic",
                        selected = useAuto,
                        onGradient = false,
                        onClick = { useAuto = true },
                        modifier = Modifier.weight(1f),
                    )
                    DashedPill(
                        text = "Manual",
                        selected = !useAuto,
                        onGradient = false,
                        onClick = { useAuto = false },
                        modifier = Modifier.weight(1f),
                    )
                }

                if (!useAuto) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StepperCircle(
                            label = "−",
                            enabled = days > CyclePredictor.MIN_CYCLE_LENGTH,
                            onClick = { days = (days - 1).coerceAtLeast(CyclePredictor.MIN_CYCLE_LENGTH) },
                        )
                        Spacer(modifier = Modifier.width(24.dp))
                        Text(
                            text = "$days days",
                            color = colors.textPrimary,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 22.sp,
                        )
                        Spacer(modifier = Modifier.width(24.dp))
                        StepperCircle(
                            label = "+",
                            enabled = days < CyclePredictor.MAX_CYCLE_LENGTH,
                            onClick = { days = (days + 1).coerceAtMost(CyclePredictor.MAX_CYCLE_LENGTH) },
                        )
                    }
                } else {
                    Text(
                        text = "Calculated automatically from your recent logged cycles (currently $computedCycleLength days).",
                        color = colors.textSecondary,
                        fontFamily = InterFontFamily,
                        fontSize = 13.sp,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(if (useAuto) null else days) }) {
                Text("Save", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
private fun StepperCircle(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = PerioThemeTokens.colors
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(colors.rowBackground)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (enabled) colors.textPrimary else colors.textSecondary.copy(alpha = 0.4f),
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 20.sp,
        )
    }
}

private enum class EditRecordField {
    NEW_START,
    EDIT_START,
    EDIT_END,
}

@Composable
private fun EditPastPeriodsDialog(
    today: LocalDate,
    records: List<PeriodRecord>,
    onUpsert: (PeriodRecord) -> Unit,
    onDelete: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = PerioThemeTokens.colors
    val descending = remember(records) { records.sortedByDescending { it.startDate } }
    var editingRecord by remember { mutableStateOf<PeriodRecord?>(null) }
    var pickerField by remember { mutableStateOf<EditRecordField?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Past periods",
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DashedPill(
                    text = "+ Add past period",
                    onGradient = false,
                    onClick = {
                        editingRecord = null
                        pickerField = EditRecordField.NEW_START
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                if (descending.isEmpty()) {
                    Text(
                        text = "No periods logged yet.",
                        color = colors.textSecondary,
                        fontFamily = InterFontFamily,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                } else {
                    descending.forEach { record ->
                        val end = record.endDate
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.rowBackground)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = DateFormatters.formatFullDate(record.startDate),
                                    color = colors.textPrimary,
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 14.sp,
                                    modifier = Modifier.clickable {
                                        editingRecord = record
                                        pickerField = EditRecordField.EDIT_START
                                    },
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (end != null) {
                                        "Ended ${DateFormatters.formatShortDate(end)} (tap to edit)"
                                    } else {
                                        "+ Add end date"
                                    },
                                    color = colors.textSecondary,
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.sp,
                                    modifier = Modifier.clickable {
                                        editingRecord = record
                                        pickerField = EditRecordField.EDIT_END
                                    },
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .clickable(role = Role.Button) { onDelete(record.id) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = PerioIcons.Trash,
                                    contentDescription = "Delete period",
                                    tint = colors.periodRose,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", fontWeight = FontWeight.SemiBold)
            }
        },
    )

    pickerField?.let { field ->
        val current = editingRecord
        val (initialDate, minDate) = when (field) {
            EditRecordField.NEW_START -> today.minusDays(28) to null
            EditRecordField.EDIT_START -> (current?.startDate ?: today) to null
            EditRecordField.EDIT_END -> (current?.endDate ?: current?.startDate ?: today) to current?.startDate
        }

        PerioDatePickerDialog(
            initialDate = initialDate,
            minDate = minDate,
            maxDate = today,
            onDateSelected = { chosen ->
                when (field) {
                    EditRecordField.NEW_START -> {
                        val defaultEnd = chosen.plusDays(4).let { if (it.isAfter(today)) null else it }
                        onUpsert(PeriodRecord(id = 0L, startDate = chosen, endDate = defaultEnd))
                    }
                    EditRecordField.EDIT_START -> {
                        if (current != null) {
                            val existingEnd = current.endDate
                            val adjustedEnd = if (existingEnd != null && existingEnd.isBefore(chosen)) null else existingEnd
                            onUpsert(current.copy(startDate = chosen, endDate = adjustedEnd))
                        }
                    }
                    EditRecordField.EDIT_END -> {
                        if (current != null) {
                            onUpsert(current.copy(endDate = chosen))
                        }
                    }
                }
                pickerField = null
                editingRecord = null
            },
            onDismiss = {
                pickerField = null
                editingRecord = null
            },
        )
    }
}
