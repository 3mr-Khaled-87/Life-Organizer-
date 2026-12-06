package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedIconButton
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
import androidx.compose.ui.unit.dp
import com.example.data.HydrationLog
import com.example.data.MealItem
import com.example.data.MealType
import com.example.data.WorkoutItem
import com.example.data.WorkoutType
import com.example.ui.components.CrispCard
import com.example.ui.components.EmptyModuleState
import com.example.ui.components.PillTag
import com.example.ui.components.ScreenHeader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutsScreen(
    workouts: List<WorkoutItem>,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onBack: () -> Unit,
    onAddWorkout: (String, WorkoutType, Int, Int, Int, Int) -> Unit,
    onToggleWorkout: (WorkoutItem) -> Unit,
    onDeleteWorkout: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    var showAddSheet by remember { mutableStateOf(false) }

    val totalMinutes = workouts.filter { it.completed }.sumOf { it.durationMinutes }
    val totalBurned = workouts.filter { it.completed }.sumOf { it.caloriesBurned }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenHeader(
                title = "إدارة التمارين",
                subtitle = "خطتك الرياضية ومتابعة الأداء البدني",
                isDarkTheme = isDarkTheme,
                onToggleTheme = onToggleTheme,
                onBack = onBack
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CrispCard(modifier = Modifier.weight(1f)) {
                    Text("مدة التدريب المنجزة", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Text("$totalMinutes دقيقة", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                }
                CrispCard(modifier = Modifier.weight(1f)) {
                    Text("السعرات المحروقة", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Text("$totalBurned سعرة", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                }
            }

            Spacer(Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (workouts.isEmpty()) {
                    item {
                        EmptyModuleState(
                            icon = Icons.Filled.FitnessCenter,
                            title = "لا توجد تمارين مسجلة بعد",
                            subtitle = "أضف تمارينك اليومية (قوة، كارديو، مرونة) وتابع تقدمك ومجموعاتك."
                        )
                    }
                } else {
                    items(workouts, key = { it.id }) { item ->
                        CrispCard(onClick = { onToggleWorkout(item) }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { onToggleWorkout(item) }) {
                                    Icon(
                                        imageVector = if (item.completed) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                        contentDescription = "إتمام التمرين",
                                        tint = if (item.completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, style = MaterialTheme.typography.titleMedium)
                                    Spacer(Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        PillTag(text = WorkoutType.fromRaw(item.workoutType).arabicLabel)
                                        if (item.sets > 0) {
                                            PillTag(
                                                text = "${item.sets} × ${item.reps}",
                                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        PillTag(
                                            text = "${item.durationMinutes} د · ${item.caloriesBurned} سعرة",
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(onClick = { onDeleteWorkout(item.id) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = "حذف التمرين",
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
                .testTag("add_workout_fab")
        ) {
            Icon(Icons.Filled.Add, contentDescription = "إضافة تمرين")
        }
    }

    if (showAddSheet) {
        AddWorkoutSheet(
            onDismiss = { showAddSheet = false },
            onSave = { name, type, sets, reps, mins, cals ->
                onAddWorkout(name, type, sets, reps, mins, cals)
                showAddSheet = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddWorkoutSheet(
    onDismiss: () -> Unit,
    onSave: (String, WorkoutType, Int, Int, Int, Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(WorkoutType.STRENGTH) }
    var sets by remember { mutableStateOf("4") }
    var reps by remember { mutableStateOf("12") }
    var duration by remember { mutableStateOf("30") }
    var calories by remember { mutableStateOf("220") }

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
            Text("إضافة تمرين جديد", style = MaterialTheme.typography.headlineMedium)

            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 100) name = it },
                label = { Text("اسم التمرين (مثلاً: تمرين صدر / جري صباحي)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("workout_name_input")
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(WorkoutType.entries) { t ->
                    FilterChip(
                        selected = type == t,
                        onClick = { type = t },
                        label = { Text(t.arabicLabel) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = sets,
                    onValueChange = { sets = it.filter(Char::isDigit).take(3) },
                    label = { Text("المجموعات") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = reps,
                    onValueChange = { reps = it.filter(Char::isDigit).take(3) },
                    label = { Text("التكرارات") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = duration,
                    onValueChange = { duration = it.filter(Char::isDigit).take(3) },
                    label = { Text("المدة (دقيقة)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = calories,
                    onValueChange = { calories = it.filter(Char::isDigit).take(4) },
                    label = { Text("السعرات التقديرية") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            name,
                            type,
                            sets.toIntOrNull() ?: 0,
                            reps.toIntOrNull() ?: 0,
                            duration.toIntOrNull() ?: 20,
                            calories.toIntOrNull() ?: 150
                        )
                    }
                },
                enabled = name.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_workout_button")
            ) {
                Text("حفظ التمرين", style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DietScreen(
    meals: List<MealItem>,
    hydration: HydrationLog?,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onBack: () -> Unit,
    onAddMeal: (String, MealType, Int, Int, Int, Int) -> Unit,
    onDeleteMeal: (String) -> Unit,
    onAdjustWater: (Int) -> Unit
) {
    BackHandler(onBack = onBack)
    var showAddSheet by remember { mutableStateOf(false) }

    val totalCalories = meals.sumOf { it.calories }
    val totalProtein = meals.sumOf { it.proteinGrams }
    val totalCarbs = meals.sumOf { it.carbsGrams }
    val totalFat = meals.sumOf { it.fatGrams }
    val cups = hydration?.cups ?: 0
    val targetCups = hydration?.targetCups ?: 8
    val waterProgress = (cups.toFloat() / targetCups.coerceAtLeast(1)).coerceIn(0f, 1f)

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenHeader(
                title = "النظام الغذائي",
                subtitle = "السعرات والبروتين ومتابعة شرب الماء",
                isDarkTheme = isDarkTheme,
                onToggleTheme = onToggleTheme,
                onBack = onBack
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Nutrition Macros Card
                item {
                    CrispCard {
                        Text("ملخص التغذية اليومي", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MacroColumn("السعرات", "$totalCalories")
                            MacroColumn("بروتين", "${totalProtein} جم")
                            MacroColumn("كارب", "${totalCarbs} جم")
                            MacroColumn("دهون", "${totalFat} جم")
                        }
                    }
                }

                // Water Hydration Card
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
                                    imageVector = Icons.Filled.WaterDrop,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text("شرب الماء اليوم", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "$cups من $targetCups أكواب",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedIconButton(
                                    onClick = { onAdjustWater(-1) },
                                    modifier = Modifier
                                        .size(40.dp)
                                        .testTag("water_minus_button")
                                ) {
                                    Icon(Icons.Filled.Remove, contentDescription = "إنقاص كوب ماء")
                                }
                                OutlinedIconButton(
                                    onClick = { onAdjustWater(1) },
                                    modifier = Modifier
                                        .size(40.dp)
                                        .testTag("water_plus_button")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = "زيادة كوب ماء")
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { waterProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }

                item {
                    Text(
                        text = "الوجبات المسجلة",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                if (meals.isEmpty()) {
                    item {
                        EmptyModuleState(
                            icon = Icons.Filled.Restaurant,
                            title = "لم تسجّل وجبات اليوم بعد",
                            subtitle = "أضف وجباتك لمتابعة السعرات الحرارية وتوازن البروتين والكربوهيدرات."
                        )
                    }
                } else {
                    items(meals, key = { it.id }) { meal ->
                        CrispCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(meal.name, style = MaterialTheme.typography.titleMedium)
                                        PillTag(text = MealType.fromRaw(meal.mealType).arabicLabel)
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "${meal.calories} سعرة · بروتين ${meal.proteinGrams}جم · كارب ${meal.carbsGrams}جم · دهون ${meal.fatGrams}جم",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDeleteMeal(meal.id) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = "حذف الوجبة",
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
                .testTag("add_meal_fab")
        ) {
            Icon(Icons.Filled.Add, contentDescription = "إضافة وجبة")
        }
    }

    if (showAddSheet) {
        AddMealSheet(
            onDismiss = { showAddSheet = false },
            onSave = { name, type, cal, p, c, f ->
                onAddMeal(name, type, cal, p, c, f)
                showAddSheet = false
            }
        )
    }
}

@Composable
private fun MacroColumn(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddMealSheet(
    onDismiss: () -> Unit,
    onSave: (String, MealType, Int, Int, Int, Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(MealType.BREAKFAST) }
    var calories by remember { mutableStateOf("400") }
    var protein by remember { mutableStateOf("25") }
    var carbs by remember { mutableStateOf("40") }
    var fat by remember { mutableStateOf("12") }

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
            Text("تسجيل وجبة غذائية", style = MaterialTheme.typography.headlineMedium)

            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 100) name = it },
                label = { Text("اسم الوجبة (مثلاً: صدر دجاج مشوي مع أرز وسلطة)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("meal_name_input")
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(MealType.entries) { t ->
                    FilterChip(
                        selected = type == t,
                        onClick = { type = t },
                        label = { Text(t.arabicLabel) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = calories,
                    onValueChange = { calories = it.filter(Char::isDigit).take(4) },
                    label = { Text("السعرات") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = protein,
                    onValueChange = { protein = it.filter(Char::isDigit).take(3) },
                    label = { Text("بروتين (جم)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = carbs,
                    onValueChange = { carbs = it.filter(Char::isDigit).take(4) },
                    label = { Text("كارب (جم)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = fat,
                    onValueChange = { fat = it.filter(Char::isDigit).take(3) },
                    label = { Text("دهون (جم)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            name,
                            type,
                            calories.toIntOrNull() ?: 0,
                            protein.toIntOrNull() ?: 0,
                            carbs.toIntOrNull() ?: 0,
                            fat.toIntOrNull() ?: 0
                        )
                    }
                },
                enabled = name.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_meal_button")
            ) {
                Text("حفظ الوجبة", style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
