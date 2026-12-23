package com.mira.companion.ui

import android.app.Activity
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.AlarmClock
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import com.mira.companion.MainActivity
import com.mira.companion.RequestMicrophonePermission
import com.mira.companion.RequestNotificationsPermission
import com.mira.companion.data.ChatMessage
import com.mira.companion.data.JournalEntry
import com.mira.companion.data.Memory
import com.mira.companion.data.PlannerTask
import kotlinx.coroutines.launch

private enum class Page(val label: String) {
    HOME("Home"), CHAT("Chat"), VOICE("Voice"), MEMORIES("Memories"), SETTINGS("Settings"),
    JOURNAL("Diary"), PLANNER("Planner"), DEVICE("Device"),
}

@Composable
fun MiraRoot(
    viewModel: MiraViewModel,
    activity: MainActivity,
    onListen: (String, (String) -> Unit, (String) -> Unit) -> Unit,
    onStopListening: () -> Unit,
    onSpeak: (String, String, Float) -> Unit,
    onStopSpeaking: () -> Unit,
    onShare: (String) -> Unit,
) {
    val messages by viewModel.messages.collectAsState()
    val memories by viewModel.memories.collectAsState()
    val journal by viewModel.journal.collectAsState()
    val tasks by viewModel.tasks.collectAsState()
    val preferences by viewModel.preferences.collectAsState()
    val busy by viewModel.busy.collectAsState()
    val notice by viewModel.notice.collectAsState()
    var page by rememberSaveable { mutableStateOf(Page.HOME.name) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    LaunchedEffect(notice) {
        if (notice != null) {
            snackbar.showSnackbar(notice!!)
            viewModel.clearNotice()
        }
    }

    RequestMicrophonePermission(onGranted = {
        onListen(
            preferences.language,
            viewModel::sendMessage,
            viewModel::showNotice,
        )
    }) { requestMicrophone ->
        RequestNotificationsPermission(
            onGranted = { postNotification(context, viewModel::showNotice) },
            content = { requestNotifications ->
            Scaffold(
                contentWindowInsets = WindowInsets.navigationBars,
                snackbarHost = { SnackbarHost(snackbar) },
                bottomBar = {
                    NavigationBar(containerColor = Color(0xFF171123)) {
                        listOf(
                            Page.HOME to Icons.Default.Home,
                            Page.CHAT to Icons.Default.Send,
                            Page.VOICE to Icons.Default.Mic,
                            Page.MEMORIES to Icons.Default.Psychology,
                            Page.SETTINGS to Icons.Default.Settings,
                        ).forEach { (item, icon) ->
                            NavigationBarItem(
                                selected = page == item.name,
                                onClick = { page = item.name },
                                icon = { Icon(icon, contentDescription = item.label) },
                                label = { Text(item.label) },
                            )
                        }
                    }
                },
            ) { padding ->
                Box(
                    Modifier.fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color(0xFF100B1C), Color(0xFF171126))))
                        .padding(padding),
                ) {
                    when (Page.valueOf(page)) {
                        Page.HOME -> HomeScreen(
                            personality = preferences.personality,
                            onPersonality = viewModel::setPersonality,
                            onNavigate = { page = it.name },
                            onStartChat = { page = Page.CHAT.name },
                        )
                        Page.CHAT -> ChatScreen(
                            messages, busy, onSend = viewModel::sendMessage,
                            onClear = viewModel::clearConversation,
                            onListen = requestMicrophone,
                        )
                        Page.VOICE -> VoiceScreen(
                            messages, busy, preferences.language, preferences.voiceSpeed,
                            onListen = requestMicrophone,
                            onStopListening = onStopListening,
                            onSpeak = onSpeak,
                            onStopSpeaking = onStopSpeaking,
                            onOpenChat = { page = Page.CHAT.name },
                        )
                        Page.MEMORIES -> MemoriesScreen(
                            memories, viewModel::saveMemory, viewModel::deleteMemory,
                            viewModel::updateMemory, viewModel::clearMemories, onExport = {
                                scope.launch { onShare(viewModel.exportPrivateData()) }
                            },
                        )
                        Page.SETTINGS -> SettingsScreen(
                            preferences = preferences,
                            onPersonality = viewModel::setPersonality,
                            onLanguage = viewModel::setLanguage,
                            onSpeed = viewModel::setVoiceSpeed,
                            onSaveProvider = viewModel::saveProvider,
                            onRemoveKey = viewModel::removeProviderKey,
                            onClearHistory = viewModel::clearConversation,
                            onClearMemories = viewModel::clearMemories,
                            onExport = { scope.launch { onShare(viewModel.exportPrivateData()) } },
                        )
                        Page.JOURNAL -> JournalScreen(journal, viewModel::saveJournal) { page = Page.HOME.name }
                        Page.PLANNER -> PlannerScreen(tasks, viewModel::addTask, viewModel::toggleTask, viewModel::deleteTask) { page = Page.HOME.name }
                        Page.DEVICE -> DeviceScreen(
                            activity = activity,
                            onShowNotification = requestNotifications,
                            onMessage = viewModel::showNotice,
                        ) { page = Page.HOME.name }
                    }
                }
            }
        })
    }
}

