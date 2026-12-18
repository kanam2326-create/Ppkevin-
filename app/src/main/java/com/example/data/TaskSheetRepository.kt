package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class TaskSheetRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Silakan masuk dengan Google terlebih dahulu.")
        if (expectedUserId != null && uid != expectedUserId) {
            throw IllegalStateException("Akun pengguna berubah. Muat ulang sesi Anda.")
        }
        return uid
    }

    fun observeTasks(userId: String): Flow<List<TaskSheetRow>> =
        db.collection("users")
            .document(userId)
            .collection("tasks")
            .orderBy("rowOrder", Query.Direction.ASCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    TaskSheetRow::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }

    fun observeRunLogs(userId: String): Flow<List<RunLog>> =
        db.collection("users")
            .document(userId)
            .collection("run_logs")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(25)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    RunLog::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }

    suspend fun addTask(
        userId: String,
        tugas: String,
        sheetGroup: String,
        rowOrder: Long
    ): Result<String> {
        val cleanTugas = tugas.trim()
        val cleanGroup = sheetGroup.trim().ifBlank { "ppkevin Utama" }
        var docPath = "users/$userId/tasks"
        return try {
            val uid = requireUserId(userId)
            require(cleanTugas.isNotEmpty() && cleanTugas.length <= 2000) {
                "Tugas harus berisi 1 hingga 2000 karakter."
            }
            require(cleanGroup.length in 1..60) {
                "Nama sheet harus 1 hingga 60 karakter."
            }
            val safeOrder = rowOrder.coerceIn(0L, 1_000_000L)
            val docRef = db.collection("users").document(uid).collection("tasks").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "systemLabel" to SYSTEM_LABEL_PPKEVIN,
                "tugas" to cleanTugas,
                "hasil" to "",
                "status" to TaskStatus.ANTRE.label,
                "sheetGroup" to cleanGroup,
                "rowOrder" to safeOrder,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addTasksBatch(
        userId: String,
        tasks: List<String>,
        sheetGroup: String,
        startingOrder: Long
    ): Result<Int> {
        val cleanTasks = tasks.map { it.trim() }.filter { it.isNotEmpty() }
        val cleanGroup = sheetGroup.trim().ifBlank { "ppkevin Utama" }
        val docPath = "users/$userId/tasks"
        return try {
            val uid = requireUserId(userId)
            require(cleanTasks.isNotEmpty()) {
                "Minimal 1 tugas awal diperlukan untuk setup ppkevin."
            }
            require(cleanGroup.length in 1..60) {
                "Nama sheet harus 1 hingga 60 karakter."
            }
            val batch = db.batch()
            cleanTasks.forEachIndexed { index, rawTugas ->
                require(rawTugas.length <= 2000) {
                    "Setiap tugas harus berisi maksimal 2000 karakter."
                }
                val safeOrder = (startingOrder + index).coerceIn(0L, 1_000_000L)
                val docRef = db.collection("users").document(uid).collection("tasks").document()
                val payload = mapOf(
                    "userId" to uid,
                    "systemLabel" to SYSTEM_LABEL_PPKEVIN,
                    "tugas" to rawTugas,
                    "hasil" to "",
                    "status" to TaskStatus.ANTRE.label,
                    "sheetGroup" to cleanGroup,
                    "rowOrder" to safeOrder,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(docRef, payload)
            }
            batch.commit().await()
            Result.success(cleanTasks.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTaskContent(
        userId: String,
        taskId: String,
        tugas: String,
        sheetGroup: String,
        resetForRerun: Boolean
    ): Result<Unit> {
        val cleanTugas = tugas.trim()
        val cleanGroup = sheetGroup.trim().ifBlank { "ppkevin Utama" }
        val docPath = "users/$userId/tasks/$taskId"
        return try {
            val uid = requireUserId(userId)
            require(taskId.isNotBlank()) { "ID tugas tidak valid." }
            require(cleanTugas.isNotEmpty() && cleanTugas.length <= 2000) {
                "Tugas harus berisi 1 hingga 2000 karakter."
            }
            require(cleanGroup.length in 1..60) {
                "Nama sheet harus 1 hingga 60 karakter."
            }
            val docRef = db.collection("users").document(uid).collection("tasks").document(taskId)
            val updates = mutableMapOf<String, Any>(
                "tugas" to cleanTugas,
                "sheetGroup" to cleanGroup,
                "systemLabel" to SYSTEM_LABEL_PPKEVIN,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (resetForRerun) {
                updates["hasil"] = ""
                updates["status"] = TaskStatus.ANTRE.label
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTaskExecution(
        userId: String,
        taskId: String,
        status: TaskStatus,
        hasil: String
    ): Result<Unit> {
        val docPath = "users/$userId/tasks/$taskId"
        return try {
            val uid = requireUserId(userId)
            require(taskId.isNotBlank()) { "ID tugas tidak valid." }
            val boundedHasil = hasil.take(15_000)
            val docRef = db.collection("users").document(uid).collection("tasks").document(taskId)
            docRef.update(
                mapOf(
                    "hasil" to boundedHasil,
                    "status" to status.label,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(userId: String, taskId: String): Result<Unit> {
        val docPath = "users/$userId/tasks/$taskId"
        return try {
            val uid = requireUserId(userId)
            require(taskId.isNotBlank()) { "ID tugas tidak valid." }
            db.collection("users").document(uid).collection("tasks").document(taskId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordRunLog(
        userId: String,
        triggerMode: String,
        processedCount: Long,
        successCount: Long,
        needsCheckCount: Long,
        summary: String
    ): Result<Unit> {
        var docPath = "users/$userId/run_logs"
        return try {
            val uid = requireUserId(userId)
            val validMode = if (triggerMode in listOf("Otomatis", "Manual", "Retry")) {
                triggerMode
            } else {
                "Otomatis"
            }
            val docRef = db.collection("users").document(uid).collection("run_logs").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "systemLabel" to SYSTEM_LABEL_PPKEVIN,
                "triggerMode" to validMode,
                "processedCount" to processedCount.coerceIn(0L, 10_000L),
                "successCount" to successCount.coerceIn(0L, 10_000L),
                "needsCheckCount" to needsCheckCount.coerceIn(0L, 10_000L),
                "summary" to summary.take(500),
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteRunLog(userId: String, logId: String): Result<Unit> {
        val docPath = "users/$userId/run_logs/$logId"
        return try {
            val uid = requireUserId(userId)
            require(logId.isNotBlank()) { "ID log tidak valid." }
            db.collection("users").document(uid).collection("run_logs").document(logId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    companion object {
        const val SYSTEM_LABEL_PPKEVIN = "ppkevin"
    }
}
