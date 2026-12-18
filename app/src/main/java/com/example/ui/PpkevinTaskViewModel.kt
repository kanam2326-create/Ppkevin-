package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.PpkevinGeminiService
import com.example.data.RunLog
import com.example.data.TaskSheetRepository
import com.example.data.TaskSheetRow
import com.example.data.TaskStatus
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

data class RunnerControlsState(
    val isBatchRunning: Boolean = false,
    val activeTaskId: String? = null,
    val streamingOutputs: Map<String, String> = emptyMap(),
    val progressCurrent: Int = 0,
    val progressTotal: Int = 0,
    val selectedFilter: TaskStatus? = null,
    val selectedSheetGroup: String = "Semua Sheet",
    val customDirective: String = DEFAULT_DIRECTIVE,
    val rateLimitDelayMs: Long = 1200L,
    val skipCompletedOnAuto: Boolean = true,
    val bannerMessage: String? = null,
    val isBannerError: Boolean = false
) {
    companion object {
        const val DEFAULT_DIRECTIVE =
            "Jawab singkat, padat, dan terstruktur. Jika data kurang, tandai [PERLU CEK]."
    }
}

class PpkevinTaskViewModel(
    private val repository: TaskSheetRepository,
    private val geminiService: PpkevinGeminiService,
    private val currentUserId: String
) : ViewModel() {

    private var runnerJob: Job? = null

    val tasksState: StateFlow<DataUiState<List<TaskSheetRow>>> =
        repository.observeTasks(currentUserId)
            .map<List<TaskSheetRow>, DataUiState<List<TaskSheetRow>>> { DataUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing ppkevin tasks", rootError)
                emit(DataUiState.Error(rootError.message ?: "Gagal memuat daftar tugas ppkevin."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = DataUiState.Loading
            )

    val runLogsState: StateFlow<DataUiState<List<RunLog>>> =
        repository.observeRunLogs(currentUserId)
            .map<List<RunLog>, DataUiState<List<RunLog>>> { DataUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing ppkevin run logs", rootError)
                emit(DataUiState.Error(rootError.message ?: "Gagal memuat riwayat eksekusi ppkevin."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = DataUiState.Loading
            )

    private val _controls = MutableStateFlow(RunnerControlsState())
    val controls: StateFlow<RunnerControlsState> = _controls.asStateFlow()

    fun setStatusFilter(status: TaskStatus?) {
        _controls.update { it.copy(selectedFilter = status) }
    }

    fun setSheetGroupFilter(group: String) {
        _controls.update { it.copy(selectedSheetGroup = group) }
    }

    fun updateDirective(directive: String) {
        _controls.update { it.copy(customDirective = directive) }
    }

    fun updateRateLimitDelay(delayMs: Long) {
        _controls.update { it.copy(rateLimitDelayMs = delayMs.coerceIn(0L, 5000L)) }
    }

    fun toggleSkipCompleted(skip: Boolean) {
        _controls.update { it.copy(skipCompletedOnAuto = skip) }
    }

    fun dismissBanner() {
        _controls.update { it.copy(bannerMessage = null, isBannerError = false) }
    }

    fun addTask(tugas: String, sheetGroup: String) {
        val currentTasks = (tasksState.value as? DataUiState.Success)?.data.orEmpty()
        val nextOrder = (currentTasks.maxOfOrNull { it.rowOrder } ?: 0L) + 1L
        viewModelScope.launch {
            val result = repository.addTask(
                userId = currentUserId,
                tugas = tugas,
                sheetGroup = sheetGroup,
                rowOrder = nextOrder
            )
            result.onFailure { err ->
                showBanner(err.localizedMessage ?: "Gagal menambahkan tugas.", isError = true)
            }.onSuccess {
                showBanner("Tugas ditambahkan ke antrean ppkevin.", isError = false)
            }
        }
    }

    fun applySetup(
        sheetGroup: String,
        directive: String,
        rateLimitDelayMs: Long,
        skipCompletedOnAuto: Boolean,
        starterTasks: List<String>,
        autoRunAfterSetup: Boolean
    ) {
        val rawGroup = sheetGroup.trim().ifBlank { "ppkevin Utama" }
        val normalizedGroup = if (rawGroup.contains("ppkevin", ignoreCase = true)) {
            rawGroup
        } else {
            "ppkevin • $rawGroup"
        }.take(60)
        val cleanDirective = directive.trim().ifBlank { RunnerControlsState.DEFAULT_DIRECTIVE }
        val cleanTasks = starterTasks.map { it.trim() }.filter { it.isNotEmpty() }

        _controls.update {
            it.copy(
                customDirective = cleanDirective,
                rateLimitDelayMs = rateLimitDelayMs.coerceIn(0L, 5000L),
                skipCompletedOnAuto = skipCompletedOnAuto,
                selectedSheetGroup = normalizedGroup,
                selectedFilter = null
            )
        }

        if (cleanTasks.isEmpty()) {
            showBanner("Konfigurasi setup sistem ppkevin berhasil diperbarui.", isError = false)
            return
        }

        val currentTasks = (tasksState.value as? DataUiState.Success)?.data.orEmpty()
        val nextOrder = (currentTasks.maxOfOrNull { it.rowOrder } ?: 0L) + 1L

        viewModelScope.launch {
            val result = repository.addTasksBatch(
                userId = currentUserId,
                tasks = cleanTasks,
                sheetGroup = normalizedGroup,
                startingOrder = nextOrder
            )
            result.onFailure { err ->
                showBanner(err.localizedMessage ?: "Gagal menerapkan setup ppkevin.", isError = true)
            }.onSuccess { count ->
                showBanner(
                    "Setup $normalizedGroup diterapkan ($count baris tugas siap di antrean).",
                    isError = false
                )
                if (autoRunAfterSetup && !_controls.value.isBatchRunning) {
                    val synced = kotlinx.coroutines.withTimeoutOrNull(3_000L) {
                        var ready = false
                        while (!ready) {
                            val list = (tasksState.value as? DataUiState.Success)?.data.orEmpty()
                            ready = list.any {
                                it.sheetGroup == normalizedGroup && it.taskStatus == TaskStatus.ANTRE
                            }
                            if (!ready) delay(150L)
                        }
                        true
                    } ?: false
                    if (synced) {
                        jalankanTugasOtomatis(retryNeedsCheckOnly = false)
                    }
                }
            }
        }
    }

    fun updateTask(taskId: String, tugas: String, sheetGroup: String, resetForRerun: Boolean) {
        viewModelScope.launch {
            val result = repository.updateTaskContent(
                userId = currentUserId,
                taskId = taskId,
                tugas = tugas,
                sheetGroup = sheetGroup,
                resetForRerun = resetForRerun
            )
            result.onFailure { err ->
                showBanner(err.localizedMessage ?: "Gagal memperbarui tugas.", isError = true)
            }.onSuccess {
                showBanner("Tugas diperbarui di sistem ppkevin.", isError = false)
            }
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            val result = repository.deleteTask(currentUserId, taskId)
            result.onFailure { err ->
                showBanner(err.localizedMessage ?: "Gagal menghapus tugas.", isError = true)
            }
        }
    }

    fun deleteRunLog(logId: String) {
        viewModelScope.launch {
            val result = repository.deleteRunLog(currentUserId, logId)
            result.onFailure { err ->
                showBanner(err.localizedMessage ?: "Gagal menghapus log.", isError = true)
            }
        }
    }

    fun runSingleTask(task: TaskSheetRow) {
        if (_controls.value.isBatchRunning) {
            showBanner("Sistem ppkevin sedang memproses antrean otomatis.", isError = false)
            return
        }
        runnerJob = viewModelScope.launch {
            _controls.update {
                it.copy(
                    isBatchRunning = true,
                    activeTaskId = task.id,
                    progressCurrent = 1,
                    progressTotal = 1
                )
            }
            var successCount = 0L
            var needsCheckCount = 0L
            try {
                val status = executeSingleRow(task)
                if (status == TaskStatus.SELESAI) successCount++ else needsCheckCount++
                repository.recordRunLog(
                    userId = currentUserId,
                    triggerMode = "Manual",
                    processedCount = 1L,
                    successCount = successCount,
                    needsCheckCount = needsCheckCount,
                    summary = "ppkevin Manual: 1 tugas diproses (${status.label})."
                )
            } finally {
                _controls.update {
                    it.copy(
                        isBatchRunning = false,
                        activeTaskId = null,
                        progressCurrent = 0,
                        progressTotal = 0
                    )
                }
            }
        }
    }

    fun jalankanTugasOtomatis(retryNeedsCheckOnly: Boolean = false) {
        if (_controls.value.isBatchRunning) {
            showBanner("Kunci ppkevin aktif: proses otomatis sudah berjalan.", isError = false)
            return
        }
        val allTasks = (tasksState.value as? DataUiState.Success)?.data.orEmpty()
        val queue = allTasks.filter { row ->
            val trimmedTugas = row.tugas.trim()
            if (trimmedTugas.isEmpty()) return@filter false
            val status = row.taskStatus
            if (retryNeedsCheckOnly) {
                status == TaskStatus.PERLU_CEK
            } else if (_controls.value.skipCompletedOnAuto) {
                status != TaskStatus.SELESAI && status != TaskStatus.PROSES
            } else {
                status != TaskStatus.PROSES
            }
        }

        if (queue.isEmpty()) {
            val emptyMsg = if (retryNeedsCheckOnly) {
                "Tidak ada tugas berstatus PERLU CEK untuk diproses ulang."
            } else {
                "Tidak ada tugas antrean baru di ppkevin Sheet."
            }
            showBanner(emptyMsg, isError = false)
            return
        }

        runnerJob = viewModelScope.launch {
            _controls.update {
                it.copy(
                    isBatchRunning = true,
                    progressCurrent = 0,
                    progressTotal = queue.size
                )
            }

            var successCount = 0L
            var needsCheckCount = 0L
            var processedCount = 0L
            val delayMs = _controls.value.rateLimitDelayMs

            try {
                for ((idx, task) in queue.withIndex()) {
                    _controls.update {
                        it.copy(
                            activeTaskId = task.id,
                            progressCurrent = idx + 1
                        )
                    }
                    val resolved = executeSingleRow(task)
                    processedCount++
                    if (resolved == TaskStatus.SELESAI) {
                        successCount++
                    } else {
                        needsCheckCount++
                    }
                    if (idx < queue.lastIndex && delayMs > 0L) {
                        delay(delayMs)
                    }
                }

                val mode = if (retryNeedsCheckOnly) "Retry" else "Otomatis"
                val summary = "ppkevin $mode: $processedCount tugas diproses • $successCount Selesai, $needsCheckCount PERLU CEK"
                repository.recordRunLog(
                    userId = currentUserId,
                    triggerMode = mode,
                    processedCount = processedCount,
                    successCount = successCount,
                    needsCheckCount = needsCheckCount,
                    summary = summary
                )
                showBanner(summary, isError = needsCheckCount > 0L)
            } catch (e: CancellationException) {
                throw e
            } finally {
                _controls.update {
                    it.copy(
                        isBatchRunning = false,
                        activeTaskId = null,
                        progressCurrent = 0,
                        progressTotal = 0
                    )
                }
            }
        }
    }

    fun stopBatchRunner() {
        runnerJob?.cancel()
        runnerJob = null
        _controls.update {
            it.copy(
                isBatchRunning = false,
                activeTaskId = null,
                progressCurrent = 0,
                progressTotal = 0
            )
        }
        showBanner("Eksekusi otomatis ppkevin dihentikan.", isError = false)
    }

    private suspend fun executeSingleRow(task: TaskSheetRow): TaskStatus {
        val markProses = repository.updateTaskExecution(
            userId = currentUserId,
            taskId = task.id,
            status = TaskStatus.PROSES,
            hasil = ""
        )
        if (markProses.isFailure) {
            val err = markProses.exceptionOrNull()
            showBanner(err?.localizedMessage ?: "Gagal memperbarui status Proses.", isError = true)
            return TaskStatus.PERLU_CEK
        }

        return try {
            val output = geminiService.processTaskStreaming(
                tugas = task.tugas,
                customInstruction = _controls.value.customDirective,
                onPartialResult = { partial ->
                    _controls.update { state ->
                        state.copy(streamingOutputs = state.streamingOutputs + (task.id to partial))
                    }
                }
            )

            repository.updateTaskExecution(
                userId = currentUserId,
                taskId = task.id,
                status = output.resolvedStatus,
                hasil = output.text
            )
            _controls.update { state ->
                state.copy(streamingOutputs = state.streamingOutputs - task.id)
            }
            output.resolvedStatus
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "ppkevin Gemini timeout for task ${task.id}", e)
            val errMsg = "Error: Batas waktu koneksi ppkevin AI habis. Silakan coba lagi."
            repository.updateTaskExecution(
                userId = currentUserId,
                taskId = task.id,
                status = TaskStatus.PERLU_CEK,
                hasil = errMsg
            )
            _controls.update { state ->
                state.copy(streamingOutputs = state.streamingOutputs - task.id)
            }
            TaskStatus.PERLU_CEK
        } catch (e: CancellationException) {
            _controls.update { state ->
                state.copy(streamingOutputs = state.streamingOutputs - task.id)
            }
            kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
                repository.updateTaskExecution(
                    userId = currentUserId,
                    taskId = task.id,
                    status = TaskStatus.ANTRE,
                    hasil = task.hasil
                )
            }
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "ppkevin Gemini error for task ${task.id}", e)
            val errMsg = "Error: ${e.localizedMessage ?: "Gagal memanggil ppkevin AI"}"
            repository.updateTaskExecution(
                userId = currentUserId,
                taskId = task.id,
                status = TaskStatus.PERLU_CEK,
                hasil = errMsg
            )
            _controls.update { state ->
                state.copy(streamingOutputs = state.streamingOutputs - task.id)
            }
            TaskStatus.PERLU_CEK
        }
    }

    private fun showBanner(message: String, isError: Boolean) {
        _controls.update { it.copy(bannerMessage = message, isBannerError = isError) }
    }

    private companion object {
        const val TAG = "PpkevinTaskVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