@Composable
private fun HomeScreen(
    personality: String,
    onPersonality: (String) -> Unit,
    onNavigate: (Page) -> Unit,
    onStartChat: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("MIRA AI", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Your World. Your Companion.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Default.Language, contentDescription = "Languages", tint = MaterialTheme.colorScheme.tertiary)
        }
        Spacer(Modifier.height(6.dp))
        MiraAvatar(130.dp)
        Text("Hi, I'm MIRA", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
        Text("A companion who listens, remembers what you choose, and helps you make today yours.",
            textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Girlfriend", "Best Friend", "Personal Assistant").forEach { mode ->
                ModeChip(mode, mode == personality) { onPersonality(mode) }
            }
        }
        Button(onClick = onStartChat, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Send, null)
            Spacer(Modifier.width(8.dp))
            Text("Talk with MIRA")
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FeatureCard("Personal diary", "Private journal", Icons.Default.CalendarMonth, Modifier.weight(1f)) {
                    onNavigate(Page.JOURNAL)
                }
                FeatureCard("Daily planner", "Keep your goals close", Icons.Default.Check, Modifier.weight(1f)) {
                    onNavigate(Page.PLANNER)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FeatureCard("Device tools", "Use supported actions", Icons.Default.Settings, Modifier.weight(1f)) {
                    onNavigate(Page.DEVICE)
                }
                FeatureCard("Your memories", "You stay in control", Icons.Default.Psychology, Modifier.weight(1f)) {
                    onNavigate(Page.MEMORIES)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun ModeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    androidx.compose.material3.FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, maxLines = 1) },
    )
}

@Composable
private fun FeatureCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    ElevatedCard(
        modifier = modifier.clickable(onClick = onClick),
        colors = CardDefaults.elevatedCardColors(containerColor = Color(0xFF211A31)),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ChatScreen(
    messages: List<ChatMessage>,
    busy: Boolean,
    onSend: (String) -> Unit,
    onClear: () -> Unit,
    onListen: () -> Unit,
) {
    var draft by rememberSaveable { mutableStateOf("") }
    var confirmClear by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            MiraAvatar(38.dp, animated = false)
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text("MIRA", fontWeight = FontWeight.Bold)
                Text("Your companion • private on this device", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = { confirmClear = true }) {
                Icon(Icons.Default.Delete, contentDescription = "Clear conversation")
            }
        }
        Divider(color = Color.White.copy(alpha = 0.08f))
        if (messages.isEmpty()) {
            Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center) {
                MiraAvatar(90.dp)
                Spacer(Modifier.height(18.dp))
                Text("What’s on your mind?", style = MaterialTheme.typography.titleLarge)
                Text("Choose what to share. You can clear this chat anytime.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(messages, key = { it.id }) { message -> MessageBubble(message) }
                if (busy) item { CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp) }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            IconButton(onClick = onListen) { Icon(Icons.Default.Mic, contentDescription = "Speak") }
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Message MIRA…") },
                maxLines = 4,
                shape = RoundedCornerShape(24.dp),
            )
            IconButton(
                onClick = { onSend(draft); draft = "" },
                enabled = draft.isNotBlank() && !busy,
            ) { Icon(Icons.Default.Send, contentDescription = "Send message", tint = MaterialTheme.colorScheme.primary) }
        }
    }
    if (confirmClear) {
        ConfirmDialog("Clear conversation?", "This deletes saved chat messages from this device.", {
            onClear(); confirmClear = false
        }) { confirmClear = false }
    }
}

