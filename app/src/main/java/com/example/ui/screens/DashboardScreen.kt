package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AiDailyPlan
import com.example.data.FinanceTransaction
import com.example.data.HydrationLog
import com.example.data.MealItem
import com.example.data.ProjectItem
import com.example.data.QuranWird
import com.example.data.TaskItem
import com.example.data.WorkoutItem
import com.example.data.parseScheduleBlock
import com.example.data.todayArabicDisplayDate
import com.example.ui.components.CrispCard
import com.example.ui.components.ErrorBanner
import com.example.ui.components.PillTag
import com.example.ui.components.ScreenHeader
import com.example.viewmodel.AiActionState

@Composable
fun DashboardScreen(
    userName: String,
    tasks: List<TaskItem>,
    workouts: List<WorkoutItem>,
    meals: List<MealItem>,
    hydration: HydrationLog?,
    quranWirds: List<QuranWird>,
    transactions: List<FinanceTransaction>,
    projects: List<ProjectItem>,
    latestPlan: AiDailyPlan?,
    plannerState: AiActionState,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onSignOut: () -> Unit,
    onGenerateDailyPlan: () -> Unit,
    onApplyPlanToTasks: (AiDailyPlan) -> Unit,
    onToggleTask: (TaskItem) -> Unit,
    onNavigateToTasks: () -> Unit,
    onNavigateToQuran: () -> Unit,
    onNavigateToAi: () -> Unit,
    onNavigateToWorkouts: () -> Unit,
    onNavigateToDiet: () -> Unit,
    onNavigateToFinance: () -> Unit,
    onNavigateToProjects: () -> Unit
) {
    val completedTasks = tasks.count { it.completed }
    val totalTasks = tasks.size
    val taskProgress = if (totalTasks > 0) completedTasks.toFloat() / totalTasks else 0f

    val completedWirds = quranWirds.count { it.completed }
    val completedWorkouts = workouts.count { it.completed }
    val totalCalories = meals.sumOf { it.calories }
    val cups = hydration?.cups ?: 0
    val targetCups = hydration?.targetCups ?: 8
    val income = transactions.filter { it.txType == "INCOME" }.sumOf { it.amount }
    val expense = transactions.filter { it.txType == "EXPENSE" }.sumOf { it.amount }
    val netBalance = income - expense
    val activeProjects = projects.count { it.status == "ACTIVE" }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "Amr App",
            subtitle = todayArabicDisplayDate(),
            isDarkTheme = isDarkTheme,
            onToggleTheme = onToggleTheme,
            trailingAction = {
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Logout,
                        contentDescription = "تسجيل الخروج",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Hero Executive Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_dashboard_hero_1796576413919),
                        contentDescription = "خلفية اللوحة الرئيسية",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xE8070A10),
                                        Color(0xCC091322),
                                        Color(0x990284C7)
                                    )
                                )
                            )
                    )
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "أهلاً بك يا $userName",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "نسبة إنجاز مهامك اليوم: ${(taskProgress * 100).toInt()}% ($completedTasks من $totalTasks)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFBAE6FD)
                        )
                        Spacer(Modifier.height(14.dp))
                        LinearProgressIndicator(
                            progress = { taskProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50)),
                            color = Color(0xFF38BDF8),
                            trackColor = Color.White.copy(alpha = 0.22f)
                        )
                        Spacer(Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onGenerateDailyPlan,
                                enabled = plannerState !is AiActionState.Loading,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF38BDF8),
                                    contentColor = Color(0xFF070A10)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dashboard_ai_plan_button")
                            ) {
                                if (plannerState is AiActionState.Loading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = Color(0xFF070A10)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("جارٍ التنظيم...", style = MaterialTheme.typography.labelLarge)
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("نظّم يومي بالذكاء", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                            OutlinedButton(
                                onClick = onNavigateToAi,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                modifier = Modifier.testTag("dashboard_open_chat_button")
                            ) {
                                Text("الشات الذكي", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            if (plannerState is AiActionState.Error) {
                item { ErrorBanner(message = plannerState.message) }
            }

            // 2. Smart AI Daily Plan Preview Card (if generated)
            if (latestPlan != null) {
                item {
                    CrispCard(
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "خطة اليوم الذكية",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            PillTag(text = latestPlan.dateKey)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = latestPlan.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (latestPlan.spiritualAdvice.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "توجيه إيماني: ${latestPlan.spiritualAdvice}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        latestPlan.scheduleItems.take(4).forEach { encoded ->
                            val block = parseScheduleBlock(encoded)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = block.timeRange.ifBlank { "اليوم" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = block.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onApplyPlanToTasks(latestPlan) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("apply_ai_plan_button")
                            ) {
                                Text("إضافة الخطة لقائمة المهام", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = onNavigateToAi,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("عرض الكل", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            // 3. Six-Module KPI Bento Grid (3 rows x 2 columns)
            item {
                Text(
                    text = "ملخص أقسام حياتك",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DashboardKpiTile(
                            title = "الأوراد القرآنية",
                            value = "$completedWirds / ${quranWirds.size}",
                            subtitle = "قراءة وحفظ اليوم",
                            icon = Icons.Filled.MenuBook,
                            onClick = onNavigateToQuran,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("kpi_quran")
                        )
                        DashboardKpiTile(
                            title = "المهام اليومية",
                            value = "$completedTasks / $totalTasks",
                            subtitle = "مهمة مكتملة",
                            icon = Icons.Filled.CheckCircle,
                            onClick = onNavigateToTasks,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("kpi_tasks")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DashboardKpiTile(
                            title = "التمارين الرياضية",
                            value = "$completedWorkouts / ${workouts.size}",
                            subtitle = "تمارين اليوم",
                            icon = Icons.Filled.FitnessCenter,
                            onClick = onNavigateToWorkouts,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("kpi_workouts")
                        )
                        DashboardKpiTile(
                            title = "النظام الغذائي",
                            value = "$totalCalories سعرة",
                            subtitle = "الماء: $cups/$targetCups أكواب",
                            icon = Icons.Filled.Restaurant,
                            onClick = onNavigateToDiet,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("kpi_diet")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DashboardKpiTile(
                            title = "الماليات",
                            value = "${"%.0f".format(netBalance)}",
                            subtitle = "صافي الرصيد",
                            icon = Icons.Filled.AccountBalanceWallet,
                            onClick = onNavigateToFinance,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("kpi_finance")
                        )
                        DashboardKpiTile(
                            title = "المشروعات",
                            value = "$activeProjects نشط",
                            subtitle = "إجمالي ${projects.size} مشروع",
                            icon = Icons.Filled.WorkOutline,
                            onClick = onNavigateToProjects,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("kpi_projects")
                        )
                    }
                }
            }

            // 4. Quick Pending Tasks Section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "أهم المهام القادمة",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Surface(
                        onClick = onNavigateToTasks,
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "عرض الكل",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            val topTasks = tasks.sortedBy { it.completed }.take(4)
            if (topTasks.isEmpty()) {
                item {
                    CrispCard(onClick = onNavigateToTasks) {
                        Text(
                            text = "لا توجد مهام مسجلة بعد — اضغط هنا لإضافة أول مهمة أو اطلب من الذكاء الاصطناعي تنظيم يومك.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(topTasks, key = { it.id }) { task ->
                    CrispCard(onClick = { onToggleTask(task) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (task.completed) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = "تبديل حالة المهمة",
                                tint = if (task.completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (task.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                    textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (task.scheduledTime.isNotBlank()) {
                                    Text(
                                        text = task.scheduledTime,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardKpiTile(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    CrispCard(
        modifier = modifier,
        onClick = onClick
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
