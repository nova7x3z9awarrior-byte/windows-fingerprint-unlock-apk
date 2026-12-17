package com.example.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.UnlockHistoryEntry
import com.example.ui.theme.AppBackground
import com.example.ui.theme.AppCardBlack
import com.example.ui.theme.AppCardOffWhite
import com.example.ui.theme.AppNeonGreen
import com.example.ui.theme.AppSolidRed
import com.example.ui.theme.AppSurface
import com.example.ui.theme.AppTextMuted
import com.example.ui.theme.AppTextWhite
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    history: List<UnlockHistoryEntry>,
    filter: String,
    onFilterChanged: (String) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val formatter = remember {
        SimpleDateFormat("MMM d, HH:mm:ss", Locale.getDefault())
    }

    val unlockedCount = remember(history) { history.count { it.success } }
    val failedCount = remember(history) { history.count { !it.success } }

    val filteredList = remember(history, filter) {
        when (filter) {
            "unlocked" -> history.filter { it.success }
            "failed" -> history.filter { !it.success }
            else -> history
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter),
        ) {
            // Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "Unlock Activity",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 22.sp,
                        color = AppTextWhite,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (history.size == 1) "1 recent attempt" else "${history.size} recent attempts",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        color = AppTextMuted,
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = AppSurface,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable { onClearHistory() }
                        .testTag("btn-clear-activity"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Clear Activity",
                            tint = AppTextWhite,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            // Summary Bento Cards (Solid Green & Solid Red)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Unlocked Stat Card (Green)
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = AppNeonGreen,
                    contentColor = AppCardBlack,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .clickable {
                            onFilterChanged(if (filter == "unlocked") "all" else "unlocked")
                        }
                        .testTag("filter-unlocked"),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = unlockedCount.toString(),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 32.sp,
                            lineHeight = 32.sp,
                            color = AppCardBlack,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Unlocked",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = AppCardBlack,
                        )
                    }
                }

                // Failed Stat Card (Red)
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = AppSolidRed,
                    contentColor = AppTextWhite,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .clickable {
                            onFilterChanged(if (filter == "failed") "all" else "failed")
                        }
                        .testTag("filter-failed"),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = failedCount.toString(),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 32.sp,
                            lineHeight = 32.sp,
                            color = AppTextWhite,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Failed",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = AppTextWhite,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Filter Pill Strip (All, Unlocked, Failed)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterPill(
                    label = "All",
                    isSelected = filter == "all",
                    onClick = { onFilterChanged("all") },
                )
                FilterPill(
                    label = "Unlocked",
                    isSelected = filter == "unlocked",
                    onClick = { onFilterChanged("unlocked") },
                )
                FilterPill(
                    label = "Failed",
                    isSelected = filter == "failed",
                    onClick = { onFilterChanged("failed") },
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Activity List
            if (filteredList.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = AppSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = "No activity found",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = AppTextWhite,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Unlock attempts will appear here.",
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            color = AppTextMuted,
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(filteredList, key = { it.id }) { entry ->
                        ActivityEntryCard(
                            entry = entry,
                            formattedTime = formatter.format(Date(entry.timestampMs)),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val bg = if (isSelected) AppCardOffWhite else AppSurface
    val fg = if (isSelected) AppCardBlack else AppTextMuted

    Surface(
        shape = CircleShape,
        color = bg,
        modifier = Modifier
            .clip(CircleShape)
            .clickable { onClick() }
            .testTag("filter-pill-$label"),
    ) {
        Text(
            text = label,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = fg,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun ActivityEntryCard(
    entry: UnlockHistoryEntry,
    formattedTime: String,
) {
    val isOk = entry.success
    val pillBg = if (isOk) AppNeonGreen else AppSolidRed
    val pillFg = if (isOk) AppCardBlack else AppTextWhite
    val msgColor = if (isOk) AppNeonGreen else AppSolidRed
    val badgeText = if (isOk) "Unlocked" else "Failed"

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = AppSurface,
        contentColor = AppTextWhite,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_item_${entry.id}"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = if (isOk) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = if (isOk) AppNeonGreen else AppSolidRed,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = entry.pcName,
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = AppTextWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = pillBg,
                ) {
                    Text(
                        text = badgeText,
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = pillFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "${entry.host}:${entry.port}",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    color = AppTextMuted,
                )
                Text(
                    text = formattedTime,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    color = AppTextMuted,
                )
            }

            Text(
                text = entry.message,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                color = msgColor,
                lineHeight = 16.sp,
            )
        }
    }
}
