package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.prefs.ConnectionState
import com.example.data.prefs.GeminiModelTier
import com.example.data.prefs.UserSettings
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.MirqatTheme

@Composable
fun SettingsScreen(
    settings: UserSettings,
    totalBooks: Int,
    totalNotes: Int,
    onUpdateLearnerName: (String) -> Unit,
    onSaveApiKey: (String) -> Unit,
    onTestConnection: (String) -> Unit,
    onSelectModelTier: (GeminiModelTier) -> Unit,
    onSelectTheme: (AppThemeMode) -> Unit,
    onSelectRoundLength: (Int) -> Unit,
    onSelectDailyGoal: (Int) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = MirqatTheme.extended
    var nameDraft by remember(settings.learnerName) { mutableStateOf(settings.learnerName) }
    var apiKeyDraft by remember(settings.apiKey) { mutableStateOf(settings.apiKey) }
    var showApiKey by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text(
            text = "إعدادات الحساب والربط الذكي",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )

        // Row 1: Account & Connection Status | Prominent Active Model Switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Account & API Key Connection Card
            Surface(
                modifier = Modifier
                    .weight(1.2f)
                    .border(1.dp, ext.paperBorder, RoundedCornerShape(22.dp)),
                shape = RoundedCornerShape(22.dp),
                color = ext.paperCard
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("بياناتك الدراسية وحالة الربط", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "$totalBooks كتب في المكتبة • $totalNotes فوائد وقواعد محفوظة",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Connection Status Badge
                        val (statusBg, statusFg) = when (settings.connectionState) {
                            ConnectionState.READY -> ext.successContainer to ext.success
                            ConnectionState.TESTING -> ext.goldContainer to ext.goldAccent
                            ConnectionState.UNCONFIGURED -> ext.warningContainer to ext.warning
                            ConnectionState.ERROR -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.error
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = statusBg,
                            modifier = Modifier.testTag("settings_connection_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = when (settings.connectionState) {
                                        ConnectionState.READY -> Icons.Filled.CloudDone
                                        ConnectionState.ERROR -> Icons.Filled.ErrorOutline
                                        else -> Icons.Filled.Key
                                    },
                                    contentDescription = null,
                                    tint = statusFg,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = settings.connectionState.labelAr,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = statusFg,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = nameDraft,
                            onValueChange = { nameDraft = it },
                            label = { Text("اسم طالب العلم (للتحية اليومية)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = { onUpdateLearnerName(nameDraft) },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("حفظ الاسم")
                        }
                    }

                    // API Key field with show/hide + 1-click connection test
                    OutlinedTextField(
                        value = apiKeyDraft,
                        onValueChange = { apiKeyDraft = it },
                        label = { Text("مفتاح الربط (Gemini API Key)") },
                        placeholder = { Text("أدخل مفتاح AIza... لتفعيل المساعد الذكي") },
                        singleLine = true,
                        visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(
                                onClick = { showApiKey = !showApiKey },
                                modifier = Modifier.testTag("settings_toggle_key_visibility")
                            ) {
                                Icon(
                                    imageVector = if (showApiKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (showApiKey) "إخفاء المفتاح" else "إظهار المفتاح"
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_api_key_input")
                    )

                    Text(
                        text = settings.connectionMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onSaveApiKey(apiKeyDraft) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("حفظ المفتاح")
                        }
                        Button(
                            onClick = { onTestConnection(apiKeyDraft) },
                            enabled = settings.connectionState != ConnectionState.TESTING,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("settings_test_connection_button")
                        ) {
                            if (settings.connectionState == ConnectionState.TESTING) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text("اختبار الاتصال بنقرة واحدة")
                        }
                    }
                }
            }

            // Prominent Active Model Switcher with Large Icon
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .border(1.dp, ext.paperBorder, RoundedCornerShape(22.dp)),
                shape = RoundedCornerShape(22.dp),
                color = ext.paperCard
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(ext.goldContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when (settings.modelTier) {
                                    GeminiModelTier.FAST -> Icons.Filled.Bolt
                                    GeminiModelTier.ANALYTICAL -> Icons.Filled.Psychology
                                    GeminiModelTier.LITE -> Icons.Filled.Speed
                                },
                                contentDescription = "النموذج النشط",
                                tint = ext.goldAccent,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "النموذج النشط: ${settings.modelTier.titleAr}",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = settings.modelTier.modelId,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Text(
                        text = "بدّل سريعاً بين النماذج المتاحة حسب حاجة الجلسة:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        GeminiModelTier.entries.forEach { tier ->
                            val selected = tier == settings.modelTier
                            val tierIcon = when (tier) {
                                GeminiModelTier.FAST -> Icons.Filled.Bolt
                                GeminiModelTier.ANALYTICAL -> Icons.Filled.Psychology
                                GeminiModelTier.LITE -> Icons.Filled.Speed
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else ext.paperElevated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        1.5.dp,
                                        if (selected) MaterialTheme.colorScheme.primary else ext.paperBorder,
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable { onSelectModelTier(tier) }
                                    .testTag("settings_model_${tier.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(
                                            tierIcon,
                                            contentDescription = null,
                                            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = "النموذج ${tier.titleAr}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = tier.subtitleAr,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    if (selected) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = "محدد", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Row 2: Appearance & Round Settings | Backup & Restore
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Theme, Default Round Length, Daily Goal
            Surface(
                modifier = Modifier
                    .weight(1.2f)
                    .border(1.dp, ext.paperBorder, RoundedCornerShape(22.dp)),
                shape = RoundedCornerShape(22.dp),
                color = ext.paperCard
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text("المظهر وإعدادات الجولات", style = MaterialTheme.typography.titleLarge)

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("سمة الواجهة", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AppThemeMode.entries.forEach { mode ->
                                val selected = mode == settings.themeMode
                                val icon = when (mode) {
                                    AppThemeMode.WARM_PAPER -> Icons.Filled.MenuBook
                                    AppThemeMode.DAYLIGHT -> Icons.Filled.LightMode
                                    AppThemeMode.NIGHT -> Icons.Filled.DarkMode
                                }
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectTheme(mode) },
                                    leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    label = { Text(mode.labelAr) },
                                    modifier = Modifier.testTag("settings_theme_${mode.name.lowercase()}")
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("طول الجولة الافتراضي (صفحات)", style = MaterialTheme.typography.labelLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(4, 8, 12, 16).forEach { len ->
                                    FilterChip(
                                        selected = settings.defaultRoundLength == len,
                                        onClick = { onSelectRoundLength(len) },
                                        label = { Text("$len ص") }
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("الورد اليومي المستهدف", style = MaterialTheme.typography.labelLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(8, 16, 24, 32).forEach { goal ->
                                    FilterChip(
                                        selected = settings.dailyPageGoal == goal,
                                        onClick = { onSelectDailyGoal(goal) },
                                        label = { Text("$goal ص") }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Backup & Restore JSON
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .border(1.dp, ext.paperBorder, RoundedCornerShape(22.dp)),
                shape = RoundedCornerShape(22.dp),
                color = ext.paperCard
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("النسخ الاحتياطي والاستعادة", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "احتفظ بنسخة احتياطية كاملة بصيغة JSON تضم الكتب والمجلدات والفوائد والقواعد والاختبارات وسجل الإنجاز على جهازك.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = onExportBackup,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_export_backup_button"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 14.dp)
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("تصدير نسخة احتياطية (JSON)")
                    }

                    OutlinedButton(
                        onClick = onImportBackup,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_import_backup_button"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 14.dp)
                    ) {
                        Icon(Icons.Filled.Upload, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("استيراد نسخة احتياطية (JSON)")
                    }
                }
            }
        }
    }
}
