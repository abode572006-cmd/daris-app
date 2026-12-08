package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.BookEntity
import com.example.data.local.FolderEntity
import com.example.data.local.QuizQuestionEntity
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.MirqatTheme

@Composable
fun QuizzesScreen(
    books: List<BookEntity>,
    folders: List<FolderEntity>,
    allQuizzes: List<QuizQuestionEntity>,
    activeQuizBookId: Long?,
    isGeneratingQuiz: Boolean,
    onOpenBookQuizzes: (Long) -> Unit,
    onCloseBookQuizzes: () -> Unit,
    onGenerateAiQuizForBook: (BookEntity) -> Unit,
    onCreateManualQuiz: (Long, Int, String, List<String>, Int, String) -> Unit,
    onSubmitReview: (QuizQuestionEntity, Int, Boolean) -> Unit,
    onDeleteQuiz: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    if (activeQuizBookId != null) {
        val selectedBook = books.find { it.id == activeQuizBookId }
        if (selectedBook != null) {
            BookQuizSessionScreen(
                book = selectedBook,
                questions = allQuizzes.filter { it.bookId == selectedBook.id },
                isGeneratingQuiz = isGeneratingQuiz,
                onBack = onCloseBookQuizzes,
                onGenerateAiQuiz = { onGenerateAiQuizForBook(selectedBook) },
                onCreateManual = { round, q, opts, corr, exp ->
                    onCreateManualQuiz(selectedBook.id, round, q, opts, corr, exp)
                },
                onSubmitReview = onSubmitReview,
                onDeleteQuiz = onDeleteQuiz,
                modifier = modifier
            )
            return
        }
    }

    val ext = MirqatTheme.extended
    var selectedTabIndex by remember { mutableIntStateOf(0) } // 0 = الكل, 1 = مجلداتي وترتيبي
    var searchQuery by remember { mutableStateOf("") }
    var showCreateQuizDialog by remember { mutableStateOf(false) }

    val filteredBooks = remember(books, searchQuery) {
        if (searchQuery.isBlank()) books
        else books.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.author.contains(searchQuery, ignoreCase = true)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Bar: Search + Create Quiz CTA
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Button(
                onClick = { showCreateQuizDialog = true },
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                modifier = Modifier.testTag("quizzes_create_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("إنشاء اختبار")
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("ابحث عن كتاب للوصول لاختباراته ومراجعاته...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("quizzes_search_input")
            )
        }

        // Mirrored Two Tabs: الكل | مجلداتي وترتيبي
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = ext.paperElevated,
            modifier = Modifier.border(1.dp, ext.paperBorder, RoundedCornerShape(14.dp))
        ) {
            TabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = ext.paperElevated,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                Tab(
                    selected = selectedTabIndex == 0,
                    onClick = { selectedTabIndex = 0 },
                    text = { Text("الكل (${filteredBooks.size})") },
                    modifier = Modifier.testTag("quizzes_tab_all")
                )
                Tab(
                    selected = selectedTabIndex == 1,
                    onClick = { selectedTabIndex = 1 },
                    text = { Text("مجلداتي وترتيبي (${folders.size})") },
                    modifier = Modifier.testTag("quizzes_tab_folders")
                )
            }
        }

        if (selectedTabIndex == 0) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 310.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredBooks, key = { it.id }) { book ->
                    val bookQuizzes = allQuizzes.filter { it.bookId == book.id }
                    QuizBookCard(
                        book = book,
                        quizzes = bookQuizzes,
                        onEnterQuizzes = { onOpenBookQuizzes(book.id) }
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(folders, key = { it.id }) { folder ->
                    val folderBooks = filteredBooks.filter { it.folderId == folder.id }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = ext.paperCard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, ext.paperBorder, RoundedCornerShape(18.dp))
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Folder, contentDescription = null, tint = ext.goldAccent)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(folder.name, style = MaterialTheme.typography.titleMedium)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            if (folderBooks.isEmpty()) {
                                Text(
                                    "لا توجد كتب في هذا المجلد.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    folderBooks.forEach { b ->
                                        val qList = allQuizzes.filter { it.bookId == b.id }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(ext.paperElevated)
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(b.title, style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    "${qList.size} اختبارات • نسبة الإنجاز ${masteryPercent(qList)}٪",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Button(onClick = { onOpenBookQuizzes(b.id) }) {
                                                Text("دخول اختبارات الكتاب")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateQuizDialog && books.isNotEmpty()) {
        CreateQuizDialog(
            books = books,
            onDismiss = { showCreateQuizDialog = false },
            onGenerateAi = { book ->
                showCreateQuizDialog = false
                onGenerateAiQuizForBook(book)
                onOpenBookQuizzes(book.id)
            },
            onCreateManual = { bookId, round, q, opts, corr, exp ->
                showCreateQuizDialog = false
                onCreateManualQuiz(bookId, round, q, opts, corr, exp)
                onOpenBookQuizzes(bookId)
            }
        )
    }
}

private fun masteryPercent(quizzes: List<QuizQuestionEntity>): Int {
    if (quizzes.isEmpty()) return 0
    // A question is considered mastered only after at least two successful
    // spaced-repetition reviews; one correct answer is not enough evidence.
    val mastered = quizzes.count { it.lastCorrect == true && it.repetitions >= 2 }
    return ((mastered.toFloat() / quizzes.size) * 100).toInt()
}

@Composable
private fun QuizBookCard(
    book: BookEntity,
    quizzes: List<QuizQuestionEntity>,
    onEnterQuizzes: () -> Unit
) {
    val ext = MirqatTheme.extended
    val now = System.currentTimeMillis()
    val dueCount = quizzes.count { it.nextReviewAt <= now }
    val pct = masteryPercent(quizzes)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ext.paperCard,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ext.paperBorder, RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ext.goldContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Quiz, contentDescription = null, tint = ext.goldAccent)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = book.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = AmiriFontFamily),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "عدد الاختبارات: ${quizzes.size} • مستحق اليوم: $dueCount",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("نسبة الإنجاز والاستيعاب", style = MaterialTheme.typography.labelMedium)
                Text("$pct٪", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { pct / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                strokeCap = StrokeCap.Round
            )

            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onEnterQuizzes,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("enter_book_quizzes_${book.id}"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("دخول اختبارات الكتاب")
                Spacer(modifier = Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun BookQuizSessionScreen(
    book: BookEntity,
    questions: List<QuizQuestionEntity>,
    isGeneratingQuiz: Boolean,
    onBack: () -> Unit,
    onGenerateAiQuiz: () -> Unit,
    onCreateManual: (Int, String, List<String>, Int, String) -> Unit,
    onSubmitReview: (QuizQuestionEntity, Int, Boolean) -> Unit,
    onDeleteQuiz: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val ext = MirqatTheme.extended
    var currentIndex by remember(questions.size) { mutableIntStateOf(0) }
    var selectedOption by remember(currentIndex, questions.size) { mutableStateOf<Int?>(null) }
    var showAddManualDialog by remember { mutableStateOf(false) }

    val activeQuestion = questions.getOrNull(currentIndex)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = onBack, shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("العودة للاختبارات")
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(book.title, style = MaterialTheme.typography.headlineSmall.copy(fontFamily = AmiriFontFamily))
                    Text(
                        "اختبارات الاستيعاب والتكرار المتباعد (${questions.size} سؤال)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { showAddManualDialog = true },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("سؤال يدوي")
                }
                Button(
                    onClick = onGenerateAiQuiz,
                    enabled = !isGeneratingQuiz,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isGeneratingQuiz) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("توليد اختبار للجولة ${book.currentRound}")
                }
            }
        }

        if (activeQuestion == null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ext.paperBorder, RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp),
                color = ext.paperCard
            ) {
                Column(
                    modifier = Modifier.padding(40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.Quiz, contentDescription = null, tint = ext.goldAccent, modifier = Modifier.size(48.dp))
                    Text("لا توجد أسئلة لهذا الكتاب بعد", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "اضغط «توليد اختبار» لإنشاء أسئلة بالذكاء الاصطناعي من الجولة الحالية أو أضف سؤالاً يدوياً.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Interactive Active Quiz Card (65%)
                Surface(
                    modifier = Modifier
                        .weight(1.7f)
                        .fillMaxSize()
                        .border(1.dp, ext.paperBorder, RoundedCornerShape(22.dp)),
                    shape = RoundedCornerShape(22.dp),
                    color = ext.paperCard
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "سؤال ${currentIndex + 1} من ${questions.size} • الجولة ${activeQuestion.roundNumber}",
                                style = MaterialTheme.typography.labelLarge,
                                color = ext.goldAccent
                            )
                            IconButton(onClick = { onDeleteQuiz(activeQuestion.id) }) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "حذف السؤال")
                            }
                        }

                        Text(
                            text = activeQuestion.question,
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = AmiriFontFamily),
                            color = ext.readingInk
                        )

                        val options = activeQuestion.optionsList()
                        options.forEachIndexed { idx, opt ->
                            val isChosen = selectedOption == idx
                            val isCorrectOpt = idx == activeQuestion.correctIndex
                            val revealed = selectedOption != null
                            val bg = when {
                                revealed && isCorrectOpt -> ext.successContainer
                                revealed && isChosen && !isCorrectOpt -> MaterialTheme.colorScheme.errorContainer
                                isChosen -> MaterialTheme.colorScheme.primaryContainer
                                else -> ext.paperElevated
                            }
                            val borderColor = when {
                                revealed && isCorrectOpt -> ext.success
                                revealed && isChosen && !isCorrectOpt -> MaterialTheme.colorScheme.error
                                else -> ext.paperBorder
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = bg,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                                    .clickable(enabled = selectedOption == null) {
                                        selectedOption = idx
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = opt,
                                        style = MaterialTheme.typography.bodyLarge,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (revealed && isCorrectOpt) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = ext.success)
                                    }
                                }
                            }
                        }

                        if (selectedOption != null) {
                            val isRight = selectedOption == activeQuestion.correctIndex
                            if (activeQuestion.explanation.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = ext.goldContainer.copy(alpha = 0.5f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "التعليل: ${activeQuestion.explanation}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            }

                            Text(
                                text = "قيّم رسوخ المعلومة لتحديد موعد المراجعة المتباعدة:",
                                style = MaterialTheme.typography.labelLarge
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        onSubmitReview(activeQuestion, 1, isRight)
                                        selectedOption = null
                                        if (currentIndex < questions.lastIndex) currentIndex++ else currentIndex = 0
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("صعب (غداً)")
                                }
                                Button(
                                    onClick = {
                                        onSubmitReview(activeQuestion, if (isRight) 3 else 2, isRight)
                                        selectedOption = null
                                        if (currentIndex < questions.lastIndex) currentIndex++ else currentIndex = 0
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("جيد")
                                }
                                Button(
                                    onClick = {
                                        onSubmitReview(activeQuestion, 5, isRight)
                                        selectedOption = null
                                        if (currentIndex < questions.lastIndex) currentIndex++ else currentIndex = 0
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = ext.success),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("سهل ومُتقن")
                                }
                            }
                        }
                    }
                }

                // Questions List Sidebar (35%)
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .border(1.dp, ext.paperBorder, RoundedCornerShape(22.dp)),
                    shape = RoundedCornerShape(22.dp),
                    color = ext.paperCard
                ) {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Text("فهرس أسئلة الكتاب", style = MaterialTheme.typography.titleMedium)
                        }
                        items(questions.indices.toList()) { idx ->
                            val item = questions[idx]
                            val active = idx == currentIndex
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (active) MaterialTheme.colorScheme.primaryContainer else ext.paperElevated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        currentIndex = idx
                                        selectedOption = null
                                    }
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "${idx + 1}. ${item.question}",
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "المراجعات: ${item.repetitions} • الفاصل: ${item.intervalDays} يوم",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddManualDialog) {
        ManualQuizQuestionDialog(
            defaultRound = book.currentRound,
            onDismiss = { showAddManualDialog = false },
            onSave = { round, q, opts, corr, exp ->
                onCreateManual(round, q, opts, corr, exp)
                showAddManualDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateQuizDialog(
    books: List<BookEntity>,
    onDismiss: () -> Unit,
    onGenerateAi: (BookEntity) -> Unit,
    onCreateManual: (Long, Int, String, List<String>, Int, String) -> Unit
) {
    var selectedBook by remember { mutableStateOf(books.first()) }
    var expanded by remember { mutableStateOf(false) }
    var manualMode by remember { mutableStateOf(false) }

    if (manualMode) {
        ManualQuizQuestionDialog(
            defaultRound = selectedBook.currentRound,
            onDismiss = onDismiss,
            onSave = { round, q, opts, corr, exp ->
                onCreateManual(selectedBook.id, round, q, opts, corr, exp)
            }
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إنشاء اختبار جديد") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("اختر الكتاب المستهدف للاختبار:", style = MaterialTheme.typography.bodyMedium)
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    OutlinedTextField(
                        value = selectedBook.title,
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        books.forEach { b ->
                            DropdownMenuItem(
                                text = { Text(b.title) },
                                onClick = {
                                    selectedBook = b
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onGenerateAi(selectedBook) }) {
                Text("توليد بالذكاء الاصطناعي")
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { manualMode = true }) {
                    Text("إدخال يدوي")
                }
                TextButton(onClick = onDismiss) {
                    Text("إلغاء")
                }
            }
        }
    )
}

@Composable
private fun ManualQuizQuestionDialog(
    defaultRound: Int,
    onDismiss: () -> Unit,
    onSave: (Int, String, List<String>, Int, String) -> Unit
) {
    var question by remember { mutableStateOf("") }
    var opt1 by remember { mutableStateOf("") }
    var opt2 by remember { mutableStateOf("") }
    var opt3 by remember { mutableStateOf("") }
    var explanation by remember { mutableStateOf("") }
    var correctIdx by remember { mutableIntStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة سؤال مراجعة") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it },
                    label = { Text("نص السؤال") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = opt1,
                    onValueChange = { opt1 = it },
                    label = { Text("الخيار الأول (الصحيح افتراضياً)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = opt2,
                    onValueChange = { opt2 = it },
                    label = { Text("الخيار الثاني") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = opt3,
                    onValueChange = { opt3 = it },
                    label = { Text("الخيار الثالث (اختياري)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("حدد الإجابة الصحيحة:", style = MaterialTheme.typography.labelLarge)
                listOf(opt1, opt2, opt3).forEachIndexed { index, option ->
                    if (option.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { correctIdx = index },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = correctIdx == index,
                                onClick = { correctIdx = index }
                            )
                            Text(option.trim(), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                OutlinedTextField(
                    value = explanation,
                    onValueChange = { explanation = it },
                    label = { Text("تعليل الإجابة (اختياري)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val opts = listOf(opt1, opt2, opt3).map { it.trim() }.filter { it.isNotEmpty() }
            Button(
                onClick = { onSave(defaultRound, question, opts, correctIdx, explanation) },
                enabled = question.isNotBlank() && opts.size >= 2
            ) {
                Text("حفظ السؤال")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}
