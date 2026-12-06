package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class LifeRepository(private val db: FirebaseFirestore) {

    // Always bind to the single provisioned named database ID (never parameterless getInstance())
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("يجب تسجيل الدخول بحساب Google أولاً.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> observeCollection(
        collectionName: String,
        clazz: Class<T>,
        orderDirection: Query.Direction = Query.Direction.DESCENDING
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/$collectionName"
        emitAll(
            userDoc(uid).collection(collectionName)
                .orderBy("createdAt", orderDirection)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // --- Real-time Observations ---

    fun observeTasks(): Flow<List<TaskItem>> =
        observeCollection("tasks", TaskItem::class.java)

    fun observeWorkouts(): Flow<List<WorkoutItem>> =
        observeCollection("workouts", WorkoutItem::class.java)

    fun observeMeals(): Flow<List<MealItem>> =
        observeCollection("meals", MealItem::class.java)

    fun observeQuranWirds(): Flow<List<QuranWird>> =
        observeCollection("quran_wirds", QuranWird::class.java)

    fun observeTransactions(): Flow<List<FinanceTransaction>> =
        observeCollection("transactions", FinanceTransaction::class.java)

    fun observeProjects(): Flow<List<ProjectItem>> =
        observeCollection("projects", ProjectItem::class.java)

    fun observeAiMessages(): Flow<List<AiChatMessage>> =
        observeCollection("ai_messages", AiChatMessage::class.java, Query.Direction.ASCENDING)

    fun observeLatestAiPlan(): Flow<AiDailyPlan?> =
        observeCollection("ai_plans", AiDailyPlan::class.java).map { it.firstOrNull() }

    fun observeTodayHydration(dateKey: String = todayDateKey()): Flow<HydrationLog?> = flow {
        val uid = requireUserId()
        val path = "users/$uid/hydration/$dateKey"
        emitAll(
            userDoc(uid).collection("hydration").document(dateKey)
                .snapshots()
                .map { doc ->
                    if (doc.exists()) {
                        doc.toObject(HydrationLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    // --- Tasks CRUD ---

    suspend fun addTask(
        title: String,
        notes: String,
        category: TaskCategory,
        priority: TaskPriority,
        scheduledTime: String,
        dateKey: String = todayDateKey()
    ): Result<Unit> {
        var docPath = "users/unauthenticated/tasks"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "يرجى إدخال عنوان المهمة." }
            val docRef = userDoc(uid).collection("tasks").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "notes" to notes.trim().take(400),
                "category" to category.name,
                "priority" to priority.name,
                "scheduledTime" to scheduledTime.trim().take(30),
                "completed" to false,
                "dateKey" to dateKey.take(20),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleTaskCompleted(taskId: String, completed: Boolean): Result<Unit> {
        var docPath = "users/unauthenticated/tasks/$taskId"
        return try {
            val uid = requireUserId()
            require(taskId.isNotBlank())
            val docRef = userDoc(uid).collection("tasks").document(taskId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteDocument(collection: String, docId: String): Result<Unit> {
        var docPath = "users/unauthenticated/$collection/$docId"
        return try {
            val uid = requireUserId()
            require(docId.isNotBlank())
            val docRef = userDoc(uid).collection(collection).document(docId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Workouts CRUD ---

    suspend fun addWorkout(
        name: String,
        workoutType: WorkoutType,
        sets: Int,
        reps: Int,
        durationMinutes: Int,
        caloriesBurned: Int,
        dateKey: String = todayDateKey()
    ): Result<Unit> {
        var docPath = "users/unauthenticated/workouts"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(100)
            require(cleanName.isNotEmpty()) { "يرجى إدخال اسم التمرين." }
            val docRef = userDoc(uid).collection("workouts").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "workoutType" to workoutType.name,
                "sets" to sets.coerceIn(0, 100),
                "reps" to reps.coerceIn(0, 500),
                "durationMinutes" to durationMinutes.coerceIn(0, 600),
                "caloriesBurned" to caloriesBurned.coerceIn(0, 5000),
                "completed" to false,
                "dateKey" to dateKey.take(20),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleWorkoutCompleted(workoutId: String, completed: Boolean): Result<Unit> {
        var docPath = "users/unauthenticated/workouts/$workoutId"
        return try {
            val uid = requireUserId()
            require(workoutId.isNotBlank())
            val docRef = userDoc(uid).collection("workouts").document(workoutId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- Meals & Hydration CRUD ---

    suspend fun addMeal(
        name: String,
        mealType: MealType,
        calories: Int,
        proteinGrams: Int,
        carbsGrams: Int,
        fatGrams: Int,
        dateKey: String = todayDateKey()
    ): Result<Unit> {
        var docPath = "users/unauthenticated/meals"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(100)
            require(cleanName.isNotEmpty()) { "يرجى إدخال اسم الوجبة." }
            val docRef = userDoc(uid).collection("meals").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "mealType" to mealType.name,
                "calories" to calories.coerceIn(0, 5000),
                "proteinGrams" to proteinGrams.coerceIn(0, 500),
                "carbsGrams" to carbsGrams.coerceIn(0, 1000),
                "fatGrams" to fatGrams.coerceIn(0, 500),
                "dateKey" to dateKey.take(20),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateHydration(cups: Int, targetCups: Int = 8, dateKey: String = todayDateKey()): Result<Unit> {
        var docPath = "users/unauthenticated/hydration/$dateKey"
        return try {
            val uid = requireUserId()
            val safeCups = cups.coerceIn(0, 30)
            val safeTarget = targetCups.coerceIn(1, 30)
            val docRef = userDoc(uid).collection("hydration").document(dateKey)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "cups" to safeCups,
                        "targetCups" to safeTarget,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "dateKey" to dateKey,
                        "cups" to safeCups,
                        "targetCups" to safeTarget,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- Quran Wirds CRUD ---

    suspend fun addQuranWird(
        wirdType: WirdType,
        surahName: String,
        juzNumber: Int,
        ayahRange: String,
        targetUnits: Int,
        notes: String,
        dateKey: String = todayDateKey()
    ): Result<Unit> {
        var docPath = "users/unauthenticated/quran_wirds"
        return try {
            val uid = requireUserId()
            val cleanSurah = surahName.trim().take(80)
            require(cleanSurah.isNotEmpty()) { "يرجى إدخال اسم السورة أو الورد." }
            val docRef = userDoc(uid).collection("quran_wirds").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "wirdType" to wirdType.name,
                "surahName" to cleanSurah,
                "juzNumber" to juzNumber.coerceIn(0, 30),
                "ayahRange" to ayahRange.trim().take(60),
                "targetUnits" to targetUnits.coerceIn(1, 604),
                "completedUnits" to 0,
                "completed" to false,
                "notes" to notes.trim().take(400),
                "dateKey" to dateKey.take(20),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateQuranProgress(wirdId: String, completedUnits: Int, targetUnits: Int): Result<Unit> {
        var docPath = "users/unauthenticated/quran_wirds/$wirdId"
        return try {
            val uid = requireUserId()
            require(wirdId.isNotBlank())
            val safeUnits = completedUnits.coerceIn(0, 604)
            val isDone = safeUnits >= targetUnits.coerceAtLeast(1)
            val docRef = userDoc(uid).collection("quran_wirds").document(wirdId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "completedUnits" to safeUnits,
                    "completed" to isDone,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- Finance Transactions CRUD ---

    suspend fun addTransaction(
        title: String,
        txType: TransactionType,
        amount: Double,
        category: FinanceCategory,
        notes: String,
        dateKey: String = todayDateKey()
    ): Result<Unit> {
        var docPath = "users/unauthenticated/transactions"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.isNotEmpty()) { "يرجى إدخال وصف العملية المالية." }
            require(amount >= 0.0 && amount <= 100_000_000.0) { "المبلغ غير صالح." }
            val docRef = userDoc(uid).collection("transactions").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "txType" to txType.name,
                "amount" to amount,
                "category" to category.name,
                "notes" to notes.trim().take(300),
                "dateKey" to dateKey.take(20),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    // --- Projects CRUD ---

    suspend fun addProject(
        title: String,
        description: String,
        deadline: String,
        milestones: List<String>
    ): Result<Unit> {
        var docPath = "users/unauthenticated/projects"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "يرجى إدخال اسم المشروع." }
            val cleanMilestones = milestones
                .map { it.trim().take(120) }
                .filter { it.isNotEmpty() }
                .distinct()
                .take(20)
            val docRef = userDoc(uid).collection("projects").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "description" to description.trim().take(500),
                "status" to ProjectStatus.ACTIVE.name,
                "deadline" to deadline.trim().take(30),
                "progressPercent" to 0,
                "milestones" to cleanMilestones,
                "completedMilestones" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProjectProgress(
        project: ProjectItem,
        newCompletedMilestones: List<String>,
        newStatus: ProjectStatus? = null
    ): Result<Unit> {
        var docPath = "users/unauthenticated/projects/${project.id}"
        return try {
            val uid = requireUserId()
            require(project.id.isNotBlank())
            val safeCompleted = newCompletedMilestones.distinct().take(20)
            val progress = if (project.milestones.isNotEmpty()) {
                ((safeCompleted.count { it in project.milestones } * 100) / project.milestones.size).coerceIn(0, 100)
            } else {
                if (newStatus == ProjectStatus.COMPLETED) 100 else project.progressPercent.coerceIn(0, 100)
            }
            val resolvedStatus = newStatus ?: when {
                project.milestones.isNotEmpty() && progress == 100 -> ProjectStatus.COMPLETED
                ProjectStatus.fromRaw(project.status) == ProjectStatus.COMPLETED && progress < 100 -> ProjectStatus.ACTIVE
                else -> ProjectStatus.fromRaw(project.status)
            }
            val docRef = userDoc(uid).collection("projects").document(project.id)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to resolvedStatus.name,
                    "progressPercent" to progress,
                    "completedMilestones" to safeCompleted,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- AI Messages & Daily Plans CRUD ---

    suspend fun saveAiMessage(role: String, domain: AiDomain, content: String): Result<Unit> {
        var docPath = "users/unauthenticated/ai_messages"
        return try {
            val uid = requireUserId()
            val cleanContent = content.trim().take(12000)
            require(cleanContent.isNotEmpty())
            val safeRole = if (role == "MODEL") "MODEL" else "USER"
            val docRef = userDoc(uid).collection("ai_messages").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "role" to safeRole,
                "domain" to domain.name,
                "content" to cleanContent,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearAiMessages(messageIds: List<String>): Result<Unit> {
        var docPath = "users/unauthenticated/ai_messages"
        return try {
            val uid = requireUserId()
            val col = userDoc(uid).collection("ai_messages")
            docPath = col.path
            messageIds.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { id -> batch.delete(col.document(id)) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveDailyPlan(
        summary: String,
        spiritualAdvice: String,
        healthAdvice: String,
        scheduleItems: List<String>,
        dateKey: String = todayDateKey()
    ): Result<Unit> {
        var docPath = "users/unauthenticated/ai_plans/$dateKey"
        return try {
            val uid = requireUserId()
            val cleanSummary = summary.trim().take(2000).ifEmpty { "خطتك اليومية المقترحة" }
            val cleanItems = scheduleItems.map { it.trim().take(180) }.filter { it.isNotEmpty() }.take(25)
            val docRef = userDoc(uid).collection("ai_plans").document(dateKey)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "dateKey" to dateKey,
                        "summary" to cleanSummary,
                        "spiritualAdvice" to spiritualAdvice.trim().take(1000),
                        "healthAdvice" to healthAdvice.trim().take(1000),
                        "scheduleItems" to cleanItems,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "dateKey" to dateKey,
                        "summary" to cleanSummary,
                        "spiritualAdvice" to spiritualAdvice.trim().take(1000),
                        "healthAdvice" to healthAdvice.trim().take(1000),
                        "scheduleItems" to cleanItems,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
