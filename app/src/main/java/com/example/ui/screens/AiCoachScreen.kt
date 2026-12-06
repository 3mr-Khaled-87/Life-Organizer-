package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AiChatMessage
import com.example.data.AiDailyPlan
import com.example.data.AiDomain
import com.example.data.parseScheduleBlock
import com.example.ui.components.CrispCard
import com.example.ui.components.EmptyModuleState
import com.example.ui.components.ErrorBanner
import com.example.ui.components.PillTag
import com.example.ui.components.ScreenHeader
import com.example.viewmodel.AiActionState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiCoachScreen(
    messages: List<AiChatMessage>,
    selectedDomain: AiDomain,
    chatState: AiActionState,
    latestPlan: AiDailyPlan?,
    plannerState: AiActionState,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onSelectDomain: (AiDomain) -> Unit,
    onSendMessage: (String) -> Unit,
    onClearChat: () -> Unit,
    onGeneratePlan: () -> Unit,
    onApplyPlanToTasks: (AiDailyPlan) -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Chat, 1 = Planner

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "المساعد الذكي",
            subtitle = "مرجعية دينية · رياضية · صحية · تنظيمية · إدارية",
            isDarkTheme = isDarkTheme,
            onToggleTheme = onToggleTheme,
            trailingAction = {
                if (activeTab == 0 && messages.isNotEmpty()) {
                    IconButton(
                        onClick = onClearChat,
                        modifier = Modifier.testTag("clear_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteSweep,
                            contentDescription = "مسح سجل المحادثة",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        )

        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            SegmentedButton(
                selected = activeTab == 0,
                onClick = { activeTab = 0 },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                modifier = Modifier.testTag("ai_tab_chat")
            ) {
                Text("المحادثة الذكية")
            }
            SegmentedButton(
                selected = activeTab == 1,
                onClick = { activeTab = 1 },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                modifier = Modifier.testTag("ai_tab_planner")
            ) {
                Text("التخطيط التلقائي ليومك")
            }
        }

        Spacer(Modifier.height(10.dp))

        if (activeTab == 0) {
            AiChatPane(
                messages = messages,
                selectedDomain = selectedDomain,
                chatState = chatState,
                onSelectDomain = onSelectDomain,
                onSendMessage = onSendMessage,
                modifier = Modifier.weight(1f)
            )
        } else {
            AiPlannerPane(
                latestPlan = latestPlan,
                plannerState = plannerState,
                onGeneratePlan = onGeneratePlan,
                onApplyPlanToTasks = onApplyPlanToTasks,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun AiChatPane(
    messages: List<AiChatMessage>,
    selectedDomain: AiDomain,
    chatState: AiActionState,
    onSelectDomain: (AiDomain) -> Unit,
    onSendMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val isBusy = chatState is AiActionState.Loading || chatState is AiActionState.Streaming

    LaunchedEffect(messages.size, chatState) {
        val total = messages.size + if (chatState is AiActionState.Streaming || chatState is AiActionState.Loading) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    val quickPrompts = listOf(
        "رتب لي خطة حفظ ومراجعة قرآنية متوازنة مع عملي",
        "اقترح لي برنامج تمارين أسبوعي ونظاماً غذائياً صحياً",
        "كيف أوزّع راتبي وميزانيتي بين الأساسيات والادخار والصدقة؟",
        "ساعدني في تقسيم وقتي اليوم لإنهاء أهم مهام مشروعاتي"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(AiDomain.entries) { domain ->
                FilterChip(
                    selected = selectedDomain == domain,
                    onClick = { onSelectDomain(domain) },
                    label = { Text(domain.shortLabel) }
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty() && chatState is AiActionState.Idle) {
                item {
                    EmptyModuleState(
                        icon = Icons.Filled.AutoAwesome,
                        title = "تحدث مع مستشارك الشخصي الذكي",
                        subtitle = "اختر المجال المرجعي بالأعلى واسأل في تنظيم الوقت، القرآن، الرياضة، التغذية، الماليات، أو المشروعات."
                    )
                }
                item {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "اقتراحات سريعة للبدء:",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(quickPrompts) { prompt ->
                    SuggestionChip(
                        onClick = { onSendMessage(prompt) },
                        label = { Text(prompt, style = MaterialTheme.typography.bodySmall) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            items(messages, key = { it.id.ifBlank { "${it.role}_${it.content.hashCode()}" } }) { msg ->
                ChatBubble(
                    isUser = msg.role == "USER",
                    text = msg.content,
                    domainLabel = AiDomain.fromRaw(msg.domain).shortLabel
                )
            }

            when (chatState) {
                is AiActionState.Loading -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "جارٍ التحليل وإعداد الإجابة...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                is AiActionState.Streaming -> {
                    item {
                        ChatBubble(
                            isUser = false,
                            text = chatState.partialText,
                            domainLabel = selectedDomain.shortLabel
                        )
                    }
                }
                is AiActionState.Error -> {
                    item { ErrorBanner(message = chatState.message) }
                }
                AiActionState.Idle -> Unit
            }
        }

        // Input Composer
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("اكتب سؤالك أو ما تريد تنظيمه...") },
                    maxLines = 4,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_chat_input")
                )
                IconButton(
                    onClick = {
                        val trimmed = inputText.trim()
                        if (trimmed.isNotEmpty()) {
                            inputText = ""
                            onSendMessage(trimmed)
                        }
                    },
                    enabled = !isBusy && inputText.isNotBlank(),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("ai_chat_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "إرسال")
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    isUser: Boolean,
    text: String,
    domainLabel: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.Start else Arrangement.End
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 4.dp else 18.dp,
                bottomEnd = if (isUser) 18.dp else 4.dp
            ),
            color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
            border = if (isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(0.88f)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                if (!isUser) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "مساعد Amr App · $domainLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun AiPlannerPane(
    latestPlan: AiDailyPlan?,
    plannerState: AiActionState,
    onGeneratePlan: () -> Unit,
    onApplyPlanToTasks: (AiDailyPlan) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            CrispCard(
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            ) {
                Text(
                    text = "المنظّم اليومي الذكي",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "يقرأ الذكاء الاصطناعي مهامك الحالية وأورادك القرآنية وتمارينك ووجباتك ومشروعاتك، ويصمم لك جدولاً يومياً متوازناً يمكنك إضافته مباشرة لقائمة مهامك.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = onGeneratePlan,
                    enabled = plannerState !is AiActionState.Loading,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("planner_generate_button")
                ) {
                    if (plannerState is AiActionState.Loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("جارٍ تحليل يومك وبناء الخطة...")
                    } else {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("ولّد خطة يومية جديدة الآن")
                    }
                }
            }
        }

        if (plannerState is AiActionState.Error) {
            item { ErrorBanner(message = plannerState.message) }
        }

        if (latestPlan == null) {
            item {
                EmptyModuleState(
                    icon = Icons.Filled.EventNote,
                    title = "لم يتم إنشاء خطة يومية بعد",
                    subtitle = "اضغط على الزر بالأعلى لتوليد أول جدول ذكي مصمم خصيصاً لبياناتك."
                )
            }
        } else {
            item {
                CrispCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("ملخص الخطة", style = MaterialTheme.typography.titleMedium)
                        PillTag(text = latestPlan.dateKey)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(latestPlan.summary, style = MaterialTheme.typography.bodyMedium)
                    if (latestPlan.spiritualAdvice.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        PillTag(text = "التوجيه الديني والقرآني")
                        Spacer(Modifier.height(4.dp))
                        Text(latestPlan.spiritualAdvice, style = MaterialTheme.typography.bodySmall)
                    }
                    if (latestPlan.healthAdvice.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        PillTag(text = "التوجيه الرياضي والغذائي")
                        Spacer(Modifier.height(4.dp))
                        Text(latestPlan.healthAdvice, style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = { onApplyPlanToTasks(latestPlan) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("اعتماد وإضافة كل الفترات إلى مهامي")
                    }
                }
            }

            items(latestPlan.scheduleItems) { encoded ->
                val block = parseScheduleBlock(encoded)
                CrispCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = block.timeRange.ifBlank { "فترة يومية" },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = block.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        PillTag(text = block.category.arabicLabel)
                    }
                }
            }
        }
    }
}
