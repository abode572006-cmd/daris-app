package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.files.BackupJsonManager
import com.example.data.files.BackupArchiveManager
import com.example.data.files.DocumentImporter
import com.example.data.files.PdfPageRendererHelper
import com.example.data.local.BookEntity
import com.example.data.local.BookPageEntity
import com.example.data.local.DailyStudyLogEntity
import com.example.data.local.FolderEntity
import com.example.data.local.MirqatDatabase
import com.example.data.local.NoteEntryEntity
import com.example.data.local.NoteEntryType
import com.example.data.local.QuizQuestionEntity
import com.example.data.local.StarterSeedData
import com.example.data.prefs.ConnectionState
import com.example.data.prefs.GeminiModelTier
import com.example.data.prefs.MirqatPreferences
import com.example.data.prefs.UserSettings
import com.example.data.remote.AiQuickAction
import com.example.data.remote.GeminiRepository
import com.example.data.repository.MirqatRepository
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class MainNavTab(val titleAr: String) {
    HOME("الرئيسية"),
    LIBRARY("المكتبة"),
    ENCYCLOPEDIA("الموسوعة"),
    QUIZZES("الاختبارات"),
    SETTINGS("الإعدادات")
}

data class WeekDayProgress(
    val dayShortAr: String,
    val dateKey: String,
    val completed: Boolean,
    val isToday: Boolean,
    val pagesRead: Int
)

data class AchievementBadge(
    val title: String,
    val subtitle: String,
    val unlocked: Boolean,
    val progressLabel: String
)

data class ScholarlyQuote(
    val text: String,
    val author: String
)

sealed interface AiPanelState {
    data object Idle : AiPanelState
    data object Loading : AiPanelState
    data class Success(val actionLabel: String, val responseText: String) : AiPanelState
    data class Error(val message: String) : AiPanelState
}

data class AiExchangeItem(
    val id: Long = System.currentTimeMillis(),
    val promptTitle: String,
    val answerText: String
)

data class MirqatDashboardStats(
    val greetingAr: String = "أهلاً بك في مِرقاة",
    val streakDays: Int = 0,
    val totalPoints: Int = 0,
    val todayPagesRead: Int = 0,
    val todayFocusMinutes: Int = 0,
    val dailyGoalPages: Int = 16,
    val weeklyDays: List<WeekDayProgress> = emptyList(),
    val dueReviewsCount: Int = 0,
    val totalRulesSaved: Int = 0,
    val totalNotesSaved: Int = 0,
    val totalRoundsCompleted: Int = 0,
    val achievements: List<AchievementBadge> = emptyList(),
    val quoteOfTheDay: ScholarlyQuote = ScholarlyQuote(
        text = "العِلمُ صيدٌ والكتابةُ قَيدُه، قيِّد صُيودك بالحِبالِ الواثقة.",
        author = "الإمام الشافعي رحمه الله"
    )
)

