package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.Calendar2027
import com.example.data.GoalRecord
import com.example.data.HabitRecord
import com.example.ui.theme.LocalTrackerColors

@Composable
fun HabitEditorDialog(
    monthKey: String,
    existingHabit: HabitRecord?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, target: Int, applyAllMonths: Boolean) -> Unit,
    onDelete: ((deleteFromAllMonths: Boolean) -> Unit)? = null,
) {
    val month = Calendar2027.monthByKey(monthKey)
    val isEditing = existingHabit != null
    var name by remember(existingHabit) { mutableStateOf(existingHabit?.name.orEmpty()) }
    var target by remember(existingHabit, month.days) {
        mutableIntStateOf(existingHabit?.targetInt?.coerceIn(1, month.days) ?: month.days)
    }
    var applyAllMonths by remember(existingHabit) { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val ext = LocalTrackerColors.current

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        shape = RoundedCornerShape(20.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Column {
                Text(
                    text = if (isEditing) "Edit Habit" else "Add New Habit",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (isEditing) "Update name, target days, or remove from ${month.name} 2027."
                    else "Add a daily habit to ${month.name} 2027 (or all months).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 100) name = it },
                    label = { Text("Habit Name") },
                    placeholder = { Text("e.g., Meditate 10 minutes") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("habit_name_input")
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Monthly Target",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "1 to ${month.days} days",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.mutedText
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { if (target > 1) target -= 1 },
                                enabled = target > 1 && !isBusy,
                                modifier = Modifier.testTag("habit_target_minus")
                            ) {
                                Icon(Icons.Outlined.Remove, contentDescription = "Decrease target")
                            }
                            Text(
                                text = "$target",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            IconButton(
                                onClick = { if (target < month.days) target += 1 },
                                enabled = target < month.days && !isBusy,
                                modifier = Modifier.testTag("habit_target_plus")
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = "Increase target")
                            }
                        }
                    }
                }

                // Quick target text input for direct typing
                OutlinedTextField(
                    value = target.toString(),
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }
                        val parsed = digits.toIntOrNull()
                        if (parsed != null) {
                            target = parsed.coerceIn(1, month.days)
                        } else if (digits.isEmpty()) {
                            target = 1
                        }
                    },
                    label = { Text("Target days (exact)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("habit_target_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = applyAllMonths,
                        onCheckedChange = { applyAllMonths = it },
                        colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.testTag("habit_all_months_checkbox")
                    )
                    Text(
                        text = if (isEditing) "Apply edit/delete to all matching months"
                        else "Add to all 12 months",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (isEditing && onDelete != null) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    if (!confirmDelete) {
                        TextButton(
                            onClick = { confirmDelete = true },
                            enabled = !isBusy,
                            modifier = Modifier.testTag("delete_habit_button")
                        ) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                tint = ext.dangerText,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (applyAllMonths) "Delete from matching months" else "Delete habit",
                                color = ext.dangerText,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ext.dangerSoft,
                            border = BorderStroke(1.dp, ext.dangerBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Delete permanently?",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ext.dangerText
                                )
                                Row {
                                    TextButton(onClick = { confirmDelete = false }) {
                                        Text("No")
                                    }
                                    Button(
                                        onClick = { onDelete(applyAllMonths) },
                                        enabled = !isBusy,
                                        colors = ButtonDefaults.buttonColors(containerColor = ext.dangerText),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.testTag("confirm_delete_habit_button")
                                    ) {
                                        Text("Delete")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name.trim(), target.coerceIn(1, month.days), applyAllMonths) },
                enabled = name.trim().isNotEmpty() && !isBusy,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("save_habit_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(if (isEditing) "Save Changes" else "Add Habit")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun GoalEditorDialog(
    monthKey: String,
    existingGoal: GoalRecord?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (text: String, done: Boolean, applyAllMonths: Boolean) -> Unit,
    onDelete: ((deleteFromAllMonths: Boolean) -> Unit)? = null,
) {
    val month = Calendar2027.monthByKey(monthKey)
    val isEditing = existingGoal != null
    var text by remember(existingGoal) { mutableStateOf(existingGoal?.text.orEmpty()) }
    var done by remember(existingGoal) { mutableStateOf(existingGoal?.done ?: false) }
    var applyAllMonths by remember(existingGoal) { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val ext = LocalTrackerColors.current

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        shape = RoundedCornerShape(20.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Column {
                Text(
                    text = if (isEditing) "Edit Monthly Goal" else "Add Monthly Goal",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (isEditing) "Update milestone text or status for ${month.name} 2027."
                    else "Set a milestone for ${month.name} 2027.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { if (it.length <= 160) text = it },
                    label = { Text("Goal") },
                    placeholder = { Text("e.g., Save \$500 this month") },
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("goal_text_input")
                )

                if (isEditing) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Completed",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Switch(
                            checked = done,
                            onCheckedChange = { done = it },
                            modifier = Modifier.testTag("goal_done_switch")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = applyAllMonths,
                        onCheckedChange = { applyAllMonths = it },
                        colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.testTag("goal_all_months_checkbox")
                    )
                    Text(
                        text = if (isEditing) "Apply text/delete to matching months"
                        else "Add to all 12 months",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (isEditing && onDelete != null) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    if (!confirmDelete) {
                        TextButton(
                            onClick = { confirmDelete = true },
                            enabled = !isBusy,
                            modifier = Modifier.testTag("delete_goal_button")
                        ) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                tint = ext.dangerText,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (applyAllMonths) "Delete from matching months" else "Delete goal",
                                color = ext.dangerText,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ext.dangerSoft,
                            border = BorderStroke(1.dp, ext.dangerBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Delete goal?",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ext.dangerText
                                )
                                Row {
                                    TextButton(onClick = { confirmDelete = false }) { Text("No") }
                                    Button(
                                        onClick = { onDelete(applyAllMonths) },
                                        enabled = !isBusy,
                                        colors = ButtonDefaults.buttonColors(containerColor = ext.dangerText),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.testTag("confirm_delete_goal_button")
                                    ) {
                                        Text("Delete")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(text.trim(), done, applyAllMonths) },
                enabled = text.trim().isNotEmpty() && !isBusy,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("save_goal_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(if (isEditing) "Save Goal" else "Add Goal")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Cancel") }
        }
    )
}

@Composable
fun ClearTrackerDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onClearChecks: () -> Unit,
    onResetDefaults: () -> Unit,
) {
    val ext = LocalTrackerColors.current
    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        shape = RoundedCornerShape(20.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Clear Tracker Data",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Choose whether to clear only your checkmarks or restore the starter 2027 template.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                OutlinedButton(
                    onClick = onClearChecks,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("clear_checks_button")
                ) {
                    Text("Uncheck all completions")
                }
                Button(
                    onClick = onResetDefaults,
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ext.dangerText,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("reset_defaults_button")
                ) {
                    Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Reset habits & goals to defaults")
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Cancel") }
        }
    )
}

@Composable
fun AccountDialog(
    displayName: String?,
    email: String?,
    onDismiss: () -> Unit,
    onSignOut: () -> Unit,
) {
    val ext = LocalTrackerColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.AccountCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Synced Account",
                    style = MaterialTheme.typography.headlineSmall
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!displayName.isNullOrBlank()) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
                Text(
                    text = email ?: "Signed in with Google",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.mutedText
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "All 2027 habits, monthly goals, and daily checks sync automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onSignOut,
                colors = ButtonDefaults.buttonColors(containerColor = ext.dangerText),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("sign_out_button")
            ) {
                Text("Sign Out")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
