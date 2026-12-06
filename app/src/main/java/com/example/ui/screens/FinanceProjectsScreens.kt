package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.FinanceCategory
import com.example.data.FinanceTransaction
import com.example.data.ProjectItem
import com.example.data.ProjectStatus
import com.example.data.TransactionType
import com.example.ui.components.CrispCard
import com.example.ui.components.EmptyModuleState
import com.example.ui.components.PillTag
import com.example.ui.components.ScreenHeader
import com.example.ui.theme.ErrorRedDark
import com.example.ui.theme.ErrorRedLight
import com.example.ui.theme.SuccessGreenDark
import com.example.ui.theme.SuccessGreenLight

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinanceScreen(
    transactions: List<FinanceTransaction>,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onBack: () -> Unit,
    onAddTransaction: (String, TransactionType, Double, FinanceCategory, String) -> Unit,
    onDeleteTransaction: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    var filterType by remember { mutableStateOf<TransactionType?>(null) }
    var showAddSheet by remember { mutableStateOf(false) }

    val totalIncome = transactions.filter { it.txType == TransactionType.INCOME.name }.sumOf { it.amount }
    val totalExpense = transactions.filter { it.txType == TransactionType.EXPENSE.name }.sumOf { it.amount }
    val netBalance = totalIncome - totalExpense
    val incomeColor = if (isDarkTheme) SuccessGreenDark else SuccessGreenLight
    val expenseColor = if (isDarkTheme) ErrorRedDark else ErrorRedLight

    val filtered = remember(transactions, filterType) {
        if (filterType == null) transactions
        else transactions.filter { TransactionType.fromRaw(it.txType) == filterType }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenHeader(
                title = "تنظيم الماليات",
                subtitle = "إدارة الدخل والمصروفات وصافي الرصيد",
                isDarkTheme = isDarkTheme,
                onToggleTheme = onToggleTheme,
                onBack = onBack
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    CrispCard(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        borderColor = MaterialTheme.colorScheme.secondary
                    ) {
                        Text(
                            text = "صافي الرصيد الحالي",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.78f)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${"%.2f".format(netBalance)}",
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onSecondary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.ArrowUpward, contentDescription = null, tint = incomeColor, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Column {
                                    Text("إجمالي الدخل", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.7f))
                                    Text("${"%.0f".format(totalIncome)}", style = MaterialTheme.typography.titleMedium, color = incomeColor)
                                }
                            }
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.ArrowDownward, contentDescription = null, tint = expenseColor, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Column {
                                    Text("إجمالي المصروف", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.7f))
                                    Text("${"%.0f".format(totalExpense)}", style = MaterialTheme.typography.titleMedium, color = expenseColor)
                                }
                            }
                        }
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = filterType == null,
                            onClick = { filterType = null },
                            label = { Text("الكل") }
                        )
                        TransactionType.entries.forEach { t ->
                            FilterChip(
                                selected = filterType == t,
                                onClick = { filterType = if (filterType == t) null else t },
                                label = { Text(t.arabicLabel) }
                            )
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        EmptyModuleState(
                            icon = Icons.Filled.AccountBalanceWallet,
                            title = "لا توجد معاملات مالية مسجلة",
                            subtitle = "سجّل دخلك ومصروفاتك اليومية وصدقاتك لتحصل على رؤية مالية واضحة."
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { tx ->
                        val isIncome = tx.txType == TransactionType.INCOME.name
                        val amountColor = if (isIncome) incomeColor else expenseColor
                        CrispCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tx.title, style = MaterialTheme.typography.titleMedium)
                                    Spacer(Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        PillTag(text = FinanceCategory.fromRaw(tx.category).arabicLabel)
                                        Text(
                                            text = tx.dateKey,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.align(Alignment.CenterVertically)
                                        )
                                    }
                                }
                                Text(
                                    text = "${if (isIncome) "+" else "-"}${"%.2f".format(tx.amount)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = amountColor,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(onClick = { onDeleteTransaction(tx.id) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = "حذف العملية",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddSheet = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_finance_fab")
        ) {
            Icon(Icons.Filled.Add, contentDescription = "إضافة معاملة مالية")
        }
    }

    if (showAddSheet) {
        AddFinanceSheet(
            onDismiss = { showAddSheet = false },
            onSave = { title, type, amount, cat, notes ->
                onAddTransaction(title, type, amount, cat, notes)
                showAddSheet = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddFinanceSheet(
    onDismiss: () -> Unit,
    onSave: (String, TransactionType, Double, FinanceCategory, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf("") }
    var txType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var amountText by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(FinanceCategory.OTHER) }
    var notes by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("تسجيل عملية مالية", style = MaterialTheme.typography.headlineMedium)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TransactionType.entries.forEach { t ->
                    FilterChip(
                        selected = txType == t,
                        onClick = { txType = t },
                        label = { Text(t.arabicLabel) }
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 100) title = it },
                label = { Text("الوصف (مثلاً: مقاضي أسبوعية / راتب / صدقة)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("finance_title_input")
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = { input ->
                    if (input.all { it.isDigit() || it == '.' } && input.count { it == '.' } <= 1) {
                        amountText = input.take(10)
                    }
                },
                label = { Text("المبلغ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("finance_amount_input")
            )

            Text("الفئة", style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(FinanceCategory.entries) { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.arabicLabel) }
                    )
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { if (it.length <= 300) notes = it },
                label = { Text("ملاحظة (اختياري)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            val parsedAmount = amountText.toDoubleOrNull()
            Button(
                onClick = {
                    if (title.isNotBlank() && parsedAmount != null && parsedAmount >= 0.0) {
                        onSave(title, txType, parsedAmount, category, notes)
                    }
                },
                enabled = title.isNotBlank() && parsedAmount != null && parsedAmount >= 0.0,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_finance_button")
            ) {
                Text("حفظ العملية", style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectsScreen(
    projects: List<ProjectItem>,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onBack: () -> Unit,
    onAddProject: (String, String, String, List<String>) -> Unit,
    onToggleMilestone: (ProjectItem, String) -> Unit,
    onSetStatus: (ProjectItem, ProjectStatus) -> Unit,
    onDeleteProject: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    var showAddSheet by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenHeader(
                title = "إدارة المشروعات",
                subtitle = "تتبع الأهداف والمراحل التنفيذية بوضوح",
                isDarkTheme = isDarkTheme,
                onToggleTheme = onToggleTheme,
                onBack = onBack
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (projects.isEmpty()) {
                    item {
                        EmptyModuleState(
                            icon = Icons.Filled.WorkOutline,
                            title = "لا توجد مشروعات حالياً",
                            subtitle = "أنشئ مشروعك الأول وحدد مراحله التنفيذية وموعده النهائي لمتابعة إنجازه."
                        )
                    }
                } else {
                    items(projects, key = { it.id }) { project ->
                        val status = ProjectStatus.fromRaw(project.status)
                        val progress = (project.progressPercent / 100f).coerceIn(0f, 1f)

                        CrispCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(project.title, style = MaterialTheme.typography.titleLarge)
                                    if (project.description.isNotBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = project.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        PillTag(text = status.arabicLabel)
                                        if (project.deadline.isNotBlank()) {
                                            PillTag(
                                                text = "الموعد: ${project.deadline}",
                                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                IconButton(onClick = { onDeleteProject(project.id) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = "حذف المشروع",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("نسبة الإنجاز", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${project.progressPercent}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )

                            if (project.milestones.isNotEmpty()) {
                                Spacer(Modifier.height(12.dp))
                                project.milestones.forEach { milestone ->
                                    val done = milestone in project.completedMilestones
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onToggleMilestone(project, milestone) }
                                            .padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (done) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                                            contentDescription = "تبديل المرحلة",
                                            tint = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = milestone,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                            textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ProjectStatus.entries.forEach { st ->
                                    FilterChip(
                                        selected = status == st,
                                        onClick = { onSetStatus(project, st) },
                                        label = { Text(st.arabicLabel, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddSheet = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_project_fab")
        ) {
            Icon(Icons.Filled.Add, contentDescription = "إنشاء مشروع جديد")
        }
    }

    if (showAddSheet) {
        AddProjectSheet(
            onDismiss = { showAddSheet = false },
            onSave = { title, desc, deadline, milestones ->
                onAddProject(title, desc, deadline, milestones)
                showAddSheet = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddProjectSheet(
    onDismiss: () -> Unit,
    onSave: (String, String, String, List<String>) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var deadline by remember { mutableStateOf("") }
    var milestonesText by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("إنشاء مشروع جديد", style = MaterialTheme.typography.headlineMedium)

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 120) title = it },
                label = { Text("اسم المشروع") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("project_title_input")
            )

            OutlinedTextField(
                value = description,
                onValueChange = { if (it.length <= 500) description = it },
                label = { Text("الهدف والوصف (اختياري)") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = deadline,
                onValueChange = { if (it.length <= 30) deadline = it },
                label = { Text("الموعد النهائي (مثلاً: 2027-01-15)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = milestonesText,
                onValueChange = { milestonesText = it },
                label = { Text("المراحل التنفيذية (اكتب كل مرحلة في سطر منفصل)") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val milestones = milestonesText
                        .lines()
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .take(20)
                    if (title.isNotBlank()) {
                        onSave(title, description, deadline, milestones)
                    }
                },
                enabled = title.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_project_button")
            ) {
                Text("حفظ المشروع", style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
