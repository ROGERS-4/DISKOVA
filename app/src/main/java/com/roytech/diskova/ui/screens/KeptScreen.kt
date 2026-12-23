package com.roytech.diskova.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import com.roytech.diskova.data.database.ContactEntity
import com.roytech.diskova.data.database.KeptCommitmentEntity
import com.roytech.diskova.services.KeptEngine
import com.roytech.diskova.storage.VaultPinManager
import com.roytech.diskova.ui.components.DiskovaCard
import com.roytech.diskova.ui.components.DiskovaFooter
import com.roytech.diskova.ui.components.EmptyState
import com.roytech.diskova.ui.theme.BrilliantWhite
import com.roytech.diskova.ui.theme.MetallicSilver
import com.roytech.diskova.ui.theme.MutedWhite
import com.roytech.diskova.ui.theme.RoyTechRed
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun KeptScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val repo = remember { (ctx.applicationContext as DiskovaApp).repository }
    val scope = rememberCoroutineScope()

    val commitments by repo.keptCommitments.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val contacts by repo.contacts.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val activities by repo.keptActivity.observeRecent().collectAsStateWithLifecycle(initialValue = emptyList())

    var tabIndex by remember { mutableStateOf(0) }
    var filterCategory by remember { mutableStateOf("ALL") }
    var filterStatus by remember { mutableStateOf("ALL") }
    var search by remember { mutableStateOf("") }

    var showCreateDialog by remember { mutableStateOf(false) }
    var editingCommitment by remember { mutableStateOf<KeptCommitmentEntity?>(null) }
    var showContactDialog by remember { mutableStateOf(false) }
    var editingContact by remember { mutableStateOf<ContactEntity?>(null) }
    var viewingContact by remember { mutableStateOf<ContactEntity?>(null) }

    val stats = remember(commitments) { KeptEngine.calculateStats(commitments) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = BrilliantWhite)
            }
            Text(
                "KEPT",
                color = BrilliantWhite,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(8.dp))

        // Quick stats strip
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf(
                "Active: ${stats.active}",
                "Today: ${stats.dueToday}",
                "Upcoming: ${stats.upcoming}",
                "Overdue: ${stats.overdue}",
                "Done: ${stats.completed}",
                "I Owe: ${stats.iOwe}",
                "I'm Owed: ${stats.imOwed}",
                "Myself: ${stats.myself}"
            )) { label ->
                DiskovaCard(modifier = Modifier.padding(2.dp)) {
                    Text(label, color = BrilliantWhite)
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        TabRow(selectedTabIndex = tabIndex, containerColor = MaterialTheme.colorScheme.surface) {
            listOf("Dashboard", "Commitments", "Contacts", "History").forEachIndexed { i, label ->
                Tab(
                    selected = tabIndex == i,
                    onClick = { tabIndex = i },
                    text = { Text(label, color = BrilliantWhite) }
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        when (tabIndex) {
            0 -> KeptDashboard(
                commitments = commitments,
                activities = activities,
                onQuickCreate = { showCreateDialog = true },
                onOpenCommitments = { tabIndex = 1 }
            )
            1 -> KeptCommitmentsList(
                commitments = commitments,
                contacts = contacts,
                search = search,
                onSearchChange = { search = it },
                filterCategory = filterCategory,
                onCategoryChange = { filterCategory = it },
                filterStatus = filterStatus,
                onStatusChange = { filterStatus = it },
                onEdit = { editingCommitment = it },
                onCreate = { showCreateDialog = true },
                onComplete = { c ->
                    scope.launch {
                        repo.keptCommitments.update(c.copy(status = "COMPLETED", updatedAt = System.currentTimeMillis()))
                        KeptEngine.logActivity(repo, c.id, "COMPLETED", c.title)
                    }
                },
                onReopen = { c ->
                    scope.launch {
                        repo.keptCommitments.update(c.copy(status = "ACTIVE", updatedAt = System.currentTimeMillis()))
                        KeptEngine.logActivity(repo, c.id, "REOPENED", c.title)
                    }
                },
                onCancel = { c ->
                    scope.launch {
                        repo.keptCommitments.update(c.copy(status = "CANCELLED", updatedAt = System.currentTimeMillis()))
                        KeptEngine.logActivity(repo, c.id, "CANCELLED", c.title)
                    }
                },
                onArchive = { c ->
                    scope.launch {
                        repo.keptCommitments.update(c.copy(status = "ARCHIVED", updatedAt = System.currentTimeMillis()))
                        KeptEngine.logActivity(repo, c.id, "ARCHIVED", c.title)
                    }
                },
                onDelete = { c ->
                    scope.launch {
                        repo.keptCommitments.delete(c)
                        KeptEngine.logActivity(repo, c.id, "DELETED", c.title)
                    }
                }
            )
            2 -> KeptContactsList(
                contacts = contacts,
                commitments = commitments,
                onAdd = { showContactDialog = true },
                onEdit = { editingContact = it },
                onView = { viewingContact = it },
                onDelete = { contact ->
                    scope.launch {
                        repo.contacts.detachContactFromCommitments(contact.id)
                        repo.contacts.delete(contact)
                    }
                }
            )
            3 -> KeptHistory(activities = activities)
        }

        Spacer(Modifier.height(12.dp))
        DiskovaFooter()
    }

    // Floating action button for Commitments tab
    if (tabIndex == 1) {
        Box(modifier = Modifier.fillMaxSize()) {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = RoyTechRed,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(24.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = "New Commitment", tint = BrilliantWhite)
            }
        }
    }

    if (showCreateDialog || editingCommitment != null) {
        KeptCommitmentDialog(
            initial = editingCommitment,
            contacts = contacts,
            onDismiss = {
                showCreateDialog = false
                editingCommitment = null
            },
            onSave = { entity ->
                scope.launch {
                    val now = System.currentTimeMillis()
                    val savedId: Long = if (entity.id == 0L) {
                        val id = repo.keptCommitments.insert(entity.copy(createdAt = now, updatedAt = now))
                        KeptEngine.logActivity(repo, id, "CREATED", entity.title)
                        id
                    } else {
                        repo.keptCommitments.update(entity.copy(updatedAt = now))
                        KeptEngine.logActivity(repo, entity.id, "UPDATED", entity.title)
                        entity.id
                    }

                    var finalEntity = entity.copy(id = savedId)

                    // Schedule integration
                    val scheduleId = KeptEngine.ensureSchedule(repo, finalEntity)
                    if (scheduleId != null && finalEntity.linkedScheduleId == null) {
                        finalEntity = finalEntity.copy(linkedScheduleId = scheduleId)
                        repo.keptCommitments.update(finalEntity)
                    }

                    // Reminder integration
                    KeptEngine.syncReminder(ctx, repo, finalEntity)

                    // Recurring occurrences
                    if (finalEntity.recurring && finalEntity.dueAtMillis != null) {
                        val nexts = KeptEngine.nextOccurrences(finalEntity.dueAtMillis!!, finalEntity.rrule, 5)
                        nexts.forEach { occAt ->
                            if (repo.keptOccurrences.findOccurrence(finalEntity.id, occAt) == null) {
                                repo.keptOccurrences.insert(
                                    com.roytech.diskova.data.database.KeptOccurrenceEntity(
                                        commitmentId = finalEntity.id,
                                        occurrenceAtMillis = occAt,
                                        status = "ACTIVE"
                                    )
                                )
                            }
                        }
                    }
                }
                showCreateDialog = false
                editingCommitment = null
            }
        )
    }

    if (showContactDialog || editingContact != null) {
        KeptContactDialog(
            initial = editingContact,
            onDismiss = {
                showContactDialog = false
                editingContact = null
            },
            onSave = { contact ->
                scope.launch {
                    if (contact.id == 0L) repo.contacts.insert(contact)
                    else repo.contacts.update(contact)
                }
                showContactDialog = false
                editingContact = null
            }
        )
    }

    val viewContact = viewingContact
    if (viewContact != null) {
        val linked = commitments.filter { it.contactId == viewContact.id }
        AlertDialog(
            onDismissRequest = { viewingContact = null },
            title = { Text("Contact: ${viewContact.name}") },
            text = {
                Column {
                    if (viewContact.phone != null) Text("Phone: ${viewContact.phone}", color = BrilliantWhite)
                    if (viewContact.email != null) Text("Email: ${viewContact.email}", color = BrilliantWhite)
                    Spacer(Modifier.height(8.dp))
                    Text("Linked Commitments:", color = MetallicSilver)
                    if (linked.isEmpty()) Text("None", color = MutedWhite)
                    else linked.forEach { c -> Text("• ${c.title} (${c.status})", color = BrilliantWhite) }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewingContact = null }) { Text("Close", color = RoyTechRed) }
            }
        )
    }
}

@Composable
private fun KeptDashboard(
    commitments: List<KeptCommitmentEntity>,
    activities: List<com.roytech.diskova.data.database.KeptActivityEntity>,
    onQuickCreate: () -> Unit,
    onOpenCommitments: () -> Unit
) {
    val overdue = commitments.filter { KeptEngine.isOverdue(it) }
    val dueToday = commitments.filter {
        val due = it.dueAtMillis ?: return@filter false
        val now = System.currentTimeMillis()
        val dayStart = now - (now % (24 * 60 * 60 * 1000L))
        due in dayStart until (dayStart + 24 * 60 * 60 * 1000L) && it.status != "COMPLETED"
    }
    val upcoming = commitments.filter {
        (it.dueAtMillis ?: 0) > System.currentTimeMillis() && it.status != "COMPLETED" && it.status != "CANCELLED"
    }.sortedBy { it.dueAtMillis }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onQuickCreate, modifier = Modifier.weight(1f)) { Text("+ NEW COMMITMENT") }
                OutlinedButton(onClick = onOpenCommitments, modifier = Modifier.weight(1f)) { Text("VIEW ALL", color = BrilliantWhite) }
            }
        }
        if (overdue.isNotEmpty()) {
            item {
                DiskovaCard {
                    Text("OVERDUE (${overdue.size})", color = RoyTechRed, style = MaterialTheme.typography.labelSmall)
                    overdue.forEach { Text("• ${it.title} — ${formatDue(it.dueAtMillis)}", color = BrilliantWhite) }
                }
            }
        }
        if (dueToday.isNotEmpty()) {
            item {
                DiskovaCard {
                    Text("DUE TODAY (${dueToday.size})", color = MetallicSilver, style = MaterialTheme.typography.labelSmall)
                    dueToday.forEach { Text("• ${it.title}", color = BrilliantWhite) }
                }
            }
        }
        if (upcoming.isNotEmpty()) {
            item {
                DiskovaCard {
                    Text("UPCOMING", color = MetallicSilver, style = MaterialTheme.typography.labelSmall)
                    upcoming.take(5).forEach { Text("• ${it.title} — ${formatDue(it.dueAtMillis)}", color = BrilliantWhite) }
                }
            }
        }
        item {
            DiskovaCard {
                Text("RECENT ACTIVITY", color = RoyTechRed, style = MaterialTheme.typography.labelSmall)
                if (activities.isEmpty()) Text("No activity yet", color = MutedWhite)
                else activities.take(5).forEach { a ->
                    Text("[${formatTime(a.timestamp)}] ${a.action}: ${a.detail ?: ""}", color = BrilliantWhite)
                }
            }
        }
    }
}

