package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Remove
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import com.example.data.QuranWird
import com.example.data.WirdType
import com.example.ui.components.CrispCard
import com.example.ui.components.EmptyModuleState
import com.example.ui.components.PillTag
import com.example.ui.components.ScreenHeader
import com.example.ui.theme.SuccessGreenDark
import com.example.ui.theme.SuccessGreenLight

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranScreen(
    wirds: List<QuranWird>,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onAddWird: (WirdType, String, Int, String, Int, String) -> Unit,
    onStepProgress: (QuranWird, Int) -> Unit,
    onToggleComplete: (QuranWird) -> Unit,
    onDeleteWird: (String) -> Unit
) {
    var selectedTab by remember { mutableStateOf(WirdType.READING) }
    var showAddSheet by remember { mutableStateOf(false) }

    val filtered = remember(wirds, selectedTab) {
        wirds.filter { WirdType.fromRaw(it.wirdType) == selectedTab }
    }
    val totalReadPages = wirds.filter { it.wirdType == WirdType.READING.name }.sumOf { it.completedUnits }
    val totalMemUnits = wirds.filter { it.wirdType == WirdType.MEMORIZATION.name }.sumOf { it.completedUnits }
    val doneColor = if (isDarkTheme) SuccessGreenDark else SuccessGreenLight

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenHeader(
                title = "الأوراد القرآنية",
                subtitle = "متابعة القراءة والحفظ والمراجعة اليومية",
                isDarkTheme = isDarkTheme,
                onToggleTheme = onToggleTheme
            )

            // Summary Banner
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CrispCard(modifier = Modifier.weight(1f)) {
                    Text("إنجاز القراءة", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Text("$totalReadPages صفحة", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                }
                CrispCard(modifier = Modifier.weight(1f)) {
                    Text("إنجاز الحفظ", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Text("$totalMemUnits آية/سطر", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                }
            }

            Spacer(Modifier.height(14.dp))

            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                WirdType.entries.forEachIndexed { index, type ->
                    SegmentedButton(
                        selected = selectedTab == type,
                        onClick = { selectedTab = type },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = WirdType.entries.size),
                        modifier = Modifier.testTag("quran_tab_${type.name.lowercase()}")
                    ) {
                        Text(type.arabicLabel, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (filtered.isEmpty()) {
                    item {
                        EmptyModuleState(
                            icon = Icons.Filled.MenuBook,
                            title = if (selectedTab == WirdType.READING) "لا يوجد ورد قراءة مسجل بعد" else "لا يوجد ورد حفظ ومراجعة بعد",
                            subtitle = "أضف وردك اليومي وحدد عدد الصفحات أو الآيات لتحافظ على صلتك بالقرآن الكريم."
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { wird ->
                        val unitLabel = if (wird.wirdType == WirdType.READING.name) "صفحة" else "آية/سطر"
                        val ratio = (wird.completedUnits.toFloat() / wird.targetUnits.coerceAtLeast(1)).coerceIn(0f, 1f)

                        CrispCard(
                            borderColor = if (wird.completed) doneColor.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = wird.surahName,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (wird.juzNumber > 0) {
                                            PillTag(text = "الجزء ${wird.juzNumber}")
                                        }
                                        if (wird.ayahRange.isNotBlank()) {
                                            PillTag(
                                                text = "الآيات: ${wird.ayahRange}",
                                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                IconButton(onClick = { onDeleteWird(wird.id) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = "حذف الورد",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            if (wird.notes.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = wird.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "المنجز: ${wird.completedUnits} / ${wird.targetUnits} $unitLabel",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (wird.completed) doneColor else MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${(ratio * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = if (wird.completed) doneColor else MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )

                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedIconButton(
                                        onClick = { onStepProgress(wird, -1) },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(Icons.Filled.Remove, contentDescription = "إنقاص وحدة")
                                    }
                                    OutlinedIconButton(
                                        onClick = { onStepProgress(wird, 1) },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = "زيادة وحدة")
                                    }
                                }
                                if (wird.completed) {
                                    OutlinedButton(
                                        onClick = { onToggleComplete(wird) },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = doneColor, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("تم الورد بحمد الله", color = doneColor)
                                    }
                                } else {
                                    Button(
                                        onClick = { onToggleComplete(wird) },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("إتمام الورد")
                                    }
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
                .testTag("add_quran_fab")
        ) {
            Icon(Icons.Filled.Add, contentDescription = "إضافة ورد قرآني")
        }
    }

    if (showAddSheet) {
        AddQuranWirdSheet(
            initialType = selectedTab,
            onDismiss = { showAddSheet = false },
            onSave = { type, surah, juz, ayahs, target, notes ->
                onAddWird(type, surah, juz, ayahs, target, notes)
                showAddSheet = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddQuranWirdSheet(
    initialType: WirdType,
    onDismiss: () -> Unit,
    onSave: (WirdType, String, Int, String, Int, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var type by remember { mutableStateOf(initialType) }
    var surahName by remember { mutableStateOf("") }
    var juzText by remember { mutableStateOf("1") }
    var ayahRange by remember { mutableStateOf("") }
    var targetText by remember { mutableStateOf(if (initialType == WirdType.READING) "5" else "10") }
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
            Text("إضافة ورد قرآني جديد", style = MaterialTheme.typography.headlineMedium)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WirdType.entries.forEach { t ->
                    FilterChip(
                        selected = type == t,
                        onClick = { type = t },
                        label = { Text(t.arabicLabel) }
                    )
                }
            }

            OutlinedTextField(
                value = surahName,
                onValueChange = { if (it.length <= 80) surahName = it },
                label = { Text("اسم السورة أو الورد (مثلاً: سورة البقرة / الجزء 30)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quran_surah_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = juzText,
                    onValueChange = { juzText = it.filter(Char::isDigit).take(2) },
                    label = { Text("رقم الجزء (0-30)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it.filter(Char::isDigit).take(3) },
                    label = { Text(if (type == WirdType.READING) "هدف الصفحات" else "هدف الآيات/الأسطر") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = ayahRange,
                onValueChange = { if (it.length <= 60) ayahRange = it },
                label = { Text("نطاق الآيات (اختياري، مثلاً: 1 - 20)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { if (it.length <= 400) notes = it },
                label = { Text("ملاحظات التثبيت أو التفسير (اختياري)") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val juz = juzText.toIntOrNull()?.coerceIn(0, 30) ?: 0
                    val target = targetText.toIntOrNull()?.coerceIn(1, 604) ?: 5
                    if (surahName.isNotBlank()) {
                        onSave(type, surahName, juz, ayahRange, target, notes)
                    }
                },
                enabled = surahName.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_quran_button")
            ) {
                Text("حفظ الورد القرآني", style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
