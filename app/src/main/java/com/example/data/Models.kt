package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PriorityLevel(val labelFa: String) {
    HIGH("مهم"),
    NORMAL("معمولی"),
    LOW("کم‌اهمیت");

    companion object {
        fun fromRaw(raw: String?): PriorityLevel =
            entries.firstOrNull { it.name == raw } ?: NORMAL
    }
}

enum class ShoppingCategory(val labelFa: String) {
    GROCERIES("خواربار"),
    HOME("خانه"),
    HEALTH("سلامت"),
    TECH("فناوری"),
    PERSONAL("شخصی"),
    OTHER("سایر");

    companion object {
        fun fromRaw(raw: String?): ShoppingCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class WorkoutType(val labelFa: String) {
    RUNNING("دویدن"),
    WALKING("پیاده‌روی"),
    GYM("باشگاه"),
    YOGA("یوگا"),
    CYCLING("دوچرخه‌سواری"),
    SWIMMING("شنا"),
    HOME("ورزش در خانه"),
    OTHER("سایر");

    companion object {
        fun fromRaw(raw: String?): WorkoutType =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class ActivityCategory(val labelFa: String) {
    WORK("کار"),
    STUDY("مطالعه"),
    FAMILY("خانواده"),
    HEALTH("سلامت"),
    PERSONAL("شخصی"),
    ERRAND("کار بیرون"),
    OTHER("سایر");

    companion object {
        fun fromRaw(raw: String?): ActivityCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class TransactionType(val labelFa: String) {
    INCOME("درآمد"),
    EXPENSE("هزینه");

    companion object {
        fun fromRaw(raw: String?): TransactionType =
            entries.firstOrNull { it.name == raw } ?: EXPENSE
    }
}

enum class TransactionCategory(val labelFa: String, val isIncomeDefault: Boolean = false) {
    SALARY("حقوق", true),
    FREELANCE("درآمد جانبی", true),
    GIFT("هدیه", true),
    FOOD("خوراک"),
    SHOPPING("خرید"),
    TRANSPORT("حمل‌ونقل"),
    BILLS("قبوض"),
    HEALTH("درمان و سلامت"),
    FUN("تفریح"),
    OTHER("سایر");

    companion object {
        val incomeCategories = listOf(SALARY, FREELANCE, GIFT, OTHER)
        val expenseCategories = listOf(FOOD, SHOPPING, TRANSPORT, BILLS, HEALTH, FUN, OTHER)

        fun fromRaw(raw: String?): TransactionCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

@Keep
@IgnoreExtraProperties
data class SleepLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val bedtime: String = "23:30",
    val wakeTime: String = "07:00",
    val durationMinutes: Long = 450L,
    val quality: Long = 4L,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ShoppingItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = ShoppingCategory.GROCERIES.name,
    val quantity: String = "۱ عدد",
    val estimatedPrice: Long = 0L,
    val purchased: Boolean = false,
    val priority: String = PriorityLevel.NORMAL.name,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val categoryEnum: ShoppingCategory get() = ShoppingCategory.fromRaw(category)
    val priorityEnum: PriorityLevel get() = PriorityLevel.fromRaw(priority)
}

@Keep
@IgnoreExtraProperties
data class Workout(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val workoutType: String = WorkoutType.WALKING.name,
    val dateKey: String = "",
    val durationMinutes: Long = 30L,
    val calories: Long = 0L,
    val completed: Boolean = false,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val typeEnum: WorkoutType get() = WorkoutType.fromRaw(workoutType)
}

@Keep
@IgnoreExtraProperties
data class DailyActivity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = ActivityCategory.PERSONAL.name,
    val dateKey: String = "",
    val timeSlot: String? = null,
    val priority: String = PriorityLevel.NORMAL.name,
    val completed: Boolean = false,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val categoryEnum: ActivityCategory get() = ActivityCategory.fromRaw(category)
    val priorityEnum: PriorityLevel get() = PriorityLevel.fromRaw(priority)
}

@Keep
@IgnoreExtraProperties
data class Transaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val txType: String = TransactionType.EXPENSE.name,
    val category: String = TransactionCategory.FOOD.name,
    val amount: Long = 0L,
    val dateKey: String = "",
    val weekStartKey: String = "",
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val typeEnum: TransactionType get() = TransactionType.fromRaw(txType)
    val categoryEnum: TransactionCategory get() = TransactionCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class UserGoals(
    @DocumentId val id: String = "",
    val userId: String = "",
    val weeklyBudgetGoal: Long = 5_000_000L,
    val dailySleepGoalMinutes: Long = 480L,
    val dailyWorkoutGoalMinutes: Long = 45L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
