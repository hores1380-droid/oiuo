package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.signOutUser
import com.example.data.DailyActivity
import com.example.data.RoozanehRepository
import com.example.data.ShoppingItem
import com.example.data.SleepLog
import com.example.data.Transaction
import com.example.data.UserGoals
import com.example.data.Workout
import com.example.util.todayDateKey
import com.google.firebase.firestore.FirebaseFirestore

private data class NavTab(
    val titleRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
)

private val navTabs = listOf(
    NavTab(R.string.tab_today, Icons.Rounded.Home, Icons.Outlined.Home, "nav_today"),
    NavTab(R.string.tab_wellness, Icons.Rounded.FitnessCenter, Icons.Outlined.FitnessCenter, "nav_wellness"),
    NavTab(R.string.tab_shopping, Icons.Rounded.ShoppingBag, Icons.Outlined.ShoppingBag, "nav_shopping"),
    NavTab(R.string.tab_activities, Icons.Rounded.CheckCircle, Icons.Outlined.CheckCircle, "nav_activities"),
    NavTab(R.string.tab_budget, Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_budget"),
)

private sealed interface ActiveSheet {
    data class Sleep(val item: SleepLog? = null) : ActiveSheet
    data class Shopping(val item: ShoppingItem? = null) : ActiveSheet
    data class WorkoutSheet(val item: Workout? = null) : ActiveSheet
    data class ActivitySheet(val item: DailyActivity? = null) : ActiveSheet
    data class TransactionSheet(val item: Transaction? = null) : ActiveSheet
    data object Goals : ActiveSheet
    data object Account : ActiveSheet
}

private sealed interface PendingDelete {
    data class Sleep(val item: SleepLog) : PendingDelete
    data class Shopping(val item: ShoppingItem) : PendingDelete
    data class WorkoutItem(val item: Workout) : PendingDelete
    data class ActivityItem(val item: DailyActivity) : PendingDelete
    data class TransactionItem(val item: Transaction) : PendingDelete
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    currentUserId: String,
    displayName: String?,
    email: String?,
    onSignedOut: () -> Unit,
) {
    val vm: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MainViewModel(RoozanehRepository(db), currentUserId)
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(vm) {
        vm.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val sleepState by vm.sleepLogsState.collectAsStateWithLifecycle()
    val shoppingState by vm.shoppingItemsState.collectAsStateWithLifecycle()
    val workoutState by vm.workoutsState.collectAsStateWithLifecycle()
    val activitiesState by vm.activitiesState.collectAsStateWithLifecycle()
    val transactionsState by vm.transactionsState.collectAsStateWithLifecycle()
    val goalsState by vm.goalsState.collectAsStateWithLifecycle()
    val selectedDateKey by vm.selectedDateKey.collectAsStateWithLifecycle()
    val selectedWeekStartKey by vm.selectedWeekStartKey.collectAsStateWithLifecycle()
    val isSaving by vm.isSaving.collectAsStateWithLifecycle()

    var currentTab by remember { mutableIntStateOf(0) }
    var wellnessSubTab by remember { mutableIntStateOf(0) }
    var activeSheet by remember { mutableStateOf<ActiveSheet?>(null) }
    var pendingDelete by remember { mutableStateOf<PendingDelete?>(null) }

    val sleepLogs = (sleepState as? UiState.Success)?.data.orEmpty()
    val shoppingItems = (shoppingState as? UiState.Success)?.data.orEmpty()
    val workouts = (workoutState as? UiState.Success)?.data.orEmpty()
    val activities = (activitiesState as? UiState.Success)?.data.orEmpty()
    val transactions = (transactionsState as? UiState.Success)?.data.orEmpty()
    val goals = (goalsState as? UiState.Success)?.data ?: UserGoals(userId = currentUserId)

    val isLoadingInitial = sleepState is UiState.Loading ||
        shoppingState is UiState.Loading ||
        workoutState is UiState.Loading ||
        activitiesState is UiState.Loading ||
        transactionsState is UiState.Loading

    val firstError = listOfNotNull(
        (sleepState as? UiState.Error)?.message,
        (shoppingState as? UiState.Error)?.message,
        (workoutState as? UiState.Error)?.message,
        (activitiesState as? UiState.Error)?.message,
        (transactionsState as? UiState.Error)?.message,
    ).firstOrNull()

    fun openContextualAdd() {
        activeSheet = when (currentTab) {
            0 -> ActiveSheet.ActivitySheet()
            1 -> if (wellnessSubTab == 0) ActiveSheet.Sleep() else ActiveSheet.WorkoutSheet()
            2 -> ActiveSheet.Shopping()
            3 -> ActiveSheet.ActivitySheet()
            else -> ActiveSheet.TransactionSheet()
        }
    }

    val fabLabel = when (currentTab) {
        0 -> "فعالیت جدید"
        1 -> if (wellnessSubTab == 0) "ثبت خواب" else "ثبت ورزش"
        2 -> "افزودن کالا"
        3 -> "افزودن فعالیت"
        else -> "ثبت تراکنش"
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = if (currentTab == 0) stringResource(R.string.app_name) else stringResource(navTabs[currentTab].titleRes),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = { activeSheet = ActiveSheet.Account },
                            modifier = Modifier.testTag("account_menu_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = stringResource(R.string.cd_account_menu),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                    ) {
                        navTabs.forEachIndexed { idx, tab ->
                            val selected = currentTab == idx
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = idx },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.titleRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.titleRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                    )
                                },
                                modifier = Modifier.testTag(tab.tag),
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (useRail) {
                    FloatingActionButton(
                        onClick = ::openContextualAdd,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("primary_fab"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.cd_add_item))
                    }
                } else {
                    ExtendedFloatingActionButton(
                        onClick = ::openContextualAdd,
                        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                        text = { Text(fabLabel) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("primary_fab"),
                    )
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        navTabs.forEachIndexed { idx, tab ->
                            val selected = currentTab == idx
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = idx },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.titleRes),
                                    )
                                },
                                label = { Text(stringResource(tab.titleRes)) },
                                modifier = Modifier.testTag(tab.tag),
                            )
                        }
                    }
                }

                Box(
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp),
                    ) {
                        when {
                            firstError != null && sleepLogs.isEmpty() && shoppingItems.isEmpty() && workouts.isEmpty() && activities.isEmpty() && transactions.isEmpty() -> {
                                ErrorStateView(
                                    message = firstError,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                            isLoadingInitial -> LoadingStateView()
                            currentTab == 0 -> TodayTab(
                                userName = displayName,
                                sleepLogs = sleepLogs,
                                shoppingItems = shoppingItems,
                                workouts = workouts,
                                activities = activities,
                                transactions = transactions,
                                goals = goals,
                                onQuickAddSleep = { activeSheet = ActiveSheet.Sleep() },
                                onQuickAddShopping = { activeSheet = ActiveSheet.Shopping() },
                                onQuickAddWorkout = { activeSheet = ActiveSheet.WorkoutSheet() },
                                onQuickAddActivity = { activeSheet = ActiveSheet.ActivitySheet() },
                                onQuickAddTransaction = { activeSheet = ActiveSheet.TransactionSheet() },
                                onToggleActivity = vm::toggleActivityCompleted,
                                onNavigateTab = { currentTab = it },
                            )
                            currentTab == 1 -> WellnessTab(
                                selectedSubTab = wellnessSubTab,
                                onSelectSubTab = { wellnessSubTab = it },
                                sleepLogs = sleepLogs,
                                workouts = workouts,
                                goals = goals,
                                onAddSleep = { activeSheet = ActiveSheet.Sleep() },
                                onEditSleep = { activeSheet = ActiveSheet.Sleep(it) },
                                onDeleteSleep = { pendingDelete = PendingDelete.Sleep(it) },
                                onAddWorkout = { activeSheet = ActiveSheet.WorkoutSheet() },
                                onEditWorkout = { activeSheet = ActiveSheet.WorkoutSheet(it) },
                                onToggleWorkout = vm::toggleWorkoutCompleted,
                                onDeleteWorkout = { pendingDelete = PendingDelete.WorkoutItem(it) },
                            )
                            currentTab == 2 -> ShoppingTab(
                                items = shoppingItems,
                                onAddItem = { activeSheet = ActiveSheet.Shopping() },
                                onEditItem = { activeSheet = ActiveSheet.Shopping(it) },
                                onTogglePurchased = vm::toggleShoppingPurchased,
                                onDeleteItem = { pendingDelete = PendingDelete.Shopping(it) },
                                onClearPurchased = { vm.clearPurchasedItems(shoppingItems) },
                            )
                            currentTab == 3 -> ActivitiesTab(
                                selectedDateKey = selectedDateKey,
                                onSelectDate = vm::selectDate,
                                activities = activities,
                                onAddActivity = { activeSheet = ActiveSheet.ActivitySheet() },
                                onEditActivity = { activeSheet = ActiveSheet.ActivitySheet(it) },
                                onToggleActivity = vm::toggleActivityCompleted,
                                onDeleteActivity = { pendingDelete = PendingDelete.ActivityItem(it) },
                            )
                            else -> BudgetTab(
                                selectedWeekStartKey = selectedWeekStartKey,
                                onPrevWeek = { vm.shiftSelectedWeek(-1) },
                                onNextWeek = { vm.shiftSelectedWeek(1) },
                                transactions = transactions,
                                goals = goals,
                                onAddTransaction = { activeSheet = ActiveSheet.TransactionSheet() },
                                onEditTransaction = { activeSheet = ActiveSheet.TransactionSheet(it) },
                                onDeleteTransaction = { pendingDelete = PendingDelete.TransactionItem(it) },
                            )
                        }
                    }
                }
            }
        }
    }

    // Active Modal Bottom Sheets
    when (val sheet = activeSheet) {
        is ActiveSheet.Sleep -> SleepFormSheet(
            initial = sheet.item,
            defaultDateKey = todayDateKey(),
            isSaving = isSaving,
            onSave = { log -> vm.saveSleepLog(log) { activeSheet = null } },
            onDismiss = { activeSheet = null },
        )
        is ActiveSheet.Shopping -> ShoppingFormSheet(
            initial = sheet.item,
            isSaving = isSaving,
            onSave = { item -> vm.saveShoppingItem(item) { activeSheet = null } },
            onDismiss = { activeSheet = null },
        )
        is ActiveSheet.WorkoutSheet -> WorkoutFormSheet(
            initial = sheet.item,
            defaultDateKey = todayDateKey(),
            isSaving = isSaving,
            onSave = { w -> vm.saveWorkout(w) { activeSheet = null } },
            onDismiss = { activeSheet = null },
        )
        is ActiveSheet.ActivitySheet -> ActivityFormSheet(
            initial = sheet.item,
            defaultDateKey = if (currentTab == 3) selectedDateKey else todayDateKey(),
            isSaving = isSaving,
            onSave = { a -> vm.saveActivity(a) { activeSheet = null } },
            onDismiss = { activeSheet = null },
        )
        is ActiveSheet.TransactionSheet -> TransactionFormSheet(
            initial = sheet.item,
            defaultDateKey = if (currentTab == 4 && selectedWeekStartKey != com.example.util.weekStartDateKey(todayDateKey())) selectedWeekStartKey else todayDateKey(),
            isSaving = isSaving,
            onSave = { tx -> vm.saveTransaction(tx) { activeSheet = null } },
            onDismiss = { activeSheet = null },
        )
        ActiveSheet.Goals -> GoalsFormSheet(
            initial = goals,
            isSaving = isSaving,
            onSave = { g -> vm.saveGoals(g) { activeSheet = null } },
            onDismiss = { activeSheet = null },
        )
        ActiveSheet.Account -> AccountMenuSheet(
            displayName = displayName,
            email = email,
            onEditGoals = { activeSheet = ActiveSheet.Goals },
            onSignOut = {
                signOutUser(credentialManager, scope, onSignedOut)
            },
            onDismiss = { activeSheet = null },
        )
        null -> Unit
    }

    // Confirm Delete Dialog
    pendingDelete?.let { target ->
        val message = when (target) {
            is PendingDelete.Sleep -> "آیا از حذف این گزارش خواب مطمئن هستید؟"
            is PendingDelete.Shopping -> "آیا «${target.item.title}» از لیست خرید حذف شود؟"
            is PendingDelete.WorkoutItem -> "آیا تمرین «${target.item.title}» حذف شود؟"
            is PendingDelete.ActivityItem -> "آیا فعالیت «${target.item.title}» حذف شود؟"
            is PendingDelete.TransactionItem -> "آیا تراکنش «${target.item.title}» حذف شود؟"
        }
        ConfirmDeleteDialog(
            title = "حذف مورد",
            message = message,
            onConfirm = {
                when (target) {
                    is PendingDelete.Sleep -> vm.deleteSleepLog(target.item.id)
                    is PendingDelete.Shopping -> vm.deleteShoppingItem(target.item.id)
                    is PendingDelete.WorkoutItem -> vm.deleteWorkout(target.item.id)
                    is PendingDelete.ActivityItem -> vm.deleteActivity(target.item.id)
                    is PendingDelete.TransactionItem -> vm.deleteTransaction(target.item.id)
                }
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}
