package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.TaskSheetRow
import com.example.data.TaskStatus
import com.example.ui.theme.StatusAntreBgDark
import com.example.ui.theme.StatusAntreBgLight
import com.example.ui.theme.StatusAntreFgDark
import com.example.ui.theme.StatusAntreFgLight
import com.example.ui.theme.StatusPerluCekBgDark
import com.example.ui.theme.StatusPerluCekBgLight
import com.example.ui.theme.StatusPerluCekFgDark
import com.example.ui.theme.StatusPerluCekFgLight
import com.example.ui.theme.StatusProsesBgDark
import com.example.ui.theme.StatusProsesBgLight
import com.example.ui.theme.StatusProsesFgDark
import com.example.ui.theme.StatusProsesFgLight
import com.example.ui.theme.StatusSelesaiBgDark
import com.example.ui.theme.StatusSelesaiBgLight
import com.example.ui.theme.StatusSelesaiFgDark
import com.example.ui.theme.StatusSelesaiFgLight

@Composable
fun PpkevinSystemBadge(
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = CircleShape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun StatusBadge(
    status: TaskStatus,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val (bg, fg) = when (status) {
        TaskStatus.ANTRE -> if (isDark) StatusAntreBgDark to StatusAntreFgDark else StatusAntreBgLight to StatusAntreFgLight
        TaskStatus.PROSES -> if (isDark) StatusProsesBgDark to StatusProsesFgDark else StatusProsesBgLight to StatusProsesFgLight
        TaskStatus.SELESAI -> if (isDark) StatusSelesaiBgDark to StatusSelesaiFgDark else StatusSelesaiBgLight to StatusSelesaiFgLight
        TaskStatus.PERLU_CEK -> if (isDark) StatusPerluCekBgDark to StatusPerluCekFgDark else StatusPerluCekBgLight to StatusPerluCekFgLight
    }

    Surface(
        modifier = modifier,
        color = bg,
        shape = CircleShape
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            when (status) {
                TaskStatus.ANTRE -> Icon(
                    imageVector = Icons.Filled.HourglassTop,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(13.dp)
                )
                TaskStatus.PROSES -> CircularProgressIndicator(
                    modifier = Modifier.size(12.dp),
                    color = fg,
                    strokeWidth = 2.dp
                )
                TaskStatus.SELESAI -> Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(13.dp)
                )
                TaskStatus.PERLU_CEK -> Icon(
                    imageVector = Icons.Filled.WarningAmber,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = status.label,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun StatusMetricsStrip(
    tasks: List<TaskSheetRow>,
    selectedFilter: TaskStatus?,
    onSelectFilter: (TaskStatus?) -> Unit,
    modifier: Modifier = Modifier
) {
    val antreCount = tasks.count { it.taskStatus == TaskStatus.ANTRE }
    val prosesCount = tasks.count { it.taskStatus == TaskStatus.PROSES }
    val selesaiCount = tasks.count { it.taskStatus == TaskStatus.SELESAI }
    val cekCount = tasks.count { it.taskStatus == TaskStatus.PERLU_CEK }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = selectedFilter == null,
            onClick = { onSelectFilter(null) },
            label = { Text("Semua (${tasks.size})") },
            modifier = Modifier.testTag("filter_all")
        )
        FilterChip(
            selected = selectedFilter == TaskStatus.ANTRE,
            onClick = { onSelectFilter(if (selectedFilter == TaskStatus.ANTRE) null else TaskStatus.ANTRE) },
            label = { Text("Antre ($antreCount)") },
            modifier = Modifier.testTag("filter_antre")
        )
        FilterChip(
            selected = selectedFilter == TaskStatus.PROSES,
            onClick = { onSelectFilter(if (selectedFilter == TaskStatus.PROSES) null else TaskStatus.PROSES) },
            label = { Text("Proses ($prosesCount)") },
            modifier = Modifier.testTag("filter_proses")
        )
        FilterChip(
            selected = selectedFilter == TaskStatus.SELESAI,
            onClick = { onSelectFilter(if (selectedFilter == TaskStatus.SELESAI) null else TaskStatus.SELESAI) },
            label = { Text("Selesai ($selesaiCount)") },
            modifier = Modifier.testTag("filter_selesai")
        )
        FilterChip(
            selected = selectedFilter == TaskStatus.PERLU_CEK,
            onClick = { onSelectFilter(if (selectedFilter == TaskStatus.PERLU_CEK) null else TaskStatus.PERLU_CEK) },
            label = { Text("PERLU CEK ($cekCount)") },
            modifier = Modifier.testTag("filter_perlu_cek")
        )
    }
}

@Composable
fun TaskSheetRowCard(
    row: TaskSheetRow,
    displayIndex: Int,
    streamingResult: String?,
    isBatchBusy: Boolean,
    onRunSingle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onCopyResult: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val effectiveStatus = if (streamingResult != null) TaskStatus.PROSES else row.taskStatus
    val effectiveHasil = streamingResult ?: row.hasil
    var expanded by remember(row.id) { mutableStateOf(effectiveHasil.isNotBlank() || streamingResult != null) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("task_card_${row.id}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (effectiveStatus == TaskStatus.PROSES) 1.5.dp else 1.dp,
            color = if (effectiveStatus == TaskStatus.PROSES) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header row: #row, ppkevin label, sheetGroup, status badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "Baris #$displayIndex",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "${row.systemLabel} • ${row.sheetGroup}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                StatusBadge(status = effectiveStatus)
            }

            // Kolom A: Tugas
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.col_a_tugas),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = row.tugas,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Kolom B: Hasil
            if (effectiveHasil.isNotBlank()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.col_b_hasil),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onCopyResult(effectiveHasil) },
                                modifier = Modifier.testTag("copy_result_${row.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = stringResource(R.string.cd_copy_result),
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { expanded = !expanded },
                                modifier = Modifier.testTag("toggle_expand_${row.id}")
                            ) {
                                Icon(
                                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = stringResource(R.string.cd_toggle_result),
                                    modifier = Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = expanded) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = effectiveHasil,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    if (!expanded) {
                        Text(
                            text = effectiveHasil,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Action row (all >= 48dp touch targets)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onRunSingle,
                    enabled = !isBatchBusy,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("run_single_${row.id}")
                ) {
                    Icon(
                        imageVector = if (effectiveStatus == TaskStatus.SELESAI || effectiveStatus == TaskStatus.PERLU_CEK) {
                            Icons.Filled.Refresh
                        } else {
                            Icons.Filled.PlayArrow
                        },
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (effectiveStatus == TaskStatus.SELESAI || effectiveStatus == TaskStatus.PERLU_CEK) {
                            stringResource(R.string.action_rerun)
                        } else {
                            stringResource(R.string.action_run_ai)
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEdit,
                        enabled = !isBatchBusy,
                        modifier = Modifier.testTag("edit_task_${row.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = stringResource(R.string.cd_edit_task),
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        enabled = !isBatchBusy,
                        modifier = Modifier.testTag("delete_task_${row.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_delete_task),
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskEditorBottomSheet(
    editingTask: TaskSheetRow?,
    onDismiss: () -> Unit,
    onSave: (tugas: String, sheetGroup: String, resetForRerun: Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tugasText by remember(editingTask) { mutableStateOf(editingTask?.tugas ?: "") }
    var sheetGroupText by remember(editingTask) {
        mutableStateOf(editingTask?.sheetGroup ?: "ppkevin Utama")
    }
    var resetForRerun by remember(editingTask) { mutableStateOf(true) }

    val quickTemplates = listOf(
        "Ringkas poin utama dan action items dari rapat tim produk minggu ini.",
        "Buat checklist SOP onboarding karyawan baru di sistem ppkevin.",
        "Evaluasi target penjualan Q4 (data penjualan belum dilampirkan)."
    )
    val sheetPresets = listOf("ppkevin Utama", "ppkevin Operasional", "ppkevin Konten")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PpkevinSystemBadge(
                    label = if (editingTask == null) "ppkevin • Tugas Baru" else "ppkevin • Edit Baris"
                )
            }

            OutlinedTextField(
                value = tugasText,
                onValueChange = { if (it.length <= 2000) tugasText = it },
                label = { Text(stringResource(R.string.input_tugas_label)) },
                placeholder = { Text(stringResource(R.string.input_tugas_placeholder)) },
                minLines = 3,
                maxLines = 6,
                supportingText = { Text("${tugasText.length}/2000") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tugas_input")
            )

            if (editingTask == null) {
                Text(
                    text = stringResource(R.string.template_prompts_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickTemplates.forEachIndexed { idx, sample ->
                        AssistChip(
                            onClick = { tugasText = sample },
                            label = {
                                Text(
                                    text = "Contoh ${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = sheetGroupText,
                onValueChange = { if (it.length <= 60) sheetGroupText = it },
                label = { Text(stringResource(R.string.input_sheet_label)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sheet_group_input")
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                sheetPresets.forEach { preset ->
                    FilterChip(
                        selected = sheetGroupText == preset,
                        onClick = { sheetGroupText = preset },
                        label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            if (editingTask != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.reset_status_label),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.reset_status_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = resetForRerun,
                        onCheckedChange = { resetForRerun = it }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
                Button(
                    onClick = {
                        onSave(tugasText, sheetGroupText, resetForRerun)
                    },
                    enabled = tugasText.trim().isNotEmpty(),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("save_task_button")
                ) {
                    Text(stringResource(R.string.action_save))
                }
            }
        }
    }
}
