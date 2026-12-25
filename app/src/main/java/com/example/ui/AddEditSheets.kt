package com.example.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ActivityCategory
import com.example.data.DailyActivity
import com.example.data.PriorityLevel
import com.example.data.ShoppingCategory
import com.example.data.ShoppingItem
import com.example.data.SleepLog
import com.example.data.Transaction
import com.example.data.TransactionCategory
import com.example.data.TransactionType
import com.example.data.UserGoals
import com.example.data.Workout
import com.example.data.WorkoutType
import com.example.ui.theme.WarningGold
import com.example.util.calculateSleepMinutes
import com.example.util.formatDuration
import com.example.util.isValidTimeFormat
import com.example.util.toEnglishDigits
import com.example.util.toPersian
import com.example.util.todayDateKey
import com.example.util.weekStartDateKey

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BaseFormSheet(
    title: String,
    saveLabel: String = stringResource(R.string.save),
    isSaving: Boolean,
    errorText: String?,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    saveTestTag: String,
    content: @Composable () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            content()

            if (!errorText.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = errorText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            Button(
                onClick = onSave,
                enabled = !isSaving,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag(saveTestTag),
            ) {
                Text(
                    text = if (isSaving) "در حال ذخیره..." else saveLabel,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun SleepFormSheet(
    initial: SleepLog?,
    defaultDateKey: String = todayDateKey(),
    isSaving: Boolean,
    onSave: (SleepLog) -> Unit,
    onDismiss: () -> Unit,
) {
    var bedtime by remember { mutableStateOf(initial?.bedtime ?: "23:30") }
    var wakeTime by remember { mutableStateOf(initial?.wakeTime ?: "07:00") }
    var quality by remember { mutableLongStateOf(initial?.quality ?: 4L) }
    var note by remember { mutableStateOf(initial?.note.orEmpty()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val computedMinutes = remember(bedtime, wakeTime) {
        val b = toEnglishDigits(bedtime)
        val w = toEnglishDigits(wakeTime)
        if (isValidTimeFormat(b) && isValidTimeFormat(w)) calculateSleepMinutes(b, w) else 480L
    }

    BaseFormSheet(
        title = if (initial == null) "ثبت خواب" else "ویرایش گزارش خواب",
        isSaving = isSaving,
        errorText = errorText,
        saveTestTag = "save_sleep_button",
        onSave = {
            val b = toEnglishDigits(bedtime.trim())
            val w = toEnglishDigits(wakeTime.trim())
            when {
                !isValidTimeFormat(b) -> errorText = "ساعت خواب را به صورت صحیح مثل 23:30 وارد کنید."
                !isValidTimeFormat(w) -> errorText = "ساعت بیداری را به صورت صحیح مثل 07:15 وارد کنید."
                else -> {
                    errorText = null
                    onSave(
                        SleepLog(
                            id = initial?.id.orEmpty(),
                            userId = initial?.userId.orEmpty(),
                            dateKey = initial?.dateKey ?: defaultDateKey,
                            bedtime = b,
                            wakeTime = w,
                            durationMinutes = calculateSleepMinutes(b, w),
                            quality = quality.coerceIn(1L, 5L),
                            note = note.trim().take(300).takeIf { it.isNotEmpty() },
                        )
                    )
                }
            }
        },
        onDismiss = onDismiss,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            OutlinedTextField(
                value = bedtime,
                onValueChange = { bedtime = it; errorText = null },
                label = { Text("ساعت خواب") },
                placeholder = { Text("23:30") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                modifier = Modifier
                    .weight(1f)
                    .testTag("sleep_bedtime_input"),
            )
            OutlinedTextField(
                value = wakeTime,
                onValueChange = { wakeTime = it; errorText = null },
                label = { Text("ساعت بیداری") },
                placeholder = { Text("07:00") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                modifier = Modifier
                    .weight(1f)
                    .testTag("sleep_waketime_input"),
            )
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "مدت خواب محاسبه‌شده: ${formatDuration(computedMinutes)}",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.padding(14.dp),
            )
        }

        Text(
            text = "کیفیت خواب (${quality.toPersian()} از ۵)",
            style = MaterialTheme.typography.labelLarge,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for (star in 1..5) {
                IconButton(onClick = { quality = star.toLong() }) {
                    Icon(
                        imageVector = if (star <= quality) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = "امتیاز ${star.toPersian()}",
                        tint = if (star <= quality) WarningGold else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(32.dp),
                    )
                }
            }
        }

        OutlinedTextField(
            value = note,
            onValueChange = { if (it.length <= 300) note = it },
            label = { Text("یادداشت (اختیاری)") },
            maxLines = 2,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun ShoppingFormSheet(
    initial: ShoppingItem?,
    isSaving: Boolean,
    onSave: (ShoppingItem) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var quantity by remember { mutableStateOf(initial?.quantity ?: "۱ عدد") }
    var priceText by remember { mutableStateOf(initial?.estimatedPrice?.takeIf { it > 0 }?.toString().orEmpty()) }
    var category by remember { mutableStateOf(initial?.categoryEnum ?: ShoppingCategory.GROCERIES) }
    var priority by remember { mutableStateOf(initial?.priorityEnum ?: PriorityLevel.NORMAL) }
    var note by remember { mutableStateOf(initial?.note.orEmpty()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    BaseFormSheet(
        title = if (initial == null) "افزودن کالا به لیست خرید" else "ویرایش کالا",
        isSaving = isSaving,
        errorText = errorText,
        saveTestTag = "save_shopping_button",
        onSave = {
            val cleanTitle = title.trim()
            val price = toEnglishDigits(priceText.replace(",", "").replace("،", "").trim()).toLongOrNull() ?: 0L
            when {
                cleanTitle.isEmpty() -> errorText = "نام کالا را وارد کنید."
                cleanTitle.length > 120 -> errorText = "نام کالا بیش از حد طولانی است."
                price < 0L -> errorText = "قیمت نمی‌تواند منفی باشد."
                else -> {
                    errorText = null
                    onSave(
                        ShoppingItem(
                            id = initial?.id.orEmpty(),
                            userId = initial?.userId.orEmpty(),
                            title = cleanTitle,
                            category = category.name,
                            quantity = quantity.trim().ifBlank { "۱ عدد" }.take(40),
                            estimatedPrice = price.coerceIn(0L, 100_000_000_000L),
                            purchased = initial?.purchased ?: false,
                            priority = priority.name,
                            note = note.trim().take(300).takeIf { it.isNotEmpty() },
                        )
                    )
                }
            }
        },
        onDismiss = onDismiss,
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = { if (it.length <= 120) title = it; errorText = null },
            label = { Text("نام کالا") },
            placeholder = { Text("مثلاً: شیر کم‌چرب") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("shopping_title_input"),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = quantity,
                onValueChange = { if (it.length <= 40) quantity = it },
                label = { Text("تعداد / مقدار") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = priceText,
                onValueChange = { priceText = it },
                label = { Text("قیمت تخمینی (تومان)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .weight(1f)
                    .testTag("shopping_price_input"),
            )
        }

        Text("دسته‌بندی", style = MaterialTheme.typography.labelLarge)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
        ) {
            ShoppingCategory.entries.forEach { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = { category = cat },
                    label = { Text(cat.labelFa) },
                )
            }
        }

        Text("اولویت خرید", style = MaterialTheme.typography.labelLarge)
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            PriorityLevel.entries.forEachIndexed { idx, level ->
                SegmentedButton(
                    selected = priority == level,
                    onClick = { priority = level },
                    shape = SegmentedButtonDefaults.itemShape(idx, PriorityLevel.entries.size),
                    label = { Text(level.labelFa) },
                )
            }
        }

        OutlinedTextField(
            value = note,
            onValueChange = { if (it.length <= 300) note = it },
            label = { Text("یادداشت (اختیاری)") },
            maxLines = 2,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun WorkoutFormSheet(
    initial: Workout?,
    defaultDateKey: String = todayDateKey(),
    isSaving: Boolean,
    onSave: (Workout) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var type by remember { mutableStateOf(initial?.typeEnum ?: WorkoutType.WALKING) }
    var durationText by remember { mutableStateOf(initial?.durationMinutes?.toString() ?: "30") }
    var caloriesText by remember { mutableStateOf(initial?.calories?.takeIf { it > 0 }?.toString().orEmpty()) }
    var note by remember { mutableStateOf(initial?.note.orEmpty()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    BaseFormSheet(
        title = if (initial == null) "ثبت ورزش" else "ویرایش تمرین",
        isSaving = isSaving,
        errorText = errorText,
        saveTestTag = "save_workout_button",
        onSave = {
            val cleanTitle = title.trim().ifBlank { type.labelFa }
            val duration = toEnglishDigits(durationText.trim()).toLongOrNull() ?: 0L
            val calories = toEnglishDigits(caloriesText.trim()).toLongOrNull() ?: (duration * 5L)
            when {
                duration !in 1L..600L -> errorText = "مدت ورزش باید بین ۱ تا ۶۰۰ دقیقه باشد."
                calories !in 0L..10_000L -> errorText = "مقدار کالری معتبر نیست."
                else -> {
                    errorText = null
                    onSave(
                        Workout(
                            id = initial?.id.orEmpty(),
                            userId = initial?.userId.orEmpty(),
                            title = cleanTitle.take(120),
                            workoutType = type.name,
                            dateKey = initial?.dateKey ?: defaultDateKey,
                            durationMinutes = duration,
                            calories = calories,
                            completed = initial?.completed ?: false,
                            note = note.trim().take(300).takeIf { it.isNotEmpty() },
                        )
                    )
                }
            }
        },
        onDismiss = onDismiss,
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = { if (it.length <= 120) title = it; errorText = null },
            label = { Text("عنوان تمرین") },
            placeholder = { Text("مثلاً: پیاده‌روی در پارک") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("workout_title_input"),
        )

        Text("نوع ورزش", style = MaterialTheme.typography.labelLarge)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
        ) {
            WorkoutType.entries.forEach { wt ->
                FilterChip(
                    selected = type == wt,
                    onClick = { type = wt },
                    label = { Text(wt.labelFa) },
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = durationText,
                onValueChange = { durationText = it; errorText = null },
                label = { Text("مدت (دقیقه)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .weight(1f)
                    .testTag("workout_duration_input"),
            )
            OutlinedTextField(
                value = caloriesText,
                onValueChange = { caloriesText = it },
                label = { Text("کالری (اختیاری)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
        }

        OutlinedTextField(
            value = note,
            onValueChange = { if (it.length <= 300) note = it },
            label = { Text("یادداشت (اختیاری)") },
            maxLines = 2,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun ActivityFormSheet(
    initial: DailyActivity?,
    defaultDateKey: String = todayDateKey(),
    isSaving: Boolean,
    onSave: (DailyActivity) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var category by remember { mutableStateOf(initial?.categoryEnum ?: ActivityCategory.PERSONAL) }
    var priority by remember { mutableStateOf(initial?.priorityEnum ?: PriorityLevel.NORMAL) }
    var timeSlot by remember { mutableStateOf(initial?.timeSlot.orEmpty()) }
    var note by remember { mutableStateOf(initial?.note.orEmpty()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    BaseFormSheet(
        title = if (initial == null) "افزودن فعالیت روزانه" else "ویرایش فعالیت",
        isSaving = isSaving,
        errorText = errorText,
        saveTestTag = "save_activity_button",
        onSave = {
            val cleanTitle = title.trim()
            val cleanSlot = toEnglishDigits(timeSlot.trim()).take(10)
            when {
                cleanTitle.isEmpty() -> errorText = "عنوان فعالیت را وارد کنید."
                cleanSlot.isNotEmpty() && !isValidTimeFormat(cleanSlot) -> errorText = "ساعت را مثل 14:30 وارد کنید یا خالی بگذارید."
                else -> {
                    errorText = null
                    onSave(
                        DailyActivity(
                            id = initial?.id.orEmpty(),
                            userId = initial?.userId.orEmpty(),
                            title = cleanTitle.take(120),
                            category = category.name,
                            dateKey = initial?.dateKey ?: defaultDateKey,
                            timeSlot = cleanSlot.takeIf { it.isNotEmpty() },
                            priority = priority.name,
                            completed = initial?.completed ?: false,
                            note = note.trim().take(300).takeIf { it.isNotEmpty() },
                        )
                    )
                }
            }
        },
        onDismiss = onDismiss,
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = { if (it.length <= 120) title = it; errorText = null },
            label = { Text("عنوان فعالیت") },
            placeholder = { Text("مثلاً: مطالعه ۳۰ صفحه کتاب") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("activity_title_input"),
        )

        OutlinedTextField(
            value = timeSlot,
            onValueChange = { if (it.length <= 10) timeSlot = it; errorText = null },
            label = { Text("ساعت انجام (اختیاری)") },
            placeholder = { Text("مثلاً 10:30") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
            modifier = Modifier.fillMaxWidth(),
        )

        Text("دسته‌بندی", style = MaterialTheme.typography.labelLarge)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
        ) {
            ActivityCategory.entries.forEach { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = { category = cat },
                    label = { Text(cat.labelFa) },
                )
            }
        }

        Text("اولویت", style = MaterialTheme.typography.labelLarge)
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            PriorityLevel.entries.forEachIndexed { idx, level ->
                SegmentedButton(
                    selected = priority == level,
                    onClick = { priority = level },
                    shape = SegmentedButtonDefaults.itemShape(idx, PriorityLevel.entries.size),
                    label = { Text(level.labelFa) },
                )
            }
        }

        OutlinedTextField(
            value = note,
            onValueChange = { if (it.length <= 300) note = it },
            label = { Text("یادداشت (اختیاری)") },
            maxLines = 2,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun TransactionFormSheet(
    initial: Transaction?,
    defaultDateKey: String = todayDateKey(),
    isSaving: Boolean,
    onSave: (Transaction) -> Unit,
    onDismiss: () -> Unit,
) {
    var txType by remember { mutableStateOf(initial?.typeEnum ?: TransactionType.EXPENSE) }
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var amountText by remember { mutableStateOf(initial?.amount?.takeIf { it > 0 }?.toString().orEmpty()) }
    var category by remember {
        mutableStateOf(
            initial?.categoryEnum
                ?: if (txType == TransactionType.INCOME) TransactionCategory.SALARY else TransactionCategory.FOOD
        )
    }
    var note by remember { mutableStateOf(initial?.note.orEmpty()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val availableCategories = if (txType == TransactionType.INCOME) {
        TransactionCategory.incomeCategories
    } else {
        TransactionCategory.expenseCategories
    }

    BaseFormSheet(
        title = if (initial == null) "ثبت دخل یا خرج" else "ویرایش تراکنش",
        isSaving = isSaving,
        errorText = errorText,
        saveTestTag = "save_transaction_button",
        onSave = {
            val cleanTitle = title.trim()
            val amount = toEnglishDigits(amountText.replace(",", "").replace("،", "").trim()).toLongOrNull() ?: 0L
            when {
                cleanTitle.isEmpty() -> errorText = "شرح تراکنش را وارد کنید."
                amount !in 1L..100_000_000_000L -> errorText = "مبلغ باید عددی بزرگ‌تر از صفر باشد."
                else -> {
                    val dateKey = initial?.dateKey ?: defaultDateKey
                    errorText = null
                    onSave(
                        Transaction(
                            id = initial?.id.orEmpty(),
                            userId = initial?.userId.orEmpty(),
                            title = cleanTitle.take(120),
                            txType = txType.name,
                            category = category.name,
                            amount = amount,
                            dateKey = dateKey,
                            weekStartKey = weekStartDateKey(dateKey),
                            note = note.trim().take(300).takeIf { it.isNotEmpty() },
                        )
                    )
                }
            }
        },
        onDismiss = onDismiss,
    ) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            val types = listOf(TransactionType.EXPENSE, TransactionType.INCOME)
            types.forEachIndexed { idx, t ->
                SegmentedButton(
                    selected = txType == t,
                    onClick = {
                        txType = t
                        category = if (t == TransactionType.INCOME) {
                            TransactionCategory.SALARY
                        } else {
                            TransactionCategory.FOOD
                        }
                    },
                    shape = SegmentedButtonDefaults.itemShape(idx, types.size),
                    label = { Text(t.labelFa) },
                )
            }
        }

        OutlinedTextField(
            value = title,
            onValueChange = { if (it.length <= 120) title = it; errorText = null },
            label = { Text(if (txType == TransactionType.INCOME) "منبع درآمد" else "بابت چه چیزی؟") },
            placeholder = { Text(if (txType == TransactionType.INCOME) "مثلاً: حقوق یا پروژه" else "مثلاً: خرید سوپرمارکت") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("transaction_title_input"),
        )

        OutlinedTextField(
            value = amountText,
            onValueChange = { amountText = it; errorText = null },
            label = { Text("مبلغ (تومان)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("transaction_amount_input"),
        )

        Text("دسته‌بندی", style = MaterialTheme.typography.labelLarge)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
        ) {
            availableCategories.forEach { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = { category = cat },
                    label = { Text(cat.labelFa) },
                )
            }
        }

        OutlinedTextField(
            value = note,
            onValueChange = { if (it.length <= 300) note = it },
            label = { Text("یادداشت (اختیاری)") },
            maxLines = 2,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun GoalsFormSheet(
    initial: UserGoals,
    isSaving: Boolean,
    onSave: (UserGoals) -> Unit,
    onDismiss: () -> Unit,
) {
    var budgetText by remember { mutableStateOf(initial.weeklyBudgetGoal.toString()) }
    var sleepHoursText by remember { mutableStateOf((initial.dailySleepGoalMinutes / 60).toString()) }
    var workoutMinText by remember { mutableStateOf(initial.dailyWorkoutGoalMinutes.toString()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    BaseFormSheet(
        title = "تنظیم اهداف شخصی",
        isSaving = isSaving,
        errorText = errorText,
        saveTestTag = "save_goals_button",
        onSave = {
            val budget = toEnglishDigits(budgetText.replace(",", "").replace("،", "").trim()).toLongOrNull() ?: -1L
            val sleepH = toEnglishDigits(sleepHoursText.trim()).toLongOrNull() ?: -1L
            val workoutMin = toEnglishDigits(workoutMinText.trim()).toLongOrNull() ?: -1L
            when {
                budget !in 0L..100_000_000_000L -> errorText = "سقف بودجه هفتگی معتبر نیست."
                sleepH !in 3L..16L -> errorText = "هدف خواب روزانه باید بین ۳ تا ۱۶ ساعت باشد."
                workoutMin !in 10L..300L -> errorText = "هدف ورزش روزانه باید بین ۱۰ تا ۳۰۰ دقیقه باشد."
                else -> {
                    errorText = null
                    onSave(
                        initial.copy(
                            weeklyBudgetGoal = budget,
                            dailySleepGoalMinutes = sleepH * 60L,
                            dailyWorkoutGoalMinutes = workoutMin,
                        )
                    )
                }
            }
        },
        onDismiss = onDismiss,
    ) {
        OutlinedTextField(
            value = budgetText,
            onValueChange = { budgetText = it; errorText = null },
            label = { Text("سقف هزینه هفتگی (تومان)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = sleepHoursText,
                onValueChange = { sleepHoursText = it; errorText = null },
                label = { Text("هدف خواب (ساعت)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = workoutMinText,
                onValueChange = { workoutMinText = it; errorText = null },
                label = { Text("هدف ورزش (دقیقه)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
        }
    }
}
