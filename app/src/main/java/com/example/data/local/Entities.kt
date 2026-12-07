package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class BookSourceType {
    BUILTIN,
    PDF,
    TXT
}

enum class NoteEntryType(val labelAr: String, val generalLabelAr: String) {
    RULE("قاعدة", "القواعد العامة"),
    BENEFIT("فائدة", "الفوائد العامة"),
    NOTE("ملاحظة", "الملاحظات العامة"),
    PIN("تثبيت", "التثبيتات")
}

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "books",
    foreignKeys = [
        ForeignKey(
            entity = FolderEntity::class,
            parentColumns = ["id"],
            childColumns = ["folderId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("folderId")]
)
data class BookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val author: String = "مؤلف غير محدد",
    val sourceType: String = BookSourceType.BUILTIN.name,
    val localFilePath: String? = null,
    val folderId: Long? = null,
    val totalPages: Int = 1,
    val currentPage: Int = 1,
    val roundLength: Int = 8,
    val completedRounds: Int = 0,
    val lastReadAt: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
) {
    val totalRounds: Int
        get() = ((totalPages + roundLength - 1) / roundLength).coerceAtLeast(1)

    val currentRound: Int
        get() = (((currentPage - 1) / roundLength) + 1).coerceIn(1, totalRounds)

    val progressFraction: Float
        get() = if (totalPages <= 0) 0f else (currentPage.toFloat() / totalPages.toFloat()).coerceIn(0f, 1f)
}

@Entity(
    tableName = "book_pages",
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["bookId", "pageNumber"], unique = true)]
)
data class BookPageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val pageNumber: Int,
    val textContent: String
)

@Entity(
    tableName = "note_entries",
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("bookId")]
)
data class NoteEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long? = null,
    val bookTitle: String? = null,
    val entryType: String = NoteEntryType.BENEFIT.name,
    val title: String,
    val content: String,
    val pageNumber: Int = 0,
    val roundNumber: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "quiz_questions",
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("bookId")]
)
data class QuizQuestionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val roundNumber: Int = 1,
    val question: String,
    val optionsJoined: String, // Separated by \n||\n
    val correctIndex: Int = 0,
    val explanation: String = "",
    val easeFactor: Float = 2.5f,
    val intervalDays: Int = 0,
    val repetitions: Int = 0,
    val nextReviewAt: Long = System.currentTimeMillis(),
    val lastCorrect: Boolean? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun optionsList(): List<String> = optionsJoined.split("\n||\n").filter { it.isNotBlank() }
}

@Entity(tableName = "daily_study_logs")
data class DailyStudyLogEntity(
    @PrimaryKey val dateKey: String, // yyyy-MM-dd
    val pagesRead: Int = 0,
    val roundsCompleted: Int = 0,
    val focusMinutes: Int = 0,
    val pointsEarned: Int = 0
)
