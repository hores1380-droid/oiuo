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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Transaction
import com.example.data.TransactionType
import com.example.data.UserGoals
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeGreen
import com.example.util.formatJalaliDayMonth
import com.example.util.formatToman
import com.example.util.formatWeekRangeJalali
import com.example.util.persianWeekdayShort
import com.example.util.toPersian
import com.example.util.weekDateKeys

@Composable
fun BudgetTab(
    selectedWeekStartKey: String,
    onPrevWeek: () -> Unit,
    onNextWeek: () -> Unit,
    transactions: List<Transaction>,
    goals: UserGoals,
    onAddTransaction: () -> Unit,
    onEditTransaction: (Transaction) -> Unit,
    onDeleteTransaction: (Transaction) -> Unit,
) {
    val weekDays = remember(selectedWeekStartKey) { weekDateKeys(selectedWeekStartKey) }
    val weekTx = remember(transactions, selectedWeekStartKey) {
        transactions.filter { it.weekStartKey == selectedWeekStartKey }
    }
    var typeFilter by remember { mutableStateOf<TransactionType?>(null) }

    val filtered = remember(weekTx, typeFilter) {
        if (typeFilter == null) weekTx else weekTx.filter { it.typeEnum == typeFilter }
    }

    val totalIncome = weekTx.filter { it.typeEnum == TransactionType.INCOME }.sumOf { it.amount }
    val totalExpense = weekTx.filter { it.typeEnum == TransactionType.EXPENSE }.sumOf { it.amount }
    val netBalance = totalIncome - totalExpense
    val budgetRatio = if (goals.weeklyBudgetGoal > 0) (totalExpense.toFloat() / goals.weeklyBudgetGoal).coerceIn(0f, 1f) else 0f

    val expenseByCategory = remember(weekTx) {
        weekTx.filter { it.typeEnum == TransactionType.EXPENSE }
            .groupBy { it.categoryEnum }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .entries
            .sortedByDescending { it.value }
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        // Week Navigator
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                ) {
                    IconButton(onClick = onPrevWeek, modifier = Modifier.testTag("budget_prev_week")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.cd_prev_week),
                        )
                    }
                    Text(
                        text = "هفته ${formatWeekRangeJalali(selectedWeekStartKey)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    IconButton(onClick = onNextWeek, modifier = Modifier.testTag("budget_next_week")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.cd_next_week),
                        )
                    }
                }
            }
        }

        // Hero Balance Summary Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "تراز خالص هفته",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = formatToman(netBalance),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (netBalance >= 0) IncomeGreen else ExpenseCoral,
                    )

                    Spacer(Modifier.height(14.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = IncomeGreen.copy(alpha = 0.12f),
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.TrendingUp, null, tint = IncomeGreen, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("درآمد", style = MaterialTheme.typography.labelMedium, color = IncomeGreen)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = formatToman(totalIncome),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = IncomeGreen,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ExpenseCoral.copy(alpha = 0.12f),
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.TrendingDown, null, tint = ExpenseCoral, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("هزینه", style = MaterialTheme.typography.labelMedium, color = ExpenseCoral)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = formatToman(totalExpense),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ExpenseCoral,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    if (goals.weeklyBudgetGoal > 0) {
                        Spacer(Modifier.height(14.dp))
                        val overBudget = totalExpense > goals.weeklyBudgetGoal
                        LinearProgressIndicator(
                            progress = { budgetRatio },
                            color = if (overBudget) ExpenseCoral else MaterialTheme.colorScheme.primary,
                            trackColor = if (overBudget) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50)),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (overBudget) {
                                "هزینه از سقف هفتگی (${formatToman(goals.weeklyBudgetGoal)}) فراتر رفته است!"
                            } else {
                                "مصرف بودجه هفتگی: ${((totalExpense * 100) / goals.weeklyBudgetGoal).toPersian()}٪ از ${formatToman(goals.weeklyBudgetGoal)}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (overBudget) ExpenseCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // 7-Day Dual Bar Chart (Income vs Expense)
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
                        Text(
                            text = "نمودار روزانه دخل و خرج",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            LegendDot("درآمد", IncomeGreen)
                            LegendDot("هزینه", ExpenseCoral)
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    WeeklyDualBarChart(
                        days = weekDays,
                        incomes = weekDays.map { d -> weekTx.filter { it.dateKey == d && it.typeEnum == TransactionType.INCOME }.sumOf { it.amount }.toFloat() },
                        expenses = weekTx.let { list ->
                            weekDays.map { d -> list.filter { it.dateKey == d && it.typeEnum == TransactionType.EXPENSE }.sumOf { it.amount }.toFloat() }
                        },
                    )
                }
            }
        }

        // Top Expense Categories
        if (expenseByCategory.isNotEmpty() && totalExpense > 0) {
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(18.dp),
                    ) {
                        Text("ترکیب هزینه‌های هفته", style = MaterialTheme.typography.titleMedium)
                        expenseByCategory.take(4).forEach { (cat, sum) ->
                            val ratio = (sum.toFloat() / totalExpense).coerceIn(0f, 1f)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(cat.labelFa, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        text = "${formatToman(sum)} (${(ratio * 100).toInt().toPersian()}٪)",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = ExpenseCoral,
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    color = ExpenseCoral,
                                    trackColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50)),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Transaction Filter Chips
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = typeFilter == null,
                    onClick = { typeFilter = null },
                    label = { Text("همه (${weekTx.size.toPersian()})") },
                )
                FilterChip(
                    selected = typeFilter == TransactionType.INCOME,
                    onClick = { typeFilter = if (typeFilter == TransactionType.INCOME) null else TransactionType.INCOME },
                    label = { Text("درآمد") },
                )
                FilterChip(
                    selected = typeFilter == TransactionType.EXPENSE,
                    onClick = { typeFilter = if (typeFilter == TransactionType.EXPENSE) null else TransactionType.EXPENSE },
                    label = { Text("هزینه") },
                )
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateView(
                    title = "تراکنشی در این هفته ثبت نشده",
                    subtitle = "درآمدها و هزینه‌های روزانه‌تان را ثبت کنید تا کنترل دقیق دخل و خرج هفتگی داشته باشید.",
                    actionLabel = "ثبت تراکنش جدید",
                    onAction = onAddTransaction,
                )
            }
        } else {
            items(filtered, key = { it.id }) { tx ->
                TransactionCard(
                    tx = tx,
                    onEdit = { onEditTransaction(tx) },
                    onDelete = { onDeleteTransaction(tx) },
                )
            }
        }

        item { Spacer(Modifier.height(76.dp)) }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(modifier = Modifier.size(8.dp)) { drawCircle(color = color) }
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun WeeklyDualBarChart(
    days: List<String>,
    incomes: List<Float>,
    expenses: List<Float>,
) {
    val maxVal = maxOf(incomes.maxOrNull() ?: 0f, expenses.maxOrNull() ?: 0f, 1f)
    Column {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp),
        ) {
            val count = days.size.coerceAtLeast(1)
            val slotWidth = size.width / count
            val barWidth = (slotWidth * 0.28f).coerceAtMost(14.dp.toPx())
            val gap = 3.dp.toPx()
            val chartH = size.height

            days.indices.forEach { i ->
                val centerX = i * slotWidth + slotWidth / 2f
                val inc = incomes[i]
                val exp = expenses[i]

                val incH = if (inc > 0f) ((inc / maxVal).coerceIn(0.08f, 1f)) * chartH else 4.dp.toPx()
                val expH = if (exp > 0f) ((exp / maxVal).coerceIn(0.08f, 1f)) * chartH else 4.dp.toPx()

                drawRoundRect(
                    color = if (inc > 0f) IncomeGreen else IncomeGreen.copy(alpha = 0.16f),
                    topLeft = Offset(centerX - barWidth - gap / 2f, chartH - incH),
                    size = Size(barWidth, incH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                )
                drawRoundRect(
                    color = if (exp > 0f) ExpenseCoral else ExpenseCoral.copy(alpha = 0.16f),
                    topLeft = Offset(centerX + gap / 2f, chartH - expH),
                    size = Size(barWidth, expH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            days.forEach { day ->
                Text(
                    text = persianWeekdayShort(day),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun TransactionCard(
    tx: Transaction,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val isIncome = tx.typeEnum == TransactionType.INCOME
    val accent = if (isIncome) IncomeGreen else ExpenseCoral
    val sign = if (isIncome) "+" else "−"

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
                icon = if (isIncome) Icons.Rounded.TrendingUp else Icons.Rounded.TrendingDown,
                tint = accent,
                containerColor = accent.copy(alpha = 0.12f),
                size = 42.dp,
                iconSize = 20.dp,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${tx.categoryEnum.labelFa} • ${formatJalaliDayMonth(tx.dateKey)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = "$sign ${formatToman(tx.amount, showUnit = false)}",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = accent,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            IconButton(onClick = onEdit) {
                Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.cd_edit_item), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.cd_delete_item), tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
            }
        }
    }
}
