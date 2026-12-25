package com.example.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DailyActivity
import com.example.data.PriorityLevel
import com.example.ui.theme.ExpenseCoral
import com.example.util.dateKeyToJalali
import com.example.util.formatJalaliFull
import com.example.util.persianWeekdayShort
import com.example.util.toPersian
import com.example.util.toPersianDigits
import com.example.util.todayDateKey
import com.example.util.weekDateKeys

@Composable
fun ActivitiesTab(
    selectedDateKey: String,
    onSelectDate: (String) -> Unit,
    activities: List<DailyActivity>,
    onAddActivity: () -> Unit,
    onEditActivity: (DailyActivity) -> Unit,
    onToggleActivity: (DailyActivity) -> Unit,
    onDeleteActivity: (DailyActivity) -> Unit,
) {
    val weekDays = remember(selectedDateKey) { weekDateKeys(selectedDateKey) }
    var statusFilter by remember { mutableStateOf(0) } // 0 = All, 1 = Pending, 2 = Done

    val dayActivities = remember(activities, selectedDateKey) {
        activities.filter { it.dateKey == selectedDateKey }
    }
    val filtered = remember(dayActivities, statusFilter) {
        when (statusFilter) {
            1 -> dayActivities.filter { !it.completed }
            2 -> dayActivities.filter { it.completed }
            else -> dayActivities
        }
    }
    val doneCount = dayActivities.count { it.completed }
    val progress = if (dayActivities.isEmpty()) 0f else doneCount.toFloat() / dayActivities.size

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        // Week Strip (Sat–Fri)
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = formatJalaliFull(selectedDateKey),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        weekDays.forEach { dayKey ->
                            val isSelected = dayKey == selectedDateKey
                            val isToday = dayKey == todayDateKey()
                            val j = dateKeyToJalali(dayKey)
                            val count = activities.count { it.dateKey == dayKey }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = when {
                                    isSelected -> MaterialTheme.colorScheme.primary
                                    isToday -> MaterialTheme.colorScheme.primaryContainer
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                },
                                onClick = { onSelectDate(dayKey) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(64.dp),
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Text(
                                        text = persianWeekdayShort(dayKey),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = j.day.toPersian(),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    )
                                    if (count > 0) {
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = "•",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (dayActivities.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(50)),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${doneCount.toPersian()} از ${dayActivities.size.toPersian()} فعالیت انجام شده",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Filter Chips
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
            ) {
                FilterChip(
                    selected = statusFilter == 0,
                    onClick = { statusFilter = 0 },
                    label = { Text("همه (${dayActivities.size.toPersian()})") },
                )
                FilterChip(
                    selected = statusFilter == 1,
                    onClick = { statusFilter = 1 },
                    label = { Text("در انتظار (${dayActivities.count { !it.completed }.toPersian()})") },
                )
                FilterChip(
                    selected = statusFilter == 2,
                    onClick = { statusFilter = 2 },
                    label = { Text("انجام‌شده (${doneCount.toPersian()})") },
                )
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateView(
                    title = "برنامه‌ای برای این روز ثبت نشده",
                    subtitle = "کارهای کاری، مطالعه، خانواده یا کارهای شخصی خود را به این روز اضافه کنید.",
                    actionLabel = "افزودن فعالیت",
                    onAction = onAddActivity,
                )
            }
        } else {
            items(filtered, key = { it.id }) { act ->
                ActivityItemCard(
                    activity = act,
                    onToggle = { onToggleActivity(act) },
                    onEdit = { onEditActivity(act) },
                    onDelete = { onDeleteActivity(act) },
                )
            }
        }

        item { Spacer(Modifier.height(76.dp)) }
    }
}

@Composable
private fun ActivityItemCard(
    activity: DailyActivity,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (activity.completed) 0.72f else 1f),
        tonalElevation = if (activity.completed) 0.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 6.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        ) {
            IconButton(onClick = onToggle) {
                Icon(
                    imageVector = if (activity.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (activity.completed) "انجام‌شده" else "در انتظار انجام",
                    tint = if (activity.completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = activity.title,
                        style = MaterialTheme.typography.titleMedium,
                        textDecoration = if (activity.completed) TextDecoration.LineThrough else TextDecoration.None,
                        color = if (activity.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (!activity.completed && activity.priorityEnum == PriorityLevel.HIGH) {
                        PriorityBadge(
                            label = "مهم",
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = ExpenseCoral,
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = activity.categoryEnum.labelFa,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!activity.timeSlot.isNullOrBlank()) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = activity.timeSlot.toPersianDigits(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.cd_edit_item), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.cd_delete_item), tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
            }
        }
    }
}
