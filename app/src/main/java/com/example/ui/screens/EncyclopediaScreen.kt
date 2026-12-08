package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.files.BackupJsonManager
import com.example.data.local.NoteEntryEntity
import com.example.data.local.NoteEntryType
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.MirqatTheme

@Composable
fun EncyclopediaScreen(
    entries: List<NoteEntryEntity>,
    onAddEntry: (NoteEntryType, String, String) -> Unit,
    onDeleteEntry: (Long) -> Unit,
    onUpdateEntry: (NoteEntryEntity) -> Unit,
    onExportFile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = MirqatTheme.extended
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf<NoteEntryType?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<NoteEntryEntity?>(null) }

    val visibleEntries = remember(entries, searchQuery, selectedFilter) {
        entries.filter { entry ->
            val matchesType = selectedFilter == null || entry.entryType == selectedFilter?.name
            val matchesSearch = searchQuery.isBlank() ||
                entry.title.contains(searchQuery, ignoreCase = true) ||
                entry.content.contains(searchQuery, ignoreCase = true)
            matchesType && matchesSearch
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header + Search + Export
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "الموسوعة والقواعد العامة",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "مساحة مستقلة لتجميع الضوابط والقواعد والفوائد غير المقيدة بكتاب معين",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedButton(
                onClick = {
                    val text = BackupJsonManager.exportEncyclopediaMarkdown(visibleEntries)
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        action = Intent.ACTION_SEND
                        putExtra(Intent.EXTRA_TEXT, text)
                        type = "text/plain"
                    }
                    context.startActivity(Intent.createChooser(sendIntent, "مشاركة الموسوعة"))
                },
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("مشاركة")
            }

            OutlinedButton(
                onClick = onExportFile,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("encyclopedia_export_button")
            ) {
                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("تصدير منظم")
            }

            Button(
                onClick = { editingEntry = null; showAddDialog = true },
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                modifier = Modifier.testTag("encyclopedia_add_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("إضافة بطاقة عامة")
            }
        }

        // Filter Chips + Search Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selectedFilter == null,
                    onClick = { selectedFilter = null },
                    label = { Text("الكل (${entries.size})") }
                )
                listOf(NoteEntryType.RULE, NoteEntryType.BENEFIT, NoteEntryType.NOTE).forEach { type ->
                    val count = entries.count { it.entryType == type.name }
                    FilterChip(
                        selected = selectedFilter == type,
                        onClick = { selectedFilter = type },
                        label = { Text("${type.generalLabelAr} ($count)") },
                        modifier = Modifier.testTag("encyclopedia_filter_${type.name.lowercase()}")
                    )
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("بحث سريع في القواعد والفوائد...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("encyclopedia_search_input")
            )
        }

        if (visibleEntries.isEmpty()) {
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
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Filled.Bookmark,
                        contentDescription = null,
                        tint = ext.goldAccent,
                        modifier = Modifier.size(44.dp)
                    )
                    Text("لا توجد بطاقات مطابقة في الموسوعة", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "أضف قاعدة كلية أو فائدة عامة لتحتفظ بها في موسوعتك المنظمة.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 320.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(visibleEntries, key = { it.id }) { entry ->
                    EncyclopediaCard(
                        entry = entry,
                        onDelete = { onDeleteEntry(entry.id) },
                        onEdit = { editingEntry = entry; showAddDialog = true }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddGeneralEntryDialog(
            initialEntry = editingEntry,
            onDismiss = { showAddDialog = false; editingEntry = null },
            onSave = { type, title, content ->
                val current = editingEntry
                if (current == null) {
                    onAddEntry(type, title, content)
                } else {
                    onUpdateEntry(current.copy(entryType = type.name, title = title, content = content))
                }
                showAddDialog = false
                editingEntry = null
            }
        )
    }
}

@Composable
private fun EncyclopediaCard(
    entry: NoteEntryEntity,
    onDelete: () -> Unit,
    onEdit: () -> Unit
) {
    val ext = MirqatTheme.extended
    val type = runCatching { NoteEntryType.valueOf(entry.entryType) }.getOrDefault(NoteEntryType.BENEFIT)
    val (badgeBg, badgeFg, icon) = when (type) {
        NoteEntryType.RULE -> Triple(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary, Icons.Filled.Gavel)
        NoteEntryType.BENEFIT -> Triple(ext.goldContainer, ext.goldAccent, Icons.Filled.Lightbulb)
        NoteEntryType.NOTE -> Triple(MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.tertiary, Icons.Filled.NoteAlt)
        NoteEntryType.PIN -> Triple(ext.successContainer, ext.success, Icons.Filled.Bookmark)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ext.paperCard,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ext.paperBorder, RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(badgeBg)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Icon(icon, contentDescription = null, tint = badgeFg, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = type.labelAr,
                        style = MaterialTheme.typography.labelMedium,
                        color = badgeFg,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "تعديل البطاقة",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "حذف البطاقة",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = entry.title,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = AmiriFontFamily),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = entry.content,
                style = MaterialTheme.typography.bodyMedium,
                color = ext.readingInk
            )
        }
    }
}

@Composable
private fun AddGeneralEntryDialog(
    initialEntry: NoteEntryEntity?,
    onDismiss: () -> Unit,
    onSave: (NoteEntryType, String, String) -> Unit
) {
    var selectedType by remember(initialEntry) {
        mutableStateOf(runCatching { NoteEntryType.valueOf(initialEntry?.entryType.orEmpty()) }.getOrDefault(NoteEntryType.RULE))
    }
    var title by remember(initialEntry) { mutableStateOf(initialEntry?.title.orEmpty()) }
    var content by remember(initialEntry) { mutableStateOf(initialEntry?.content.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialEntry == null) "إضافة إلى الموسوعة العامة" else "تعديل بطاقة الموسوعة") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(NoteEntryType.RULE, NoteEntryType.BENEFIT, NoteEntryType.NOTE).forEach { type ->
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
                    label = { Text("العنوان") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("نص القاعدة أو الفائدة") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedType, title, content) },
                enabled = content.isNotBlank()
            ) {
                Text(if (initialEntry == null) "حفظ" else "حفظ التعديلات")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}
