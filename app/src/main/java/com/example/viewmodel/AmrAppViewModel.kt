package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiCoachService
import com.example.ai.UserLifeContext
import com.example.data.AiChatMessage
import com.example.data.AiDailyPlan
import com.example.data.AiDomain
import com.example.data.FinanceCategory
import com.example.data.FinanceTransaction
import com.example.data.HydrationLog
import com.example.data.LifeRepository
import com.example.data.MealItem
import com.example.data.MealType
import com.example.data.ProjectItem
import com.example.data.ProjectStatus
import com.example.data.QuranWird
import com.example.data.TaskCategory
import com.example.data.TaskItem
import com.example.data.TaskPriority
import com.example.data.TransactionType
import com.example.data.WirdType
import com.example.data.WorkoutItem
import com.example.data.WorkoutType
import com.example.data.parseScheduleBlock
import com.example.data.todayDateKey
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "AmrAppViewModel"

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

sealed interface AiActionState {
    data object Idle : AiActionState
    data object Loading : AiActionState
    data class Streaming(val partialText: String) : AiActionState
    data class Error(val message: String) : AiActionState
}

class AmrAppViewModel(
    private val repository: LifeRepository,
    private val aiCoachService: AiCoachService = AiCoachService()
) : ViewModel() {

    private fun <T> Flow<T>.toSafeUiState(errorFallback: String): StateFlow<DataUiState<T>> =
        this.map<T, DataUiState<T>> { DataUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(DataUiState.Error(rootError.localizedMessage ?: errorFallback))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = DataUiState.Loading
            )

    val tasksState: StateFlow<DataUiState<List<TaskItem>>> =
        repository.observeTasks().toSafeUiState("تعذّر تحميل المهام.")

    val workoutsState: StateFlow<DataUiState<List<WorkoutItem>>> =
        repository.observeWorkouts().toSafeUiState("تعذّر تحميل التمارين.")

    val mealsState: StateFlow<DataUiState<List<MealItem>>> =
        repository.observeMeals().toSafeUiState("تعذّر تحميل الوجبات.")

    val hydrationState: StateFlow<DataUiState<HydrationLog?>> =
        repository.observeTodayHydration().toSafeUiState("تعذّر تحميل سجل الماء.")

    val quranState: StateFlow<DataUiState<List<QuranWird>>> =
        repository.observeQuranWirds().toSafeUiState("تعذّر تحميل الأوراد القرآنية.")

    val transactionsState: StateFlow<DataUiState<List<FinanceTransaction>>> =
        repository.observeTransactions().toSafeUiState("تعذّر تحميل المعاملات المالية.")

    val projectsState: StateFlow<DataUiState<List<ProjectItem>>> =
        repository.observeProjects().toSafeUiState("تعذّر تحميل المشروعات.")

    val aiMessagesState: StateFlow<DataUiState<List<AiChatMessage>>> =
        repository.observeAiMessages().toSafeUiState("تعذّر تحميل سجل المحادثة.")

    val latestPlanState: StateFlow<DataUiState<AiDailyPlan?>> =
        repository.observeLatestAiPlan().toSafeUiState("تعذّر تحميل الخطة اليومية.")

    private val _selectedAiDomain = MutableStateFlow(AiDomain.ALL)
    val selectedAiDomain: StateFlow<AiDomain> = _selectedAiDomain.asStateFlow()

    private val _chatState = MutableStateFlow<AiActionState>(AiActionState.Idle)
    val chatState: StateFlow<AiActionState> = _chatState.asStateFlow()

    private val _plannerState = MutableStateFlow<AiActionState>(AiActionState.Idle)
    val plannerState: StateFlow<AiActionState> = _plannerState.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun selectAiDomain(domain: AiDomain) {
        _selectedAiDomain.value = domain
    }

    private fun handleMutationResult(result: Result<Unit>, successMsg: String? = null) {
        result.fold(
            onSuccess = { if (successMsg != null) _feedbackMessage.value = successMsg },
            onFailure = { e -> _feedbackMessage.value = e.localizedMessage ?: "حدث خطأ أثناء الحفظ." }
        )
    }

    // --- Tasks ---

    fun addTask(
        title: String,
        notes: String,
        category: TaskCategory,
        priority: TaskPriority,
        scheduledTime: String
    ) {
        viewModelScope.launch {
            handleMutationResult(
                repository.addTask(title, notes, category, priority, scheduledTime),
                "تمت إضافة المهمة"
            )
        }
    }

    fun toggleTask(task: TaskItem) {
        viewModelScope.launch {
            handleMutationResult(repository.toggleTaskCompleted(task.id, !task.completed))
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            handleMutationResult(repository.deleteDocument("tasks", taskId), "تم حذف المهمة")
        }
    }

    // --- Workouts ---

    fun addWorkout(
        name: String,
        type: WorkoutType,
        sets: Int,
        reps: Int,
        durationMinutes: Int,
        caloriesBurned: Int
    ) {
        viewModelScope.launch {
            handleMutationResult(
                repository.addWorkout(name, type, sets, reps, durationMinutes, caloriesBurned),
                "تمت إضافة التمرين"
            )
        }
    }

    fun toggleWorkout(workout: WorkoutItem) {
        viewModelScope.launch {
            handleMutationResult(repository.toggleWorkoutCompleted(workout.id, !workout.completed))
        }
    }

    fun deleteWorkout(workoutId: String) {
        viewModelScope.launch {
            handleMutationResult(repository.deleteDocument("workouts", workoutId), "تم حذف التمرين")
        }
    }

    // --- Meals & Hydration ---

    fun addMeal(
        name: String,
        type: MealType,
        calories: Int,
        protein: Int,
        carbs: Int,
        fat: Int
    ) {
        viewModelScope.launch {
            handleMutationResult(
                repository.addMeal(name, type, calories, protein, carbs, fat),
                "تم تسجيل الوجبة"
            )
        }
    }

    fun deleteMeal(mealId: String) {
        viewModelScope.launch {
            handleMutationResult(repository.deleteDocument("meals", mealId), "تم حذف الوجبة")
        }
    }

    fun adjustWaterCups(delta: Int) {
        val current = (hydrationState.value as? DataUiState.Success)?.data
        val nextCups = ((current?.cups ?: 0) + delta).coerceIn(0, 30)
        val target = current?.targetCups ?: 8
        viewModelScope.launch {
            handleMutationResult(repository.updateHydration(nextCups, target))
        }
    }

    // --- Quran Wirds ---

    fun addQuranWird(
        wirdType: WirdType,
        surahName: String,
        juzNumber: Int,
        ayahRange: String,
        targetUnits: Int,
        notes: String
    ) {
        viewModelScope.launch {
            handleMutationResult(
                repository.addQuranWird(wirdType, surahName, juzNumber, ayahRange, targetUnits, notes),
                "تمت إضافة الورد القرآني"
            )
        }
    }

    fun stepQuranProgress(wird: QuranWird, delta: Int) {
        val nextUnits = (wird.completedUnits + delta).coerceIn(0, wird.targetUnits.coerceAtLeast(1))
        viewModelScope.launch {
            handleMutationResult(repository.updateQuranProgress(wird.id, nextUnits, wird.targetUnits))
        }
    }

    fun completeQuranWird(wird: QuranWird) {
        val nextUnits = if (wird.completed) 0 else wird.targetUnits
        viewModelScope.launch {
            handleMutationResult(repository.updateQuranProgress(wird.id, nextUnits, wird.targetUnits))
        }
    }

    fun deleteQuranWird(wirdId: String) {
        viewModelScope.launch {
            handleMutationResult(repository.deleteDocument("quran_wirds", wirdId), "تم حذف الورد")
        }
    }

    // --- Finance ---

    fun addTransaction(
        title: String,
        type: TransactionType,
        amount: Double,
        category: FinanceCategory,
        notes: String
    ) {
        viewModelScope.launch {
            handleMutationResult(
                repository.addTransaction(title, type, amount, category, notes),
                "تم تسجيل العملية المالية"
            )
        }
    }

    fun deleteTransaction(txId: String) {
        viewModelScope.launch {
            handleMutationResult(repository.deleteDocument("transactions", txId), "تم حذف العملية")
        }
    }

    // --- Projects ---

    fun addProject(title: String, description: String, deadline: String, milestones: List<String>) {
        viewModelScope.launch {
            handleMutationResult(
                repository.addProject(title, description, deadline, milestones),
                "تم إنشاء المشروع"
            )
        }
    }

    fun toggleProjectMilestone(project: ProjectItem, milestone: String) {
        val current = project.completedMilestones.toMutableList()
        if (milestone in current) current.remove(milestone) else current.add(milestone)
        viewModelScope.launch {
            handleMutationResult(repository.updateProjectProgress(project, current))
        }
    }

    fun setProjectStatus(project: ProjectItem, status: ProjectStatus) {
        viewModelScope.launch {
            handleMutationResult(repository.updateProjectProgress(project, project.completedMilestones, status))
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            handleMutationResult(repository.deleteDocument("projects", projectId), "تم حذف المشروع")
        }
    }

    // --- AI Coach & Automatic Daily Planner ---

    private fun currentLifeContext(): UserLifeContext {
        return UserLifeContext(
            tasks = (tasksState.value as? DataUiState.Success)?.data.orEmpty(),
            workouts = (workoutsState.value as? DataUiState.Success)?.data.orEmpty(),
            meals = (mealsState.value as? DataUiState.Success)?.data.orEmpty(),
            hydration = (hydrationState.value as? DataUiState.Success)?.data,
            quranWirds = (quranState.value as? DataUiState.Success)?.data.orEmpty(),
            transactions = (transactionsState.value as? DataUiState.Success)?.data.orEmpty(),
            projects = (projectsState.value as? DataUiState.Success)?.data.orEmpty()
        )
    }

    fun sendChatMessage(rawPrompt: String) {
        val text = rawPrompt.trim()
        if (text.isEmpty() || _chatState.value is AiActionState.Loading || _chatState.value is AiActionState.Streaming) {
            return
        }
        val domain = _selectedAiDomain.value
        val existingHistory = (aiMessagesState.value as? DataUiState.Success)?.data.orEmpty()

        viewModelScope.launch {
            _chatState.value = AiActionState.Loading
            repository.saveAiMessage("USER", domain, text)
            try {
                val reply = aiCoachService.streamChatReply(
                    userMessage = text,
                    domain = domain,
                    historyMessages = existingHistory,
                    lifeContext = currentLifeContext(),
                    onStreamChunk = { partial ->
                        _chatState.value = AiActionState.Streaming(partial)
                    }
                )
                if (reply.isNotBlank()) {
                    repository.saveAiMessage("MODEL", domain, reply)
                    _chatState.value = AiActionState.Idle
                } else {
                    _chatState.value = AiActionState.Error("لم يصل رد من المساعد الذكي. حاول مجدداً.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI chat timed out after fallback", e)
                _chatState.value = AiActionState.Error("انتهت مهلة الاتصال بالمساعد الذكي. يرجى المحاولة مرة أخرى.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI chat failed", e)
                _chatState.value = AiActionState.Error(e.localizedMessage ?: "تعذّر التواصل مع المساعد الذكي.")
            }
        }
    }

    fun clearChatHistory() {
        val ids = (aiMessagesState.value as? DataUiState.Success)?.data.orEmpty().map { it.id }
        if (ids.isEmpty()) return
        viewModelScope.launch {
            handleMutationResult(repository.clearAiMessages(ids), "تم مسح سجل المحادثة")
        }
    }

    fun generateDailyPlan() {
        if (_plannerState.value is AiActionState.Loading) return
        viewModelScope.launch {
            _plannerState.value = AiActionState.Loading
            try {
                val generated = aiCoachService.generateStructuredDailyPlan(currentLifeContext())
                val saveResult = repository.saveDailyPlan(
                    summary = generated.summary,
                    spiritualAdvice = generated.spiritualAdvice,
                    healthAdvice = generated.healthAdvice,
                    scheduleItems = generated.scheduleItems,
                    dateKey = todayDateKey()
                )
                saveResult.fold(
                    onSuccess = {
                        _plannerState.value = AiActionState.Idle
                        _feedbackMessage.value = "تم تنظيم خطة يومك بالذكاء الاصطناعي بنجاح"
                    },
                    onFailure = { err ->
                        _plannerState.value = AiActionState.Error(err.localizedMessage ?: "تم توليد الخطة لكن تعذّر حفظها.")
                    }
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Daily planner timed out", e)
                _plannerState.value = AiActionState.Error("استغرق تنظيم الخطة وقتاً طويلاً. يرجى المحاولة مرة أخرى.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Daily planner failed", e)
                _plannerState.value = AiActionState.Error(e.localizedMessage ?: "تعذّر توليد الخطة اليومية.")
            }
        }
    }

    fun applyPlanToTasks(plan: AiDailyPlan) {
        if (plan.scheduleItems.isEmpty()) return
        viewModelScope.launch {
            var addedCount = 0
            plan.scheduleItems.take(10).forEach { encoded ->
                val block = parseScheduleBlock(encoded)
                if (block.title.isNotBlank()) {
                    val res = repository.addTask(
                        title = block.title,
                        notes = "مُضافة من التخطيط اليومي بالذكاء الاصطناعي",
                        category = block.category,
                        priority = TaskPriority.MEDIUM,
                        scheduledTime = block.timeRange
                    )
                    if (res.isSuccess) addedCount++
                }
            }
            _feedbackMessage.value = if (addedCount > 0) {
                "تمت إضافة $addedCount مهمة من الخطة الذكية إلى جدولك"
            } else {
                "تعذّر إضافة مهام الخطة"
            }
        }
    }
}
