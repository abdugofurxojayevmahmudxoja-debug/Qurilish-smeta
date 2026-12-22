package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.calc.ConstructionCalcEngine
import com.example.calc.VarianceCheck
import com.example.data.SeedData
import com.example.data.TrackingStageRecord
import com.example.i18n.LocalizedStrings
import com.example.ui.AppUiState
import com.example.ui.QurilishViewModel
import com.example.ui.components.CheckBadge
import com.example.ui.components.DemoTag
import com.example.ui.components.SectionHeader
import com.example.ui.components.VerifiedStatusBadge
import com.example.ui.theme.AppTheme
import com.example.ui.theme.FormulaTextStyle

@Composable
fun SiteHubScreen(
    state: AppUiState,
    strings: LocalizedStrings,
    viewModel: QurilishViewModel
) {
    var subTab by remember { mutableIntStateOf(0) } // 0=Tracker, 1=E'lonlar, 2=Ustalar, 3=Chat, 4=Calendar
    var editStage by remember { mutableStateOf<TrackingStageRecord?>(null) }
    var newListingOpen by remember { mutableStateOf(false) }
    var newEventOpen by remember { mutableStateOf(false) }
    var chatDraft by remember { mutableStateOf("") }
    var sendAsDailyReport by remember { mutableStateOf(true) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("24/7 Tracker", "E'lonlar", "Ustalar", "Chat", "Calendar").forEachIndexed { idx, label ->
                FilterChip(
                    selected = subTab == idx,
                    onClick = { subTab = idx },
                    label = { Text(label) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (subTab) {
                0 -> {
                    item {
                        SectionHeader(
                            title = strings.trackerTitle,
                            subtitle = "Stages close ONLY with verification evidence • Variance flag > ${String.format("%.0f", state.settings.varianceThresholdPct)}%"
                        )
                    }
                    items(state.trackingStages, key = { it.stageCode }) { stage ->
                        val title = SeedData.stageDefinitions.firstOrNull { it.first == stage.stageCode }?.second ?: stage.stageCode
                        TrackingStageCard(
                            stage = stage,
                            title = title,
                            thresholdPct = state.settings.varianceThresholdPct,
                            onEdit = { editStage = stage }
                        )
                    }
                }
                1 -> {
                    item {
                        SectionHeader(
                            title = strings.jobsTitle,
                            subtitle = "Homeowner requests & verified company showcases",
                            trailing = {
                                Button(onClick = { newListingOpen = true }, modifier = Modifier.height(48.dp)) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("Post")
                                }
                            }
                        )
                    }
                    items(state.listings, key = { it.id }) { listing ->
                        ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(listing.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    if (listing.id.startsWith("demo_")) DemoTag()
                                }
                                Text("${listing.region} • ${listing.stageNeeded} • ${listing.authorName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(listing.description, style = MaterialTheme.typography.bodyMedium)
                                CheckBadge(listing.budgetNote)
                            }
                        }
                    }
                }
                2 -> {
                    item {
                        SectionHeader(
                            title = strings.craftsmenTitle,
                            subtitle = "Verified Ustalar • Ratings & Tiers set by Admin / Completed jobs"
                        )
                    }
                    item {
                        val primary = MaterialTheme.colorScheme.primary
                        val secondary = MaterialTheme.colorScheme.secondary
                        Surface(
                            modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(16.dp)),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Canvas(Modifier.fillMaxSize()) {
                                SeedData.demoCraftsmen.forEach { c ->
                                    val pt = Offset(size.width * c.mapX, size.height * c.mapY)
                                    drawCircle(primary.copy(alpha = 0.2f), 20f, pt)
                                    drawCircle(secondary, 8f, pt)
                                }
                            }
                        }
                    }
                    items(SeedData.demoCraftsmen, key = { it.id }) { usta ->
                        ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(usta.name, style = MaterialTheme.typography.titleSmall)
                                        Text("${usta.specialty} • ${usta.region}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Filled.Star, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(16.dp))
                                        Text("${usta.rating} (${usta.completedJobs})", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                Text(usta.portfolioSummary, style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    VerifiedStatusBadge(verified = true, label = "Verified • ${usta.tier.label}")
                                    DemoTag()
                                }
                            }
                        }
                    }
                }
                3 -> {
                    item {
                        SectionHeader(title = "Project Chat", subtitle = "Daily progress reports with stage % tags")
                    }
                    items(state.chatMessages, key = { it.id }) { msg ->
                        ElevatedCard(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${msg.author} • ${msg.roleLabel}", style = MaterialTheme.typography.labelLarge)
                                    Text(msg.timeLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (msg.dailyReport) {
                                    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(6.dp)) {
                                        Text(
                                            "DAILY REPORT ${msg.stageCode ?: ""} ${msg.progressPct?.let { "($it%)" } ?: ""}",
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Switch(checked = sendAsDailyReport, onCheckedChange = { sendAsDailyReport = it })
                                Text("Tag as Daily Progress Report", style = MaterialTheme.typography.bodySmall)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = chatDraft,
                                    onValueChange = { chatDraft = it },
                                    placeholder = { Text("Write site update...") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        if (chatDraft.isNotBlank()) {
                                            viewModel.sendChatMessage(chatDraft, sendAsDailyReport, "S3", 70)
                                            chatDraft = ""
                                        }
                                    },
                                    modifier = Modifier.height(52.dp)
                                ) { Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send") }
                            }
                        }
                    }
                }
                4 -> {
                    item {
                        SectionHeader(
                            title = "Calendar & Reminders",
                            subtitle = "Configurable alerts: 1d, 5h, 4h, 3h, 2h, 1h",
                            trailing = {
                                Button(onClick = { newEventOpen = true }, modifier = Modifier.height(48.dp)) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("Add")
                                }
                            }
                        )
                    }
                    items(state.calendarEvents, key = { it.id }) { ev ->
                        ElevatedCard(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ev.title, style = MaterialTheme.typography.titleSmall)
                                    Text("${ev.dateLabel} • ${ev.eventType} • ${ev.reminderLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Icon(
                                    Icons.Filled.NotificationsActive,
                                    contentDescription = if (ev.soundEnabled) "Sound on" else "Silent",
                                    tint = if (ev.soundEnabled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    editStage?.let { target ->
        StageUpdateDialog(
            stage = target,
            onDismiss = { editStage = null },
            onSave = { pct, used, evidence, done ->
                viewModel.updateTrackingStage(target.stageCode, pct, used, evidence, done)
                editStage = null
            }
        )
    }

    if (newListingOpen) {
        CreateListingDialog(
            onDismiss = { newListingOpen = false },
            onCreate = { title, desc, region, stage, type ->
                viewModel.createListing(title, desc, region, stage, type)
                newListingOpen = false
            }
        )
    }

    if (newEventOpen) {
        AddCalendarEventDialog(
            onDismiss = { newEventOpen = false },
            onSave = { title, type, date, reminder, sound ->
                viewModel.addCalendarEvent(title, type, date, reminder, sound)
                newEventOpen = false
            }
        )
    }
}

@Composable
private fun TrackingStageCard(
    stage: TrackingStageRecord,
    title: String,
    thresholdPct: Double,
    onEdit: () -> Unit
) {
    val variance = stage.usedQty?.let { VarianceCheck.evaluate(it, stage.plannedQty, thresholdPct) }
    val sem = AppTheme.semantic
    ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("${stage.stageCode} • $title", style = MaterialTheme.typography.titleSmall)
                    Text("ETA: ${stage.eta} • Status: ${stage.status}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("${stage.progressPct}%", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
            LinearProgressIndicator(
                progress = { stage.progressPct / 100f },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Planned Q_final: ${ConstructionCalcEngine.fmt(stage.plannedQty, 1)}", style = FormulaTextStyle)
                Text("Used: ${stage.usedQty?.let { ConstructionCalcEngine.fmt(it, 1) } ?: "—"}", style = FormulaTextStyle)
            }
            if (variance != null && variance.flagged) {
                Surface(color = sem.checkBg, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, sem.checkBorder)) {
                    Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = sem.checkFg, modifier = Modifier.size(14.dp))
                        Text("Variance ${String.format("%+.1f", variance.deltaPct)}% (> ${thresholdPct.toInt()}%)", style = MaterialTheme.typography.labelSmall, color = sem.checkFg)
                    }
                }
            }
            if (stage.evidenceNote.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = sem.verifiedFg, modifier = Modifier.size(14.dp))
                    Text(stage.evidenceNote, style = MaterialTheme.typography.bodySmall, color = sem.verifiedFg)
                }
            }
            OutlinedButton(onClick = onEdit, modifier = Modifier.height(48.dp)) {
                Text("Log Progress / Evidence")
            }
        }
    }
}

@Composable
private fun StageUpdateDialog(
    stage: TrackingStageRecord,
    onDismiss: () -> Unit,
    onSave: (Int, Double?, String, Boolean) -> Unit
) {
    var pctTxt by remember { mutableStateOf(stage.progressPct.toString()) }
    var usedTxt by remember { mutableStateOf(stage.usedQty?.toString().orEmpty()) }
    var evidence by remember { mutableStateOf(stage.evidenceNote) }
    var markDone by remember { mutableStateOf(stage.status == "done") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update ${stage.stageCode}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = pctTxt, onValueChange = { pctTxt = it }, label = { Text("Progress % (0-100)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(value = usedTxt, onValueChange = { usedTxt = it }, label = { Text("Actual used qty (planned ${stage.plannedQty})") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                OutlinedTextField(value = evidence, onValueChange = { evidence = it }, label = { Text("Verification evidence (required to close)") }, minLines = 2)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Switch(checked = markDone, onCheckedChange = { markDone = it })
                    Text("Close stage as Done")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(pctTxt.toIntOrNull() ?: stage.progressPct, usedTxt.toDoubleOrNull(), evidence, markDone) },
                enabled = !markDone || evidence.trim().length >= 3
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun CreateListingDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var region by remember { mutableStateOf("Toshkent shahri") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Post to E'lonlar") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Job or Showcase Title") }, singleLine = true)
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Scope of work (budget remains [CHECK])") }, minLines = 3)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SeedData.regions.take(5).forEach { r -> FilterChip(selected = region == r, onClick = { region = r }, label = { Text(r) }) }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onCreate(title, desc, region, "S6 Masonry", "project_request") }, enabled = title.length >= 3 && desc.length >= 5) { Text("Post") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddCalendarEventDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("2026-12-30") }
    var reminder by remember { mutableStateOf(SeedData.reminderOffsets.first()) }
    var sound by remember { mutableStateOf(true) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Reminder") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SeedData.reminderOffsets.forEach { offset -> FilterChip(selected = reminder == offset, onClick = { reminder = offset }, label = { Text(offset) }) }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Switch(checked = sound, onCheckedChange = { sound = it })
                    Text("Sound alert enabled")
                }
            }
        },
        confirmButton = { Button(onClick = { onSave(title, "milestone", date, reminder, sound) }, enabled = title.isNotBlank()) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
