package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.MirqatSidebar
import com.example.ui.components.MirqatTopBar
import com.example.ui.screens.EncyclopediaScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.QuizzesScreen
import com.example.ui.screens.ReaderScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MirqatAppTheme
import com.example.ui.viewmodel.MainNavTab
import com.example.ui.viewmodel.MirqatViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MirqatViewModel = viewModel()
            MirqatAppRoot(viewModel = viewModel)
        }
    }
}

@Composable
fun MirqatAppRoot(viewModel: MirqatViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val activeReaderBookId by viewModel.activeReaderBookId.collectAsStateWithLifecycle()
    val activeQuizBookId by viewModel.activeQuizBookId.collectAsStateWithLifecycle()
    val stats by viewModel.dashboardStats.collectAsStateWithLifecycle()
    val books by viewModel.books.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val allNotes by viewModel.allNotes.collectAsStateWithLifecycle()
    val generalEncyclopedia by viewModel.generalEncyclopedia.collectAsStateWithLifecycle()
    val allQuizzes by viewModel.allQuizzes.collectAsStateWithLifecycle()
    val focusSeconds by viewModel.focusSecondsRemaining.collectAsStateWithLifecycle()
    val isFocusRunning by viewModel.isFocusRunning.collectAsStateWithLifecycle()
    val aiState by viewModel.aiPanelState.collectAsStateWithLifecycle()
    val aiHistory by viewModel.aiHistory.collectAsStateWithLifecycle()
    val isGeneratingQuiz by viewModel.isGeneratingQuiz.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var pendingImportFolderId by remember { mutableStateOf<Long?>(null) }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importDocument(uri, pendingImportFolderId)
        }
        pendingImportFolderId = null
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackupToUri(uri)
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importBackupFromUri(uri)
        }
    }

    val exportEncyclopediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        if (uri != null) {
            viewModel.exportEncyclopediaToUri(uri)
        }
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearSnackbar()
    }

    MirqatAppTheme(themeMode = settings.themeMode) {
        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = MaterialTheme.colorScheme.background
        ) { _ ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                // In RTL LayoutDirection, the FIRST child of Row sits on the RIGHT side!
                MirqatSidebar(
                    activeTab = activeTab,
                    dueReviewsCount = stats.dueReviewsCount,
                    connectionState = settings.connectionState,
                    onSelectTab = { viewModel.selectTab(it) }
                )

                // Main Study Workspace Column (TopBar + Active Screen)
                Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                    MirqatTopBar(
                        greeting = stats.greetingAr,
                        streakDays = stats.streakDays,
                        totalPoints = stats.totalPoints,
                        focusSecondsRemaining = focusSeconds,
                        isFocusRunning = isFocusRunning,
                        onToggleFocus = { viewModel.toggleFocusTimer() },
                        onResetFocus = { viewModel.resetFocusTimer() }
                    )

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        val readerId = activeReaderBookId
                        if (readerId != null) {
                            val book by viewModel.observeBook(readerId).collectAsStateWithLifecycle(initialValue = null)
                            val pages by viewModel.observeBookPages(readerId).collectAsStateWithLifecycle(initialValue = emptyList())
                            val bookNotes by viewModel.observeBookNotes(readerId).collectAsStateWithLifecycle(initialValue = emptyList())

                            val activeBook = book
                            if (activeBook != null) {
                                ReaderScreen(
                                    book = activeBook,
                                    pages = pages,
                                    bookNotes = bookNotes,
                                    aiState = aiState,
                                    aiHistory = aiHistory,
                                    onBack = { viewModel.closeBookReader() },
                                    onGoToPage = { p -> viewModel.goToPage(activeBook.id, p) },
                                    onCompleteRound = { viewModel.completeRound(activeBook.id) },
                                    onRunQuickAction = { action, bmp ->
                                        viewModel.runAiQuickAction(activeBook, pages, action, bmp)
                                    },
                                    onAskAi = { q, bmp ->
                                        viewModel.askAiAboutRound(activeBook, pages, "سؤال مخصص", q, bmp)
                                    },
                                    onExtractPdfText = { pageNum, bmp ->
                                        viewModel.extractPdfPageTextWithAi(activeBook, pageNum, bmp)
                                    },
                                    onSaveNote = { targetBookId, type, title, content ->
                                        viewModel.addNoteOrRule(
                                            bookId = targetBookId,
                                            bookTitle = if (targetBookId != null) activeBook.title else null,
                                            type = type,
                                            title = title,
                                            content = content,
                                            pageNumber = activeBook.currentPage,
                                            roundNumber = activeBook.currentRound
                                        )
                                    },
                                    onDeleteNote = { viewModel.deleteNoteEntry(it) }
                                )
                            }
                        } else {
                            when (activeTab) {
                                MainNavTab.HOME -> HomeScreen(
                                    stats = stats,
                                    activeBook = books.firstOrNull(),
                                    onContinueReading = { viewModel.openBookReader(it) },
                                    onOpenDueReviews = {
                                        val firstDueBookId = allQuizzes
                                            .firstOrNull { it.nextReviewAt <= System.currentTimeMillis() }
                                            ?.bookId
                                            ?: books.firstOrNull()?.id
                                        viewModel.selectTab(MainNavTab.QUIZZES)
                                        if (firstDueBookId != null) {
                                            viewModel.openBookQuizzes(firstDueBookId)
                                        }
                                    },
                                    onImportBook = {
                                        pendingImportFolderId = null
                                        openDocumentLauncher.launch(arrayOf("application/pdf", "text/plain"))
                                    },
                                    onOpenLibrary = { viewModel.selectTab(MainNavTab.LIBRARY) }
                                )

                                MainNavTab.LIBRARY -> LibraryScreen(
                                    books = books,
                                    folders = folders,
                                    onOpenBook = { viewModel.openBookReader(it) },
                                    onImportBook = { folderId ->
                                        pendingImportFolderId = folderId
                                        openDocumentLauncher.launch(arrayOf("application/pdf", "text/plain"))
                                    },
                                    onCreateFolder = { name, desc -> viewModel.createFolder(name, desc) },
                                    onMoveFolder = { id, up -> viewModel.moveFolder(id, up) },
                                    onDeleteFolder = { viewModel.deleteFolder(it) },
                                    onAssignBookToFolder = { bId, fId -> viewModel.assignBookToFolder(bId, fId) },
                                    onDeleteBook = { viewModel.deleteBook(it) }
                                )

                                MainNavTab.ENCYCLOPEDIA -> EncyclopediaScreen(
                                    entries = generalEncyclopedia,
                                    onAddEntry = { type, title, content ->
                                        viewModel.addNoteOrRule(
                                            bookId = null,
                                            bookTitle = null,
                                            type = type,
                                            title = title,
                                            content = content,
                                            pageNumber = 0,
                                            roundNumber = 0
                                        )
                                    },
                                    onDeleteEntry = { viewModel.deleteNoteEntry(it) },
                                    onUpdateEntry = { viewModel.updateNoteEntry(it) },
                                    onExportFile = {
                                        exportEncyclopediaLauncher.launch("mirqat_encyclopedia.md")
                                    }
                                )

                                MainNavTab.QUIZZES -> QuizzesScreen(
                                    books = books,
                                    folders = folders,
                                    allQuizzes = allQuizzes,
                                    activeQuizBookId = activeQuizBookId,
                                    isGeneratingQuiz = isGeneratingQuiz,
                                    onOpenBookQuizzes = { viewModel.openBookQuizzes(it) },
                                    onCloseBookQuizzes = { viewModel.closeBookQuizzes() },
                                    onGenerateAiQuizForBook = { book ->
                                        viewModel.generateQuizForBook(book)
                                    },
                                    onCreateManualQuiz = { bookId, round, q, opts, corr, exp ->
                                        viewModel.createManualQuizQuestion(bookId, round, q, opts, corr, exp)
                                    },
                                    onSubmitReview = { q, quality, correct ->
                                        viewModel.submitQuizReview(q, quality, correct)
                                    },
                                    onDeleteQuiz = { viewModel.deleteQuizQuestion(it) }
                                )

                                MainNavTab.SETTINGS -> SettingsScreen(
                                    settings = settings,
                                    totalBooks = books.size,
                                    totalNotes = allNotes.size,
                                    onUpdateLearnerName = { viewModel.updateLearnerName(it) },
                                    onSaveApiKey = { viewModel.updateApiKey(it) },
                                    onTestConnection = { key -> viewModel.testGeminiConnection(key) },
                                    onSelectModelTier = { viewModel.selectModelTier(it) },
                                    onSelectTheme = { viewModel.selectThemeMode(it) },
                                    onSelectRoundLength = { viewModel.updateDefaultRoundLength(it) },
                                    onSelectDailyGoal = { viewModel.updateDailyPageGoal(it) },
                                    onExportBackup = {
                                        exportBackupLauncher.launch("mirqat_backup.zip")
                                    },
                                    onImportBackup = {
                                        importBackupLauncher.launch(arrayOf("application/zip", "application/octet-stream"))
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
