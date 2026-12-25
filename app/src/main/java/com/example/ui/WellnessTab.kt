package com.example.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SleepLog
import com.example.data.UserGoals
import com.example.data.Workout
import com.example.ui.theme.WarningGold
import com.example.ui.theme.WorkoutOrange
import com.example.util.formatCompactDuration
import com.example.util.formatDuration
import com.example.util.formatJalaliDayMonth
import com.example.util.persianWeekdayShort
import com.example.util.toPersian
import com.example.util.toPersianDigits
import com.example.util.todayDateKey
import com.example.util.weekDateKeys

@Composable
fun WellnessTab(
    selectedSubTab: Int,
    onSelectSubTab: (Int) -> Unit,
    sleepLogs: List<SleepLog>,
    workouts: List<Workout>,
    goals: UserGoals,
    onAddSleep: () -> Unit,
    onEditSleep: (SleepLog) -> Unit,
    onDeleteSleep: (SleepLog) -> Unit,
    onAddWorkout: () -> Unit,
    onEditWorkout: (Workout) -> Unit,
    onToggleWorkout: (Workout) -> Unit,
    onDeleteWorkout: (Workout) -> Unit,
) {
    val weekDays = weekDateKeys(todayDateKey())

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wellness_segment_row"),
            ) {
                SegmentedButton(
                    selected = selectedSubTab == 0,
                    onClick = { onSelectSubTab(0) },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    icon = { Icon(Icons.Rounded.Bedtime, null, Modifier.size(18.dp)) },
                    label = { Text("خواب") },
                )
                SegmentedButton(
                    selected = selectedSubTab == 1,
                    onClick = { onSelectSubTab(1) },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    icon = { Icon(Icons.Rounded.DirectionsRun, null, Modifier.size(18.dp)) },
                    label = { Text("ورزش") },
                )
            }
        }

        if (selectedSubTab == 0) {
            val weekLogs = sleepLogs.filter { it.dateKey in weekDays }
            val avgMinutes = if (weekLogs.isEmpty()) 0L else weekLogs.sumOf { it.durationMinutes } / weekLogs.size
            val avgQuality = if (weekLogs.isEmpty()) 0.0 else weekLogs.map { it.quality }.average()

            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column {
                                Text(
                                    text = "میانگین خواب هفته",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (avgMinutes == 0L) "هنوز ثبت نشده" else formatDuration(avgMinutes),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "هدف روزانه: ${formatCompactDuration(goals.dailySleepGoalMinutes)} • میانگین کیفیت: ${if (avgQuality == 0.0) "—" else String.format("%.1f", avgQuality).toPersianDigits()}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            ProgressRing(
                                progress = if (goals.dailySleepGoalMinutes <= 0) 0f else avgMinutes.toFloat() / goals.dailySleepGoalMinutes,
                                color = MaterialTheme.colorScheme.tertiary,
                                trackColor = MaterialTheme.colorScheme.tertiaryContainer,
                                size = 60.dp,
                                strokeWidth = 6.dp,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bedtime,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }

                        Spacer(Modifier.height(18.dp))

                        WeeklySingleBarChart(
                            days = weekDays,
                            values = weekDays.map { day -> sleepLogs.firstOrNull { it.dateKey == day }?.durationMinutes?.toFloat() ?: 0f },
                            goalValue = goals.dailySleepGoalMinutes.toFloat(),
                            barColor = MaterialTheme.colorScheme.tertiary,
                            trackColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                        )
                    }
                }
            }

            if (sleepLogs.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "هنوز خوابی ثبت نکرده‌اید",
                        subtitle = "با ثبت ساعت خواب و بیداری، الگوی استراحت هفتگی خود را دنبال کنید.",
                        actionLabel = "ثبت اولین خواب",
                        onAction = onAddSleep,
                    )
                }
            } else {
                items(sleepLogs, key = { it.id }) { log ->
                    SleepLogCard(
                        log = log,
                        onEdit = { onEditSleep(log) },
                        onDelete = { onDeleteSleep(log) },
                    )
                }
            }
        } else {
            val weekWorkouts = workouts.filter { it.dateKey in weekDays }
            val totalMinutes = weekWorkouts.sumOf { it.durationMinutes }
            val totalCalories = weekWorkouts.sumOf { it.calories }
            val completedCount = weekWorkouts.count { it.completed }

            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column {
                                Text(
                                    text = "عملکرد ورزشی این هفته",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "${totalMinutes.toPersian()} دقیقه",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = WorkoutOrange,
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = WorkoutOrange,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "${totalCalories.toPersian()} کالری • ${completedCount.toPersian()} جلسه انجام‌شده",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            ProgressRing(
                                progress = if (goals.dailyWorkoutGoalMinutes <= 0) 0f else totalMinutes.toFloat() / (goals.dailyWorkoutGoalMinutes * 5f),
                                color = WorkoutOrange,
                                trackColor = MaterialTheme.colorScheme.secondaryContainer,
                                size = 60.dp,
                                strokeWidth = 6.dp,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DirectionsRun,
                                    contentDescription = null,
                                    tint = WorkoutOrange,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }

                        Spacer(Modifier.height(18.dp))

                        WeeklySingleBarChart(
                            days = weekDays,
                            values = weekDays.map { day -> workouts.filter { it.dateKey == day }.sumOf { it.durationMinutes }.toFloat() },
                            goalValue = goals.dailyWorkoutGoalMinutes.toFloat(),
                            barColor = WorkoutOrange,
                            trackColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                        )
                    }
                }
            }

            if (workouts.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "هنوز ورزشی ثبت نشده",
                        subtitle = "پیاده‌روی، باشگاه، یوگا یا تمرین در خانه را اینجا برنامه‌ریزی و پیگیری کنید.",
                        actionLabel = "افزودن تمرین",
                        onAction = onAddWorkout,
                    )
                }
            } else {
                items(workouts, key = { it.id }) { workout ->
                    WorkoutCard(
                        workout = workout,
                        onToggle = { onToggleWorkout(workout) },
                        onEdit = { onEditWorkout(workout) },
                        onDelete = { onDeleteWorkout(workout) },
                    )
                }
            }
        }

        item { Spacer(Modifier.height(76.dp)) }
    }
}

