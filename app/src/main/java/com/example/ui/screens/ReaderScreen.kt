package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.files.PdfPageRendererHelper
import com.example.data.local.BookEntity
import com.example.data.local.BookPageEntity
import com.example.data.local.BookSourceType
import com.example.data.local.NoteEntryEntity
import com.example.data.local.NoteEntryType
import com.example.data.remote.AiQuickAction
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.MirqatTheme
import com.example.ui.viewmodel.AiExchangeItem
import com.example.ui.viewmodel.AiPanelState

private enum class PageViewMode(val labelAr: String) {
    ORIGINAL("الصفحة الأصلية"),
    TEXT("الملف النصي")
}

private enum class PdfFitMode(val labelAr: String) {
    WIDTH("ملاءمة العرض"),
    PAGE("ملاءمة الصفحة")
}

private enum class TextPaperMode(val labelAr: String) {
    CARD("ورقي"),
    SOFT("هادئ"),
    DARK("داكن")
}

@Composable
fun ReaderScreen(
    book: BookEntity,
    pages: List<BookPageEntity>,
    bookNotes: List<NoteEntryEntity>,
    aiState: AiPanelState,
    aiHistory: List<AiExchangeItem>,
    onBack: () -> Unit,
    onGoToPage: (Int) -> Unit,
    onCompleteRound: () -> Unit,
    onRunQuickAction: (AiQuickAction, Bitmap?) -> Unit,
    onAskAi: (String, Bitmap?) -> Unit,
    onExtractPdfText: (Int, Bitmap?) -> Unit,
    onSaveNote: (Long?, NoteEntryType, String, String) -> Unit,
    onDeleteNote: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val ext = MirqatTheme.extended
    var readerMainTab by remember { mutableIntStateOf(0) } // 0 = القراءة, 1 = الفوائد والملاحظات
    var pageViewMode by remember {
        mutableStateOf(
            if (book.sourceType == BookSourceType.PDF.name) PageViewMode.ORIGINAL else PageViewMode.TEXT
        )
    }
    var showAiPanel by remember { mutableStateOf(true) }
    var readerChromeVisible by remember { mutableStateOf(true) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var pdfPanOffset by remember { mutableStateOf(Offset.Zero) }
    var pdfFitMode by remember { mutableStateOf(PdfFitMode.WIDTH) }
    var textFontSizeSp by remember { mutableFloatStateOf(19f) }
    var textLineSpacing by remember { mutableFloatStateOf(1.65f) }
    var textPaperMode by remember { mutableStateOf(TextPaperMode.CARD) }
    var pdfBitmap by remember { mutableStateOf<Bitmap?>(null) }

    var dialogNoteType by remember { mutableStateOf<NoteEntryType?>(null) }
    var dialogPrefillContent by remember { mutableStateOf("") }
    var dialogTargetEncyclopedia by remember { mutableStateOf(false) }
    var showPageJumpDialog by remember { mutableStateOf(false) }
    var showBookSearchDialog by remember { mutableStateOf(false) }
    var showPageOverviewDialog by remember { mutableStateOf(false) }
    var bookSearchQuery by remember { mutableStateOf("") }
    var pageJumpInput by remember(book.currentPage) { mutableStateOf(book.currentPage.toString()) }

    // Load PDF page bitmap when viewing a PDF book
    LaunchedEffect(book.id, book.currentPage, book.localFilePath) {
        zoomScale = 1f
        pdfPanOffset = Offset.Zero
        if (book.sourceType == BookSourceType.PDF.name && !book.localFilePath.isNullOrBlank()) {
            pdfBitmap = PdfPageRendererHelper.renderPdfPage(
                filePath = book.localFilePath,
                pageIndexZeroBased = (book.currentPage - 1).coerceAtLeast(0)
            )
        } else {
            pdfBitmap = null
        }
    }

    // Index pages once so the overview, search and current-page lookup stay
    // efficient for large imported books.
    val pagesByNumber = remember(pages) { pages.associateBy { it.pageNumber } }
    val currentPageObj = pagesByNumber[book.currentPage]
    val currentPageText = currentPageObj?.textContent.orEmpty()
    val currentPagePin = bookNotes.firstOrNull {
        it.entryType == NoteEntryType.PIN.name && it.pageNumber == book.currentPage
    }
    val currentRoundEndPage = (book.currentRound * book.roundLength).coerceAtMost(book.totalPages)
    val canCompleteCurrentRound = book.completedRounds < book.totalRounds &&
        book.currentPage >= currentRoundEndPage

    Column(modifier = modifier.fillMaxSize()) {
        // Adaptive reader header: tap the page to reveal or hide reading controls.
        AnimatedVisibility(visible = readerChromeVisible) {
        Surface(
            color = ext.paperCard,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        OutlinedButton(
                            onClick = onBack,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("reader_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("المكتبة")
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = book.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = AmiriFontFamily),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "الجولة ${book.currentRound} من ${book.totalRounds} • صفحة ${book.currentPage} من ${book.totalPages}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.goldAccent
                            )
                        }
                    }

                    // Sub-tabs: القراءة vs الفوائد والملاحظات
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ext.paperElevated,
                        modifier = Modifier
                            .width(340.dp)
                            .border(1.dp, ext.paperBorder, RoundedCornerShape(12.dp))
                    ) {
                        TabRow(
                            selectedTabIndex = readerMainTab,
                            containerColor = ext.paperElevated
                        ) {
                            Tab(
                                selected = readerMainTab == 0,
                                onClick = { readerMainTab = 0 },
                                text = { Text("القراءة") },
                                modifier = Modifier.testTag("reader_tab_reading")
                            )
                            Tab(
                                selected = readerMainTab == 1,
                                onClick = { readerMainTab = 1 },
                                text = { Text("الفوائد والملاحظات (${bookNotes.size})") },
                                modifier = Modifier.testTag("reader_tab_notes")
                            )
                        }
                    }
                }
                HorizontalDivider(color = ext.paperBorder)
            }
        }
        }

        if (readerMainTab == 0) {
            // SPLIT VIEW: Right Half = Book Page | Left Half = AI Cognitive Assistant
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // RIGHT HALF (in RTL Row, first child sits on the Right!): Book Page
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .border(1.dp, ext.paperBorder, RoundedCornerShape(20.dp)),
                        shape = RoundedCornerShape(20.dp),
                        color = ext.paperCard
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            // Contextual page tools are shown only when reader controls are visible.
                            AnimatedVisibility(visible = readerChromeVisible) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(ext.paperElevated)
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                SingleChoiceSegmentedButtonRow {
                                    PageViewMode.entries.forEachIndexed { index, mode ->
                                        SegmentedButton(
                                            selected = pageViewMode == mode,
                                            onClick = { pageViewMode = mode },
                                            shape = SegmentedButtonDefaults.itemShape(
                                                index = index,
                                                count = PageViewMode.entries.size
                                            ),
                                            modifier = Modifier.testTag("reader_mode_${mode.name.lowercase()}")
                                        ) {
                                            Text(mode.labelAr, style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (pageViewMode == PageViewMode.ORIGINAL) {
                                        FilterChip(
                                            selected = pdfFitMode == PdfFitMode.WIDTH,
                                            onClick = {
                                                pdfFitMode = PdfFitMode.WIDTH
                                                zoomScale = 1f
                                                pdfPanOffset = Offset.Zero
                                            },
                                            label = { Text("العرض", style = MaterialTheme.typography.labelSmall) },
                                            modifier = Modifier.testTag("reader_pdf_fit_width")
                                        )
                                        FilterChip(
                                            selected = pdfFitMode == PdfFitMode.PAGE,
                                            onClick = {
                                                pdfFitMode = PdfFitMode.PAGE
                                                zoomScale = 1f
                                                pdfPanOffset = Offset.Zero
                                            },
                                            label = { Text("الصفحة", style = MaterialTheme.typography.labelSmall) },
                                            modifier = Modifier.testTag("reader_pdf_fit_page")
                                        )
                                        IconButton(onClick = {
                                            zoomScale = (zoomScale - 0.15f).coerceAtLeast(0.8f)
                                            if (zoomScale <= 1f) pdfPanOffset = Offset.Zero
                                        }) {
                                            Icon(Icons.Filled.ZoomOut, contentDescription = "تصغير")
                                        }
                                        Text("${(zoomScale * 100).toInt()}٪", style = MaterialTheme.typography.labelMedium)
                                        IconButton(onClick = {
                                            zoomScale = (zoomScale + 0.15f).coerceAtMost(4f)
                                        }) {
                                            Icon(Icons.Filled.ZoomIn, contentDescription = "تكبير")
                                        }
                                        TextButton(
                                            onClick = {
                                                zoomScale = 1f
                                                pdfPanOffset = Offset.Zero
                                                pdfFitMode = PdfFitMode.WIDTH
                                            }
                                        ) {
                                            Text("إعادة الضبط")
                                        }
                                    } else {
                                        IconButton(onClick = { textFontSizeSp = (textFontSizeSp - 2f).coerceAtLeast(14f) }) {
                                            Icon(Icons.Filled.FormatSize, contentDescription = "تصغير الخط", modifier = Modifier.size(18.dp))
                                        }
                                        Text("${textFontSizeSp.toInt()}", style = MaterialTheme.typography.labelMedium)
                                        IconButton(onClick = { textFontSizeSp = (textFontSizeSp + 2f).coerceAtMost(32f) }) {
                                            Icon(Icons.Filled.FormatSize, contentDescription = "تكبير الخط", modifier = Modifier.size(23.dp))
                                        }
                                        IconButton(onClick = { textLineSpacing = (textLineSpacing - 0.1f).coerceAtLeast(1.3f) }) {
                                            Text("أ−", style = MaterialTheme.typography.labelMedium)
                                        }
                                        IconButton(onClick = { textLineSpacing = (textLineSpacing + 0.1f).coerceAtMost(2.2f) }) {
                                            Text("أ+", style = MaterialTheme.typography.labelMedium)
                                        }
                                        FilterChip(
                                            selected = textPaperMode == TextPaperMode.CARD,
                                            onClick = { textPaperMode = TextPaperMode.CARD },
                                            label = { Text("ورقي", style = MaterialTheme.typography.labelSmall) }
                                        )
                                        FilterChip(
                                            selected = textPaperMode == TextPaperMode.SOFT,
                                            onClick = { textPaperMode = TextPaperMode.SOFT },
                                            label = { Text("هادئ", style = MaterialTheme.typography.labelSmall) }
                                        )
                                        FilterChip(
                                            selected = textPaperMode == TextPaperMode.DARK,
                                            onClick = { textPaperMode = TextPaperMode.DARK },
                                            label = { Text("داكن", style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            bookSearchQuery = ""
                                            showBookSearchDialog = true
                                        },
                                        modifier = Modifier.testTag("reader_book_search_button")
                                    ) {
                                        Icon(Icons.Filled.Search, contentDescription = "البحث في الكتاب")
                                    }
                                    IconButton(
                                        onClick = {
                                            if (currentPagePin != null) onDeleteNote(currentPagePin.id)
                                            else onSaveNote(
                                                book.id,
                                                NoteEntryType.PIN,
                                                "تثبيت عند صفحة ${book.currentPage}",
                                                currentPageText.take(180).ifBlank { "علامة مرجعية في صفحة ${book.currentPage}" }
                                            )
                                        },
                                        modifier = Modifier.testTag("reader_toolbar_pin_button")
                                    ) {
                                        Icon(
                                            if (currentPagePin != null) Icons.Filled.Bookmark else Icons.Filled.PushPin,
                                            contentDescription = if (currentPagePin != null) "إزالة تثبيت الصفحة" else "تثبيت الصفحة",
                                            tint = ext.goldAccent
                                        )
                                    }
                                }
                            }
                            }
                            if (readerChromeVisible) HorizontalDivider(color = ext.paperBorder)

                            // Content Area
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(18.dp)
                            ) {
                                if (pageViewMode == PageViewMode.ORIGINAL) {
                                    if (pdfBitmap != null) {
                                        val transformState = rememberTransformableState { zoomChange, panChange, _ ->
                                            val nextZoom = (zoomScale * zoomChange).coerceIn(0.8f, 4f)
                                            zoomScale = nextZoom
                                            pdfPanOffset = if (nextZoom <= 1f) Offset.Zero else pdfPanOffset + panChange
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .verticalScroll(rememberScrollState())
                                                .transformable(state = transformState),
                                            contentAlignment = Alignment.TopCenter
                                        ) {
                                            Image(
                                                bitmap = pdfBitmap!!.asImageBitmap(),
                                                contentDescription = "صفحة الكتاب الأصلية",
                                                contentScale = if (pdfFitMode == PdfFitMode.PAGE) ContentScale.Fit else ContentScale.FillWidth,
                                                modifier = (if (pdfFitMode == PdfFitMode.PAGE) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
                                                    .graphicsLayer(
                                                        scaleX = zoomScale,
                                                        scaleY = zoomScale,
                                                        translationX = pdfPanOffset.x,
                                                        translationY = pdfPanOffset.y
                                                    )
                                            )
                                        }
                                    } else {
                                        // Classical Manuscript Frame for built-in / TXT books
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .verticalScroll(rememberScrollState())
                                                .border(2.dp, ext.goldAccent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                                .background(ext.paperElevated, RoundedCornerShape(14.dp))
                                                .padding(24.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(
                                                    text = "— صفحة ${book.currentPage} —",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = ext.goldAccent
                                                )
                                                Spacer(modifier = Modifier.height(14.dp))
                                                Text(
                                                    text = currentPageText.ifBlank { "لا يوجد نص مسجل لهذه الصفحة." },
                                                    style = MaterialTheme.typography.bodyLarge.copy(
                                                        fontFamily = AmiriFontFamily,
                                                        fontSize = textFontSizeSp.sp,
                                                        lineHeight = (textFontSizeSp * textLineSpacing).coerceIn(24f, 70f).sp
                                                    ),
                                                    color = if (textPaperMode == TextPaperMode.DARK) MaterialTheme.colorScheme.onSurface else ext.readingInk,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    // Clean Text File Mode
                                    if (currentPageText.isBlank() && book.sourceType == BookSourceType.PDF.name) {
                                        Column(
                                            modifier = Modifier.fillMaxSize(),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = "هذه صفحة PDF مصوّرة ولم يُستخرج نصها بعد.",
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Button(
                                                onClick = { onExtractPdfText(book.currentPage, pdfBitmap) }
                                            ) {
                                                Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("استخراج النص بالمساعد الذكي")
                                            }
                                        }
                                    } else {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(
                                                    when (textPaperMode) {
                                                        TextPaperMode.CARD -> ext.paperCard
                                                        TextPaperMode.SOFT -> ext.paperElevated
                                                        TextPaperMode.DARK -> MaterialTheme.colorScheme.surface
                                                    }
                                                )
                                                .verticalScroll(rememberScrollState())
                                                .padding(18.dp)
                                        ) {
                                            Text(
                                                text = currentPageText.ifBlank { "صفحة فارغة" },
                                                style = MaterialTheme.typography.bodyLarge.copy(
                                                    fontFamily = AmiriFontFamily,
                                                    fontSize = textFontSizeSp.sp,
                                                    lineHeight = (textFontSizeSp * textLineSpacing).coerceIn(24f, 70f).sp
                                                ),
                                                color = if (textPaperMode == TextPaperMode.DARK) MaterialTheme.colorScheme.onSurface else ext.readingInk
                                            )
                                        }
                                    }
                                }

                                // Floating reader controls stay reachable without intercepting
                                // PDF scrolling, zoom gestures, or text selection.
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(ext.paperCard.copy(alpha = 0.94f))
                                        .border(1.dp, ext.paperBorder, RoundedCornerShape(24.dp)),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = { readerChromeVisible = !readerChromeVisible },
                                        modifier = Modifier.testTag("reader_toggle_chrome_button")
                                    ) {
                                        Icon(
                                            imageVector = if (readerChromeVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                            contentDescription = if (readerChromeVisible) "إخفاء أدوات القراءة" else "إظهار أدوات القراءة",
                                            tint = ext.goldAccent
                                        )
                                    }
                                    IconButton(
                                        onClick = { showAiPanel = !showAiPanel },
                                        modifier = Modifier.testTag("reader_floating_ai_button")
                                    ) {
                                        Icon(
                                            Icons.Filled.AutoAwesome,
                                            contentDescription = if (showAiPanel) "إخفاء المساعد" else "إظهار المساعد",
                                            tint = ext.goldAccent
                                        )
                                    }
                                }
                            }

                            // Compact page navigation appears with the adaptive controls.
                            AnimatedVisibility(visible = readerChromeVisible) {
                            Column {
                            HorizontalDivider(color = ext.paperBorder)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                OutlinedButton(
                                    onClick = { onGoToPage(book.currentPage - 1) },
                                    enabled = book.currentPage > 1,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("reader_prev_page_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("الصفحة السابقة")
                                }

                                TextButton(
                                    onClick = { showPageOverviewDialog = true },
                                    modifier = Modifier.testTag("reader_page_overview_button")
                                ) { Text("فهرس الصفحات") }

                                TextButton(
                                    onClick = {
                                        pageJumpInput = book.currentPage.toString()
                                        showPageJumpDialog = true
                                    },
                                    modifier = Modifier.testTag("reader_page_jump_button")
                                ) {
                                    Text(
                                        text = "صفحة ${book.currentPage} / ${book.totalPages}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Button(
                                    onClick = { onGoToPage(book.currentPage + 1) },
                                    enabled = book.currentPage < book.totalPages,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("reader_next_page_button")
                                ) {
                                    Text("الصفحة التالية")
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }
                            }
                            }
                        }
                    }

                    // LEFT HALF: Smart Cognitive Assistant
                    AnimatedVisibility(
                        visible = showAiPanel,
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight()
                    ) {
                        AiCognitivePanel(
                            book = book,
                            aiState = aiState,
                            aiHistory = aiHistory,
                            onRunQuickAction = { action -> onRunQuickAction(action, pdfBitmap) },
                            onAskQuestion = { q -> onAskAi(q, pdfBitmap) },
                            onSaveAsBookBenefit = { text ->
                                dialogNoteType = NoteEntryType.BENEFIT
                                dialogPrefillContent = text
                                dialogTargetEncyclopedia = false
                            },
                            onSaveAsGeneralRule = { text ->
                                dialogNoteType = NoteEntryType.RULE
                                dialogPrefillContent = text
                                dialogTargetEncyclopedia = true
                            }
                        )
                    }
                }

                // Round actions are hidden in immersive reading mode.
                AnimatedVisibility(visible = readerChromeVisible) {
                Surface(
                    color = ext.paperCard,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        HorizontalDivider(color = ext.paperBorder)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = onCompleteRound,
                                enabled = canCompleteCurrentRound,
                                colors = ButtonDefaults.buttonColors(containerColor = ext.success),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("reader_complete_round_button")
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    when {
                                        book.completedRounds >= book.totalRounds -> "اكتملت جميع الجولات"
                                        canCompleteCurrentRound -> "إتمام الجولة"
                                        else -> "أكمل صفحات الجولة"
                                    }
                                )
                            }

                            OutlinedButton(
                                onClick = { showAiPanel = !showAiPanel },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("reader_toggle_ai_button")
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (showAiPanel) "إخفاء المساعد الذكي" else "فتح المساعد الذكي")
                            }

                            OutlinedButton(
                                onClick = {
                                    if (currentPagePin != null) onDeleteNote(currentPagePin.id)
                                    else onSaveNote(
                                        book.id,
                                        NoteEntryType.PIN,
                                        "تثبيت عند صفحة ${book.currentPage}",
                                        currentPageText.take(180).ifBlank { "علامة مرجعية في صفحة ${book.currentPage}" }
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("reader_bottom_pin_button")
                            ) {
                                Icon(Icons.Filled.PushPin, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (currentPagePin != null) "إزالة التثبيت" else "التثبيت")
                            }

                            OutlinedButton(
                                onClick = {
                                    dialogNoteType = NoteEntryType.RULE
                                    dialogPrefillContent = ""
                                    dialogTargetEncyclopedia = false
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("reader_derive_rule_button")
                            ) {
                                Icon(Icons.Filled.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("استنباط قاعدة")
                            }

                            OutlinedButton(
                                onClick = {
                                    dialogNoteType = NoteEntryType.NOTE
                                    dialogPrefillContent = ""
                                    dialogTargetEncyclopedia = false
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("reader_add_note_button")
                            ) {
                                Icon(Icons.Filled.NoteAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("إضافة ملاحظة")
                            }
                        }
                    }
                }
                }
            }
        } else {
            // IN-BOOK "الفوائد والملاحظات" TAB
            BookNotesTabContent(
                book = book,
                notes = bookNotes,
                onAddNoteClick = {
                    dialogNoteType = NoteEntryType.BENEFIT
                    dialogPrefillContent = ""
                    dialogTargetEncyclopedia = false
                },
                onGoToPage = { page -> onGoToPage(page); readerMainTab = 0 },
                onDeleteNote = onDeleteNote,
                modifier = Modifier.weight(1f)
            )
        }
    }

    if (showPageOverviewDialog) {
        AlertDialog(
            onDismissRequest = { showPageOverviewDialog = false },
            title = { Text("فهرس صفحات «${book.title}»") },
            text = {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(440.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(count = book.totalPages.coerceAtLeast(1), key = { it + 1 }) { pageIndex ->
                        val pageNumber = pageIndex + 1
                        val pageText = pagesByNumber[pageNumber]?.textContent.orEmpty()
                        Surface(
                            modifier = Modifier.fillMaxWidth()
                                .clickable { onGoToPage(pageNumber); showPageOverviewDialog = false }
                                .testTag("reader_page_overview_item_${pageNumber}"),
                            color = if (pageNumber == book.currentPage) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Column(Modifier.padding(10.dp)) {
                                Text(
                                    "صفحة ${pageNumber}" + if (pageNumber == book.currentPage) " • الحالية" else "",
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    pageText.replace(Regex("\\s+"), " ").take(120)
                                        .ifBlank { "لا تتوفر معاينة نصية لهذه الصفحة." },
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPageOverviewDialog = false }) { Text("إغلاق") }
            }
        )
    }

    if (showPageJumpDialog) {
        AlertDialog(
            onDismissRequest = { showPageJumpDialog = false },
            title = { Text("الانتقال إلى صفحة") },
            text = {
                OutlinedTextField(
                    value = pageJumpInput,
                    onValueChange = { input ->
                        pageJumpInput = input.filter { it.isDigit() }.take(6)
                    },
                    label = { Text("رقم الصفحة (1–${book.totalPages})") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reader_page_jump_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val requestedPage = pageJumpInput.toIntOrNull()
                        if (requestedPage != null && book.totalPages > 0) {
                            onGoToPage(requestedPage.coerceIn(1, book.totalPages))
                            showPageJumpDialog = false
                        }
                    },
                    enabled = pageJumpInput.toIntOrNull() != null && book.totalPages > 0
                ) {
                    Text("انتقال")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPageJumpDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    if (showBookSearchDialog) {
        val normalizedQuery = bookSearchQuery.trim()
        val searchResults = remember(normalizedQuery, pages) {
            if (normalizedQuery.length < 2) emptyList()
            else pages.asSequence()
                .filter { it.textContent.contains(normalizedQuery, ignoreCase = true) }
                .sortedBy { it.pageNumber }
                .take(100)
                .toList()
        }
        AlertDialog(
            onDismissRequest = { showBookSearchDialog = false },
            title = { Text("البحث في الكتاب") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = bookSearchQuery,
                        onValueChange = { bookSearchQuery = it },
                        label = { Text("كلمة أو عبارة") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("reader_book_search_input")
                    )
                    when {
                        normalizedQuery.length < 2 -> Text("اكتب حرفين على الأقل للبحث في النصوص المستخرجة.")
                        searchResults.isEmpty() -> Text("لا توجد نتائج مطابقة في النص المتاح.")
                        else -> {
                            Text("النتائج: ${searchResults.size}${if (searchResults.size == 100) " (أول 100 نتيجة)" else ""}")
                            LazyColumn(
                                modifier = Modifier.height(300.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(searchResults, key = { it.pageNumber }) { result ->
                                    val snippet = result.textContent
                                        .replace(Regex("\\s+"), " ")
                                        .let { text ->
                                            val matchIndex = text.indexOf(normalizedQuery, ignoreCase = true)
                                            val start = (matchIndex - 55).coerceAtLeast(0)
                                            text.substring(start, (start + 150).coerceAtMost(text.length))
                                        }
                                    Surface(
                                        modifier = Modifier.fillMaxWidth()
                                            .clickable { onGoToPage(result.pageNumber); showBookSearchDialog = false }
                                            .testTag("reader_search_result_${result.pageNumber}"),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Column(Modifier.padding(10.dp)) {
                                            Text("صفحة ${result.pageNumber}", fontWeight = FontWeight.Bold)
                                            Text(snippet, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showBookSearchDialog = false }) { Text("إغلاق") } }
        )
    }
    dialogNoteType?.let { type ->
        AddBookNoteDialog(
            initialType = type,
            initialContent = dialogPrefillContent,
            defaultGeneral = dialogTargetEncyclopedia,
            pageNumber = book.currentPage,
            roundNumber = book.currentRound,
            onDismiss = { dialogNoteType = null },
            onSave = { chosenType, title, content, saveToGeneral ->
                onSaveNote(if (saveToGeneral) null else book.id, chosenType, title, content)
                dialogNoteType = null
            }
        )
    }
}

@Composable
private fun AiCognitivePanel(
    book: BookEntity,
    aiState: AiPanelState,
    aiHistory: List<AiExchangeItem>,
    onRunQuickAction: (AiQuickAction) -> Unit,
    onAskQuestion: (String) -> Unit,
    onSaveAsBookBenefit: (String) -> Unit,
    onSaveAsGeneralRule: (String) -> Unit
) {
    val ext = MirqatTheme.extended
    var customPrompt by remember { mutableStateOf("") }
    val roundStart = ((book.currentRound - 1) * book.roundLength) + 1
    val roundEnd = (roundStart + book.roundLength - 1).coerceAtMost(book.totalPages)

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .border(1.dp, ext.paperBorder, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        color = ext.paperCard
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ext.sidebarBackground)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = ext.sidebarActiveIndicator)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            "المساعد المعرفي الذكي",
                            style = MaterialTheme.typography.titleMedium,
                            color = ext.sidebarOnBackground
                        )
                        Text(
                            "مرتبط بالجولة ${book.currentRound} (ص $roundStart - $roundEnd)",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.sidebarMuted
                        )
                    }
                }
            }
            HorizontalDivider(color = ext.paperBorder)

            // Quick Action Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AiQuickAction.entries.forEach { action ->
                    OutlinedButton(
                        onClick = { onRunQuickAction(action) },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_quick_${action.name.lowercase()}")
                    ) {
                        Text(
                            text = action.labelAr,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Response Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
            ) {
                when (aiState) {
                    AiPanelState.Idle -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = ext.goldAccent,
                                modifier = Modifier.size(38.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "اختر أحد الأزرار السريعة أعلاه أو اكتب سؤالك حول هذه الجولة.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    AiPanelState.Loading -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("جارٍ التحليل والاستنباط...", style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    is AiPanelState.Error -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                        ) {
                            Text(
                                text = aiState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }

                    is AiPanelState.Success -> {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(aiHistory, key = { it.id }) { item ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = ext.paperElevated,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, ext.paperBorder, RoundedCornerShape(14.dp))
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(
                                            text = item.promptTitle,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = item.answerText,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = ext.readingInk
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = { onSaveAsBookBenefit(item.answerText) },
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("حفظ كفائدة", style = MaterialTheme.typography.labelSmall)
                                            }
                                            OutlinedButton(
                                                onClick = { onSaveAsGeneralRule(item.answerText) },
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Icon(Icons.Filled.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("حفظ بالموسوعة", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Free-form Question Input
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = customPrompt,
                    onValueChange = { customPrompt = it },
                    placeholder = { Text("اسأل المساعد عن هذه الجولة...") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_prompt_input")
                )
                IconButton(
                    onClick = {
                        val q = customPrompt.trim()
                        if (q.isNotEmpty()) {
                            onAskQuestion(q)
                            customPrompt = ""
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary)
                        .testTag("ai_send_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = "إرسال",
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun BookNotesTabContent(
    book: BookEntity,
    notes: List<NoteEntryEntity>,
    onAddNoteClick: () -> Unit,
    onGoToPage: (Int) -> Unit,
    onDeleteNote: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = MirqatTheme.extended
    var showBookmarksOnly by remember { mutableStateOf(false) }
    val visibleNotes = notes.filter {
        !showBookmarksOnly || it.entryType == NoteEntryType.PIN.name
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "الفوائد والملاحظات الخاصة بكتاب «${book.title}»",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = "جميع الفوائد والقواعد والتثبيتات موثقة برقم الصفحة والجولة",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = onAddNoteClick,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("book_notes_add_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("إضافة فائدة أو ملاحظة")
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !showBookmarksOnly,
                onClick = { showBookmarksOnly = false },
                label = { Text("الكل (${notes.size})") },
                modifier = Modifier.testTag("notes_filter_all")
            )
            FilterChip(
                selected = showBookmarksOnly,
                onClick = { showBookmarksOnly = true },
                label = { Text("الإشارات المرجعية (${notes.count { it.entryType == NoteEntryType.PIN.name }})") },
                modifier = Modifier.testTag("notes_filter_bookmarks")
            )
        }

        if (visibleNotes.isEmpty()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ext.paperBorder, RoundedCornerShape(18.dp)),
                shape = RoundedCornerShape(18.dp),
                color = ext.paperCard
            ) {
                Column(
                    modifier = Modifier.padding(36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Bookmark, contentDescription = null, tint = ext.goldAccent, modifier = Modifier.size(40.dp))
                    Text(
                        if (showBookmarksOnly) "لا توجد إشارات مرجعية لهذا الكتاب بعد" else "لم تضف فوائد لهذا الكتاب بعد",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        if (showBookmarksOnly) "يمكنك تثبيت أي صفحة أثناء القراءة لتظهر هنا." else "أثناء القراءة يمكنك الضغط على «استنباط قاعدة» أو «إضافة ملاحظة» أو الحفظ المباشر من المساعد الذكي.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(visibleNotes, key = { it.id }) { item ->
                    val type = runCatching { NoteEntryType.valueOf(item.entryType) }.getOrDefault(NoteEntryType.NOTE)
                    val icon = when (type) {
                        NoteEntryType.RULE -> Icons.Filled.Gavel
                        NoteEntryType.BENEFIT -> Icons.Filled.Lightbulb
                        NoteEntryType.NOTE -> Icons.Filled.NoteAlt
                        NoteEntryType.PIN -> Icons.Filled.PushPin
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ext.paperCard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, ext.paperBorder, RoundedCornerShape(16.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(modifier = Modifier.weight(1f)) {
                                Icon(icon, contentDescription = null, tint = ext.goldAccent, modifier = Modifier.padding(top = 2.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = "${type.labelAr} • ص ${item.pageNumber} • جولة ${item.roundNumber}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(item.content, style = MaterialTheme.typography.bodyMedium, color = ext.readingInk)
                                    TextButton(
                                        onClick = { onGoToPage(item.pageNumber) },
                                        modifier = Modifier.testTag("note_goto_page_${item.id}")
                                    ) {
                                        Text("الانتقال إلى الصفحة ${item.pageNumber}")
                                    }
                                }
                            }
                            IconButton(onClick = { onDeleteNote(item.id) }) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "حذف")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddBookNoteDialog(
    initialType: NoteEntryType,
    initialContent: String,
    defaultGeneral: Boolean,
    pageNumber: Int,
    roundNumber: Int,
    onDismiss: () -> Unit,
    onSave: (NoteEntryType, String, String, Boolean) -> Unit
) {
    var selectedType by remember { mutableStateOf(initialType) }
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf(initialContent) }
    var saveToGeneral by remember { mutableStateOf(defaultGeneral) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("حفظ في سجل ${if (saveToGeneral) "الموسوعة العامة" else "الكتاب"} (ص $pageNumber • جولة $roundNumber)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(NoteEntryType.BENEFIT, NoteEntryType.RULE, NoteEntryType.NOTE).forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            label = { Text(type.labelAr) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان مختصر") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("النص") },
                    minLines = 3,
                    maxLines = 7,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !saveToGeneral,
                        onClick = { saveToGeneral = false },
                        label = { Text("داخل هذا الكتاب") }
                    )
                    FilterChip(
                        selected = saveToGeneral,
                        onClick = { saveToGeneral = true },
                        label = { Text("الموسوعة العامة") }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedType, title, content, saveToGeneral) },
                enabled = content.isNotBlank()
            ) {
                Text("حفظ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}