@Composable
private fun KeptCommitmentsList(
    commitments: List<KeptCommitmentEntity>,
    contacts: List<ContactEntity>,
    search: String,
    onSearchChange: (String) -> Unit,
    filterCategory: String,
    onCategoryChange: (String) -> Unit,
    filterStatus: String,
    onStatusChange: (String) -> Unit,
    onEdit: (KeptCommitmentEntity) -> Unit,
    onCreate: () -> Unit,
    onComplete: (KeptCommitmentEntity) -> Unit,
    onReopen: (KeptCommitmentEntity) -> Unit,
    onCancel: (KeptCommitmentEntity) -> Unit,
    onArchive: (KeptCommitmentEntity) -> Unit,
    onDelete: (KeptCommitmentEntity) -> Unit
) {
    val filtered = commitments.filter { c ->
        val matchCat = filterCategory == "ALL" || c.category == filterCategory
        val matchStatus = filterStatus == "ALL" ||
                (filterStatus == "OVERDUE" && KeptEngine.isOverdue(c)) ||
                (filterStatus != "OVERDUE" && c.status == filterStatus)
        val contactName = contacts.find { it.id == c.contactId }?.name ?: ""
        val matchSearch = search.isBlank() ||
                c.title.contains(search, true) ||
                (c.description ?: "").contains(search, true) ||
                contactName.contains(search, true)
        matchCat && matchStatus && matchSearch
    }

    Column(modifier = Modifier.weight(1f)) {
        OutlinedTextField(
            value = search,
            onValueChange = onSearchChange,
            label = { Text("Search commitments, contacts") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("ALL", "I_OWE", "IM_OWED", "MYSELF")) { cat ->
                FilterChip(
                    selected = filterCategory == cat,
                    onClick = { onCategoryChange(cat) },
                    label = { Text(cat.replace("_", " ")) }
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("ALL", "ACTIVE", "IN_PROGRESS", "COMPLETED", "OVERDUE", "CANCELLED", "ARCHIVED")) { st ->
                FilterChip(
                    selected = filterStatus == st,
                    onClick = { onStatusChange(st) },
                    label = { Text(st) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            EmptyState("No commitments", "Tap + to create a commitment.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(filtered, key = { it.id }) { c ->
                    val contactName = contacts.find { it.id == c.contactId }?.name
                    val overdue = KeptEngine.isOverdue(c)
                    DiskovaCard(modifier = Modifier.clickable { onEdit(c) }) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(c.title, color = BrilliantWhite, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                if (overdue) Text("OVERDUE", color = RoyTechRed, style = MaterialTheme.typography.labelSmall)
                            }
                            Text("${c.category.replace("_", " ")} • ${c.status} • ${c.priority}", color = MutedWhite, style = MaterialTheme.typography.labelSmall)
                            if (contactName != null) Text("Contact: $contactName", color = MetallicSilver, style = MaterialTheme.typography.labelSmall)
                            if (c.dueAtMillis != null) Text("Due: ${formatDue(c.dueAtMillis)}", color = MetallicSilver, style = MaterialTheme.typography.labelSmall)
                            if (c.recurring) Text("Recurring: ${c.rrule ?: "custom"}", color = MetallicSilver, style = MaterialTheme.typography.labelSmall)
                            if (c.attachmentMediaId != null || c.attachmentDocId != null || c.attachmentVaultId != null) {
                                Text("Has attachment", color = MetallicSilver, style = MaterialTheme.typography.labelSmall)
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (c.status == "COMPLETED") TextButton(onClick = { onReopen(c) }) { Text("REOPEN") }
                                else TextButton(onClick = { onComplete(c) }) { Text("DONE") }
                                if (c.status != "CANCELLED") TextButton(onClick = { onCancel(c) }) { Text("CANCEL") }
                                if (c.status != "ARCHIVED") TextButton(onClick = { onArchive(c) }) { Text("ARCHIVE") }
                                IconButton(onClick = { onDelete(c) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = RoyTechRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeptContactsList(
    contacts: List<ContactEntity>,
    commitments: List<KeptCommitmentEntity>,
    onAdd: () -> Unit,
    onEdit: (ContactEntity) -> Unit,
    onView: (ContactEntity) -> Unit,
    onDelete: (ContactEntity) -> Unit
) {
    Column(modifier = Modifier.weight(1f)) {
        Button(onClick = onAdd, modifier = Modifier.fillMaxWidth()) { Text("+ ADD CONTACT") }
        Spacer(Modifier.height(8.dp))
        if (contacts.isEmpty()) {
            EmptyState("No contacts", "Tap + ADD CONTACT to create one.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(contacts, key = { it.id }) { contact ->
                    val count = commitments.count { it.contactId == contact.id }
                    DiskovaCard(modifier = Modifier.clickable { onView(contact) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(contact.name, color = BrilliantWhite, style = MaterialTheme.typography.titleMedium)
                                Text("$count commitment(s)", color = MutedWhite, style = MaterialTheme.typography.labelSmall)
                            }
                            TextButton(onClick = { onEdit(contact) }) { Text("EDIT") }
                            IconButton(onClick = { onDelete(contact) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = RoyTechRed)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeptHistory(
    activities: List<com.roytech.diskova.data.database.KeptActivityEntity>
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
        items(activities) { a ->
            DiskovaCard {
                Text("[${formatTime(a.timestamp)}] ${a.action}", color = RoyTechRed, style = MaterialTheme.typography.labelSmall)
                Text(a.detail ?: "", color = BrilliantWhite)
            }
        }
    }
}

@Composable
private fun KeptCommitmentDialog(
    initial: KeptCommitmentEntity?,
    contacts: List<ContactEntity>,
    onDismiss: () -> Unit,
    onSave: (KeptCommitmentEntity) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: "I_OWE") }
    var contactId by remember { mutableStateOf(initial?.contactId) }
    var dueOffsetMinutes by remember { mutableStateOf("60") }
    var priority by remember { mutableStateOf(initial?.priority ?: "NORMAL") }
    var status by remember { mutableStateOf(initial?.status ?: "ACTIVE") }
    var recurring by remember { mutableStateOf(initial?.recurring ?: false) }
    var rrule by remember { mutableStateOf(initial?.rrule ?: "WEEKLY") }
    var reminderOffset by remember { mutableStateOf((initial?.reminderOffsetMinutes ?: 10).toString()) }
    var reminderType by remember { mutableStateOf(initial?.reminderType ?: "NOTIFICATION") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var attachmentChoice by remember { mutableStateOf("NONE") } // NONE / MEDIA / DOC / VAULT

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New Commitment" else "Edit Commitment") },
        text = {
            Column {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                Row {
                    listOf("I_OWE", "IM_OWED", "MYSELF").forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.replace("_", " ")) }, modifier = Modifier.padding(end = 4.dp))
                    }
                }
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("LOW", "NORMAL", "HIGH", "URGENT")) { p ->
                        FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p) })
                    }
                }
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("ACTIVE", "IN_PROGRESS", "COMPLETED", "CANCELLED", "ARCHIVED")) { s ->
                        FilterChip(selected = status == s, onClick = { status = s }, label = { Text(s) })
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = dueOffsetMinutes, onValueChange = { dueOffsetMinutes = it.filter { ch -> ch.isDigit() } }, label = { Text("Due in minutes from now (or leave existing)") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                Text("Contact (optional)", color = MetallicSilver)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(selected = contactId == null, onClick = { contactId = null }, label = { Text("None") })
                    }
                    items(contacts) { ct ->
                        FilterChip(selected = contactId == ct.id, onClick = { contactId = ct.id }, label = { Text(ct.name) })
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Recurring", color = BrilliantWhite, modifier = Modifier.weight(1f))
                    androidx.compose.material3.Switch(checked = recurring, onCheckedChange = { recurring = it })
                }
                if (recurring) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("DAILY", "WEEKLY", "MONTHLY", "YEARLY")) { r ->
                            FilterChip(selected = rrule == r, onClick = { rrule = r }, label = { Text(r) })
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = reminderOffset, onValueChange = { reminderOffset = it.filter { ch -> ch.isDigit() } }, label = { Text("Reminder minutes before due") }, modifier = Modifier.fillMaxWidth())
                Row {
                    listOf("NOTIFICATION", "ALARM").forEach { t ->
                        FilterChip(selected = reminderType == t, onClick = { reminderType = t }, label = { Text(t) }, modifier = Modifier.padding(end = 4.dp))
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("Attachment type (placeholder ID linking from stored content)", color = MetallicSilver)
                Row {
                    listOf("NONE", "MEDIA", "DOC", "VAULT").forEach { a ->
                        FilterChip(selected = attachmentChoice == a, onClick = { attachmentChoice = a }, label = { Text(a) }, modifier = Modifier.padding(end = 4.dp))
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val due = System.currentTimeMillis() + (dueOffsetMinutes.toLongOrNull() ?: 60L) * 60_000L
                onSave(
                    (initial ?: KeptCommitmentEntity(
                        title = title.trim().ifBlank { "Untitled" },
                        description = description.trim().ifBlank { null },
                        category = category,
                        contactId = contactId,
                        dueAtMillis = due,
                        priority = priority,
                        status = status,
                        notes = notes.trim().ifBlank { null },
                        rrule = if (recurring) rrule else null,
                        recurring = recurring,
                        attachmentMediaId = null,
                        attachmentDocId = null,
                        attachmentVaultId = null,
                        linkedScheduleId = null,
                        reminderOffsetMinutes = reminderOffset.toIntOrNull(),
                        reminderType = reminderType,
                        createdAt = System.currentTimeMillis(),
                        updatedAt = System.currentTimeMillis()
                    )).copy(
                        title = title.trim().ifBlank { "Untitled" },
                        description = description.trim().ifBlank { null },
                        category = category,
                        contactId = contactId,
                        dueAtMillis = due,
                        priority = priority,
                        status = status,
                        notes = notes.trim().ifBlank { null },
                        rrule = if (recurring) rrule else null,
                        recurring = recurring,
                        reminderOffsetMinutes = reminderOffset.toIntOrNull(),
                        reminderType = reminderType,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun KeptContactDialog(
    initial: ContactEntity?,
    onDismiss: () -> Unit,
    onSave: (ContactEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var email by remember { mutableStateOf(initial?.email ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New Contact" else "Edit Contact") },
        text = {
            Column {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone (optional)") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email (optional)") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes (optional)") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                val entity = (initial ?: ContactEntity(name = name.trim().ifBlank { "Unknown" }, createdAt = System.currentTimeMillis()))
                    .copy(
                        name = name.trim().ifBlank { "Unknown" },
                        phone = phone.trim().ifBlank { null },
                        email = email.trim().ifBlank { null },
                        notes = notes.trim().ifBlank { null }
                    )
                onSave(entity)
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private fun formatDue(millis: Long?): String {
    if (millis == null) return "No due date"
    val sdf = SimpleDateFormat("dd MMM yyyy • HH:mm", Locale.getDefault())
    return sdf.format(Date(millis))
}

private fun formatTime(millis: Long): String {
    val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
    return sdf.format(Date(millis))
}