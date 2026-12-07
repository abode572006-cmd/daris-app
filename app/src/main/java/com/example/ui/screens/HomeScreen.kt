package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.BookEntity
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.MirqatTheme
import com.example.ui.viewmodel.MirqatDashboardStats

@Composable
fun HomeScreen(
    stats: MirqatDashboardStats,
    activeBook: BookEntity?,
    onContinueReading: (Long) -> Unit,
    onOpenDueReviews: () -> Unit,
    onImportBook: () -> Unit,
    onOpenLibrary: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = MirqatTheme.extended
    val pct = ((stats.todayPagesRead.toFloat() / stats.dailyGoalPages.coerceAtLeast(1)) * 100).toInt().coerceIn(0, 100)
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("الشاشة الرئيسية", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.Top) {
            // In RTL the first column is displayed on the right.
            Column(Modifier.weight(1.12f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Surface(Modifier.fillMaxWidth().border(1.dp, ext.paperBorder, RoundedCornerShape(20.dp)), shape = RoundedCornerShape(20.dp), color = ext.sidebarBackground, contentColor = ext.sidebarOnBackground) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.MenuBook, null, tint = ext.sidebarActiveIndicator)
                            Text("وردك اليومي من القراءة", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text("قراءة ${stats.todayPagesRead} صفحة", style = MaterialTheme.typography.titleMedium)
                                Text("من أصل ${stats.dailyGoalPages} صفحة", style = MaterialTheme.typography.bodySmall, color = ext.sidebarMuted)
                            }
                            Box(Modifier.size(82.dp).border(7.dp, ext.success, CircleShape).padding(4.dp), contentAlignment = Alignment.Center) {
                                Text("$pct٪", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            }
                        }
                        LinearProgressIndicator(progress = { pct / 100f }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape), color = ext.success, trackColor = ext.sidebarSurface)
                        Surface(shape = RoundedCornerShape(14.dp), color = ext.sidebarSurface) {
                            Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Text("الكتاب الجاري", style = MaterialTheme.typography.labelMedium, color = ext.sidebarActiveIndicator)
                                if (activeBook != null) {
                                    Text(activeBook.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text("الجولة ${activeBook.currentRound} من ${activeBook.totalRounds} • ص ${activeBook.currentPage} من ${activeBook.totalPages}", style = MaterialTheme.typography.bodySmall, color = ext.sidebarMuted)
                                    Button(onClick = { onContinueReading(activeBook.id) }, modifier = Modifier.fillMaxWidth().testTag("home_continue_reading_button"), colors = ButtonDefaults.buttonColors(containerColor = ext.sidebarActiveIndicator, contentColor = ext.sidebarBackground)) { Text("متابعة القراءة") }
                                } else {
                                    Text("لم تختر كتاباً بعد", style = MaterialTheme.typography.bodyMedium)
                                    Button(onClick = onOpenLibrary, modifier = Modifier.fillMaxWidth()) { Text("افتح المكتبة") }
                                }
                            }
                        }
                        Text("${stats.streakDays} أيام متتالية 🔥", style = MaterialTheme.typography.labelLarge, color = ext.sidebarActiveIndicator)
                    }
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                PanelCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.School, null, tint = ext.goldAccent)
                        Text("مسيرتك هذا الأسبوع", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                    Text("الاستمرار اليومي يصنع الملكة العلمية", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        stats.weeklyDays.forEach { day ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(Modifier.size(36.dp).clip(CircleShape).background(when { day.completed -> ext.success; day.isToday -> MaterialTheme.colorScheme.primaryContainer; else -> MaterialTheme.colorScheme.surfaceVariant }), contentAlignment = Alignment.Center) {
                                    if (day.completed) Icon(Icons.Filled.Check, "منجز", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                                    else Text("${day.pagesRead}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(if (day.isToday) "اليوم" else day.dayShortAr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                PanelCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.AutoAwesome, null, tint = ext.goldAccent)
                        Text("حكمة اليوم لطالب العلم", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                    Text("«${stats.quoteOfTheDay.text}»", style = MaterialTheme.typography.titleMedium.copy(fontFamily = AmiriFontFamily, fontWeight = FontWeight.Bold), color = ext.readingInk)
                    Text("— ${stats.quoteOfTheDay.author}", style = MaterialTheme.typography.labelMedium, color = ext.goldAccent)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                PanelCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Quiz, null, tint = ext.goldAccent)
                        Text("مراجعات التكرار المتباعد", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                    Text(if (stats.dueReviewsCount > 0) "لديك ${stats.dueReviewsCount} بطاقات مستحقة للمراجعة" else "أتممت مراجعات اليوم المستحقة", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(onClick = onOpenDueReviews, modifier = Modifier.fillMaxWidth().testTag("home_open_reviews_button")) { Text("مراجعة الآن") }
                }
                PanelCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.EmojiEvents, null, tint = ext.goldAccent)
                        Text("إنجازاتك المعرفية", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                    stats.achievements.take(3).forEach { badge ->
                        Surface(shape = RoundedCornerShape(12.dp), color = if (badge.unlocked) ext.successContainer else ext.paperElevated, modifier = Modifier.fillMaxWidth().border(1.dp, ext.paperBorder, RoundedCornerShape(12.dp))) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(if (badge.unlocked) Icons.Filled.Star else Icons.Filled.Whatshot, null, tint = if (badge.unlocked) ext.success else ext.goldAccent)
                                Column(Modifier.weight(1f)) {
                                    Text(badge.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(badge.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(badge.progressLabel, style = MaterialTheme.typography.labelSmall, color = ext.goldAccent)
                            }
                        }
                    }
                }
                OutlinedButton(onClick = onImportBook, modifier = Modifier.fillMaxWidth().testTag("home_add_book_button")) {
                    Icon(Icons.Filled.Add, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("إضافة كتاب / ملف")
                }
            }
        }
    }
}

@Composable
private fun PanelCard(content: @Composable ColumnScope.() -> Unit) {
    val ext = MirqatTheme.extended
    Surface(Modifier.fillMaxWidth().border(1.dp, ext.paperBorder, RoundedCornerShape(18.dp)), shape = RoundedCornerShape(18.dp), color = ext.paperCard) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(11.dp), content = content)
    }
}
