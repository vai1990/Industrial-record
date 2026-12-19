package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AssetHistoryEvent
import com.example.data.model.FaultTicket
import com.example.data.model.TicketPriority
import com.example.data.model.TicketStatus
import com.example.ui.components.AssetCodeBadge
import com.example.ui.components.HistoryEventRow
import com.example.ui.components.IsoDatePickerDialog
import com.example.ui.components.StatusPill
import com.example.ui.components.formatTimestamp
import com.example.ui.components.priorityColor
import com.example.ui.components.ticketStatusColors
import com.example.ui.components.todayIsoDate
import com.example.ui.theme.EmeraldOk

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TicketDetailScreen(
    ticket: FaultTicket,
    ticketHistory: List<AssetHistoryEvent>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onOpenAsset: (String) -> Unit,
    onSaveRepairDetails: (
        newStatus: TicketStatus,
        vendor: String,
        workRequired: String,
        dispatchDate: String,
        expectedReturnDate: String,
        costInr: Long,
        notes: String,
    ) -> Unit,
    onReinstallComplete: (
        location: String,
        sendToStore: Boolean,
        closeTicket: Boolean,
        note: String,
    ) -> Unit,
) {
    BackHandler(onBack = onBack)

    val currentStatus = TicketStatus.fromRaw(ticket.status)
    val priority = TicketPriority.fromRaw(ticket.priority)
    val isClosed = currentStatus == TicketStatus.CLOSED
    val (bg, fg) = ticketStatusColors(currentStatus)

    var editableStatus by remember(ticket.id, ticket.status) {
        mutableStateOf(
            if (currentStatus == TicketStatus.REPORTED) TicketStatus.SENT_FOR_REPAIR else currentStatus
        )
    }
    var vendor by remember(ticket.id, ticket.vendorOrDestination) { mutableStateOf(ticket.vendorOrDestination) }
    var workRequired by remember(ticket.id, ticket.workRequired) { mutableStateOf(ticket.workRequired) }
    var dispatchDate by remember(ticket.id, ticket.dispatchDate) {
        mutableStateOf(ticket.dispatchDate.ifBlank { todayIsoDate() })
    }
    var expectedReturnDate by remember(ticket.id, ticket.expectedReturnDate) {
        mutableStateOf(ticket.expectedReturnDate)
    }
    var costText by remember(ticket.id, ticket.repairCostInr) {
        mutableStateOf(if (ticket.repairCostInr > 0L) ticket.repairCostInr.toString() else "")
    }
    var repairNotes by remember(ticket.id, ticket.repairNotes) { mutableStateOf(ticket.repairNotes) }

    var showEtaPicker by remember { mutableStateOf(false) }
    var showDispatchPicker by remember { mutableStateOf(false) }
    var showReinstallDialog by remember { mutableStateOf(false) }

    if (showEtaPicker) {
        IsoDatePickerDialog(
            onDismiss = { showEtaPicker = false },
            onDateSelected = { expectedReturnDate = it },
        )
    }
    if (showDispatchPicker) {
        IsoDatePickerDialog(
            onDismiss = { showDispatchPicker = false },
            onDateSelected = { dispatchDate = it },
        )
    }
    if (showReinstallDialog) {
        ReinstallDialog(
            defaultLocation = ticket.removedFromLocation,
            isBusy = isBusy,
            onDismiss = { showReinstallDialog = false },
            onConfirm = { loc, toStore, close, note ->
                showReinstallDialog = false
                onReinstallComplete(loc, toStore, close, note)
            },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "दुरुस्ती पाठपुरावा",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                        )
                        Text(
                            text = "${ticket.assetCode} • ${ticket.assetName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("ticket_detail_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "मागे")
                    }
                },
                actions = {
                    TextButton(onClick = { onOpenAsset(ticket.assetId) }) {
                        Text("वस्तू इतिहास")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Summary Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AssetCodeBadge(code = ticket.assetCode)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatusPill(
                                    label = priority.marathiLabel,
                                    backgroundColor = priorityColor(priority).copy(alpha = 0.14f),
                                    contentColor = priorityColor(priority),
                                )
                                StatusPill(label = currentStatus.marathiLabel, backgroundColor = bg, contentColor = fg)
                            }
                        }

                        Text(
                            text = ticket.faultDescription,
                            style = MaterialTheme.typography.bodyLarge,
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        DetailPair("कुठून काढली", ticket.removedFromLocation)
                        DetailPair("नोंद मारली", "${ticket.reportedByName} • ${formatTimestamp(ticket.createdAt)}")
                        if (ticket.reinstalledLocation.isNotBlank()) {
                            DetailPair("पुन्हा बसवली", ticket.reinstalledLocation)
                        }
                        if (ticket.assignedToName.isNotBlank()) {
                            DetailPair("शेवटचे अद्यतन", ticket.assignedToName)
                        }
                    }
                }
            }

            // Status Stepper
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TicketStatus.entries.forEach { step ->
                            val reached = currentStatus.stepIndex >= step.stepIndex
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.width(72.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (reached) EmeraldOk else MaterialTheme.colorScheme.surfaceVariant
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (reached) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    } else {
                                        Text(
                                            text = "${step.stepIndex + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = step.marathiLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (reached) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                )
                            }
                        }
                    }
                }
            }

            // Electrician Repair Management Form
            item {
                if (isClosed) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "हे दुरुस्ती तिकीट पूर्ण व लॉक झाले आहे. सर्व नोंदी खालील इतिहासात सुरक्षित आहेत.",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                } else {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Build,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "इलेक्ट्रिशन दुरुस्ती माहिती भरा",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }

                            Text(
                                text = "सद्यस्थिती निवडा",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf(
                                    TicketStatus.SENT_FOR_REPAIR,
                                    TicketStatus.IN_PROGRESS,
                                    TicketStatus.READY_RETURN,
                                ).forEach { st ->
                                    FilterChip(
                                        selected = editableStatus == st,
                                        onClick = { editableStatus = st },
                                        label = { Text(st.marathiLabel) },
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = vendor,
                                onValueChange = { vendor = it },
                                label = { Text("कोठे पाठवायची आहे (वर्कशॉप / व्हेंडर)") },
                                placeholder = { Text("उदा. श्री गणेश मोटर रिवाइंडिंग, इन-हाऊस वर्कशॉप") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("repair_vendor_input"),
                            )

                            OutlinedTextField(
                                value = workRequired,
                                onValueChange = { workRequired = it },
                                label = { Text("तिचं काय काम करायचं आहे") },
                                placeholder = { Text("उदा. बेअरिंग बदलणे, रिवाइंडिंग, कार्ड रिपेअर") },
                                minLines = 2,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("repair_work_input"),
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                OutlinedButton(
                                    onClick = { showDispatchPicker = true },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "पाठवले: ${dispatchDate.ifBlank { "निवडा" }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                    )
                                }
                                OutlinedButton(
                                    onClick = { showEtaPicker = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("repair_eta_button"),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "येईल: ${expectedReturnDate.ifBlank { "ETA निवडा" }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = costText,
                                onValueChange = { txt -> costText = txt.filter { it.isDigit() } },
                                label = { Text("अंदाजे / प्रत्यक्ष खर्च (₹)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth(),
                            )

                            OutlinedTextField(
                                value = repairNotes,
                                onValueChange = { repairNotes = it },
                                label = { Text("इतर टिप / चलन नंबर") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth(),
                            )

                            Button(
                                onClick = {
                                    onSaveRepairDetails(
                                        editableStatus,
                                        vendor,
                                        workRequired,
                                        dispatchDate,
                                        expectedReturnDate,
                                        costText.toLongOrNull() ?: 0L,
                                        repairNotes,
                                    )
                                },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("save_repair_details_button"),
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp,
                                    )
                                } else {
                                    Text("दुरुस्ती माहिती जतन करा", fontWeight = FontWeight.Bold)
                                }
                            }

                            OutlinedButton(
                                onClick = { showReinstallDialog = true },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("reinstall_asset_button"),
                            ) {
                                Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("परत आली — पुन्हा बसवा / स्टोअरमध्ये ठेवा")
                            }
                        }
                    }
                }
            }

            // History Timeline for this Ticket
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "या तिकिटाचा संपूर्ण इतिहास (${ticketHistory.size})",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                        if (ticketHistory.isEmpty()) {
                            Text(
                                text = "अद्याप इतिहास उपलब्ध नाही.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp),
                            )
                        } else {
                            ticketHistory.forEachIndexed { idx, event ->
                                HistoryEventRow(event = event, showAssetBadge = false)
                                if (idx < ticketHistory.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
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
private fun DetailPair(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun ReinstallDialog(
    defaultLocation: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (location: String, sendToStore: Boolean, closeTicket: Boolean, note: String) -> Unit,
) {
    var sendToStore by remember { mutableStateOf(false) }
    var location by remember { mutableStateOf(defaultLocation) }
    var closeTicket by remember { mutableStateOf(true) }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("वस्तू परत आली / नवीन स्थान") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !sendToStore,
                        onClick = {
                            sendToStore = false
                            if (location == "इलेक्ट्रिकल स्टोअर रूम") location = defaultLocation
                        },
                        label = { Text("मशीनवर बसवली") },
                    )
                    FilterChip(
                        selected = sendToStore,
                        onClick = {
                            sendToStore = true
                            location = "इलेक्ट्रिकल स्टोअर रूम"
                        },
                        label = { Text("स्टोअरमध्ये ठेवली") },
                    )
                }
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text(if (sendToStore) "स्टोअर ठिकाण" else "कोठे बसवली *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("शेवटची टिप (पर्यायी)") },
                    placeholder = { Text("उदा. ट्रायल घेतली, करंट नॉर्मल आहे") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = closeTicket, onCheckedChange = { closeTicket = it })
                    Text(
                        text = "हे तिकीट 'पूर्ण' (Closed) म्हणून लॉक करा",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(location, sendToStore, closeTicket, note) },
                enabled = !isBusy && location.isNotBlank(),
            ) {
                Text("जतन करा")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("रद्द करा") }
        },
    )
}
