package ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsBike
import androidx.compose.material.icons.automirrored.outlined.DirectionsRun
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import data.local.database.TaskFrequency
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

val TASK_ICONS: List<Pair<String, ImageVector>> = listOf(
    "fitness" to Icons.Outlined.FitnessCenter,
    "water" to Icons.Outlined.WaterDrop,
    "book" to Icons.AutoMirrored.Outlined.MenuBook,
    "medication" to Icons.Outlined.Medication,
    "coffee" to Icons.Outlined.Coffee,
    "music" to Icons.Outlined.MusicNote,
    "run" to Icons.AutoMirrored.Outlined.DirectionsRun,
    "bike" to Icons.AutoMirrored.Outlined.DirectionsBike,
    "sleep" to Icons.Outlined.Bedtime,
    "star" to Icons.Outlined.Star,
    "heart" to Icons.Outlined.FavoriteBorder,
    "school" to Icons.Outlined.School,
    "code" to Icons.Outlined.Code,
    "brush" to Icons.Outlined.Brush,
    "pets" to Icons.Outlined.Pets,
    "savings" to Icons.Outlined.Savings,
    "shopping" to Icons.Outlined.ShoppingCart,
    "restaurant" to Icons.Outlined.Restaurant,
    "spa" to Icons.Outlined.Spa,
    "cleaning" to Icons.Outlined.CleaningServices,
)

// ponytail: linear scan on 20 items, switch to map if list grows past ~50
fun iconForName(name: String): ImageVector? =
    TASK_ICONS.firstOrNull { it.first == name }?.second

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateTaskSheet(
    isReminder: Boolean,
    onDismiss: () -> Unit,
    onSave: (title: String, description: String, icon: String?, dueDate: Instant?, frequency: TaskFrequency?, frequencyInterval: Int) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedIcon by remember { mutableStateOf<String?>(null) }
    var selectedDateMillis by remember { mutableStateOf<Long?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var selectedFrequency by remember { mutableStateOf<TaskFrequency?>(TaskFrequency.WEEKS) }
    var frequencyInterval by remember { mutableStateOf("1") }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (isReminder) "New Reminder" else "New Tracker",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = {
                        onSave(
                            title.trim(),
                            description.trim(),
                            selectedIcon,
                            selectedDateMillis?.let { Instant.ofEpochMilli(it) },
                            selectedFrequency,
                            frequencyInterval.toIntOrNull()?.coerceAtLeast(1) ?: 1
                        )
                    },
                    enabled = title.isNotBlank()
                ) { Text("Save") }
            }

            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description (optional)") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                maxLines = 3
            )

            Spacer(Modifier.height(16.dp))

            Text("Icon", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TASK_ICONS.forEach { (name, icon) ->
                    val isSelected = selectedIcon == name
                    IconButton(
                        onClick = { selectedIcon = if (isSelected) null else name },
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                        )
                    ) {
                        Icon(icon, contentDescription = name)
                    }
                }
            }

            if (isReminder) {
                Spacer(Modifier.height(16.dp))
                OutlinedButton(onClick = { showDatePicker = true }) {
                    Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        selectedDateMillis?.let {
                            LocalDate.ofInstant(Instant.ofEpochMilli(it), ZoneId.systemDefault())
                                .format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
                        } ?: "Set due date"
                    )
                }

                Spacer(Modifier.height(16.dp))
                Text("Repeat", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = frequencyInterval,
                        onValueChange = { if (it.length <= 3) frequencyInterval = it.filter { c -> c.isDigit() } },
                        modifier = Modifier.width(64.dp),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
                        TaskFrequency.entries.forEachIndexed { index, freq ->
                            SegmentedButton(
                                selected = selectedFrequency == freq,
                                onClick = { selectedFrequency = if (selectedFrequency == freq) null else freq },
                                shape = SegmentedButtonDefaults.itemShape(index, TaskFrequency.entries.size)
                            ) {
                                Text(freq.name.lowercase().replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    selectedDateMillis = datePickerState.selectedDateMillis
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
