package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MirqatDao {

    // Folders
    @Query("SELECT * FROM folders ORDER BY sortOrder ASC, id ASC")
    fun observeFolders(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllFolders(): List<FolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: FolderEntity): Long

    @Update
    suspend fun updateFolders(folders: List<FolderEntity>)

    @Query("DELETE FROM folders WHERE id = :folderId")
    suspend fun deleteFolder(folderId: Long)

    // Books
    @Query("SELECT * FROM books ORDER BY lastReadAt DESC, id DESC")
    fun observeBooks(): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE id = :bookId")
    fun observeBook(bookId: Long): Flow<BookEntity?>

    @Query("SELECT * FROM books ORDER BY lastReadAt DESC, id DESC")
    suspend fun getAllBooks(): List<BookEntity>

    @Query("SELECT * FROM books WHERE id = :bookId")
    suspend fun getBookById(bookId: Long): BookEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBook(book: BookEntity): Long

    @Update
    suspend fun updateBook(book: BookEntity)

    @Query("DELETE FROM books WHERE id = :bookId")
    suspend fun deleteBook(bookId: Long)

    // Book Pages
    @Query("SELECT * FROM book_pages WHERE bookId = :bookId ORDER BY pageNumber ASC")
    fun observePagesForBook(bookId: Long): Flow<List<BookPageEntity>>

    @Query("SELECT * FROM book_pages WHERE bookId = :bookId ORDER BY pageNumber ASC")
    suspend fun getPagesForBook(bookId: Long): List<BookPageEntity>

    @Query("SELECT * FROM book_pages ORDER BY bookId ASC, pageNumber ASC")
    suspend fun getAllPages(): List<BookPageEntity>

    @Query("SELECT * FROM book_pages WHERE bookId = :bookId AND pageNumber BETWEEN :startPage AND :endPage ORDER BY pageNumber ASC")
    suspend fun getPagesInRange(bookId: Long, startPage: Int, endPage: Int): List<BookPageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPages(pages: List<BookPageEntity>)

    // Notes, Benefits, Rules, Pins
    @Query("SELECT * FROM note_entries WHERE bookId = :bookId ORDER BY pageNumber ASC, createdAt DESC")
    fun observeNotesForBook(bookId: Long): Flow<List<NoteEntryEntity>>

    @Query("SELECT * FROM note_entries WHERE bookId IS NULL ORDER BY createdAt DESC")
    fun observeGeneralEncyclopedia(): Flow<List<NoteEntryEntity>>

    @Query("SELECT * FROM note_entries ORDER BY createdAt DESC")
    fun observeAllNotes(): Flow<List<NoteEntryEntity>>

    @Query("SELECT * FROM note_entries ORDER BY createdAt DESC")
    suspend fun getAllNotes(): List<NoteEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: NoteEntryEntity): Long

    @Update
    suspend fun updateNote(note: NoteEntryEntity)

    @Query("DELETE FROM note_entries WHERE id = :noteId")
    suspend fun deleteNote(noteId: Long)

    // Quizzes & Spaced Repetition
    @Query("SELECT * FROM quiz_questions ORDER BY nextReviewAt ASC, id DESC")
    fun observeAllQuizzes(): Flow<List<QuizQuestionEntity>>

    @Query("SELECT * FROM quiz_questions WHERE bookId = :bookId ORDER BY nextReviewAt ASC, roundNumber ASC, id ASC")
    fun observeQuizzesForBook(bookId: Long): Flow<List<QuizQuestionEntity>>

    @Query("SELECT * FROM quiz_questions ORDER BY id ASC")
    suspend fun getAllQuizzes(): List<QuizQuestionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuizQuestions(questions: List<QuizQuestionEntity>)

    @Update
    suspend fun updateQuizQuestion(question: QuizQuestionEntity)

    @Query("DELETE FROM quiz_questions WHERE id = :questionId")
    suspend fun deleteQuizQuestion(questionId: Long)

    // Daily Study Logs
    @Query("SELECT * FROM daily_study_logs ORDER BY dateKey DESC")
    fun observeStudyLogs(): Flow<List<DailyStudyLogEntity>>

    @Query("SELECT * FROM daily_study_logs ORDER BY dateKey DESC")
    suspend fun getAllStudyLogs(): List<DailyStudyLogEntity>

    @Query("SELECT * FROM daily_study_logs WHERE dateKey = :dateKey")
    suspend fun getStudyLog(dateKey: String): DailyStudyLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudyLog(log: DailyStudyLogEntity)

    // Clear for restore
    @Query("DELETE FROM quiz_questions")
    suspend fun clearAllQuizzes()

    @Query("DELETE FROM note_entries")
    suspend fun clearAllNotes()

    @Query("DELETE FROM book_pages")
    suspend fun clearAllPages()

    @Query("DELETE FROM books")
    suspend fun clearAllBooks()

    @Query("DELETE FROM folders")
    suspend fun clearAllFolders()

    @Query("DELETE FROM daily_study_logs")
    suspend fun clearAllLogs()

    @Transaction
    suspend fun replaceAllData(
        folders: List<FolderEntity>,
        books: List<BookEntity>,
        pages: List<BookPageEntity>,
        notes: List<NoteEntryEntity>,
        quizzes: List<QuizQuestionEntity>,
        logs: List<DailyStudyLogEntity>
    ) {
        clearAllQuizzes()
        clearAllNotes()
        clearAllPages()
        clearAllBooks()
        clearAllFolders()
        clearAllLogs()
        folders.forEach { insertFolder(it) }
        books.forEach { insertBook(it) }
        if (pages.isNotEmpty()) insertPages(pages)
        notes.forEach { insertNote(it) }
        if (quizzes.isNotEmpty()) insertQuizQuestions(quizzes)
        logs.forEach { upsertStudyLog(it) }
    }
}
