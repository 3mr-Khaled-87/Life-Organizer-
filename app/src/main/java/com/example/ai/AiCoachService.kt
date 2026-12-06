package com.example.ai

import android.util.Log
import com.example.data.AiChatMessage
import com.example.data.AiDomain
import com.example.data.FinanceTransaction
import com.example.data.HydrationLog
import com.example.data.MealItem
import com.example.data.ProjectItem
import com.example.data.QuranWird
import com.example.data.TaskItem
import com.example.data.WorkoutItem
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiCoachService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class GeneratedDailyPlan(
    val summary: String,
    val spiritualAdvice: String,
    val healthAdvice: String,
    val scheduleItems: List<String>
)

data class UserLifeContext(
    val tasks: List<TaskItem>,
    val workouts: List<WorkoutItem>,
    val meals: List<MealItem>,
    val hydration: HydrationLog?,
    val quranWirds: List<QuranWird>,
    val transactions: List<FinanceTransaction>,
    val projects: List<ProjectItem>
)

class AiCoachService {

    private val chatSystemInstruction: Content = content {
        text(
            """
            أنت المساعد الذكي الشخصي داخل تطبيق Amr App.
            مهمتك مساعدة المستخدم في تنظيم حياته اليومية بكفاءة وتوازن تام باللغة العربية الواضحة والعملية.
            مرجعياتك الأساسية الموثوقة والمعتمدة تشمل خمسة محاور متكاملة:
            1. المرجعية الدينية والقرآنية: الاستناد إلى روح القرآن الكريم والسنة النبوية الصحيحة في البركة في الوقت، المواظبة على الأوراد (قراءة وحفظ ومراجعة)، الانضباط الأخلاقي، والاعتدال، مع تجنب الإفتاء الفقهي التفصيلي المتخصص وإحالة المسائل الشرعية الدقيقة لأهل العلم.
            2. المرجعية الرياضية: أسس التدريب العلمي (القوة، الكارديو، الإحماء، الاستشفاء العضلي، التدرج ومنع الإصابات).
            3. المرجعية الصحية والغذائية: التغذية المتوازنة (السعرات، البروتين، الكربوهيدرات الصحية، الدهون النافعة، شرب الماء، جودة النوم).
            4. المرجعية التنظيمية والإنتاجية: تقسيم الوقت (Time Blocking)، تحديد الأولويات (مصفوفة أيزنهاور)، وبناء العادات المستدامة.
            5. المرجعية الإدارية والمالية: إدارة المشروعات بخطوات عملية، التخطيط المالي الشخصي (الميزانية، الادخار، الصدقة، التحكم في المصروفات).

            أسلوبك: منظم، عملي، محفّز، واضح في نقاط مرتبة، مختصر ومفيد مباشرة دون حشو.
            """.trimIndent()
        )
    }

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = chatSystemInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryChatModel by lazy {
        createChatModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackChatModel by lazy {
        createChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val dailyPlanSchema: Schema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "ملخص موجز وملهم لخطة اليوم بالكامل باللغة العربية"),
            "spiritualAdvice" to Schema.string(description = "نصيحة دينية وقرآنية عملية لورد اليوم والبركة في الوقت"),
            "healthAdvice" to Schema.string(description = "نصيحة رياضية وغذائية موجزة ليوم المستخدم"),
            "schedule" to Schema.array(
                description = "قائمة بفترات اليوم الزمنية المرتبة من الفجر حتى النوم",
                items = Schema.obj(
                    properties = mapOf(
                        "timeRange" to Schema.string(description = "الفترة الزمنية مثل 05:30 - 06:15"),
                        "title" to Schema.string(description = "النشاط أو المهمة باللغة العربية"),
                        "category" to Schema.enumeration(
                            values = listOf("GENERAL", "WORK", "RELIGION", "HEALTH", "FINANCE", "PERSONAL"),
                            description = "تصنيف الفترة"
                        )
                    )
                )
            )
        )
    )

    private fun plannerConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = dailyPlanSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryPlannerModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            systemInstruction = chatSystemInstruction,
            generationConfig = plannerConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackPlannerModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            systemInstruction = chatSystemInstruction,
            generationConfig = plannerConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun buildContextDigest(ctx: UserLifeContext): String {
        val pendingTasks = ctx.tasks.filter { !it.completed }.take(8)
        val pendingWirds = ctx.quranWirds.filter { !it.completed }.take(5)
        val pendingWorkouts = ctx.workouts.filter { !it.completed }.take(5)
        val activeProjects = ctx.projects.filter { it.status == "ACTIVE" }.take(5)
        val todayCalories = ctx.meals.sumOf { it.calories }
        val totalIncome = ctx.transactions.filter { it.txType == "INCOME" }.sumOf { it.amount }
        val totalExpense = ctx.transactions.filter { it.txType == "EXPENSE" }.sumOf { it.amount }

        return buildString {
            appendLine("بيانات المستخدم الحالية:")
            appendLine("- المهام غير المكتملة (${pendingTasks.size}): " +
                if (pendingTasks.isEmpty()) "لا توجد مهام مسجلة حالياً"
                else pendingTasks.joinToString("، ") { "${it.title} [${it.priority}]" })
            appendLine("- الأوراد القرآنية المتبقية (${pendingWirds.size}): " +
                if (pendingWirds.isEmpty()) "لم يُسجل ورد بعد"
                else pendingWirds.joinToString("، ") { "${it.surahName} (${it.wirdType} ${it.completedUnits}/${it.targetUnits})" })
            appendLine("- التمارين الرياضية (${pendingWorkouts.size}): " +
                if (pendingWorkouts.isEmpty()) "لا يوجد تمرين مجدول"
                else pendingWorkouts.joinToString("، ") { "${it.name} (${it.durationMinutes} د)" })
            appendLine("- التغذية اليوم: $todayCalories سعرة، الماء: ${ctx.hydration?.cups ?: 0}/${ctx.hydration?.targetCups ?: 8} أكواب")
            appendLine("- المشروعات النشطة (${activeProjects.size}): " +
                if (activeProjects.isEmpty()) "لا توجد مشروعات نشطة"
                else activeProjects.joinToString("، ") { "${it.title} (${it.progressPercent}%)" })
            appendLine("- الملخص المالي: الدخل ${"%.0f".format(totalIncome)}، المصروف ${"%.0f".format(totalExpense)}")
        }
    }

    suspend fun streamChatReply(
        userMessage: String,
        domain: AiDomain,
        historyMessages: List<AiChatMessage>,
        lifeContext: UserLifeContext,
        onStreamChunk: (String) -> Unit
    ): String {
        val recentHistory = historyMessages.takeLast(12).map { msg ->
            val role = if (msg.role == "MODEL") "model" else "user"
            content(role) { text(msg.content) }
        }

        val enrichedPrompt = buildString {
            appendLine("التركيز المطلوب للمرجعية: ${domain.arabicLabel}")
            appendLine(buildContextDigest(lifeContext))
            appendLine("رسالة المستخدم: $userMessage")
        }

        return runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val chat = model.startChat(history = recentHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(enrichedPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onStreamChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    suspend fun generateStructuredDailyPlan(lifeContext: UserLifeContext): GeneratedDailyPlan {
        val prompt = buildString {
            appendLine("اعتماداً على بيانات المستخدم الحالية التالية، أنشئ له خطة يومية متكاملة ومنظمة زمنياً من 6 إلى 10 فترات متوازنة تجمع بين الورد القرآني، المهام والمشروعات، التمرين الرياضي، والتغذية والراحة.")
            appendLine(buildContextDigest(lifeContext))
            appendLine("اجعل الجدول عملياً وواقعياً ومكتوباً بالعربية الفصحى السلسة.")
        }

        val jsonString = runWithFallback(primaryPlannerModel, fallbackPlannerModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        require(jsonString.isNotBlank()) { "لم يرسل الذكاء الاصطناعي خطة صالحة." }

        val json = JSONObject(jsonString)
        val summary = json.optString("summary", "خطة يومية متوازنة ومنظمة").trim()
        val spiritualAdvice = json.optString("spiritualAdvice", "").trim()
        val healthAdvice = json.optString("healthAdvice", "").trim()
        val scheduleArray = json.optJSONArray("schedule")
        val items = mutableListOf<String>()
        if (scheduleArray != null) {
            for (i in 0 until scheduleArray.length()) {
                val obj = scheduleArray.optJSONObject(i) ?: continue
                val time = obj.optString("timeRange", "").trim()
                val title = obj.optString("title", "").trim()
                val cat = obj.optString("category", "GENERAL").trim().uppercase()
                if (title.isNotEmpty()) {
                    items.add("$time|$title|$cat")
                }
            }
        }
        return GeneratedDailyPlan(
            summary = summary,
            spiritualAdvice = spiritualAdvice,
            healthAdvice = healthAdvice,
            scheduleItems = items.take(20)
        )
    }
}
