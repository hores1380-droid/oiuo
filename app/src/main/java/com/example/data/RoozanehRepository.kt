package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class RoozanehRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("کاربر باید ابتدا با حساب گوگل وارد شود.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private inline fun <reified T> observeUserCollection(
        userId: String,
        subcollection: String,
    ): Flow<List<T>> = flow {
        val path = "users/$userId/$subcollection"
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            userDoc(userId).collection(subcollection)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        T::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSleepLogs(userId: String): Flow<List<SleepLog>> =
        observeUserCollection(userId, "sleepLogs")

    fun observeShoppingItems(userId: String): Flow<List<ShoppingItem>> =
        observeUserCollection(userId, "shoppingItems")

    fun observeWorkouts(userId: String): Flow<List<Workout>> =
        observeUserCollection(userId, "workouts")

    fun observeActivities(userId: String): Flow<List<DailyActivity>> =
        observeUserCollection(userId, "activities")

    fun observeTransactions(userId: String): Flow<List<Transaction>> =
        observeUserCollection(userId, "transactions")

    fun observeGoals(userId: String): Flow<UserGoals> = flow {
        val path = "users/$userId/settings/goals"
        if (userId.isBlank()) {
            emit(UserGoals())
            return@flow
        }
        emitAll(
            userDoc(userId).collection("settings").document("goals")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        UserGoals::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: UserGoals(userId = userId)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    private suspend fun runMutation(
        op: OperationType,
        pathProvider: (String) -> String,
        block: suspend (uid: String) -> Unit,
    ): Result<Unit> {
        var docPath = "unauthenticated"
        return try {
            val uid = requireUserId()
            docPath = pathProvider(uid)
            block(uid)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, op, docPath)
            Result.failure(e)
        }
    }

    // --- Sleep Logs ---
    suspend fun saveSleepLog(log: SleepLog): Result<Unit> {
        val isCreate = log.id.isBlank()
        val op = if (isCreate) OperationType.CREATE else OperationType.UPDATE
        return runMutation(
            op = op,
            pathProvider = { uid -> "users/$uid/sleepLogs/${log.id.ifBlank { "new" }}" }
        ) { uid ->
            require(log.dateKey.length == 10) { "تاریخ خواب نامعتبر است." }
            require(log.durationMinutes in 0L..1440L) { "مدت خواب نامعتبر است." }
            require(log.quality in 1L..5L) { "کیفیت خواب باید بین ۱ تا ۵ باشد." }
            val noteClean = log.note?.trim()?.take(300)
            val col = userDoc(uid).collection("sleepLogs")
            if (isCreate) {
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "dateKey" to log.dateKey,
                    "bedtime" to log.bedtime.trim(),
                    "wakeTime" to log.wakeTime.trim(),
                    "durationMinutes" to log.durationMinutes,
                    "quality" to log.quality,
                    "note" to noteClean?.takeIf { it.isNotEmpty() },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                col.document().set(payload).await()
            } else {
                val updateMap = mapOf<String, Any>(
                    "dateKey" to log.dateKey,
                    "bedtime" to log.bedtime.trim(),
                    "wakeTime" to log.wakeTime.trim(),
                    "durationMinutes" to log.durationMinutes,
                    "quality" to log.quality,
                    "note" to (noteClean ?: ""),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                col.document(log.id).update(updateMap).await()
            }
        }
    }

    suspend fun deleteSleepLog(logId: String): Result<Unit> =
        runMutation(OperationType.DELETE, { uid -> "users/$uid/sleepLogs/$logId" }) { uid ->
            require(logId.isNotBlank())
            userDoc(uid).collection("sleepLogs").document(logId).delete().await()
        }

    // --- Shopping Items ---
    suspend fun saveShoppingItem(item: ShoppingItem): Result<Unit> {
        val isCreate = item.id.isBlank()
        val op = if (isCreate) OperationType.CREATE else OperationType.UPDATE
        return runMutation(
            op = op,
            pathProvider = { uid -> "users/$uid/shoppingItems/${item.id.ifBlank { "new" }}" }
        ) { uid ->
            val titleClean = item.title.trim()
            val qtyClean = item.quantity.trim().ifBlank { "۱ عدد" }.take(40)
            require(titleClean.length in 1..120) { "عنوان کالا را وارد کنید." }
            require(item.estimatedPrice in 0L..100_000_000_000L) { "قیمت تخمینی نامعتبر است." }
            val noteClean = item.note?.trim()?.take(300)
            val col = userDoc(uid).collection("shoppingItems")
            if (isCreate) {
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "title" to titleClean,
                    "category" to ShoppingCategory.fromRaw(item.category).name,
                    "quantity" to qtyClean,
                    "estimatedPrice" to item.estimatedPrice,
                    "purchased" to item.purchased,
                    "priority" to PriorityLevel.fromRaw(item.priority).name,
                    "note" to noteClean?.takeIf { it.isNotEmpty() },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                col.document().set(payload).await()
            } else {
                val updateMap = mapOf<String, Any>(
                    "title" to titleClean,
                    "category" to ShoppingCategory.fromRaw(item.category).name,
                    "quantity" to qtyClean,
                    "estimatedPrice" to item.estimatedPrice,
                    "purchased" to item.purchased,
                    "priority" to PriorityLevel.fromRaw(item.priority).name,
                    "note" to (noteClean ?: ""),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                col.document(item.id).update(updateMap).await()
            }
        }
    }

    suspend fun toggleShoppingPurchased(itemId: String, purchased: Boolean): Result<Unit> =
        runMutation(OperationType.UPDATE, { uid -> "users/$uid/shoppingItems/$itemId" }) { uid ->
            require(itemId.isNotBlank())
            userDoc(uid).collection("shoppingItems").document(itemId).update(
                mapOf(
                    "purchased" to purchased,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun deleteShoppingItem(itemId: String): Result<Unit> =
        runMutation(OperationType.DELETE, { uid -> "users/$uid/shoppingItems/$itemId" }) { uid ->
            require(itemId.isNotBlank())
            userDoc(uid).collection("shoppingItems").document(itemId).delete().await()
        }

    suspend fun clearPurchasedShoppingItems(itemIds: List<String>): Result<Unit> =
        runMutation(OperationType.DELETE, { uid -> "users/$uid/shoppingItems" }) { uid ->
            if (itemIds.isEmpty()) return@runMutation
            val col = userDoc(uid).collection("shoppingItems")
            val batch = db.batch()
            itemIds.filter { it.isNotBlank() }.forEach { id ->
                batch.delete(col.document(id))
            }
            batch.commit().await()
        }

    // --- Workouts ---
    suspend fun saveWorkout(workout: Workout): Result<Unit> {
        val isCreate = workout.id.isBlank()
        val op = if (isCreate) OperationType.CREATE else OperationType.UPDATE
        return runMutation(
            op = op,
            pathProvider = { uid -> "users/$uid/workouts/${workout.id.ifBlank { "new" }}" }
        ) { uid ->
            val titleClean = workout.title.trim()
            require(titleClean.length in 1..120) { "عنوان تمرین را وارد کنید." }
            require(workout.dateKey.length == 10) { "تاریخ تمرین نامعتبر است." }
            require(workout.durationMinutes in 1L..600L) { "مدت تمرین باید بین ۱ تا ۶۰۰ دقیقه باشد." }
            require(workout.calories in 0L..10_000L) { "کالری نامعتبر است." }
            val noteClean = workout.note?.trim()?.take(300)
            val col = userDoc(uid).collection("workouts")
            if (isCreate) {
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "title" to titleClean,
                    "workoutType" to WorkoutType.fromRaw(workout.workoutType).name,
                    "dateKey" to workout.dateKey,
                    "durationMinutes" to workout.durationMinutes,
                    "calories" to workout.calories,
                    "completed" to workout.completed,
                    "note" to noteClean?.takeIf { it.isNotEmpty() },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                col.document().set(payload).await()
            } else {
                val updateMap = mapOf<String, Any>(
                    "title" to titleClean,
                    "workoutType" to WorkoutType.fromRaw(workout.workoutType).name,
                    "dateKey" to workout.dateKey,
                    "durationMinutes" to workout.durationMinutes,
                    "calories" to workout.calories,
                    "completed" to workout.completed,
                    "note" to (noteClean ?: ""),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                col.document(workout.id).update(updateMap).await()
            }
        }
    }

    suspend fun toggleWorkoutCompleted(workoutId: String, completed: Boolean): Result<Unit> =
        runMutation(OperationType.UPDATE, { uid -> "users/$uid/workouts/$workoutId" }) { uid ->
            require(workoutId.isNotBlank())
            userDoc(uid).collection("workouts").document(workoutId).update(
                mapOf(
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun deleteWorkout(workoutId: String): Result<Unit> =
        runMutation(OperationType.DELETE, { uid -> "users/$uid/workouts/$workoutId" }) { uid ->
            require(workoutId.isNotBlank())
            userDoc(uid).collection("workouts").document(workoutId).delete().await()
        }

    // --- Daily Activities ---
    suspend fun saveActivity(activity: DailyActivity): Result<Unit> {
        val isCreate = activity.id.isBlank()
        val op = if (isCreate) OperationType.CREATE else OperationType.UPDATE
        return runMutation(
            op = op,
            pathProvider = { uid -> "users/$uid/activities/${activity.id.ifBlank { "new" }}" }
        ) { uid ->
            val titleClean = activity.title.trim()
            require(titleClean.length in 1..120) { "عنوان فعالیت را وارد کنید." }
            require(activity.dateKey.length == 10) { "تاریخ فعالیت نامعتبر است." }
            val slotClean = activity.timeSlot?.trim()?.take(10)
            val noteClean = activity.note?.trim()?.take(300)
            val col = userDoc(uid).collection("activities")
            if (isCreate) {
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "title" to titleClean,
                    "category" to ActivityCategory.fromRaw(activity.category).name,
                    "dateKey" to activity.dateKey,
                    "timeSlot" to slotClean?.takeIf { it.isNotEmpty() },
                    "priority" to PriorityLevel.fromRaw(activity.priority).name,
                    "completed" to activity.completed,
                    "note" to noteClean?.takeIf { it.isNotEmpty() },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                col.document().set(payload).await()
            } else {
                val updateMap = mapOf<String, Any>(
                    "title" to titleClean,
                    "category" to ActivityCategory.fromRaw(activity.category).name,
                    "dateKey" to activity.dateKey,
                    "timeSlot" to (slotClean ?: ""),
                    "priority" to PriorityLevel.fromRaw(activity.priority).name,
                    "completed" to activity.completed,
                    "note" to (noteClean ?: ""),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                col.document(activity.id).update(updateMap).await()
            }
        }
    }

    suspend fun toggleActivityCompleted(activityId: String, completed: Boolean): Result<Unit> =
        runMutation(OperationType.UPDATE, { uid -> "users/$uid/activities/$activityId" }) { uid ->
            require(activityId.isNotBlank())
            userDoc(uid).collection("activities").document(activityId).update(
                mapOf(
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun deleteActivity(activityId: String): Result<Unit> =
        runMutation(OperationType.DELETE, { uid -> "users/$uid/activities/$activityId" }) { uid ->
            require(activityId.isNotBlank())
            userDoc(uid).collection("activities").document(activityId).delete().await()
        }

    // --- Weekly Budget Transactions ---
    suspend fun saveTransaction(tx: Transaction): Result<Unit> {
        val isCreate = tx.id.isBlank()
        val op = if (isCreate) OperationType.CREATE else OperationType.UPDATE
        return runMutation(
            op = op,
            pathProvider = { uid -> "users/$uid/transactions/${tx.id.ifBlank { "new" }}" }
        ) { uid ->
            val titleClean = tx.title.trim()
            require(titleClean.length in 1..120) { "شرح تراکنش را وارد کنید." }
            require(tx.amount in 1L..100_000_000_000L) { "مبلغ باید بزرگ‌تر از صفر باشد." }
            require(tx.dateKey.length == 10 && tx.weekStartKey.length == 10) { "تاریخ تراکنش نامعتبر است." }
            val noteClean = tx.note?.trim()?.take(300)
            val col = userDoc(uid).collection("transactions")
            if (isCreate) {
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "title" to titleClean,
                    "txType" to TransactionType.fromRaw(tx.txType).name,
                    "category" to TransactionCategory.fromRaw(tx.category).name,
                    "amount" to tx.amount,
                    "dateKey" to tx.dateKey,
                    "weekStartKey" to tx.weekStartKey,
                    "note" to noteClean?.takeIf { it.isNotEmpty() },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                col.document().set(payload).await()
            } else {
                val updateMap = mapOf<String, Any>(
                    "title" to titleClean,
                    "txType" to TransactionType.fromRaw(tx.txType).name,
                    "category" to TransactionCategory.fromRaw(tx.category).name,
                    "amount" to tx.amount,
                    "dateKey" to tx.dateKey,
                    "weekStartKey" to tx.weekStartKey,
                    "note" to (noteClean ?: ""),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                col.document(tx.id).update(updateMap).await()
            }
        }
    }

    suspend fun deleteTransaction(txId: String): Result<Unit> =
        runMutation(OperationType.DELETE, { uid -> "users/$uid/transactions/$txId" }) { uid ->
            require(txId.isNotBlank())
            userDoc(uid).collection("transactions").document(txId).delete().await()
        }

    // --- User Goals ---
    suspend fun saveGoals(goals: UserGoals): Result<Unit> =
        runMutation(OperationType.WRITE, { uid -> "users/$uid/settings/goals" }) { uid ->
            require(goals.weeklyBudgetGoal in 0L..100_000_000_000L) { "سقف بودجه هفتگی نامعتبر است." }
            require(goals.dailySleepGoalMinutes in 180L..960L) { "هدف خواب باید بین ۳ تا ۱۶ ساعت باشد." }
            require(goals.dailyWorkoutGoalMinutes in 10L..300L) { "هدف ورزش باید بین ۱۰ تا ۳۰۰ دقیقه باشد." }
            val ref = userDoc(uid).collection("settings").document("goals")
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "weeklyBudgetGoal" to goals.weeklyBudgetGoal,
                        "dailySleepGoalMinutes" to goals.dailySleepGoalMinutes,
                        "dailyWorkoutGoalMinutes" to goals.dailyWorkoutGoalMinutes,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "weeklyBudgetGoal" to goals.weeklyBudgetGoal,
                        "dailySleepGoalMinutes" to goals.dailySleepGoalMinutes,
                        "dailyWorkoutGoalMinutes" to goals.dailyWorkoutGoalMinutes,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
        }
}