@Composable
private fun MessageBubble(message: ChatMessage) {
    val isUser = message.role == "user"
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom) {
        if (!isUser) MiraAvatar(28.dp, animated = false)
        Spacer(Modifier.width(if (isUser) 30.dp else 8.dp))
        Text(
            message.content,
            Modifier.clip(RoundedCornerShape(18.dp))
                .background(if (isUser) Color(0xFF68459A) else Color(0xFF251D34))
                .padding(horizontal = 14.dp, vertical = 11.dp)
                .fillMaxWidth(0.82f),
            color = Color(0xFFFFF9FF),
        )
        Spacer(Modifier.width(if (isUser) 8.dp else 30.dp))
    }
}

@Composable
private fun VoiceScreen(
    messages: List<ChatMessage>,
    busy: Boolean,
    language: String,
    speed: Float,
    onListen: () -> Unit,
    onStopListening: () -> Unit,
    onSpeak: (String, String, Float) -> Unit,
    onStopSpeaking: () -> Unit,
    onOpenChat: () -> Unit,
) {
    val lastAnswer = messages.lastOrNull { it.role == "assistant" }?.content
    var baselineAnswerId by remember { mutableStateOf(messages.lastOrNull { it.role == "assistant" }?.id ?: 0L) }
    var speakNext by remember { mutableStateOf(false) }
    LaunchedEffect(lastAnswer, busy, speakNext) {
        val latest = messages.lastOrNull { it.role == "assistant" }
        if (speakNext && !busy && latest != null && latest.id > baselineAnswerId) {
            onSpeak(latest.content, language, speed)
            speakNext = false
        }
    }
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center) {
        Text("VOICE COMPANION", color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(28.dp))
        MiraAvatar(174.dp, animated = true)
        Spacer(Modifier.height(24.dp))
        Text(if (busy) "Thinking…" else "Ready when you are",
            style = MaterialTheme.typography.headlineSmall)
        Text("Speech recognition uses Android’s available speech service. MIRA listens only when you tap below.",
            Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = {
                baselineAnswerId = messages.lastOrNull { it.role == "assistant" }?.id ?: 0L
                speakNext = true
                onListen()
            }, enabled = !busy) {
                Icon(Icons.Default.Mic, null); Spacer(Modifier.width(6.dp)); Text("Start listening")
            }
            OutlinedButton(onClick = {
                speakNext = false
                onStopListening()
                onStopSpeaking()
            }) {
                Icon(Icons.Default.Stop, null); Spacer(Modifier.width(6.dp)); Text("Stop")
            }
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = { lastAnswer?.let { onSpeak(it, language, speed) } },
            enabled = lastAnswer != null,
        ) {
            Icon(Icons.Default.VolumeUp, null); Spacer(Modifier.width(6.dp)); Text("Speak last reply")
        }
        TextButton(onClick = onOpenChat) { Text("Open conversation") }
    }
}

@Composable
private fun MemoriesScreen(
    memories: List<Memory>,
    onSave: (String, String) -> Unit,
    onDelete: (Long) -> Unit,
    onUpdate: (Long, String, String) -> Unit,
    onClear: () -> Unit,
    onExport: () -> Unit,
) {
    var dialog by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Memory?>(null) }
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Text("Your memories", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("MIRA uses saved details only to personalize replies. Everything here is editable and stored locally.",
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp, bottom = 12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { dialog = true }) { Icon(Icons.Default.Add, null); Text("Add memory") }
            OutlinedButton(onClick = onExport) { Text("Export data") }
        }
        if (memories.isEmpty()) {
            EmptyMessage("No saved memories yet", "Add details you want MIRA to remember. Nothing is invented.")
        } else {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 12.dp)) {
                items(memories, key = { it.id }) { memory ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF211A31))) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.Top) {
                            Column(Modifier.weight(1f)) {
                                Text(memory.title, fontWeight = FontWeight.SemiBold)
                                Text(memory.body, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(memory.category, style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary)
                            }
                            IconButton(onClick = { editing = memory }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit memory")
                            }
                            IconButton(onClick = { onDelete(memory.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete memory")
                            }
                        }
                    }
                }
            }
            TextButton(onClick = { confirmClear = true }) { Text("Delete all memories") }
        }
    }
    if (dialog) {
        EntryDialog("Save a memory", "Detail to remember", onDismiss = { dialog = false }) { title, body ->
            onSave(title, body); dialog = false
        }
    }
    editing?.let { memory ->
        EntryDialog(
            title = "Edit memory",
            bodyLabel = "Detail to remember",
            initialTitle = memory.title,
            initialBody = memory.body,
            onDismiss = { editing = null },
        ) { title, body ->
            onUpdate(memory.id, title, body)
            editing = null
        }
    }
    if (confirmClear) ConfirmDialog("Delete all memories?", "This cannot be undone.", {
        onClear(); confirmClear = false
    }) { confirmClear = false }
}

