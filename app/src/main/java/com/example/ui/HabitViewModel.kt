package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Calendar2027
import com.example.data.GoalRecord
import com.example.data.HabitRecord
import com.example.data.HabitRepository
import com.example.data.TrackerMetaRecord
import com.example.data.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TrackerSnapshot(
    val habits: List<HabitRecord>,
    val goals: List<GoalRecord>,
    val meta: TrackerMetaRecord?,
) {
    val habitsByMonth: Map<String, List<HabitRecord>> = habits.groupBy { it.monthKey }
    val goalsByMonth: Map<String, List<GoalRecord>> = goals.groupBy { it.monthKey }
}

sealed interface TrackerDialogState {
    data object None : TrackerDialogState
    data class AddHabit(val monthKey: String) : TrackerDialogState
    data class EditHabit(val habit: HabitRecord) : TrackerDialogState
    data class AddGoal(val monthKey: String) : TrackerDialogState
    data class EditGoal(val goal: GoalRecord) : TrackerDialogState
    data object ClearOptions : TrackerDialogState
    data object AccountInfo : TrackerDialogState
}

class HabitViewModel(
    private val repository: HabitRepository,
    private val currentUserId: String,
) : ViewModel() {

    private val _activeTab = MutableStateFlow("Jan")
    val activeTab: StateFlow<String> = _activeTab.asStateFlow()

    private val _dialogState = MutableStateFlow<TrackerDialogState>(TrackerDialogState.None)
    val dialogState: StateFlow<TrackerDialogState> = _dialogState.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private var appliedInitialTab = false

    val trackerState: StateFlow<UiState<TrackerSnapshot>> = combine(
        repository.observeHabits(currentUserId),
        repository.observeGoals(currentUserId),
        repository.observeMeta(currentUserId),
    ) { habits, goals, meta ->
        if (!appliedInitialTab && meta?.activeTab != null) {
            val tab = meta.activeTab
            if (tab == "Overview" || tab == "Awards" || Calendar2027.MONTHS.any { it.key == tab }) {
                _activeTab.value = tab
                appliedInitialTab = true
            }
        }
        UiState.Success(TrackerSnapshot(habits = habits, goals = goals, meta = meta)) as UiState<TrackerSnapshot>
    }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing tracker data", rootError)
            emit(UiState.Error(rootError.message ?: "Unable to sync your 2027 tracker data."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    init {
        viewModelScope.launch {
            repository.ensureSeeded(currentUserId)
                .onFailure { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "Couldn't initialize starter habits")
                }
        }
    }

    fun selectTab(tabKey: String) {
        if (tabKey != "Overview" && tabKey != "Awards" && Calendar2027.MONTHS.none { it.key == tabKey }) return
        _activeTab.value = tabKey
        viewModelScope.launch {
            repository.saveActiveTab(tabKey)
        }
    }

    fun openDialog(state: TrackerDialogState) {
        _dialogState.value = state
    }

    fun dismissDialog() {
        _dialogState.value = TrackerDialogState.None
    }

    fun toggleHabitDay(habit: HabitRecord, dayNumber: Int) {
        viewModelScope.launch {
            repository.toggleHabitDay(habit, dayNumber)
                .onFailure { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "Failed to update check")
                }
        }
    }

    fun addHabit(monthKey: String, name: String, target: Int, allMonths: Boolean) {
        val current = (trackerState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.addHabit(
                monthKey = monthKey,
                rawName = name,
                rawTarget = target,
                allMonths = allMonths,
                existingByMonth = current.habitsByMonth,
            )
            _isBusy.value = false
            result
                .onSuccess {
                    dismissDialog()
                    val label = if (allMonths) "all 12 months" else Calendar2027.monthByKey(monthKey).name
                    _toastMessage.tryEmit("Added \"${name.trim()}\" to $label")
                }
                .onFailure { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "Failed to add habit")
                }
        }
    }

    fun updateHabit(habit: HabitRecord, name: String, target: Int, applyToAllMonths: Boolean) {
        val current = (trackerState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateHabit(
                habit = habit,
                rawName = name,
                rawTarget = target,
                applyToAllMonths = applyToAllMonths,
                allHabits = current.habits,
            )
            _isBusy.value = false
            result
                .onSuccess {
                    dismissDialog()
                    val scopeText = if (applyToAllMonths) "across matching months" else "for ${Calendar2027.monthByKey(habit.monthKey).name}"
                    _toastMessage.tryEmit("Updated \"${name.trim()}\" $scopeText")
                }
                .onFailure { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "Failed to update habit")
                }
        }
    }

    fun deleteHabit(habit: HabitRecord, deleteFromAllMonths: Boolean) {
        val current = (trackerState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteHabit(
                habit = habit,
                deleteFromAllMonths = deleteFromAllMonths,
                allHabits = current.habits,
            )
            _isBusy.value = false
            result
                .onSuccess {
                    dismissDialog()
                    _toastMessage.tryEmit(
                        if (deleteFromAllMonths) "Deleted \"${habit.name}\" from all matching months"
                        else "Deleted \"${habit.name}\""
                    )
                }
                .onFailure { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "Failed to delete habit")
                }
        }
    }

    fun toggleGoalDone(goal: GoalRecord) {
        viewModelScope.launch {
            repository.toggleGoalDone(goal)
                .onFailure { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "Failed to update goal")
                }
        }
    }

    fun addGoal(monthKey: String, text: String, allMonths: Boolean) {
        val current = (trackerState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.addGoal(
                monthKey = monthKey,
                rawText = text,
                allMonths = allMonths,
                existingByMonth = current.goalsByMonth,
            )
            _isBusy.value = false
            result
                .onSuccess {
                    dismissDialog()
                    val label = if (allMonths) "all 12 months" else Calendar2027.monthByKey(monthKey).name
                    _toastMessage.tryEmit("Added goal to $label")
                }
                .onFailure { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "Failed to add goal")
                }
        }
    }

    fun updateGoal(goal: GoalRecord, text: String, done: Boolean, applyTextToAllMonths: Boolean) {
        val current = (trackerState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateGoal(
                goal = goal,
                rawText = text,
                done = done,
                applyTextToAllMonths = applyTextToAllMonths,
                allGoals = current.goals,
            )
            _isBusy.value = false
            result
                .onSuccess {
                    dismissDialog()
                    _toastMessage.tryEmit(
                        if (applyTextToAllMonths) "Updated goal across matching months"
                        else "Updated monthly goal"
                    )
                }
                .onFailure { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "Failed to update goal")
                }
        }
    }

    fun deleteGoal(goal: GoalRecord, deleteFromAllMonths: Boolean) {
        val current = (trackerState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteGoal(
                goal = goal,
                deleteFromAllMonths = deleteFromAllMonths,
                allGoals = current.goals,
            )
            _isBusy.value = false
            result
                .onSuccess {
                    dismissDialog()
                    _toastMessage.tryEmit(
                        if (deleteFromAllMonths) "Deleted goal from all matching months"
                        else "Deleted monthly goal"
                    )
                }
                .onFailure { err ->
                    _toastMessage.tryEmit(err.localizedMessage ?: "Failed to delete goal")
                }
        }
    }

    fun loadDemoData() {
        val current = (trackerState.value as? UiState.Success)?.data ?: return
        if (current.habits.isEmpty() && current.goals.isEmpty()) {
            _toastMessage.tryEmit("Add a habit or reset defaults before loading demo data")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.loadDemoData(current.habits, current.goals)
            _isBusy.value = false
            result
                .onSuccess { _toastMessage.tryEmit("Demo progress loaded across 2027") }
                .onFailure { err -> _toastMessage.tryEmit(err.localizedMessage ?: "Failed to load demo data") }
        }
    }

    fun clearAllChecks() {
        val current = (trackerState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.clearAllChecks(current.habits, current.goals)
            _isBusy.value = false
            result
                .onSuccess {
                    dismissDialog()
                    _toastMessage.tryEmit("Cleared all completed checks")
                }
                .onFailure { err -> _toastMessage.tryEmit(err.localizedMessage ?: "Failed to clear checks") }
        }
    }

    fun resetToDefaults() {
        val current = (trackerState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.resetToDefaults(current.habits, current.goals)
            _isBusy.value = false
            result
                .onSuccess {
                    dismissDialog()
                    _toastMessage.tryEmit("Reset 2027 habits & goals to defaults")
                }
                .onFailure { err -> _toastMessage.tryEmit(err.localizedMessage ?: "Failed to reset tracker") }
        }
    }

    fun retrySeed() {
        viewModelScope.launch {
            repository.ensureSeeded(currentUserId)
        }
    }

    private companion object {
        const val TAG = "HabitVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