class MirqatViewModel @JvmOverloads constructor(
    application: Application
) : AndroidViewModel(application) {

    private val database = MirqatDatabase.getInstance(application)
    private val preferences = MirqatPreferences(application)
    private val importer = DocumentImporter(application)
    private val repository = MirqatRepository(database.mirqatDao(), preferences, importer)
    private val geminiRepository = GeminiRepository()

    val settings: StateFlow<UserSettings> = preferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    val folders: StateFlow<List<FolderEntity>> = repository.folders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val books: StateFlow<List<BookEntity>> = repository.books
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allNotes: StateFlow<List<NoteEntryEntity>> = repository.allNotes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val generalEncyclopedia: StateFlow<List<NoteEntryEntity>> = repository.generalEncyclopedia
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allQuizzes: StateFlow<List<QuizQuestionEntity>> = repository.allQuizzes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val studyLogs: StateFlow<List<DailyStudyLogEntity>> = repository.studyLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dashboardStats: StateFlow<MirqatDashboardStats> = combine(
        studyLogs,
        books,
        allNotes,
        allQuizzes,
        settings
    ) { logs, bookList, notesList, quizList, userSettings ->
        computeDashboardStats(logs, bookList, notesList, quizList, userSettings)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MirqatDashboardStats())

    private val _activeTab = MutableStateFlow(MainNavTab.HOME)
    val activeTab: StateFlow<MainNavTab> = _activeTab.asStateFlow()

    private val _activeReaderBookId = MutableStateFlow<Long?>(null)
    val activeReaderBookId: StateFlow<Long?> = _activeReaderBookId.asStateFlow()

    private val _activeQuizBookId = MutableStateFlow<Long?>(null)
    val activeQuizBookId: StateFlow<Long?> = _activeQuizBookId.asStateFlow()

    // Focus timer state (25 minutes default)
    private val _focusSecondsRemaining = MutableStateFlow(25 * 60)
    val focusSecondsRemaining: StateFlow<Int> = _focusSecondsRemaining.asStateFlow()

    private val _isFocusRunning = MutableStateFlow(false)
    val isFocusRunning: StateFlow<Boolean> = _isFocusRunning.asStateFlow()

    private var timerJob: Job? = null
    private var accumulatedFocusSeconds = 0

    // Reader AI Assistant state
    private val _aiPanelState = MutableStateFlow<AiPanelState>(AiPanelState.Idle)
    val aiPanelState: StateFlow<AiPanelState> = _aiPanelState.asStateFlow()

    private val _aiHistory = MutableStateFlow<List<AiExchangeItem>>(emptyList())
    val aiHistory: StateFlow<List<AiExchangeItem>> = _aiHistory.asStateFlow()

    private val _isGeneratingQuiz = MutableStateFlow(false)
    val isGeneratingQuiz: StateFlow<Boolean> = _isGeneratingQuiz.asStateFlow()

    // Global transient feedback snackbar
    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun selectTab(tab: MainNavTab) {
        _activeReaderBookId.value = null
        _activeQuizBookId.value = null
        _activeTab.value = tab
    }

    fun openBookReader(bookId: Long) {
        _aiPanelState.value = AiPanelState.Idle
        _aiHistory.value = emptyList()
        _activeQuizBookId.value = null
        _activeReaderBookId.value = bookId
    }

    fun closeBookReader() {
        _activeReaderBookId.value = null
    }

    fun openBookQuizzes(bookId: Long) {
        _activeReaderBookId.value = null
        _activeQuizBookId.value = bookId
    }

    fun closeBookQuizzes() {
        _activeQuizBookId.value = null
    }

    fun observeBook(bookId: Long) = repository.observeBook(bookId)
    fun observeBookPages(bookId: Long) = repository.observePages(bookId)
    fun observeBookNotes(bookId: Long) = repository.observeBookNotes(bookId)
    fun observeBookQuizzes(bookId: Long) = repository.observeBookQuizzes(bookId)

    // Focus Timer
    fun toggleFocusTimer() {
        if (_isFocusRunning.value) {
            pauseFocusTimer()
        } else {
            startFocusTimer()
        }
    }

    private fun startFocusTimer() {
        if (_isFocusRunning.value) return
        _isFocusRunning.value = true
        timerJob = viewModelScope.launch {
            while (_isFocusRunning.value && _focusSecondsRemaining.value > 0) {
                delay(1000L)
                _focusSecondsRemaining.value = (_focusSecondsRemaining.value - 1).coerceAtLeast(0)
                accumulatedFocusSeconds += 1
                if (accumulatedFocusSeconds >= 60) {
                    accumulatedFocusSeconds = 0
                    repository.addFocusMinutes(1)
                }
            }
            if (_focusSecondsRemaining.value == 0) {
                _isFocusRunning.value = false
                _snackbarMessage.value = "أحسنت! اكتملت جلسة التركيز."
            }
        }
    }

    private fun pauseFocusTimer() {
        _isFocusRunning.value = false
        timerJob?.cancel()
        timerJob = null
    }

    fun resetFocusTimer(minutes: Int = 25) {
        pauseFocusTimer()
        accumulatedFocusSeconds = 0
        _focusSecondsRemaining.value = minutes * 60
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    // Library & Folders
    fun createFolder(name: String, description: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createFolder(name, description)
            _snackbarMessage.value = "تم إنشاء مجلد «$name»."
        }
    }

    fun moveFolder(folderId: Long, moveUp: Boolean) {
        viewModelScope.launch {
            repository.moveFolderOrder(folderId, moveUp)
        }
    }

    fun deleteFolder(folderId: Long) {
        viewModelScope.launch {
            repository.deleteFolder(folderId)
            _snackbarMessage.value = "تم حذف المجلد مع بقاء الكتب في المكتبة."
        }
    }

    fun assignBookToFolder(bookId: Long, folderId: Long?) {
        viewModelScope.launch {
            repository.assignBookToFolder(bookId, folderId)
            _snackbarMessage.value = "تم تحديث تصنيف الكتاب."
        }
    }

    fun importDocument(uri: Uri, targetFolderId: Long? = null) {
        viewModelScope.launch {
            val roundLen = settings.value.defaultRoundLength
            val result = repository.importBook(uri, roundLen, targetFolderId)
            result.onSuccess { bookId ->
                _snackbarMessage.value = "تم استيراد الكتاب بنجاح وإضافته إلى المكتبة."
                openBookReader(bookId)
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "تعذر استيراد الملف."
            }
        }
    }

    fun deleteBook(bookId: Long) {
        viewModelScope.launch {
            repository.deleteBook(bookId)
            if (_activeReaderBookId.value == bookId) _activeReaderBookId.value = null
            if (_activeQuizBookId.value == bookId) _activeQuizBookId.value = null
            _snackbarMessage.value = "تمت إزالة الكتاب من المكتبة."
        }
    }

    // Reader actions
    fun goToPage(bookId: Long, page: Int) {
        viewModelScope.launch {
            repository.updateCurrentPage(bookId, page)
        }
    }

    fun completeRound(bookId: Long) {
        viewModelScope.launch {
            val completed = repository.completeCurrentRound(bookId)
            _snackbarMessage.value = "تم إتمام الجولة رقم $completed وإضافة ٢٥ نقطة لرصيدك!"
        }
    }

    fun addNoteOrRule(
        bookId: Long?,
        bookTitle: String?,
        type: NoteEntryType,
        title: String,
        content: String,
        pageNumber: Int,
        roundNumber: Int
    ) {
        if (content.isBlank()) return
        viewModelScope.launch {
            repository.addNoteEntry(bookId, bookTitle, type, title, content, pageNumber, roundNumber)
            _snackbarMessage.value = "تم حفظ ${type.labelAr} بنجاح (+٥ نقاط)."
        }
    }

    fun updateNoteEntry(entry: NoteEntryEntity) {
        if (entry.content.isBlank()) return
        viewModelScope.launch {
            repository.updateNoteEntry(entry)
            _snackbarMessage.value = "تم تحديث البطاقة بنجاح."
        }
    }

    fun deleteNoteEntry(noteId: Long) {
        viewModelScope.launch {
            repository.deleteNoteEntry(noteId)
        }
    }

    // Gemini AI in Reader
    fun runAiQuickAction(
        book: BookEntity,
        pages: List<BookPageEntity>,
        action: AiQuickAction,
        currentPageBitmap: Bitmap? = null
    ) {
        if (action == AiQuickAction.QUIZ) {
            generateQuizForRound(book, pages, currentPageBitmap)
            return
        }
        askAiAboutRound(
            book = book,
            pages = pages,
            promptTitle = action.labelAr,
            question = action.systemHint,
            currentPageBitmap = currentPageBitmap
        )
    }

    fun askAiAboutRound(
        book: BookEntity,
        pages: List<BookPageEntity>,
        promptTitle: String,
        question: String,
        currentPageBitmap: Bitmap? = null
    ) {
        if (question.isBlank()) return
        val roundStart = ((book.currentRound - 1) * book.roundLength) + 1
        val roundEnd = (roundStart + book.roundLength - 1).coerceAtMost(book.totalPages)
        val roundText = pages
            .filter { it.pageNumber in roundStart..roundEnd && it.textContent.isNotBlank() }
            .joinToString("\n\n") { "【صفحة ${it.pageNumber}】\n${it.textContent}" }

        viewModelScope.launch {
            _aiPanelState.value = AiPanelState.Loading
            val curSettings = settings.value
            val bitmapForAi = if (roundText.isBlank()) {
                currentPageBitmap ?: book.localFilePath?.let {
                    PdfPageRendererHelper.renderPdfPage(it, (book.currentPage - 1).coerceAtLeast(0))
                }
            } else null

            val result = geminiRepository.analyzeRound(
                apiKey = curSettings.apiKey,
                modelId = curSettings.modelTier.modelId,
                bookTitle = book.title,
                roundNumber = book.currentRound,
                startPage = roundStart,
                endPage = roundEnd,
                roundText = roundText,
                userQuestion = question,
                pageBitmap = bitmapForAi
            )
            result.onSuccess { reply ->
                _aiPanelState.value = AiPanelState.Success(promptTitle, reply)
                _aiHistory.value = listOf(AiExchangeItem(promptTitle = promptTitle, answerText = reply)) + _aiHistory.value
            }.onFailure { err ->
                _aiPanelState.value = AiPanelState.Error(err.localizedMessage ?: "تعذر الحصول على إجابة.")
            }
        }
    }

    fun extractPdfPageTextWithAi(book: BookEntity, pageNumber: Int, bitmap: Bitmap?) {
        val targetBitmap = bitmap
        viewModelScope.launch {
            val bmp = targetBitmap ?: book.localFilePath?.let {
                PdfPageRendererHelper.renderPdfPage(it, (pageNumber - 1).coerceAtLeast(0))
            }
            if (bmp == null) {
                _snackbarMessage.value = "لا تتوفر صورة صفحة لاستخراج النص."
                return@launch
            }
            _aiPanelState.value = AiPanelState.Loading
            val curSettings = settings.value
            val res = geminiRepository.extractTextFromPageBitmap(
                apiKey = curSettings.apiKey,
                modelId = curSettings.modelTier.modelId,
                bitmap = bmp
            )
            res.onSuccess { extracted ->
                repository.savePageText(book.id, pageNumber, extracted)
                _aiPanelState.value = AiPanelState.Success("استخراج نص الصفحة $pageNumber", extracted)
                _snackbarMessage.value = "تم حفظ النص المستخرج في «الملف النصي»."
            }.onFailure { err ->
                _aiPanelState.value = AiPanelState.Error(err.localizedMessage ?: "فشل استخراج النص.")
            }
        }
    }

    fun generateQuizForBook(book: BookEntity) {
        viewModelScope.launch {
            val pages = repository.getPagesForBook(book.id)
            generateQuizForRound(book, pages)
        }
    }

    fun generateQuizForRound(
        book: BookEntity,
        pages: List<BookPageEntity>,
        currentPageBitmap: Bitmap? = null,
        onFinished: ((Int) -> Unit)? = null
    ) {
        val roundStart = ((book.currentRound - 1) * book.roundLength) + 1
        val roundEnd = (roundStart + book.roundLength - 1).coerceAtMost(book.totalPages)
        val roundText = pages
            .filter { it.pageNumber in roundStart..roundEnd && it.textContent.isNotBlank() }
            .joinToString("\n\n") { it.textContent }

        viewModelScope.launch {
            _isGeneratingQuiz.value = true
            _aiPanelState.value = AiPanelState.Loading
            val curSettings = settings.value
            val bmp = if (roundText.isBlank()) {
                currentPageBitmap ?: book.localFilePath?.let {
                    PdfPageRendererHelper.renderPdfPage(it, (book.currentPage - 1).coerceAtLeast(0))
                }
            } else null

            val res = geminiRepository.generateRoundQuiz(
                apiKey = curSettings.apiKey,
                modelId = curSettings.modelTier.modelId,
                bookId = book.id,
                bookTitle = book.title,
                roundNumber = book.currentRound,
                roundText = roundText,
                pageBitmap = bmp
            )
            _isGeneratingQuiz.value = false
            res.onSuccess { questions ->
                repository.addQuizQuestions(questions)
                val summary = questions.mapIndexed { idx, q ->
                    "${idx + 1}. ${q.question}"
                }.joinToString("\n")
                _aiPanelState.value = AiPanelState.Success(
                    "تم توليد ${questions.size} أسئلة اختبار",
                    "$summary\n\nتمت إضافتها إلى شاشة «الاختبارات والمراجعة» لهذا الكتاب."
                )
                _snackbarMessage.value = "تمت إضافة ${questions.size} أسئلة جديدة للاختبار."
                onFinished?.invoke(questions.size)
            }.onFailure { err ->
                _aiPanelState.value = AiPanelState.Error(err.localizedMessage ?: "تعذر إنشاء الاختبار.")
            }
        }
    }

    fun createManualQuizQuestion(
        bookId: Long,
        roundNumber: Int,
        question: String,
        options: List<String>,
        correctIndex: Int,
        explanation: String
    ) {
        if (question.isBlank() || options.size < 2) return
        viewModelScope.launch {
            repository.addQuizQuestions(
                listOf(
                    QuizQuestionEntity(
                        bookId = bookId,
                        roundNumber = roundNumber,
                        question = question.trim(),
                        optionsJoined = options.joinToString("\n||\n"),
                        correctIndex = correctIndex.coerceIn(0, options.size - 1),
                        explanation = explanation.trim()
                    )
                )
            )
            _snackbarMessage.value = "تمت إضافة سؤال الاختبار بنجاح."
        }
    }

    fun submitQuizReview(question: QuizQuestionEntity, quality: Int, isCorrect: Boolean) {
        viewModelScope.launch {
            repository.recordQuizReview(question, quality, isCorrect)
        }
    }

    fun deleteQuizQuestion(id: Long) {
        viewModelScope.launch {
            repository.deleteQuizQuestion(id)
        }
    }

    // Settings & Backup
    fun updateLearnerName(name: String) {
        viewModelScope.launch { preferences.updateLearnerName(name) }
    }

    fun updateApiKey(key: String) {
        viewModelScope.launch { preferences.updateApiKey(key) }
    }

    fun testGeminiConnection(apiKeyOverride: String? = null) {
        viewModelScope.launch {
            val cur = settings.value
            val keyToUse = (apiKeyOverride ?: cur.apiKey).trim()
            if (apiKeyOverride != null) {
                preferences.updateApiKey(keyToUse)
            }
            preferences.updateConnectionStatus(ConnectionState.TESTING, "جارٍ التحقق من الاتصال بالنموذج...")
            val res = geminiRepository.testConnection(keyToUse, cur.modelTier.modelId)
            res.onSuccess { reply ->
                preferences.updateConnectionStatus(
                    ConnectionState.READY,
                    "متصل وجاهز (${cur.modelTier.titleAr}): ${reply.take(80)}"
                )
                _snackbarMessage.value = "نجح الاتصال بمساعد Gemini الذكي!"
            }.onFailure { err ->
                preferences.updateConnectionStatus(
                    ConnectionState.ERROR,
                    err.localizedMessage ?: "تعذر الاتصال."
                )
                _snackbarMessage.value = err.localizedMessage ?: "فشل اختبار الاتصال."
            }
        }
    }

    fun selectModelTier(tier: GeminiModelTier) {
        viewModelScope.launch {
            preferences.updateModelTier(tier)
            _snackbarMessage.value = "تم التبديل إلى النموذج ${tier.titleAr}."
        }
    }

    fun selectThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            preferences.updateThemeMode(mode)
        }
    }

    fun updateDefaultRoundLength(len: Int) {
        viewModelScope.launch { preferences.updateDefaultRoundLength(len) }
    }

    fun updateDailyPageGoal(goal: Int) {
        viewModelScope.launch { preferences.updateDailyPageGoal(goal) }
    }

    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val json = repository.exportAllBackupJson()
                withContext(Dispatchers.IO) {
                    BackupArchiveManager.export(getApplication(), uri, json)
                }
                _snackbarMessage.value = "تم تصدير النسخة الاحتياطية مع ملفات الكتب بنجاح."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _snackbarMessage.value = e.localizedMessage ?: "فشل تصدير النسخة الاحتياطية."
            }
        }
    }

    fun importBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val prepared = withContext(Dispatchers.IO) {
                    BackupArchiveManager.import(getApplication(), uri)
                }
                var databaseRestored = false
                try {
                    repository.importAllBackupJson(prepared.json).onSuccess {
                        databaseRestored = true
                        _snackbarMessage.value = "تمت استعادة البيانات وملفات الكتب بنجاح!"
                    }.onFailure { err ->
                        _snackbarMessage.value = "ملف غير صالح: ${err.localizedMessage}"
                    }
                } finally {
                    if (!databaseRestored) {
                        withContext(Dispatchers.IO) {
                            BackupArchiveManager.rollbackImportedFiles(prepared.importedFiles)
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _snackbarMessage.value = e.localizedMessage ?: "تعذر استيراد النسخة الاحتياطية."
            }
        }
    }

    fun exportEncyclopediaToUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val md = BackupJsonManager.exportEncyclopediaMarkdown(generalEncyclopedia.value)
                withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(md.toByteArray(Charsets.UTF_8))
                    } ?: error("تعذر حفظ ملف الموسوعة.")
                }
                _snackbarMessage.value = "تم تصدير الموسوعة المنظمة بنجاح."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _snackbarMessage.value = e.localizedMessage ?: "تعذر تصدير الموسوعة."
            }
        }
    }

    private fun computeDashboardStats(
        logs: List<DailyStudyLogEntity>,
        books: List<BookEntity>,
        notes: List<NoteEntryEntity>,
        quizzes: List<QuizQuestionEntity>,
        userSettings: UserSettings
    ): MirqatDashboardStats {
        val logMap = logs.associateBy { it.dateKey }
        val todayKey = StarterSeedData.dateKeyDaysAgo(0)
        val todayLog = logMap[todayKey]
        val todayPages = todayLog?.pagesRead ?: 0
        val todayFocus = todayLog?.focusMinutes ?: 0
        val totalPoints = logs.sumOf { it.pointsEarned }

        // Compute streak backwards from today (or yesterday if today not started yet)
        var streak = 0
        val startOffset = if ((logMap[todayKey]?.pagesRead ?: 0) > 0) 0 else 1
        for (i in startOffset..365) {
            val key = StarterSeedData.dateKeyDaysAgo(i)
            val entry = logMap[key]
            if (entry != null && (entry.pagesRead > 0 || entry.roundsCompleted > 0)) {
                streak += 1
            } else {
                break
            }
        }

        // Weekly 7 days (oldest 6 days ago -> today)
        val dayFmt = SimpleDateFormat("EEE", Locale("ar"))
        val weekly = (6 downTo 0).map { daysAgo ->
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
            val key = StarterSeedData.dateKeyDaysAgo(daysAgo)
            val log = logMap[key]
            val pages = log?.pagesRead ?: 0
            WeekDayProgress(
                dayShortAr = dayFmt.format(cal.time),
                dateKey = key,
                completed = pages >= (userSettings.dailyPageGoal / 2).coerceAtLeast(4),
                isToday = daysAgo == 0,
                pagesRead = pages
            )
        }

        val now = System.currentTimeMillis()
        val dueReviews = quizzes.count { it.nextReviewAt <= now }
        val rulesCount = notes.count { it.entryType == NoteEntryType.RULE.name }
        val totalFocus = logs.sumOf { it.focusMinutes }
        // Completed rounds are already stored on each book; adding daily log totals would double-count them.
        val roundsDone = books.sumOf { it.completedRounds }

        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val timeGreeting = when {
            hour < 12 -> "صباح العلم والهمة"
            hour < 17 -> "طاب يومك بالمطالعة"
            else -> "مساء السكينة والتدبر"
        }
        val greeting = "$timeGreeting، ${userSettings.learnerName}"

        val quotes = listOf(
            ScholarlyQuote("العِلمُ صيدٌ والكتابةُ قَيدُه، قيِّد صُيودك بالحِبالِ الواثقة.", "الإمام الشافعي رحمه الله"),
            ScholarlyQuote("من لم يذق ذلّ التعلّم ساعةً، تجرّع كأس الجهل طول حياته.", "حكمة تراثية"),
            ScholarlyQuote("قليلٌ دائمٌ خيرٌ من كثيرٍ منقطع، والمداومة على الورد تبني الملكة.", "منهج السلف في الطلب"),
            ScholarlyQuote("المذاكرة تفتق الأذهان، وتثبّت الفوائد، وتُظهر دقائق المسائل.", "أدب طالب العلم")
        )
        val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        val quote = quotes[dayOfYear % quotes.size]

        val achievements = listOf(
            AchievementBadge(
                title = "تثبيت القواعد",
                subtitle = "حفظ ٣ قواعد أو أكثر",
                unlocked = rulesCount >= 3,
                progressLabel = "$rulesCount / ٣"
            ),
            AchievementBadge(
                title = "التركيز المتواصل",
                subtitle = "تراكم ٣٠ دقيقة تركيز",
                unlocked = totalFocus >= 30,
                progressLabel = "$totalFocus / ٣٠ د"
            ),
            AchievementBadge(
                title = "سلسلة المداومة",
                subtitle = "٣ أيام متتالية أو أكثر",
                unlocked = streak >= 3,
                progressLabel = "$streak / ٣ أيام"
            ),
            AchievementBadge(
                title = "حصاد الجولات",
                subtitle = "إتمام ٣ جولات قراءة",
                unlocked = roundsDone >= 3,
                progressLabel = "$roundsDone / ٣"
            )
        )

        return MirqatDashboardStats(
            greetingAr = greeting,
            streakDays = streak,
            totalPoints = totalPoints,
            todayPagesRead = todayPages,
            todayFocusMinutes = todayFocus,
            dailyGoalPages = userSettings.dailyPageGoal,
            weeklyDays = weekly,
            dueReviewsCount = dueReviews,
            totalRulesSaved = rulesCount,
            totalNotesSaved = notes.size,
            totalRoundsCompleted = roundsDone,
            achievements = achievements,
            quoteOfTheDay = quote
        )
    }
}
