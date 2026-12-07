package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TextSnippet
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.data.local.BookSourceType
import com.example.data.local.FolderEntity
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.MirqatTheme

@Composable
fun LibraryScreen(
    books: List<BookEntity>,
    folders: List<FolderEntity>,
    onOpenBook: (Long) -> Unit,
    onImportBook: (Long?) -> Unit,
    onCreateFolder: (String, String) -> Unit,
    onMoveFolder: (Long, Boolean) -> Unit,
    onDeleteFolder: (Long) -> Unit,
    onAssignBookToFolder: (Long, Long?) -> Unit,
    onDeleteBook: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = MirqatTheme.extended
    var selectedTabIndex by remember { mutableIntStateOf(0) } // 0 = الكل, 1 = مجلداتي وترتيبي
    var searchQuery by remember { mutableStateOf("") }
    var showCreateFolderDialog by remember { mutableStateOf(false) }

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
        // Top Action Bar: Import Book + Instant Search
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Button(
                onClick = { onImportBook(null) },
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                modifier = Modifier.testTag("library_add_book_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("إضافة كتاب / ملف")
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("ابحث في مكتبتك بالعنوان أو المؤلف...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("library_search_input")
            )

            if (selectedTabIndex == 1) {
                OutlinedButton(
                    onClick = { showCreateFolderDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    modifier = Modifier.testTag("library_new_folder_button")
                ) {
                    Icon(Icons.Filled.CreateNewFolder, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("مجلد جديد")
                }
            }
        }

        // Two Main Tabs Only: الكل | مجلداتي وترتيبي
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
                    modifier = Modifier.testTag("library_tab_all")
                )
                Tab(
                    selected = selectedTabIndex == 1,
                    onClick = { selectedTabIndex = 1 },
                    text = { Text("مجلداتي وترتيبي (${folders.size})") },
                    modifier = Modifier.testTag("library_tab_folders")
                )
            }
        }

        if (selectedTabIndex == 0) {
            // All books uncategorized grid
            if (filteredBooks.isEmpty()) {
                EmptyLibraryPlaceholder(
                    title = "لا توجد كتب مطابقة",
                    subtitle = "أضف كتاباً بصيغة PDF أو TXT من الزر أعلاه لتبدأ جولتك الأولى.",
                    onAddClick = { onImportBook(null) }
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 310.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredBooks, key = { it.id }) { book ->
                        LibraryBookCard(
                            book = book,
                            folders = folders,
                            onContinueReading = { onOpenBook(book.id) },
                            onAssignFolder = { folderId -> onAssignBookToFolder(book.id, folderId) },
                            onDeleteBook = { onDeleteBook(book.id) }
                        )
                    }
                }
            }
        } else {
            // My Folders & Custom Order
            val filteredFolders = remember(folders, filteredBooks, searchQuery) {
                if (searchQuery.isBlank()) folders
                else folders.filter { f ->
                    f.name.contains(searchQuery, ignoreCase = true) ||
                        filteredBooks.any { it.folderId == f.id }
                }
            }
            val unfiledBooks = filteredBooks.filter { it.folderId == null }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(filteredFolders, key = { _, f -> f.id }) { idx, folder ->
                    val folderBooks = filteredBooks.filter { it.folderId == folder.id }
                    FolderContainerCard(
                        folder = folder,
                        booksInFolder = folderBooks,
                        canMoveUp = idx > 0,
                        canMoveDown = idx < filteredFolders.lastIndex,
                        onMoveUp = { onMoveFolder(folder.id, true) },
                        onMoveDown = { onMoveFolder(folder.id, false) },
                        onDeleteFolder = { onDeleteFolder(folder.id) },
                        onImportIntoFolder = { onImportBook(folder.id) },
                        onOpenBook = onOpenBook
                    )
                }

                if (unfiledBooks.isNotEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = ext.paperCard,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ext.paperBorder, RoundedCornerShape(18.dp))
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Text(
                                    text = "كتب خارج المجلدات (${unfiledBooks.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                unfiledBooks.forEach { b ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${b.title} • الجولة ${b.currentRound}/${b.totalRounds}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(onClick = { onOpenBook(b.id) }) {
                                            Text("فتح الكتاب")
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

    if (showCreateFolderDialog) {
        CreateFolderDialog(
            onDismiss = { showCreateFolderDialog = false },
            onCreate = { name, desc ->
                onCreateFolder(name, desc)
                showCreateFolderDialog = false
            }
        )
    }
}

@Composable
private fun LibraryBookCard(
    book: BookEntity,
    folders: List<FolderEntity>,
    onContinueReading: () -> Unit,
    onAssignFolder: (Long?) -> Unit,
    onDeleteBook: () -> Unit
) {
    val ext = MirqatTheme.extended
    var showFolderMenu by remember { mutableStateOf(false) }
    val pct = (book.progressFraction * 100).toInt()
    val sourceIcon = when (book.sourceType) {
        BookSourceType.PDF.name -> Icons.Filled.PictureAsPdf
        BookSourceType.TXT.name -> Icons.Filled.TextSnippet
        else -> Icons.Filled.MenuBook
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ext.paperCard,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ext.paperBorder, RoundedCornerShape(20.dp))
            .testTag("library_book_card_${book.id}")
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .width(76.dp)
                            .height(112.dp)
                            .clip(RoundedCornerShape(topStart = 5.dp, bottomStart = 5.dp, topEnd = 12.dp, bottomEnd = 12.dp))
                            .background(ext.goldContainer)
                            .border(1.dp, ext.goldAccent.copy(alpha = 0.55f), RoundedCornerShape(topStart = 5.dp, bottomStart = 5.dp, topEnd = 12.dp, bottomEnd = 12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth().weight(1f).border(1.dp, ext.goldAccent.copy(alpha = 0.45f), RoundedCornerShape(5.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = sourceIcon,
                                    contentDescription = null,
                                    tint = ext.goldAccent,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(5.dp))
                            Box(Modifier.fillMaxWidth().height(2.dp).background(ext.goldAccent.copy(alpha = 0.55f)))
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = book.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = AmiriFontFamily),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = book.author,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }

                Row {
                    Box {
                        IconButton(onClick = { showFolderMenu = true }) {
                            Icon(
                                imageVector = Icons.Filled.DriveFileMove,
                                contentDescription = "نقل إلى مجلد",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        DropdownMenu(
                            expanded = showFolderMenu,
                            onDismissRequest = { showFolderMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("بدون مجلد") },
                                onClick = {
                                    onAssignFolder(null)
                                    showFolderMenu = false
                                }
                            )
                            folders.forEach { folder ->
                                DropdownMenuItem(
                                    text = { Text(folder.name) },
                                    onClick = {
                                        onAssignFolder(folder.id)
                                        showFolderMenu = false
                                    }
                                )
                            }
                        }
                    }
                    if (book.sourceType != BookSourceType.BUILTIN.name) {
                        IconButton(onClick = onDeleteBook) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "حذف الكتاب",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "الجولات: ${book.completedRounds} / ${book.totalRounds} (${book.roundLength} ص/جولة)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "$pct٪",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { book.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round
            )

            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onContinueReading,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("library_continue_book_${book.id}"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("متابعة القراءة (ص ${book.currentPage})")
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun FolderContainerCard(
    folder: FolderEntity,
    booksInFolder: List<BookEntity>,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDeleteFolder: () -> Unit,
    onImportIntoFolder: () -> Unit,
    onOpenBook: (Long) -> Unit
) {
    val ext = MirqatTheme.extended
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ext.paperCard,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ext.paperBorder, RoundedCornerShape(20.dp))
            .testTag("folder_card_${folder.id}")
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ext.goldContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Folder,
                            contentDescription = null,
                            tint = ext.goldAccent
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = folder.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (folder.description.isNotBlank()) {
                            Text(
                                text = folder.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = onImportIntoFolder,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("استيراد هنا", style = MaterialTheme.typography.labelMedium)
                    }
                    IconButton(onClick = onMoveUp, enabled = canMoveUp) {
                        Icon(Icons.Filled.ArrowUpward, contentDescription = "تحريك لأعلى")
                    }
                    IconButton(onClick = onMoveDown, enabled = canMoveDown) {
                        Icon(Icons.Filled.ArrowDownward, contentDescription = "تحريك لأسفل")
                    }
                    IconButton(onClick = onDeleteFolder) {
                        Icon(
                            Icons.Filled.DeleteOutline,
                            contentDescription = "حذف المجلد",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (booksInFolder.isEmpty()) {
                Text(
                    text = "لا توجد كتب داخل هذا المجلد بعد. يمكنك نقل أي كتاب إليه من تبويب «الكل».",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    booksInFolder.forEach { book ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ext.paperElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ext.paperBorder, RoundedCornerShape(12.dp))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = book.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "صفحة ${book.currentPage} من ${book.totalPages} • الجولة ${book.currentRound}/${book.totalRounds}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(
                                    onClick = { onOpenBook(book.id) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Text("دخول الكتاب")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateFolderDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إنشاء مجلد جديد") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم المجلد (مثل: متون الفقه)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("وصف مختصر (اختياري)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name, description) },
                enabled = name.isNotBlank()
            ) {
                Text("إنشاء")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}

@Composable
private fun EmptyLibraryPlaceholder(
    title: String,
    subtitle: String,
    onAddClick: () -> Unit
) {
    val ext = MirqatTheme.extended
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
            Icon(
                imageVector = Icons.Filled.MenuBook,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp)
            )
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Button(onClick = onAddClick) {
                Text("إضافة كتاب / ملف")
            }
        }
    }
}
