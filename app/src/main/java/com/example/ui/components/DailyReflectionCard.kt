package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.DailyPlannerEntry
import com.example.ui.theme.LocalLuachColors

/**
 * Hemlock & Oak Signature Daily Intention, Top 3 Priorities, and Gratitude Reflection card.
 * Persisted to Firestore under `/users/{uid}/planner_days/{dateKey}`.
 */
@Composable
fun DailyReflectionCard(
    dateLabel: String,
    entry: DailyPlannerEntry?,
    onSave: (intention: String, gratitude: String, priorities: List<String>, completedPriorities: List<Int>) -> Unit,
    modifier: Modifier = Modifier
) {
    val luachColors = LocalLuachColors.current
    var isEditing by remember { mutableStateOf(false) }

    var intention by remember(dateLabel, entry?.intention) { mutableStateOf(entry?.intention.orEmpty()) }
    var gratitude by remember(dateLabel, entry?.gratitude) { mutableStateOf(entry?.gratitude.orEmpty()) }
    var newPriorityText by remember { mutableStateOf("") }
    val priorities = remember(dateLabel) { mutableStateListOf<String>() }
    val completedIndices = remember(dateLabel) { mutableStateListOf<Int>() }

    LaunchedEffect(entry, dateLabel) {
        if (!isEditing) {
            priorities.clear()
            priorities.addAll(entry?.priorities.orEmpty())
            completedIndices.clear()
            completedIndices.addAll(entry?.completedPriorities.orEmpty())
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("signature_reflection_card"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, luachColors.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = luachColors.goldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "DAILY KAVANAH & PRIORITIES",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = { isEditing = !isEditing },
                    modifier = Modifier.testTag("edit_reflection_button")
                ) {
                    Icon(
                        imageVector = if (isEditing) Icons.Filled.Close else Icons.Filled.Edit,
                        contentDescription = if (isEditing) "Close editor" else "Edit daily reflection",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            HorizontalDivider(color = luachColors.hairlineRule)

            if (isEditing) {
                OutlinedTextField(
                    value = intention,
                    onValueChange = { if (it.length <= 200) intention = it },
                    label = { Text("Today's Intention (Kavanah)") },
                    placeholder = { Text("What brings peace and meaning to today?") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("intention_input"),
                    maxLines = 2
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Top Priorities (up to 5)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    priorities.forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "• $item",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    priorities.removeAt(idx)
                                    val updated = completedIndices
                                        .filter { it != idx }
                                        .map { if (it > idx) it - 1 else it }
                                    completedIndices.clear()
                                    completedIndices.addAll(updated)
                                }
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Remove priority", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    if (priorities.size < 5) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = newPriorityText,
                                onValueChange = { if (it.length <= 140) newPriorityText = it },
                                placeholder = { Text("Add a priority...") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("priority_input")
                            )
                            IconButton(
                                onClick = {
                                    val clean = newPriorityText.trim()
                                    if (clean.isNotEmpty() && priorities.size < 5) {
                                        priorities.add(clean)
                                        newPriorityText = ""
                                    }
                                },
                                modifier = Modifier.testTag("add_priority_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Add priority", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = gratitude,
                    onValueChange = { if (it.length <= 500) gratitude = it },
                    label = { Text("Gratitude & Evening Reflection (Modeh Ani)") },
                    placeholder = { Text("Note one small blessing from today...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gratitude_input"),
                    maxLines = 3
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(onClick = { isEditing = false }) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val pending = newPriorityText.trim()
                            if (pending.isNotEmpty() && priorities.size < 5) {
                                priorities.add(pending)
                                newPriorityText = ""
                            }
                            onSave(intention, gratitude, priorities.toList(), completedIndices.toList())
                            isEditing = false
                        },
                        modifier = Modifier.testTag("save_reflection_button")
                    ) {
                        Text("Save Journal")
                    }
                }
            } else {
                // Archival paper read view with inline priority checkoffs
                if (intention.isBlank() && priorities.isEmpty() && gratitude.isBlank()) {
                    Text(
                        text = "Tap the pen icon to set today's Kavanah, top priorities, and gratitude reflection.",
                        style = MaterialTheme.typography.bodyMedium,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    if (intention.isNotBlank()) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "INTENTION",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "“$intention”",
                                style = MaterialTheme.typography.titleMedium,
                                fontStyle = FontStyle.Italic,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    if (priorities.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "TOP PRIORITIES",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            priorities.forEachIndexed { idx, task ->
                                val done = idx in completedIndices
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            val next = if (done) completedIndices - idx else completedIndices + idx
                                            completedIndices.clear()
                                            completedIndices.addAll(next)
                                            onSave(intention, gratitude, priorities.toList(), next)
                                        }
                                        .padding(vertical = 8.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (done) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.surfaceContainerHigh
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (done) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = "Completed",
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = task,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None
                                        ),
                                        color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                    if (gratitude.isNotBlank()) {
                        HorizontalDivider(color = luachColors.hairlineRule)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "GRATITUDE",
                                style = MaterialTheme.typography.labelSmall,
                                color = luachColors.goldAccent
                            )
                            Text(
                                text = gratitude,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}