@Composable
private fun SettingsScreen(
    preferences: com.mira.companion.data.CompanionPreferences,
    onPersonality: (String) -> Unit,
    onLanguage: (String) -> Unit,
    onSpeed: (Float) -> Unit,
    onSaveProvider: (String, String, String) -> Unit,
    onRemoveKey: () -> Unit,
    onClearHistory: () -> Unit,
    onClearMemories: () -> Unit,
    onExport: () -> Unit,
) {
    var endpoint by rememberSaveable(preferences.endpoint) { mutableStateOf(preferences.endpoint) }
    var model by rememberSaveable(preferences.model) { mutableStateOf(preferences.model) }
    var apiKey by rememberSaveable { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Text("Settings & privacy", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 18.dp, bottom = 12.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 22.dp)) {
            item {
                SettingsCard("Personality") {
                    Text("Switch modes whenever you like; your saved memory stays the same.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Girlfriend", "Best Friend", "Personal Assistant").forEach {
                            ModeChip(it, it == preferences.personality) { onPersonality(it) }
                        }
                    }
                }
            }
            item {
                SettingsCard("Voice") {
                    Text("Voice language")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("English", "Urdu", "Roman Urdu").forEach {
                            ModeChip(it, it == preferences.language) { onLanguage(it) }
                        }
                    }
                    Text("Speech speed: ${"%.1f".format(preferences.voiceSpeed)}×")
                    Slider(value = preferences.voiceSpeed, onValueChange = onSpeed, valueRange = 0.7f..1.3f)
                    Text("Available voices depend on the speech engines installed on your phone.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            item {
                SettingsCard("Connect an AI provider") {
                    Text("Bring your own compatible provider endpoint and key. The key is encrypted with Android Keystore and never included in app exports.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(endpoint, { endpoint = it }, Modifier.fillMaxWidth(),
                        label = { Text("HTTPS chat completions endpoint") }, singleLine = true)
                    OutlinedTextField(model, { model = it }, Modifier.fillMaxWidth(),
                        label = { Text("Model name") }, singleLine = true)
                    OutlinedTextField(apiKey, { apiKey = it }, Modifier.fillMaxWidth(),
                        label = { Text("API key (leave blank to keep saved key)") },
                        visualTransformation = PasswordVisualTransformation(), singleLine = true)
                    Button(onClick = { onSaveProvider(endpoint, model, apiKey); apiKey = "" }) {
                        Text("Save provider")
                    }
                    TextButton(onClick = onRemoveKey) { Text("Remove saved key") }
                    Text("Without a key, MIRA uses only simple offline commands and clearly labels that limitation.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                }
            }
            item {
                SettingsCard("Privacy") {
                    Text("Chats, memories, diary entries and tasks are held in the app’s local database. No analytics or advertising SDKs are included.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(onClick = onExport) { Text("Export chat, memory & diary data") }
                    TextButton(onClick = { confirmDelete = true }) { Text("Clear all chat and memories") }
                }
            }
            item {
                SettingsCard("Permissions") {
                    Text("Microphone access is requested only when you start voice input. Device actions use Android intents; protected settings remain under your control.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
    if (confirmDelete) ConfirmDialog("Clear chat and memories?",
        "This permanently deletes those items from this device. Diary entries and tasks are not affected.", {
            onClearHistory(); onClearMemories(); confirmDelete = false
        }) { confirmDelete = false }
}

@Composable
private fun SettingsCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF211A31))) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            content()
        }
    }
}

@Composable
private fun JournalScreen(entries: List<JournalEntry>, onSave: (String, String) -> Unit, onBack: () -> Unit) {
    var dialog by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        ScreenHeading("Personal diary", onBack)
        Text("Your diary stays on this phone and is not used as a memory unless you add it yourself.",
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(onClick = { dialog = true }, modifier = Modifier.padding(top = 12.dp)) {
            Icon(Icons.Default.Add, null); Text("New entry")
        }
        if (entries.isEmpty()) EmptyMessage("Your pages are yours", "Write a private reflection whenever you like.")
        else LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 12.dp)) {
            items(entries, key = { it.id }) {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF211A31))) {
                    Column(Modifier.padding(16.dp)) {
                        Text(it.title, fontWeight = FontWeight.SemiBold)
                        Text(it.body, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
    if (dialog) EntryDialog("New diary entry", "What would you like to remember?", { dialog = false }) { title, body ->
        onSave(title, body); dialog = false
    }
}

@Composable
private fun PlannerScreen(
    tasks: List<PlannerTask>,
    onAdd: (String) -> Unit,
    onToggle: (Long, Boolean) -> Unit,
    onDelete: (Long) -> Unit,
    onBack: () -> Unit,
) {
    var dialog by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        ScreenHeading("Daily planner", onBack)
        Text("A simple local checklist for the things you want to do.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(onClick = { dialog = true }, modifier = Modifier.padding(top = 12.dp)) {
            Icon(Icons.Default.Add, null); Text("Add task")
        }
        if (tasks.isEmpty()) EmptyMessage("A little room to plan", "Add a goal or next step to get started.")
        else LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 12.dp)) {
            items(tasks, key = { it.id }) { task ->
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF211A31))) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(task.completed, { onToggle(task.id, it) })
                        Text(task.title, Modifier.weight(1f), color = if (task.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
                        IconButton(onClick = { onDelete(task.id) }) { Icon(Icons.Default.Delete, "Delete task") }
                    }
                }
            }
        }
    }
    if (dialog) EntryDialog("Add a task", "What do you want to do?", { dialog = false }) { title, _ ->
        onAdd(title); dialog = false
    }
}

