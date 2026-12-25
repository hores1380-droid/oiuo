package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DailyActivity
import com.example.data.RoozanehRepository
import com.example.data.ShoppingItem
import com.example.data.SleepLog
import com.example.data.Transaction
import com.example.data.UserGoals
import com.example.data.Workout
import com.example.data.friendlyFirestoreErrorMessage
import com.example.util.shiftDateKey
import com.example.util.todayDateKey
import com.example.util.weekStartDateKey
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class MainViewModel(
    private val repository: RoozanehRepository,
    val currentUserId: String,
) : ViewModel() {

    private val _selectedDateKey = MutableStateFlow(todayDateKey())
    val selectedDateKey: StateFlow<String> = _selectedDateKey.asStateFlow()

    private val _selectedWeekStartKey = MutableStateFlow(weekStartDateKey(todayDateKey()))
    val selectedWeekStartKey: StateFlow<String> = _selectedWeekStartKey.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private fun <T> Flow<T>.toUiStateFlow(tag: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Stream error in $tag", rootError)
                emit(UiState.Error(friendlyFirestoreErrorMessage(rootError)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    val sleepLogsState: StateFlow<UiState<List<SleepLog>>> =
        repository.observeSleepLogs(currentUserId)
            .map { list -> list.sortedByDescending { it.dateKey } }
            .toUiStateFlow("sleepLogs")

    val shoppingItemsState: StateFlow<UiState<List<ShoppingItem>>> =
        repository.observeShoppingItems(currentUserId)
            .map { list ->
                list.sortedWith(
                    compareBy<ShoppingItem> { it.purchased }
                        .thenByDescending { it.createdAt?.seconds ?: 0L }
                )
            }
            .toUiStateFlow("shoppingItems")

    val workoutsState: StateFlow<UiState<List<Workout>>> =
        repository.observeWorkouts(currentUserId)
            .map { list ->
                list.sortedWith(
                    compareByDescending<Workout> { it.dateKey }
                        .thenBy { it.completed }
                )
            }
            .toUiStateFlow("workouts")

    val activitiesState: StateFlow<UiState<List<DailyActivity>>> =
        repository.observeActivities(currentUserId)
            .map { list ->
                list.sortedWith(
                    compareBy<DailyActivity> { it.completed }
                        .thenBy { it.timeSlot ?: "99:99" }
                        .thenByDescending { it.createdAt?.seconds ?: 0L }
                )
            }
            .toUiStateFlow("activities")

    val transactionsState: StateFlow<UiState<List<Transaction>>> =
        repository.observeTransactions(currentUserId)
            .map { list ->
                list.sortedWith(
                    compareByDescending<Transaction> { it.dateKey }
                        .thenByDescending { it.createdAt?.seconds ?: 0L }
                )
            }
            .toUiStateFlow("transactions")

    val goalsState: StateFlow<UiState<UserGoals>> =
        repository.observeGoals(currentUserId)
            .toUiStateFlow("goals")

    fun selectDate(dateKey: String) {
        _selectedDateKey.value = dateKey
    }

    fun shiftSelectedWeek(deltaWeeks: Int) {
        _selectedWeekStartKey.value = shiftDateKey(_selectedWeekStartKey.value, deltaWeeks * 7)
    }

    fun resetToCurrentWeek() {
        _selectedWeekStartKey.value = weekStartDateKey(todayDateKey())
    }

    private fun launchSave(successMessage: String?, onDone: () -> Unit = {}, action: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = action()
            _isSaving.value = false
            result.onSuccess {
                if (successMessage != null) _snackbarEvents.tryEmit(successMessage)
                onDone()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(friendlyFirestoreErrorMessage(err))
            }
        }
    }

    // --- Sleep ---
    fun saveSleepLog(log: SleepLog, onDone: () -> Unit = {}) {
        launchSave("گزارش خواب ذخیره شد.", onDone) { repository.saveSleepLog(log) }
    }

    fun deleteSleepLog(logId: String) {
        launchSave("گزارش خواب حذف شد.") { repository.deleteSleepLog(logId) }
    }

    // --- Shopping ---
    fun saveShoppingItem(item: ShoppingItem, onDone: () -> Unit = {}) {
        launchSave("کالا ذخیره شد.", onDone) { repository.saveShoppingItem(item) }
    }

    fun toggleShoppingPurchased(item: ShoppingItem) {
        launchSave(null) { repository.toggleShoppingPurchased(item.id, !item.purchased) }
    }

    fun deleteShoppingItem(itemId: String) {
        launchSave("کالا از لیست حذف شد.") { repository.deleteShoppingItem(itemId) }
    }

    fun clearPurchasedItems(items: List<ShoppingItem>) {
        val ids = items.filter { it.purchased }.map { it.id }
        if (ids.isEmpty()) return
        launchSave("موارد خریداری‌شده پاک شد.") { repository.clearPurchasedShoppingItems(ids) }
    }

    // --- Workouts ---
    fun saveWorkout(workout: Workout, onDone: () -> Unit = {}) {
        launchSave("تمرین ورزشی ذخیره شد.", onDone) { repository.saveWorkout(workout) }
    }

    fun toggleWorkoutCompleted(workout: Workout) {
        launchSave(null) { repository.toggleWorkoutCompleted(workout.id, !workout.completed) }
    }

    fun deleteWorkout(workoutId: String) {
        launchSave("تمرین حذف شد.") { repository.deleteWorkout(workoutId) }
    }

    // --- Activities ---
    fun saveActivity(activity: DailyActivity, onDone: () -> Unit = {}) {
        launchSave("فعالیت ذخیره شد.", onDone) { repository.saveActivity(activity) }
    }

    fun toggleActivityCompleted(activity: DailyActivity) {
        launchSave(null) { repository.toggleActivityCompleted(activity.id, !activity.completed) }
    }

    fun deleteActivity(activityId: String) {
        launchSave("فعالیت حذف شد.") { repository.deleteActivity(activityId) }
    }

    // --- Transactions ---
    fun saveTransaction(tx: Transaction, onDone: () -> Unit = {}) {
        launchSave("تراکنش ثبت شد.", onDone) { repository.saveTransaction(tx) }
    }

    fun deleteTransaction(txId: String) {
        launchSave("تراکنش حذف شد.") { repository.deleteTransaction(txId) }
    }

    // --- Goals ---
    fun saveGoals(goals: UserGoals, onDone: () -> Unit = {}) {
        launchSave("اهداف شخصی به‌روزرسانی شد.", onDone) { repository.saveGoals(goals) }
    }

    private companion object {
        const val TAG = "MainViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
