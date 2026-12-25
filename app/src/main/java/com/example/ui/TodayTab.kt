package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.DailyActivity
import com.example.data.ShoppingItem
import com.example.data.SleepLog
import com.example.data.Transaction
import com.example.data.TransactionType
import com.example.data.UserGoals
import com.example.data.Workout
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.WorkoutOrange
import com.example.util.formatCompactDuration
import com.example.util.formatJalaliFull
import com.example.util.formatToman
import com.example.util.greetingForCurrentHour
import com.example.util.toPersian
import com.example.util.todayDateKey
import com.example.util.weekStartDateKey

@Composable
fun TodayTab(
    userName: String?,
    sleepLogs: List<SleepLog>,
    shoppingItems: List<ShoppingItem>,
    workouts: List<Workout>,
    activities: List<DailyActivity>,
    transactions: List<Transaction>,
    goals: UserGoals,
    onQuickAddSleep: () -> Unit,
    onQuickAddShopping: () -> Unit,
    onQuickAddWorkout: () -> Unit,
    onQuickAddActivity: () -> Unit,
    onQuickAddTransaction: () -> Unit,
    onToggleActivity: (DailyActivity) -> Unit,
    onNavigateTab: (Int) -> Unit,
) {
    val today = todayDateKey()
    val thisWeekStart = weekStartDateKey(today)

    val todaySleep = sleepLogs.firstOrNull { it.dateKey == today } ?: sleepLogs.firstOrNull()
    val todayWorkoutMins = workouts.filter { it.dateKey == today }.sumOf { it.durationMinutes }
    val todayActivities = activities.filter { it.dateKey == today }
    val doneTodayCount = todayActivities.count { it.completed }
    val pendingShopping = shoppingItems.filter { !it.purchased }
    val weekTransactions = transactions.filter { it.weekStartKey == thisWeekStart }
    val weekIncome = weekTransactions.filter { it.typeEnum == TransactionType.INCOME }.sumOf { it.amount }
    val weekExpense = weekTransactions.filter { it.typeEnum == TransactionType.EXPENSE }.sumOf { it.amount }
    val weekNet = weekIncome - weekExpense

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_today_banner)
    } else null

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        // Hero Greeting Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .aspectRatio(16f / 7.2f),
            ) {
                AsyncImage(
                    model = R.drawable.img_today_banner,
                    contentDescription = stringResource(R.string.cd_today_banner),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xD80A4B41),
                                    Color(0x880A4B41),
                                    Color(0x400A4B41),
                                )
                            )
                        )
                )
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${greetingForCurrentHour()}${if (!userName.isNullOrBlank()) "، ${userName.substringBefore(" ")}" else ""}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = formatJalaliFull(today),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.9f),
                            )
                        }
                        ProgressRing(
                            progress = if (todayActivities.isEmpty()) 0f else doneTodayCount.toFloat() / todayActivities.size,
                            color = Color(0xFFF5C97B),
                            trackColor = Color.White.copy(alpha = 0.25f),
                            size = 58.dp,
                            strokeWidth = 6.dp,
                        ) {
                            Text(
                                text = if (todayActivities.isEmpty()) "۰٪" else "${((doneTodayCount * 100) / todayActivities.size).toPersian()}٪",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                        }
                    }

                    Text(
                        text = if (todayActivities.isEmpty()) {
                            "روزت را با ثبت اولین کار، خواب یا برنامه ورزشی آغاز کن."
                        } else {
                            "${doneTodayCount.toPersian()} از ${todayActivities.size.toPersian()} فعالیت امروز انجام شده"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.92f),
                    )
                }
            }
        }

        // Quick Add Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "ثبت سریع",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    QuickAddButton(
                        icon = Icons.Rounded.Bedtime,
                        label = "خواب",
                        tint = MaterialTheme.colorScheme.tertiary,
                        container = MaterialTheme.colorScheme.tertiaryContainer,
                        onClick = onQuickAddSleep,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_add_sleep"),
                    )
                    QuickAddButton(
                        icon = Icons.Rounded.DirectionsRun,
                        label = "ورزش",
                        tint = WorkoutOrange,
                        container = MaterialTheme.colorScheme.secondaryContainer,
                        onClick = onQuickAddWorkout,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_add_workout"),
                    )
                    QuickAddButton(
                        icon = Icons.Rounded.ShoppingBag,
                        label = "خرید",
                        tint = MaterialTheme.colorScheme.secondary,
                        container = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f),
                        onClick = onQuickAddShopping,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_add_shopping"),
                    )
                    QuickAddButton(
                        icon = Icons.Rounded.AccountBalanceWallet,
                        label = "دخل/خرج",
                        tint = MaterialTheme.colorScheme.primary,
                        container = MaterialTheme.colorScheme.primaryContainer,
                        onClick = onQuickAddTransaction,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_add_budget"),
                    )
                }
            }
        }

        // 2x2 Summary KPI Cards
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                DashboardKpiCard(
                    title = "خواب",
                    value = todaySleep?.let { formatCompactDuration(it.durationMinutes) } ?: "ثبت نشده",
                    subtitle = todaySleep?.let { "کیفیت ${it.quality.toPersian()} از ۵" } ?: "هدف ${formatCompactDuration(goals.dailySleepGoalMinutes)}",
                    icon = Icons.Rounded.Bedtime,
                    accent = MaterialTheme.colorScheme.tertiary,
                    container = MaterialTheme.colorScheme.tertiaryContainer,
                    onClick = { onNavigateTab(1) },
                    modifier = Modifier.weight(1f),
                )
                DashboardKpiCard(
                    title = "ورزش امروز",
                    value = "${todayWorkoutMins.toPersian()} دقیقه",
                    subtitle = "هدف ${goals.dailyWorkoutGoalMinutes.toPersian()} دقیقه",
                    icon = Icons.Rounded.DirectionsRun,
                    accent = WorkoutOrange,
                    container = MaterialTheme.colorScheme.secondaryContainer,
                    onClick = { onNavigateTab(1) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                DashboardKpiCard(
                    title = "لیست خرید",
                    value = "${pendingShopping.size.toPersian()} کالا",
                    subtitle = "باقیمانده برای خرید",
                    icon = Icons.Rounded.ShoppingBag,
                    accent = MaterialTheme.colorScheme.secondary,
                    container = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    onClick = { onNavigateTab(2) },
                    modifier = Modifier.weight(1f),
                )
                DashboardKpiCard(
                    title = "فعالیت‌ها",
                    value = "${doneTodayCount.toPersian()}/${todayActivities.size.toPersian()}",
                    subtitle = "کارهای امروز",
                    icon = Icons.Rounded.CheckCircle,
                    accent = MaterialTheme.colorScheme.primary,
                    container = MaterialTheme.colorScheme.primaryContainer,
                    onClick = { onNavigateTab(3) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Weekly Budget Snapshot Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                onClick = { onNavigateTab(4) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconCircleBadge(
                                icon = Icons.Rounded.AccountBalanceWallet,
                                tint = MaterialTheme.colorScheme.primary,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                size = 40.dp,
                                iconSize = 20.dp,
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "تراز دخل و خرج این هفته",
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        Text(
                            text = formatToman(weekNet),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (weekNet >= 0) IncomeGreen else ExpenseCoral,
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        MiniFinancePill(
                            label = "درآمد",
                            amount = formatToman(weekIncome),
                            color = IncomeGreen,
                            icon = Icons.Rounded.TrendingUp,
                            modifier = Modifier.weight(1f),
                        )
                        MiniFinancePill(
                            label = "هزینه",
                            amount = formatToman(weekExpense),
                            color = ExpenseCoral,
                            icon = Icons.Rounded.TrendingDown,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // Today's Activities Preview
        item {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
            ) {
                Text(
                    text = "کارهای امروز",
                    style = MaterialTheme.typography.titleMedium,
                )
                TextButton(onClick = onQuickAddActivity) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("فعالیت جدید")
                }
            }
        }

        if (todayActivities.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "هنوز فعالیتی برای امروز ثبت نشده. با دکمه «فعالیت جدید» برنامه‌ات را بچین.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp),
                    )
                }
            }
        } else {
            items(todayActivities.take(5), key = { it.id }) { act ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleActivity(act) },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    ) {
                        IconButton(onClick = { onToggleActivity(act) }) {
                            Icon(
                                imageVector = if (act.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = if (act.completed) "انجام‌شده" else "انجام‌نشده",
                                tint = if (act.completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = act.title,
                                style = MaterialTheme.typography.bodyLarge,
                                textDecoration = if (act.completed) TextDecoration.LineThrough else TextDecoration.None,
                                color = if (act.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = buildString {
                                    append(act.categoryEnum.labelFa)
                                    if (!act.timeSlot.isNullOrBlank()) append(" • ساعت ${act.timeSlot}")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun QuickAddButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    container: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = container.copy(alpha = 0.72f),
        onClick = onClick,
        modifier = modifier.height(74.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun DashboardKpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    container: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        onClick = onClick,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                IconCircleBadge(
                    icon = icon,
                    tint = accent,
                    containerColor = container,
                    size = 34.dp,
                    iconSize = 18.dp,
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MiniFinancePill(
    label: String,
    amount: String,
    color: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = color.copy(alpha = 0.1f),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = amount,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = color,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