@Composable
private fun DeviceScreen(
    activity: Activity,
    onShowNotification: () -> Unit,
    onMessage: (String) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val battery = remember {
        (context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager)
            .getIntProperty(            BatteryManager.BATTERY_PROPERTY_CAPACITY)
    }
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        ScreenHeading("Device tools", onBack)
        Text("MIRA opens Android-approved screens and apps. Protected controls always ask you or remain in system settings.",
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 14.dp)) {
            item {
                DeviceAction(
                    if (battery in 0..100) "Battery: $battery%" else "Battery level unavailable",
                    "Read the current battery level",
                    Icons.Default.BatteryFull,
                ) { onMessage(if (battery in 0..100) "Battery is at $battery%." else "Android did not provide a battery percentage.") }
            }
            item {
                DeviceAction("Device information", "${Build.MANUFACTURER} ${Build.MODEL} • Android ${Build.VERSION.RELEASE}", Icons.Default.Settings) {
                    onMessage("Running Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) on ${Build.MANUFACTURER} ${Build.MODEL}.")
                }
            }
            item { DeviceAction("Open camera", "Launch the camera app", Icons.Default.CameraAlt) {
                runDeviceAction(onMessage) { context.startActivity(Intent("android.media.action.IMAGE_CAPTURE")) }
            } }
            item { DeviceAction("Open browser", "Search the web in your browser", Icons.Default.Language) {
                runDeviceAction(onMessage) { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"))) }
            } }
            item { DeviceAction("Open WhatsApp", "Open the installed app", Icons.Default.Send) {
                launchPackage(context, "com.whatsapp", onMessage)
            } }
            item { DeviceAction("Open YouTube", "Open the installed app", Icons.Default.Send) {
                launchPackage(context, "com.google.android.youtube", onMessage)
            } }
            item { DeviceAction("Set an alarm", "Android Clock handles confirmation", Icons.Default.CalendarMonth) {
                runDeviceAction(onMessage) {
                    context.startActivity(Intent(AlarmClock.ACTION_SET_ALARM).putExtra(AlarmClock.EXTRA_SKIP_UI, false))
                }
            } }
            item { DeviceAction("Wi-Fi settings", "Choose networks in Android settings", Icons.Default.Settings) {
                openSystemSettings(context, Settings.ACTION_WIFI_SETTINGS, onMessage)
            } }
            item { DeviceAction("Bluetooth settings", "Manage connected devices", Icons.Default.Settings) {
                openSystemSettings(context, Settings.ACTION_BLUETOOTH_SETTINGS, onMessage)
            } }
            item { DeviceAction("Location settings", "Review location access", Icons.Default.Settings) {
                openSystemSettings(context, Settings.ACTION_LOCATION_SOURCE_SETTINGS, onMessage)
            } }
            item { DeviceAction("App settings", "Manage MIRA permissions and storage", Icons.Default.Settings) {
                runDeviceAction(onMessage) {
                    context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:${context.packageName}")))
                }
            } }
            item { DeviceAction("Volume up", "Raise media volume one step", Icons.Default.VolumeUp) {
                runDeviceAction(onMessage) {
                    (context.getSystemService(Context.AUDIO_SERVICE) as AudioManager)
                        .adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
                }
            } }
            item { DeviceAction("Volume down", "Lower media volume one step", Icons.Default.VolumeUp) {
                runDeviceAction(onMessage) {
                    (context.getSystemService(Context.AUDIO_SERVICE) as AudioManager)
                        .adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
                }
            } }
            item { DeviceAction("Test notification", "Post a local MIRA notification", Icons.Default.Notifications) {
                onShowNotification()
            } }
        }
    }
}

