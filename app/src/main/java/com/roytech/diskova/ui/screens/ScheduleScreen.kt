package com.roytech.diskova.ui.screens

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.roytech.diskova.application.DiskovaApp
import com.roytech.diskova.data.database.ReminderEntity
import com.roytech.diskova.data.database.ScheduleEntity
import com.roytech.diskova.services.IcsEvent
import com.roytech.diskova.services.IcsParser
import com.roytech.diskova.services.ReminderScheduler
import com.roytech.diskova.ui.components.DiskovaCard
import com.roytech.diskova.ui.components.DiskovaFooter
import com.roytech.diskova.ui.components.EmptyState
import com.roytech.diskova.ui.theme.BrilliantWhite
import com.roytech.diskova.ui.theme.MutedWhite
import com.roytech.diskova.ui.theme.RoyTechRed
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ScheduleScreen() {
    val ctx = LocalContext.current
    val repo = remember { (ctx.applicationContext as DiskovaApp).repository }
    val scope = rememberCoroutineScope()
    val schedules by repo.schedules.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val reminders by repo.reminders.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())

    var showManualDialog by remember { mutableStateOf(false) }
    var showReminderDialog by remember { mutableStateOf<ScheduleEntity?>(null) }
    var previewEvents by remember { mutableStateOf<List<IcsEvent>?>(null) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    val icsPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                val text = ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!text.isNullOrBlank()) {
                    val parsed = IcsParser.parse(text)
                    if (parsed.isNotEmpty()) previewEvents = parsed
                }
            } catch (_: Exception) {
            }
        }
    }

    var soundPickerTarget by remember { mutableStateOf<((String) -> Unit)?>(null) }
    val soundPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                ctx.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
            soundPickerTarget?.invoke(uri.toString())
        }
    }

    fun requestExactAlarmIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            if (!am.canScheduleExactAlarms()) {
                try {
                    val i = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    ctx.startActivity(i)
                } catch (_: Exception) {
                }
            }
        }
    }

    fun requestNotificationIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showManualDialog = true },
                containerColor = RoyTechRed
            ) {
                Icon(Icons.Filled.Add, contentDescription = "New Schedule", tint = BrilliantWhite)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            Text("SCHEDULE", color = BrilliantWhite, style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(12.dp))

            OutlinedButton(
                onClick = { icsPicker.launch(arrayOf("text/calendar", "*/*")) },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("IMPORT .ICS CALENDAR FILE", color = BrilliantWhite)
            }
            Spacer(Modifier.height(12.dp))

            if (schedules.isEmpty() && reminders.isEmpty()) {
                EmptyState("No schedules yet", "Tap + to create one or import an .ics file.")
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(schedules, key = { it.id }) { item ->
                        DiskovaCard(modifier = Modifier.clickable { showReminderDialog = item }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, color = BrilliantWhite, style = MaterialTheme.typography.titleMedium)
                                    Spacer(Modifier.height(4.dp))
                                    Text(formatMillis(item.startMillis), color = MutedWhite, style = MaterialTheme.typography.bodyMedium)
                                    if (!item.location.isNullOrBlank()) {
                                        Text(item.location!!, color = MutedWhite)
                                    }
                                    Text("Tap to add reminder", color = RoyTechRed, style = MaterialTheme.typography.labelSmall)
                                }
                                IconButton(onClick = { scope.launch { repo.schedules.delete(item) } }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = RoyTechRed)
                                }
                            }
                        }
                    }

                    items(reminders, key = { "rem-${it.id}" }) { rem ->
                        DiskovaCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "${if (rem.type == "ALARM") "[ALARM]" else "[NOTIFY]"} ${rem.title}",
                                        color = BrilliantWhite,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(formatMillis(rem.triggerAtMillis), color = MutedWhite, style = MaterialTheme.typography.bodyMedium)
                                }
                                IconButton(onClick = {
                                    ReminderScheduler.cancel(ctx, rem)
                                    scope.launch { repo.reminders.delete(rem) }
                                }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = RoyTechRed)
                                }
                            }
                        }
                    }
                }
            }

            DiskovaFooter()
        }

        val preview = previewEvents
        if (preview != null) {
            AlertDialog(
                onDismissRequest = { previewEvents = null },
                title = { Text("Import ${preview.size} Event(s)?") },
                text = {
                    LazyColumn(modifier = Modifier.height(300.dp)) {
                        items(preview) { ev ->
                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                Text(ev.title, color = BrilliantWhite)
                                Text(formatMillis(ev.startMillis), color = MutedWhite)
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        scope.launch {
                            preview.forEach { ev ->
                                repo.schedules.insert(
                                    ScheduleEntity(
                                        title = ev.title,
                                        startMillis = ev.startMillis,
                                        endMillis = ev.endMillis,
                                        location = ev.location,
                                        description = ev.description,
                                        rrule = ev.rrule,
                                        timezone = ev.timezone,
                                        createdAt = System.currentTimeMillis()
                                    )
                                )
                            }
                        }
                        previewEvents = null
                    }) { Text("IMPORT ALL") }
                },
                dismissButton = {
                    TextButton(onClick = { previewEvents = null }) { Text("Cancel") }
                }
            )
        }

        if (showManualDialog) {
            var title by remember { mutableStateOf("") }
            var location by remember { mutableStateOf("") }
            var desc by remember { mutableStateOf("") }
            var minutesFromNow by remember { mutableStateOf("60") }

            AlertDialog(
                onDismissRequest = { showManualDialog = false },
                title = { Text("New Schedule") },
                text = {
                    Column {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Title") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = location,
                            onValueChange = { location = it },
                            label = { Text("Location (optional)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = desc,
                            onValueChange = { desc = it },
                            label = { Text("Description (optional)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = minutesFromNow,
                            onValueChange = { minutesFromNow = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Starts in how many minutes?") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        val mins = minutesFromNow.toLongOrNull() ?: 60L
                        val start = System.currentTimeMillis() + mins * 60_000L
                        scope.launch {
                            repo.schedules.insert(
                                ScheduleEntity(
                                    title = title.trim().ifBlank { "Untitled" },
                                    startMillis = start,
                                    endMillis = start + 60 * 60_000L,
                                    location = location.trim().ifBlank { null },
                                    description = desc.trim().ifBlank { null },
                                    createdAt = System.currentTimeMillis()
                                )
                            )
                        }
                        showManualDialog = false
                    }) { Text("Save") }
                },
                dismissButton = {
                    TextButton(onClick = { showManualDialog = false }) { Text("Cancel") }
                }
            )
        }

        val targetSchedule = showReminderDialog
        if (targetSchedule != null) {
            var remTitle by remember { mutableStateOf(targetSchedule.title) }
            var remDetails by remember { mutableStateOf(targetSchedule.description ?: "") }
            var isAlarm by remember { mutableStateOf(true) }
            var customSound by remember { mutableStateOf<String?>(null) }
            var minutesBefore by remember { mutableStateOf("0") }

            AlertDialog(
                onDismissRequest = { showReminderDialog = null },
                title = { Text("Set Reminder") },
                text = {
                    Column {
                        OutlinedTextField(
                            value = remTitle,
                            onValueChange = { remTitle = it },
                            label = { Text("Reminder Title") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = remDetails,
                            onValueChange = { remDetails = it },
                            label = { Text("Details") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = minutesBefore,
                            onValueChange = { minutesBefore = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Minutes before event (0 = at event time)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Full ringing alarm", color = BrilliantWhite, modifier = Modifier.weight(1f))
                            Switch(checked = isAlarm, onCheckedChange = { isAlarm = it })
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = {
                            soundPickerTarget = { uriStr -> customSound = uriStr }
                            soundPicker.launch(arrayOf("audio/*"))
                        }, modifier = Modifier.fillMaxWidth()) {
                            Text(customSound ?: "Pick custom sound (optional)", color = BrilliantWhite)
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        val before = minutesBefore.toLongOrNull() ?: 0L
                        val trigger = targetSchedule.startMillis - before * 60_000L
                        val reminder = ReminderEntity(
                            scheduleId = targetSchedule.id,
                            title = remTitle.trim().ifBlank { targetSchedule.title },
                            details = remDetails.trim().ifBlank { null },
                            triggerAtMillis = trigger,
                            type = if (isAlarm) "ALARM" else "NOTIFICATION",
                            soundUri = customSound,
                            enabled = true
                        )
                        requestNotificationIfNeeded()
                        requestExactAlarmIfNeeded()
                        scope.launch {
                            val newId = repo.reminders.insert(reminder)
                            ReminderScheduler.schedule(ctx, reminder.copy(id = newId))
                        }
                        showReminderDialog = null
                    }) { Text("Schedule") }
                },
                dismissButton = {
                    TextButton(onClick = { showReminderDialog = null }) { Text("Cancel") }
                }
            )
        }
    }
}

private fun formatMillis(millis: Long): String {
    val sdf = SimpleDateFormat("dd MMM yyyy • HH:mm", Locale.getDefault())
    return sdf.format(Date(millis))
}