@Composable
private fun WeeklySingleBarChart(
    days: List<String>,
    values: List<Float>,
    goalValue: Float,
    barColor: Color,
    trackColor: Color,
) {
    val maxVal = maxOf(values.maxOrNull() ?: 1f, goalValue, 1f)
    Column {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp),
        ) {
            val count = days.size.coerceAtLeast(1)
            val slotWidth = size.width / count
            val barWidth = (slotWidth * 0.48f).coerceAtMost(28.dp.toPx())
            val chartHeight = size.height

            // Goal dashed reference line
            val goalY = chartHeight - ((goalValue / maxVal).coerceIn(0f, 1f) * chartHeight)
            drawLine(
                color = barColor.copy(alpha = 0.35f),
                start = Offset(0f, goalY),
                end = Offset(size.width, goalY),
                strokeWidth = 1.5.dp.toPx(),
            )

            values.forEachIndexed { idx, value ->
                val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(x, 0f),
                    size = Size(barWidth, chartHeight),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                )
                if (value > 0f) {
                    val barH = ((value / maxVal).coerceIn(0.06f, 1f)) * chartHeight
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(x, chartHeight - barH),
                        size = Size(barWidth, barH),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            days.forEach { day ->
                val isToday = day == todayDateKey()
                Text(
                    text = persianWeekdayShort(day),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                    ),
                    color = if (isToday) barColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun SleepLogCard(
    log: SleepLog,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
        ) {
            IconCircleBadge(
                icon = Icons.Rounded.Bedtime,
                tint = MaterialTheme.colorScheme.tertiary,
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = formatDuration(log.durationMinutes),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = WarningGold,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = log.quality.toPersian(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    text = "${formatJalaliDayMonth(log.dateKey)} • ${log.bedtime.toPersianDigits()} تا ${log.wakeTime.toPersianDigits()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!log.note.isNullOrBlank()) {
                    Text(
                        text = log.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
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

@Composable
private fun WorkoutCard(
    workout: Workout,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 6.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        ) {
            IconButton(onClick = onToggle) {
                Icon(
                    imageVector = if (workout.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (workout.completed) "انجام‌شده" else "انجام‌نشده",
                    tint = if (workout.completed) MaterialTheme.colorScheme.primary else WorkoutOrange,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = workout.title,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (workout.completed) TextDecoration.LineThrough else TextDecoration.None,
                    color = if (workout.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${workout.typeEnum.labelFa} • ${workout.durationMinutes.toPersian()} دقیقه • ${workout.calories.toPersian()} کالری • ${formatJalaliDayMonth(workout.dateKey)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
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