@Composable
private fun DeviceAction(title: String, detail: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF211A31))) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.tertiary)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun runDeviceAction(onMessage: (String) -> Unit, action: () -> Unit) {
    runCatching(action).onFailure {
        onMessage(it.message ?: "Android could not complete that action.")
    }
}

private fun launchPackage(context: Context, packageName: String, onMessage: (String) -> Unit) {
    val intent = context.packageManager.getLaunchIntentForPackage(packageName)
    if (intent == null) onMessage("That app isn't installed or Android doesn't allow it to be opened.")
    else runDeviceAction(onMessage) { context.startActivity(intent) }
}

private fun openSystemSettings(context: Context, action: String, onMessage: (String) -> Unit) =
    runDeviceAction(onMessage) { context.startActivity(Intent(action)) }

private fun postNotification(context: Context, onMessage: (String) -> Unit) {
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    if (Build.VERSION.SDK_INT >= 26) {
        manager.createNotificationChannel(NotificationChannel("mira_local", "MIRA", NotificationManager.IMPORTANCE_DEFAULT))
    }
    if (Build.VERSION.SDK_INT >= 33 &&
        context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
    ) {
        onMessage("Allow notifications in Android's permission prompt, then try again.")
        return
    }
    val notification = NotificationCompat.Builder(context, "mira_local")
        .setSmallIcon(com.mira.companion.R.drawable.ic_notification)
        .setContentTitle("MIRA AI")
        .setContentText("Your companion is right here when you need her.")
        .setAutoCancel(true)
        .build()
    runDeviceAction(onMessage) { manager.notify(1, notification) }
}

@Composable
private fun ScreenHeading(title: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") }
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun EmptyMessage(title: String, description: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 35.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        MiraAvatar(70.dp)
        Text(title, Modifier.padding(top = 12.dp), fontWeight = FontWeight.SemiBold)
        Text(description, Modifier.padding(top = 4.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

@Composable
private fun EntryDialog(
    title: String,
    bodyLabel: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
    initialTitle: String = "",
    initialBody: String = "",
) {
    var name by rememberSaveable(title, initialTitle) { mutableStateOf(initialTitle) }
    var body by rememberSaveable(title, initialBody) { mutableStateOf(initialBody) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Title") }, singleLine = true)
                OutlinedTextField(body, { body = it }, label = { Text(bodyLabel) }, minLines = 3)
            }
        },
        confirmButton = { TextButton(onClick = { onSave(name, body) }, enabled = name.isNotBlank() && body.isNotBlank()) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun ConfirmDialog(title: String, message: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Delete") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
