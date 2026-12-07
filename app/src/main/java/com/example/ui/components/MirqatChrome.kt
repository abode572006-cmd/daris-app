package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.prefs.ConnectionState
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.MirqatTheme
import com.example.ui.viewmodel.MainNavTab

@Composable
fun MirqatSidebar(
    activeTab: MainNavTab,
    dueReviewsCount: Int,
    connectionState: ConnectionState,
    onSelectTab: (MainNavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = MirqatTheme.extended
    Surface(
        modifier = modifier
            .width(216.dp)
            .fillMaxHeight(),
        color = ext.sidebarBackground,
        contentColor = ext.sidebarOnBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 14.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                // Brand Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_mirqat_logo_1796670573516),
                        contentDescription = "شعار مِرقاة",
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "مِرقاة",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = AmiriFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = ext.sidebarOnBackground
                        )
                        Text(
                            text = "محراب المطالعة",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.sidebarMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                HorizontalDivider(color = ext.sidebarSurface, thickness = 1.dp)
                Spacer(modifier = Modifier.height(14.dp))

                MainNavTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    val (selectedIcon, unselectedIcon) = tabIcons(tab)
                    SidebarNavItem(
                        title = tab.titleAr,
                        icon = if (selected) selectedIcon else unselectedIcon,
                        selected = selected,
                        badgeCount = if (tab == MainNavTab.QUIZZES && dueReviewsCount > 0) dueReviewsCount else 0,
                        testTag = "sidebar_tab_${tab.name.lowercase()}",
                        onClick = { onSelectTab(tab) }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }

            // Bottom subtle AI status pill
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ext.sidebarSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectTab(MainNavTab.SETTINGS) }
                    .testTag("sidebar_connection_status")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val dotColor = when (connectionState) {
                        ConnectionState.READY -> ext.success
                        ConnectionState.TESTING -> ext.goldAccent
                        ConnectionState.UNCONFIGURED -> ext.warning
                        ConnectionState.ERROR -> MaterialTheme.colorScheme.error
                    }
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "المساعد الذكي",
                            style = MaterialTheme.typography.labelMedium,
                            color = ext.sidebarOnBackground
                        )
                        Text(
                            text = connectionState.labelAr,
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.sidebarMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SidebarNavItem(
    title: String,
    icon: ImageVector,
    selected: Boolean,
    badgeCount: Int,
    testTag: String,
    onClick: () -> Unit
) {
    val ext = MirqatTheme.extended
    val bgColor = if (selected) ext.sidebarSurface else ext.sidebarBackground
    val contentColor = if (selected) ext.sidebarActiveIndicator else ext.sidebarMuted
    val textColor = if (selected) ext.sidebarOnBackground else ext.sidebarMuted

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .then(
                if (selected) Modifier.border(
                    width = 1.dp,
                    color = ext.sidebarActiveIndicator.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(14.dp)
                ) else Modifier
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = contentColor,
            modifier = Modifier.size(21.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = textColor,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(ext.sidebarActiveIndicator)
                    .padding(horizontal = 7.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = badgeCount.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.sidebarBackground,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private fun tabIcons(tab: MainNavTab): Pair<ImageVector, ImageVector> = when (tab) {
    MainNavTab.HOME -> Icons.Filled.Home to Icons.Outlined.Home
    MainNavTab.LIBRARY -> Icons.Filled.AutoStories to Icons.Outlined.AutoStories
    MainNavTab.ENCYCLOPEDIA -> Icons.Filled.Bookmark to Icons.Outlined.BookmarkBorder
    MainNavTab.QUIZZES -> Icons.Filled.Quiz to Icons.Outlined.Quiz
    MainNavTab.SETTINGS -> Icons.Filled.Settings to Icons.Outlined.Settings
}

@Composable
fun MirqatTopBar(
    greeting: String,
    streakDays: Int,
    totalPoints: Int,
    focusSecondsRemaining: Int,
    isFocusRunning: Boolean,
    onToggleFocus: () -> Unit,
    onResetFocus: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = MirqatTheme.extended
    val mins = focusSecondsRemaining / 60
    val secs = focusSecondsRemaining % 60
    val formattedTimer = String.format("%02d:%02d", mins, secs)

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = ext.paperCard,
        tonalElevation = 1.dp
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Daily Greeting
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "بيئة مطالعة واستنباط منضبطة بالجولات",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }

                // Live Stats + Focus Timer
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Streak Chip
                    StatPill(
                        icon = Icons.Filled.LocalFireDepartment,
                        label = "$streakDays أيام متتالية",
                        containerColor = ext.warningContainer,
                        contentColor = ext.warning,
                        testTag = "topbar_streak_pill"
                    )

                    // Points Chip
                    StatPill(
                        icon = Icons.Filled.Stars,
                        label = "$totalPoints نقطة",
                        containerColor = ext.goldContainer,
                        contentColor = ext.goldAccent,
                        testTag = "topbar_points_pill"
                    )

                    // Live Focus Timer Widget
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isFocusRunning) MaterialTheme.colorScheme.primaryContainer else ext.paperElevated,
                        modifier = Modifier
                            .border(
                                width = 1.dp,
                                color = if (isFocusRunning) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else ext.paperBorder,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .testTag("topbar_focus_timer")
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Timer,
                                contentDescription = "مؤقت التركيز",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = formattedTimer,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            IconButton(
                                onClick = onToggleFocus,
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("focus_timer_toggle_button")
                            ) {
                                Icon(
                                    imageVector = if (isFocusRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (isFocusRunning) "إيقاف المؤقت" else "تشغيل المؤقت",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = onResetFocus,
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("focus_timer_reset_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "إعادة ضبط المؤقت",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = ext.paperBorder, thickness = 1.dp)
        }
    }
}

@Composable
private fun StatPill(
    icon: ImageVector,
    label: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
