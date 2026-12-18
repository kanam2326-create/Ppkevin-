package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.TaskSheetRow
import com.example.data.TaskStatus

@Composable
fun TaskSheetScreen(
    tasksState: DataUiState<List<TaskSheetRow>>,
    controls: RunnerControlsState,
    onRunBatchAuto: () -> Unit,
    onStopBatch: () -> Unit,
    onRunSingle: (TaskSheetRow) -> Unit,
    onAddClick: () -> Unit,
    onOpenSetup: () -> Unit,
    onEditTask: (TaskSheetRow) -> Unit,
    onDeleteTask: (TaskSheetRow) -> Unit,
    onCopyResult: (String) -> Unit,
    onSelectStatusFilter: (TaskStatus?) -> Unit,
    onSelectSheetGroup: (String) -> Unit,
    onDismissBanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(visible = controls.bannerMessage != null) {
            val msg = controls.bannerMessage.orEmpty()
            Surface(
                color = if (controls.isBannerError) {
                    MaterialTheme.colorScheme.errorContainer
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = MaterialTheme.shapes.small
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (controls.isBannerError) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        },
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismissBanner) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_dismiss_banner),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        when (tasksState) {
            is DataUiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = stringResource(R.string.loading_ppkevin_tasks),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            is DataUiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        ),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PpkevinSystemBadge(label = "ppkevin • Gangguan Sinkronisasi")
                            Text(
                                text = tasksState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            is DataUiState.Success -> {
                val allTasks = tasksState.data
                val sheetGroups = listOf("Semua Sheet") + allTasks.map { it.sheetGroup }.distinct()
                val filteredTasks = allTasks.filter { row ->
                    val matchStatus = controls.selectedFilter == null ||
                        row.taskStatus == controls.selectedFilter
                    val matchGroup = controls.selectedSheetGroup == "Semua Sheet" ||
                        row.sheetGroup == controls.selectedSheetGroup
                    matchStatus && matchGroup
                }

                val pendingCount = allTasks.count { row ->
                    row.tugas.isNotBlank() &&
                        (if (controls.skipCompletedOnAuto) {
                            row.taskStatus != TaskStatus.SELESAI && row.taskStatus != TaskStatus.PROSES
                        } else {
                            row.taskStatus != TaskStatus.PROSES
                        })
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Automation Runner Command Card
                    item {
                        RunnerCommandCard(
                            totalTasks = allTasks.size,
                            pendingCount = pendingCount,
                            controls = controls,
                            onRunBatchAuto = onRunBatchAuto,
                            onStopBatch = onStopBatch
                        )
                    }

                    if (allTasks.isNotEmpty()) {
                        // Status metrics & filter chips
                        item {
                            StatusMetricsStrip(
                                tasks = allTasks,
                                selectedFilter = controls.selectedFilter,
                                onSelectFilter = onSelectStatusFilter
                            )
                        }

                        // Sheet group chips if multiple groups exist
                        if (sheetGroups.size > 2) {
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    sheetGroups.forEach { group ->
                                        FilterChip(
                                            selected = controls.selectedSheetGroup == group,
                                            onClick = { onSelectSheetGroup(group) },
                                            label = {
                                                Text(
                                                    text = group,
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (allTasks.isEmpty()) {
                        item {
                            EmptySheetStateCard(
                                onAddClick = onAddClick,
                                onOpenSetup = onOpenSetup
                            )
                        }
                    } else if (filteredTasks.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = stringResource(R.string.empty_filtered_tasks),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp)
                                )
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = filteredTasks,
                            key = { _, item -> item.id }
                        ) { index, row ->
                            TaskSheetRowCard(
                                row = row,
                                displayIndex = if (row.rowOrder > 0L) row.rowOrder.toInt() else index + 1,
                                streamingResult = controls.streamingOutputs[row.id],
                                isBatchBusy = controls.isBatchRunning,
                                onRunSingle = { onRunSingle(row) },
                                onEdit = { onEditTask(row) },
                                onDelete = { onDeleteTask(row) },
                                onCopyResult = onCopyResult
                            )
                        }
                    }

                    item { Spacer(Modifier.height(84.dp)) }
                }
            }
        }
    }
}

@Composable
private fun RunnerCommandCard(
    totalTasks: Int,
    pendingCount: Int,
    controls: RunnerControlsState,
    onRunBatchAuto: () -> Unit,
    onStopBatch: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PpkevinSystemBadge(
                    label = if (controls.isBatchRunning) {
                        "ppkevin Runner • Proses"
                    } else {
                        "ppkevin Runner • Siap"
                    }
                )
                Text(
                    text = "$pendingCount siap jalan / $totalTasks baris",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = stringResource(R.string.runner_card_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (controls.isBatchRunning && controls.progressTotal > 0) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LinearProgressIndicator(
                        progress = {
                            controls.progressCurrent.toFloat() / controls.progressTotal.toFloat()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(MaterialTheme.shapes.extraSmall)
                    )
                    Text(
                        text = "Memproses baris ${controls.progressCurrent} dari ${controls.progressTotal} via ppkevin AI...",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (controls.isBatchRunning) {
                Button(
                    onClick = onStopBatch,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("stop_auto_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.StopCircle,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_stop_runner),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                Button(
                    onClick = onRunBatchAuto,
                    enabled = pendingCount > 0,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("run_auto_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayCircleFilled,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_run_auto),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptySheetStateCard(
    onAddClick: () -> Unit,
    onOpenSetup: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_ppkevin_hero_1797580011349),
                contentDescription = stringResource(R.string.cd_hero_illustration),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(MaterialTheme.shapes.medium),
                contentScale = ContentScale.Crop
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.empty_sheet_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = stringResource(R.string.empty_sheet_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onOpenSetup,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("empty_create_setup_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_create_setup),
                    fontWeight = FontWeight.SemiBold
                )
            }
            androidx.compose.material3.OutlinedButton(
                onClick = onAddClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("empty_add_task_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.action_add_first_task))
            }
        }
    }
}
