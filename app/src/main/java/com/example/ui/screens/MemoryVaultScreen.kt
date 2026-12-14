package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.CustomCommandEntity
import com.example.data.local.MemoryEntity
import com.example.data.remote.CloudMemory
import com.example.ui.components.GlassmorphicCard
import com.example.ui.theme.SwaraCoral
import com.example.ui.theme.SwaraCyan
import com.example.ui.theme.SwaraEmerald
import com.example.ui.theme.SwaraGlassBorder
import com.example.ui.theme.SwaraSurface
import com.example.ui.theme.SwaraTextPrimary
import com.example.ui.theme.SwaraTextSecondary
import com.example.ui.theme.SwaraViolet
import com.example.ui.theme.SwaraVoid
import com.example.viewmodel.CloudUiState

@Composable
fun MemoryVaultScreen(
    memories: List<MemoryEntity>,
    cloudMemoriesState: CloudUiState<List<CloudMemory>>,
    customCommands: List<CustomCommandEntity>,
    onAddMemory: (title: String, content: String, category: String) -> Unit,
    onUpdateMemory: (MemoryEntity) -> Unit,
    onDeleteMemory: (Long) -> Unit,
    onUpdateCloudMemory: (CloudMemory) -> Unit,
    onDeleteCloudMemory: (String) -> Unit,
    onClearChatHistory: () -> Unit,
    onAddCustomCommand: (phrase: String, actionType: String, target: String) -> Unit,
    onDeleteCustomCommand: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var editingMemory by remember { mutableStateOf<MemoryEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showCommandDialog by remember { mutableStateOf(false) }
    var showClearChatConfirm by remember { mutableStateOf(false) }

    val categories = listOf("All", "Preference", "Note", "Command", "Summary")
    val filtered = remember(memories, search, selectedCategory) {
        memories.filter { m ->
            val catMatch = selectedCategory == "All" || m.category.equals(selectedCategory, ignoreCase = true)
            val queryMatch = search.isBlank() ||
                m.title.contains(search, ignoreCase = true) ||
                m.content.contains(search, ignoreCase = true)
            catMatch && queryMatch
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Private Memory Vault",
                            style = MaterialTheme.typography.headlineMedium,
                            color = SwaraTextPrimary
                        )
                        Text(
                            text = when (cloudMemoriesState) {
                                is CloudUiState.Loading -> "Syncing with Cloud Firestore..."
                                is CloudUiState.Success -> "Local Vault + Cloud Synced (${cloudMemoriesState.data.size} cloud)"
                                is CloudUiState.Error -> "Cloud Sync Error: ${cloudMemoriesState.message}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (cloudMemoriesState is CloudUiState.Error) SwaraCoral else SwaraEmerald
                        )
                    }
                    Button(
                        onClick = { showAddDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = SwaraCyan, contentColor = SwaraVoid),
                        modifier = Modifier.testTag("add_memory_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add", fontWeight = FontWeight.Bold)
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search stored memories...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("memory_search_input")
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    GlassmorphicCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No memories stored in this view yet.",
                            style = MaterialTheme.typography.titleMedium,
                            color = SwaraTextPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Tap 'Add' to store personal preferences, study notes, or important reminders for SWARA to remember.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SwaraTextSecondary
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { mem ->
                    GlassmorphicCard(
                        modifier = Modifier.fillMaxWidth(),
                        glowAccent = if (mem.isPinned) SwaraViolet else SwaraCyan
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = SwaraCyan.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = mem.category.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SwaraCyan,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Row {
                                IconButton(onClick = { onUpdateMemory(mem.copy(isPinned = !mem.isPinned)) }) {
                                    Icon(
                                        imageVector = if (mem.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                        contentDescription = "Pin memory",
                                        tint = if (mem.isPinned) SwaraViolet else SwaraTextSecondary
                                    )
                                }
                                IconButton(onClick = { editingMemory = mem }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit memory", tint = SwaraCyan)
                                }
                                IconButton(onClick = { onDeleteMemory(mem.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete memory", tint = SwaraCoral)
                                }
                            }
                        }
                        Text(
                            text = mem.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = SwaraTextPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = mem.content,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SwaraTextSecondary
                        )
                    }
                }
            }

            if (cloudMemoriesState is CloudUiState.Success && cloudMemoriesState.data.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Cloud Synced Memories (${cloudMemoriesState.data.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = SwaraCyan
                    )
                }
                items(cloudMemoriesState.data, key = { "cloud_${it.id}" }) { cMem ->
                    GlassmorphicCard(
                        modifier = Modifier.fillMaxWidth(),
                        glowAccent = if (cMem.pinned) SwaraViolet else SwaraEmerald
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = SwaraEmerald.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "CLOUD • ${cMem.category.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SwaraEmerald,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Row {
                                IconButton(onClick = { onUpdateCloudMemory(cMem.copy(pinned = !cMem.pinned)) }) {
                                    Icon(
                                        imageVector = if (cMem.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                        contentDescription = "Pin cloud memory",
                                        tint = if (cMem.pinned) SwaraViolet else SwaraTextSecondary
                                    )
                                }
                                IconButton(onClick = { onDeleteCloudMemory(cMem.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete cloud memory", tint = SwaraCoral)
                                }
                            }
                        }
                        Text(cMem.title, style = MaterialTheme.typography.titleMedium, color = SwaraTextPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text(cMem.content, style = MaterialTheme.typography.bodyMedium, color = SwaraTextSecondary)
                    }
                }
            }

            // Custom Voice Commands Section
            item {
                Spacer(Modifier.height(6.dp))
                GlassmorphicCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = SwaraCyan, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Custom Voice Commands", style = MaterialTheme.typography.titleMedium, color = SwaraCyan)
                        }
                        TextButton(onClick = { showCommandDialog = true }, modifier = Modifier.testTag("add_custom_command_button")) {
                            Text("Add Command", color = SwaraCyan)
                        }
                    }
                    if (customCommands.isEmpty()) {
                        Text(
                            text = "Map phrases like \"Study mode\" or \"Music hub\" to instant app launches or web searches.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SwaraTextSecondary
                        )
                    } else {
                        customCommands.forEach { cmd ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SwaraSurface,
                                border = BorderStroke(1.dp, SwaraGlassBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("\"${cmd.triggerPhrase}\"", style = MaterialTheme.typography.bodyMedium, color = SwaraTextPrimary)
                                        Text("${cmd.actionType} -> ${cmd.actionTarget}", style = MaterialTheme.typography.labelSmall, color = SwaraCyan)
                                    }
                                    IconButton(onClick = { onDeleteCustomCommand(cmd.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete custom command", tint = SwaraCoral)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = { showClearChatConfirm = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("clear_chat_history_button"),
                    border = BorderStroke(1.dp, SwaraCoral.copy(alpha = 0.6f))
                ) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = SwaraCoral)
                    Spacer(Modifier.width(8.dp))
                    Text("Clear Conversation History", color = SwaraCoral)
                }
            }
        }
    }

    if (showAddDialog) {
        MemoryEditorDialog(
            initial = null,
            onDismiss = { showAddDialog = false },
            onSave = { title, content, cat ->
                onAddMemory(title, content, cat)
                showAddDialog = false
            }
        )
    }

    editingMemory?.let { mem ->
        MemoryEditorDialog(
            initial = mem,
            onDismiss = { editingMemory = null },
            onSave = { title, content, cat ->
                onUpdateMemory(mem.copy(title = title, content = content, category = cat))
                editingMemory = null
            }
        )
    }

    if (showCommandDialog) {
        var phrase by remember { mutableStateOf("") }
        var actionType by remember { mutableStateOf("OPEN_APP") }
        var target by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCommandDialog = false },
            title = { Text("Create Custom Voice Command") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = phrase,
                        onValueChange = { phrase = it },
                        label = { Text("Trigger phrase (e.g. Coding mode)") },
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("OPEN_APP", "WEB_SEARCH", "OPEN_PANEL").forEach { t ->
                            FilterChip(
                                selected = actionType == t,
                                onClick = { actionType = t },
                                label = { Text(t.replace("_", " "), style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = target,
                        onValueChange = { target = it },
                        label = {
                            Text(
                                when (actionType) {
                                    "OPEN_APP" -> "App name (e.g. YouTube)"
                                    "WEB_SEARCH" -> "Search query or URL"
                                    else -> "Panel (WIFI, BLUETOOTH, SETTINGS)"
                                }
                            )
                        },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddCustomCommand(phrase, actionType, target)
                        showCommandDialog = false
                    },
                    enabled = phrase.isNotBlank() && target.isNotBlank()
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showCommandDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showClearChatConfirm) {
        AlertDialog(
            onDismissRequest = { showClearChatConfirm = false },
            title = { Text("Clear Conversation History?") },
            text = { Text("This deletes stored chat messages on this device. Your saved Memory Vault items stay intact.") },
            confirmButton = {
                Button(
                    onClick = {
                        onClearChatHistory()
                        showClearChatConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SwaraCoral)
                ) { Text("Clear History") }
            },
            dismissButton = {
                TextButton(onClick = { showClearChatConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MemoryEditorDialog(
    initial: MemoryEntity?,
    onDismiss: () -> Unit,
    onSave: (title: String, content: String, category: String) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var content by remember { mutableStateOf(initial?.content.orEmpty()) }
    var category by remember { mutableStateOf(initial?.category ?: "Preference") }
    val cats = listOf("Preference", "Note", "Command", "Summary")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Private Memory" else "Edit Memory") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    cats.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Details") },
                    minLines = 2,
                    maxLines = 4
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, content, category) },
                enabled = title.isNotBlank() && content.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
