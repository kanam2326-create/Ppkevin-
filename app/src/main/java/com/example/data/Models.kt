package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class TaskStatus(val label: String) {
    ANTRE("Antre"),
    PROSES("Proses"),
    SELESAI("Selesai"),
    PERLU_CEK("PERLU CEK");

    companion object {
        fun fromRaw(raw: String): TaskStatus =
            entries.firstOrNull {
                it.label.equals(raw.trim(), ignoreCase = true) ||
                    it.name.equals(raw.trim(), ignoreCase = true)
            } ?: ANTRE
    }
}

@Keep
@IgnoreExtraProperties
data class TaskSheetRow(
    @DocumentId val id: String = "",
    val userId: String = "",
    val systemLabel: String = "ppkevin",
    val tugas: String = "",
    val hasil: String = "",
    val status: String = TaskStatus.ANTRE.label,
    val sheetGroup: String = "ppkevin Utama",
    val rowOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val taskStatus: TaskStatus
        get() = TaskStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class RunLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val systemLabel: String = "ppkevin",
    val triggerMode: String = "Otomatis",
    val processedCount: Long = 0L,
    val successCount: Long = 0L,
    val needsCheckCount: Long = 0L,
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
