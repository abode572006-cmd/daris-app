package com.example.data.repository

import android.net.Uri
import com.example.data.files.BackupJsonManager
import com.example.data.files.DocumentImporter
import com.example.data.files.MirqatBackupData
import com.example.data.local.BookEntity
import com.example.data.local.BookPageEntity
import com.example.data.local.DailyStudyLogEntity
import com.example.data.local.FolderEntity
import com.example.data.local.MirqatDao
import com.example.data.local.NoteEntryEntity
import com.example.data.local.NoteEntryType
import com.example.data.local.QuizQuestionEntity
import com.example.data.local.StarterSeedData
import com.example.data.prefs.MirqatPreferences
import kotlinx.coroutines.flow.Flow
import kotlin.math.roundToInt

class MirqatRepository(
    private val dao: MirqatDao,
    private val preferences: MirqatPreferences,
    private val importer: DocumentImporter
) {
    val folders: Flow<List<FolderEntity>> = dao.observeFolders()
    val books: Flow<List<BookEntity>> = dao.observeBooks()
    val allNotes: Flow<List<NoteEntryEntity>> = dao.observeAllNotes()
    val generalEncyclopedia: Flow<List<NoteEntryEntity>> = dao.observeGeneralEncyclopedia()
    val allQuizzes: Flow<List<QuizQuestionEntity>> = dao.observeAllQuizzes()
    val studyLogs: Flow<List<DailyStudyLogEntity>> = dao.observeStudyLogs()

    fun observeBook(bookId: Long): Flow<BookEntity?> = dao.observeBook(bookId)
    fun observePages(bookId: Long): Flow<List<BookPageEntity>> = dao.observePagesForBook(bookId)
    suspend fun getPagesForBook(bookId: Long): List<BookPageEntity> = dao.getPagesForBook(bookId)
    fun observeBookNotes(bookId: Long): Flow<List<NoteEntryEntity>> = dao.observeNotesForBook(bookId)
    fun observeBookQuizzes(bookId: Long): Flow<List<QuizQuestionEntity>> = dao.observeQuizzesForBook(bookId)

    suspend fun ensureSeeded() {
        StarterSeedData.seedIfNeeded(dao)
        preferences.markSeeded()
    }

    suspend fun createFolder(name: String, description: String): Long {
        val current = dao.getAllFolders()
        val nextOrder = (current.maxOfOrNull { it.sortOrder } ?: -1) + 1
        return dao.insertFolder(
            FolderEntity(
                name = name.trim(),
                description = description.trim(),
                sortOrder = nextOrder
            )
        )
    }

    suspend fun moveFolderOrder(folderId: Long, moveUp: Boolean) {
        val sorted = dao.getAllFolders().toMutableList()
        val idx = sorted.indexOfFirst { it.id == folderId }
        if (idx < 0) return
        val targetIdx = if (moveUp) idx - 1 else idx + 1
        if (targetIdx !in sorted.indices) return
        val item = sorted.removeAt(idx)
        sorted.add(targetIdx, item)
        val reindexed = sorted.mapIndexed { index, folder -> folder.copy(sortOrder = index) }
        dao.updateFolders(reindexed)
    }

    suspend fun deleteFolder(folderId: Long) = dao.deleteFolder(folderId)

    suspend fun assignBookToFolder(bookId: Long, folderId: Long?) {
        val book = dao.getBookById(bookId) ?: return
        dao.updateBook(book.copy(folderId = folderId))
    }

    suspend fun importBook(uri: Uri, roundLength: Int, folderId: Long?): Result<Long> {
        val payload = importer.importDocument(uri, roundLength, folderId).getOrElse {
            return Result.failure(it)
        }
        var insertedBookId: Long? = null
        return try {
            val bookId = dao.insertBook(payload.book)
            insertedBookId = bookId
            val pages = payload.pages.map { it.copy(bookId = bookId) }
            if (pages.isNotEmpty()) dao.insertPages(pages)
            Result.success(bookId)
        } catch (error: Exception) {
            insertedBookId?.let { dao.deleteBook(it) }
            importer.deleteImportedFile(payload.book.localFilePath)
            Result.failure(error)
        }
    }

    suspend fun deleteBook(bookId: Long) {
        val book = dao.getBookById(bookId) ?: return
        dao.deleteBook(bookId)
        importer.deleteImportedFile(book.localFilePath)
    }

    suspend fun updateCurrentPage(bookId: Long, newPage: Int) {
        val book = dao.getBookById(bookId) ?: return
        val clamped = newPage.coerceIn(1, book.totalPages.coerceAtLeast(1))
        val todayKey = StarterSeedData.dateKeyDaysAgo(0)
        // A page jump only records the destination page as viewed; skipped
        // pages must not be credited as read.
        val pagesAdvanced = if (clamped > book.currentPage) 1 else 0
        dao.updateBook(book.copy(currentPage = clamped, lastReadAt = System.currentTimeMillis()))
        if (pagesAdvanced > 0) {
            val existing = dao.getStudyLog(todayKey) ?: DailyStudyLogEntity(todayKey)
            dao.upsertStudyLog(
                existing.copy(
                    pagesRead = existing.pagesRead + pagesAdvanced,
                    pointsEarned = existing.pointsEarned + (pagesAdvanced * 2)
                )
            )
        }
    }

    suspend fun savePageText(bookId: Long, pageNumber: Int, text: String) {
        val existing = dao.getPagesForBook(bookId).find { it.pageNumber == pageNumber }
        val entity = existing?.copy(textContent = text)
            ?: BookPageEntity(bookId = bookId, pageNumber = pageNumber, textContent = text)
        dao.insertPages(listOf(entity))
    }

    suspend fun completeCurrentRound(bookId: Long): Int {
        val book = dao.getBookById(bookId) ?: return 0
        // Prevent duplicate rewards and premature round completion.
        if (book.completedRounds >= book.totalRounds) return book.completedRounds
        val currentRound = book.currentRound
        val roundEnd = (currentRound * book.roundLength).coerceAtMost(book.totalPages)
        if (book.currentPage < roundEnd) return book.completedRounds
        val nextStart = (roundEnd + 1).coerceAtMost(book.totalPages)
        val newCompleted = (book.completedRounds + 1).coerceAtMost(book.totalRounds)
        dao.updateBook(
            book.copy(
                completedRounds = newCompleted,
                currentPage = if (nextStart > book.currentPage) nextStart else book.currentPage,
                lastReadAt = System.currentTimeMillis()
            )
        )
        val todayKey = StarterSeedData.dateKeyDaysAgo(0)
        val existing = dao.getStudyLog(todayKey) ?: DailyStudyLogEntity(todayKey)
        // Page progress is recorded as the reader advances through pages.
        // Completing a round must not add those same pages a second time.
        dao.upsertStudyLog(
            existing.copy(
                roundsCompleted = (existing.roundsCompleted + 1).coerceAtMost(book.totalRounds),
                pointsEarned = existing.pointsEarned + 25
            )
        )
        return newCompleted
    }

    suspend fun addFocusMinutes(minutes: Int) {
        if (minutes <= 0) return
        val todayKey = StarterSeedData.dateKeyDaysAgo(0)
        val existing = dao.getStudyLog(todayKey) ?: DailyStudyLogEntity(todayKey)
        dao.upsertStudyLog(
            existing.copy(
                focusMinutes = existing.focusMinutes + minutes,
                pointsEarned = existing.pointsEarned + minutes
            )
        )
    }

    suspend fun addNoteEntry(
        bookId: Long?,
        bookTitle: String?,
        type: NoteEntryType,
        title: String,
        content: String,
        pageNumber: Int,
        roundNumber: Int
    ) {
        dao.insertNote(
            NoteEntryEntity(
                bookId = bookId,
                bookTitle = bookTitle,
                entryType = type.name,
                title = title.trim().ifBlank { type.labelAr },
                content = content.trim(),
                pageNumber = pageNumber,
                roundNumber = roundNumber
            )
        )
        val todayKey = StarterSeedData.dateKeyDaysAgo(0)
        val existing = dao.getStudyLog(todayKey) ?: DailyStudyLogEntity(todayKey)
        dao.upsertStudyLog(existing.copy(pointsEarned = existing.pointsEarned + 5))
    }

    suspend fun updateNoteEntry(entry: NoteEntryEntity) = dao.updateNote(entry.copy(title = entry.title.trim(), content = entry.content.trim()))

    suspend fun deleteNoteEntry(noteId: Long) = dao.deleteNote(noteId)

    suspend fun addQuizQuestions(questions: List<QuizQuestionEntity>) {
        if (questions.isNotEmpty()) {
            dao.insertQuizQuestions(questions)
        }
    }

    suspend fun deleteQuizQuestion(id: Long) = dao.deleteQuizQuestion(id)

    suspend fun recordQuizReview(question: QuizQuestionEntity, quality: Int, isCorrect: Boolean) {
        // SM-2 simplified spaced repetition: quality 1=Hard, 3=Good, 5=Easy
        val q = if (isCorrect) quality.coerceIn(3, 5) else 1
        val newReps: Int
        val newInterval: Int
        if (q < 3) {
            newReps = 0
            newInterval = 1
        } else {
            newReps = question.repetitions + 1
            newInterval = when (newReps) {
                1 -> 1
                2 -> 3
                else -> (question.intervalDays * question.easeFactor).roundToInt().coerceAtLeast(4)
            }
        }
        val newEase = (question.easeFactor + (0.1f - (5 - q) * (0.08f + (5 - q) * 0.02f)))
            .coerceAtLeast(1.3f)
        val nextReview = System.currentTimeMillis() + newInterval * 86_400_000L

        dao.updateQuizQuestion(
            question.copy(
                easeFactor = newEase,
                intervalDays = newInterval,
                repetitions = newReps,
                nextReviewAt = nextReview,
                lastCorrect = isCorrect
            )
        )

        val todayKey = StarterSeedData.dateKeyDaysAgo(0)
        val existing = dao.getStudyLog(todayKey) ?: DailyStudyLogEntity(todayKey)
        dao.upsertStudyLog(
            existing.copy(pointsEarned = existing.pointsEarned + if (isCorrect) 10 else 3)
        )
    }

    suspend fun exportAllBackupJson(): String {
        val data = MirqatBackupData(
            folders = dao.getAllFolders(),
            books = dao.getAllBooks(),
            pages = dao.getAllPages(),
            notes = dao.getAllNotes(),
            quizzes = dao.getAllQuizzes(),
            logs = dao.getAllStudyLogs()
        )
        return BackupJsonManager.exportToJson(data)
    }

    suspend fun importAllBackupJson(rawJson: String): Result<Unit> {
        val parsed = BackupJsonManager.importFromJson(rawJson).getOrElse {
            return Result.failure(it)
        }
        dao.replaceAllData(
            folders = parsed.folders,
            books = parsed.books,
            pages = parsed.pages,
            notes = parsed.notes,
            quizzes = parsed.quizzes,
            logs = parsed.logs
        )
        return Result.success(Unit)
    }
}
