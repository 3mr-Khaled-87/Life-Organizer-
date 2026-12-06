package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun todayDateKey(): String {
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
}

fun todayArabicDisplayDate(): String {
    return SimpleDateFormat("EEEE، d MMMM yyyy", Locale("ar")).format(Date())
}

enum class TaskCategory(val arabicLabel: String) {
    GENERAL("عام"),
    WORK("عمل"),
    RELIGION("ديني"),
    HEALTH("صحة ورياضة"),
    FINANCE("مالي"),
    PERSONAL("شخصي");

    companion object {
        fun fromRaw(raw: String): TaskCategory =
            entries.firstOrNull { it.name == raw } ?: GENERAL
    }
}

enum class TaskPriority(val arabicLabel: String) {
    HIGH("عالية"),
    MEDIUM("متوسطة"),
    LOW("منخفضة");

    companion object {
        fun fromRaw(raw: String): TaskPriority =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class WorkoutType(val arabicLabel: String) {
    STRENGTH("قوة ومقاومة"),
    CARDIO("كارديو وجري"),
    FLEXIBILITY("مرونة وإطالة"),
    SPORTS("رياضة حرة");

    companion object {
        fun fromRaw(raw: String): WorkoutType =
            entries.firstOrNull { it.name == raw } ?: STRENGTH
    }
}

enum class MealType(val arabicLabel: String) {
    BREAKFAST("فطور"),
    LUNCH("غداء"),
    DINNER("عشاء"),
    SNACK("وجبة خفيفة");

    companion object {
        fun fromRaw(raw: String): MealType =
            entries.firstOrNull { it.name == raw } ?: BREAKFAST
    }
}

enum class WirdType(val arabicLabel: String) {
    READING("ورد القراءة"),
    MEMORIZATION("ورد الحفظ والمراجعة");

    companion object {
        fun fromRaw(raw: String): WirdType =
            entries.firstOrNull { it.name == raw } ?: READING
    }
}

enum class TransactionType(val arabicLabel: String) {
    INCOME("دخل"),
    EXPENSE("مصروف");

    companion object {
        fun fromRaw(raw: String): TransactionType =
            entries.firstOrNull { it.name == raw } ?: EXPENSE
    }
}

enum class FinanceCategory(val arabicLabel: String) {
    SALARY("راتب"),
    BUSINESS("أعمال ومشروعات"),
    FOOD("طعام ومقاضي"),
    HOUSING("سكن وفواتير"),
    TRANSPORT("مواصلات"),
    HEALTH("صحة ورياضة"),
    CHARITY("صدقة وزكاة"),
    SAVINGS("ادخار واستثمار"),
    OTHER("أخرى");

    companion object {
        fun fromRaw(raw: String): FinanceCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class ProjectStatus(val arabicLabel: String) {
    ACTIVE("نشط"),
    PAUSED("مؤجل"),
    COMPLETED("مكتمل");

    companion object {
        fun fromRaw(raw: String): ProjectStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class AiDomain(val arabicLabel: String, val shortLabel: String) {
    ALL("شامل لكل المجالات", "شامل"),
    RELIGIOUS("مرجعية دينية وقرآنية", "ديني"),
    SPORTS("مرجعية رياضية وبدنية", "رياضي"),
    HEALTH("مرجعية صحية وغذائية", "صحي"),
    ORGANIZATION("مرجعية تنظيمية وإنتاجية", "تنظيمي"),
    MANAGEMENT("مرجعية إدارية ومالية", "إداري");

    companion object {
        fun fromRaw(raw: String): AiDomain =
            entries.firstOrNull { it.name == raw } ?: ALL
    }
}

@Keep
@IgnoreExtraProperties
data class TaskItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val notes: String = "",
    val category: String = TaskCategory.GENERAL.name,
    val priority: String = TaskPriority.MEDIUM.name,
    val scheduledTime: String = "",
    val completed: Boolean = false,
    val dateKey: String = todayDateKey(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorkoutItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val workoutType: String = WorkoutType.STRENGTH.name,
    val sets: Int = 3,
    val reps: Int = 12,
    val durationMinutes: Int = 30,
    val caloriesBurned: Int = 200,
    val completed: Boolean = false,
    val dateKey: String = todayDateKey(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MealItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val mealType: String = MealType.BREAKFAST.name,
    val calories: Int = 0,
    val proteinGrams: Int = 0,
    val carbsGrams: Int = 0,
    val fatGrams: Int = 0,
    val dateKey: String = todayDateKey(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HydrationLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = todayDateKey(),
    val cups: Int = 0,
    val targetCups: Int = 8,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuranWird(
    @DocumentId val id: String = "",
    val userId: String = "",
    val wirdType: String = WirdType.READING.name,
    val surahName: String = "",
    val juzNumber: Int = 1,
    val ayahRange: String = "",
    val targetUnits: Int = 5,
    val completedUnits: Int = 0,
    val completed: Boolean = false,
    val notes: String = "",
    val dateKey: String = todayDateKey(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FinanceTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val txType: String = TransactionType.EXPENSE.name,
    val amount: Double = 0.0,
    val category: String = FinanceCategory.OTHER.name,
    val notes: String = "",
    val dateKey: String = todayDateKey(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProjectItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val status: String = ProjectStatus.ACTIVE.name,
    val deadline: String = "",
    val progressPercent: Int = 0,
    val milestones: List<String> = emptyList(),
    val completedMilestones: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "USER",
    val domain: String = AiDomain.ALL.name,
    val content: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiDailyPlan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = todayDateKey(),
    val summary: String = "",
    val spiritualAdvice: String = "",
    val healthAdvice: String = "",
    val scheduleItems: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class ParsedScheduleBlock(
    val timeRange: String,
    val title: String,
    val category: TaskCategory
)

fun parseScheduleBlock(encoded: String): ParsedScheduleBlock {
    val parts = encoded.split("|")
    return when {
        parts.size >= 3 -> ParsedScheduleBlock(
            timeRange = parts[0].trim(),
            title = parts[1].trim(),
            category = TaskCategory.fromRaw(parts[2].trim().uppercase())
        )
        parts.size == 2 -> ParsedScheduleBlock(
            timeRange = parts[0].trim(),
            title = parts[1].trim(),
            category = TaskCategory.GENERAL
        )
        else -> ParsedScheduleBlock(
            timeRange = "",
            title = encoded.trim(),
            category = TaskCategory.GENERAL
        )
    }
}
