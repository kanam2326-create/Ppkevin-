package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R

enum class PpkevinSetupPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val defaultSheetGroup: String,
    val defaultDirective: String,
    val defaultDelayMs: Long,
    val starterTasks: List<String>,
    val icon: ImageVector
) {
    OPERASIONAL(
        id = "operasional",
        title = "ppkevin Operasional",
        subtitle = "SOP tim, ringkasan rapat, dan tindak lanjut harian.",
        defaultSheetGroup = "ppkevin Operasional",
        defaultDirective = "Jawab dalam format poin tindakan terstruktur (PIC, Prioritas, Langkah). Tandai [PERLU CEK] jika data belum lengkap.",
        defaultDelayMs = 1200L,
        starterTasks = listOf(
            "Buat checklist SOP onboarding anggota tim baru di sistem ppkevin.",
            "Susun agenda rapat mingguan tim operasional berdurasi 30 menit.",
            "Evaluasi kendala pengiriman minggu ini (lampiran log belum tersedia)."
        ),
        icon = Icons.Filled.Build
    ),
    KONTEN(
        id = "konten",
        title = "ppkevin Konten",
        subtitle = "Ide kampanye, caption produk, dan naskah pendek.",
        defaultSheetGroup = "ppkevin Konten",
        defaultDirective = "Tulis gaya bahasa persuasif, ringkas, dan siap publikasi dalam Bahasa Indonesia. Tandai [PERLU CEK] jika brief kurang jelas.",
        defaultDelayMs = 1000L,
        starterTasks = listOf(
            "Buat 3 ide konten carousel edukasi tentang efisiensi kerja dengan AI.",
            "Tulis 2 variasi caption singkat peluncuran fitur baru ppkevin.",
            "Rancang skrip video pendek 30 detik untuk demo otomatisasi sheet."
        ),
        icon = Icons.Filled.Campaign
    ),
    ANALISIS(
        id = "analisis",
        title = "ppkevin Analisis",
        subtitle = "Ringkasan KPI, audit data, dan verifikasi [PERLU CEK].",
        defaultSheetGroup = "ppkevin Analisis",
        defaultDirective = "Berikan analisis objektif berbasis data dengan bagian Ringkasan, Risiko, dan Rekomendasi. Wajib tandai [PERLU CEK] jika angka belum tersedia.",
        defaultDelayMs = 1500L,
        starterTasks = listOf(
            "Buat template evaluasi KPI bulanan tim produk dalam 4 metrik utama.",
            "Identifikasi 5 risiko utama saat menjalankan otomasi AI batch tanpa validasi.",
            "Analisis performa penjualan Q4 berdasarkan data transaksi (data belum dilampirkan)."
        ),
        icon = Icons.Filled.Analytics
    ),
    KUSTOM(
        id = "kustom",
        title = "Setup Kustom ppkevin",
        subtitle = "Atur nama sheet, instruksi AI, dan baris tugas sendiri.",
        defaultSheetGroup = "ppkevin Kustom",
        defaultDirective = RunnerControlsState.DEFAULT_DIRECTIVE,
        defaultDelayMs = 1200L,
        starterTasks = emptyList(),
        icon = Icons.Filled.Tune
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PpkevinSetupBottomSheet(
    currentControls: RunnerControlsState,
    onDismiss: () -> Unit,
    onApplySetup: (
        sheetGroup: String,
        directive: String,
        rateLimitDelayMs: Long,
        skipCompleted: Boolean,
        starterTasks: List<String>,
        autoRunAfterSetup: Boolean
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedPreset by remember { mutableStateOf(PpkevinSetupPreset.OPERASIONAL) }
    var sheetGroupText by remember { mutableStateOf(selectedPreset.defaultSheetGroup) }
    var directiveText by remember { mutableStateOf(selectedPreset.defaultDirective) }
    var rateLimitDelayMs by remember { mutableLongStateOf(selectedPreset.defaultDelayMs) }
    var skipCompleted by remember { mutableStateOf(currentControls.skipCompletedOnAuto) }
    var customTasksText by remember {
        mutableStateOf(selectedPreset.starterTasks.joinToString("\n"))
    }
    var autoRunAfterSetup by remember { mutableStateOf(false) }

    val parsedTasks = remember(customTasksText) {
        customTasksText.lines().map { it.trim() }.filter { it.isNotEmpty() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            PpkevinSystemBadge(label = stringResource(R.string.setup_sheet_badge))

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.setup_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.setup_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Checklist kesiapan sistem ppkevin
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Status Kesiapan Sistem ppkevin",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    SetupStatusRow("Autentikasi Google & Cloud Sync", "Aktif")
                    SetupStatusRow("Mesin ppkevin Gemini AI + App Check", "Siap")
                    SetupStatusRow("Standar Label Sistem", "ppkevin")
                }
            }

            Text(
                text = stringResource(R.string.setup_preset_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PpkevinSetupPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = selectedPreset == preset,
                        onClick = {
                            selectedPreset = preset
                            sheetGroupText = preset.defaultSheetGroup
                            directiveText = preset.defaultDirective
                            rateLimitDelayMs = preset.defaultDelayMs
                            customTasksText = if (preset == PpkevinSetupPreset.KUSTOM) {
                                "Ringkas target kerja utama minggu ini di sistem ppkevin."
                            } else {
                                preset.starterTasks.joinToString("\n")
                            }
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = preset.icon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = preset.title,
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        modifier = Modifier.testTag("setup_preset_${preset.id}")
                    )
                }
            }

            Text(
                text = selectedPreset.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )

            OutlinedTextField(
                value = sheetGroupText,
                onValueChange = { if (it.length <= 60) sheetGroupText = it },
                label = { Text(stringResource(R.string.input_sheet_label)) },
                supportingText = { Text("Otomatis diberi label ppkevin jika belum tercantum") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("setup_sheet_group_input")
            )

            OutlinedTextField(
                value = directiveText,
                onValueChange = { if (it.length <= 600) directiveText = it },
                label = { Text(stringResource(R.string.directive_label)) },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("setup_directive_input")
            )

            OutlinedTextField(
                value = customTasksText,
                onValueChange = { customTasksText = it },
                label = { Text("Baris Tugas Awal (1 baris = 1 tugas)") },
                placeholder = { Text("Tulis satu tugas per baris...") },
                supportingText = { Text("${parsedTasks.size} baris tugas akan dibuat dengan status Antre") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("setup_tasks_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Jeda Rate-Limit Mesin ppkevin: $rateLimitDelayMs ms",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Slider(
                    value = rateLimitDelayMs.toFloat(),
                    onValueChange = { rateLimitDelayMs = it.toLong() },
                    valueRange = 0f..3000f,
                    steps = 5
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.skip_completed_label),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = stringResource(R.string.skip_completed_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = skipCompleted,
                    onCheckedChange = { skipCompleted = it }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.setup_auto_run_label),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = stringResource(R.string.setup_auto_run_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = autoRunAfterSetup,
                    onCheckedChange = { autoRunAfterSetup = it },
                    modifier = Modifier.testTag("setup_autorun_switch")
                )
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
                        onApplySetup(
                            sheetGroupText,
                            directiveText,
                            rateLimitDelayMs,
                            skipCompleted,
                            parsedTasks,
                            autoRunAfterSetup
                        )
                    },
                    enabled = sheetGroupText.trim().isNotEmpty(),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("apply_setup_button")
                ) {
                    Icon(
                        imageVector = if (autoRunAfterSetup) Icons.Filled.RocketLaunch else Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_apply_setup),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun SetupStatusRow(label: String, status: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(6.dp)
        ) {
            Text(
                text = status,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}
