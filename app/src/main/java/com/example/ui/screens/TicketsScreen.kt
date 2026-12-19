package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AssetCategory
import com.example.data.model.ElectricalAsset
import com.example.data.model.FaultTicket
import com.example.data.model.TicketPriority
import com.example.data.model.TicketStatus
import com.example.ui.components.AssetCodeBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.priorityColor
import com.example.ui.components.ticketStatusColors
import com.example.ui.theme.AmberSecondary

@Composable
fun TicketsScreen(
    tickets: List<FaultTicket>,
    selectedFilter: TicketStatus?,
    onSelectFilter: (TicketStatus?) -> Unit,
    onOpenTicket: (String) -> Unit,
    onReportFaultClick: () -> Unit,
) {
    val filtered = remember(tickets, selectedFilter) {
        when (selectedFilter) {
            null -> tickets
            TicketStatus.SENT_FOR_REPAIR -> tickets.filter {
                it.status == TicketStatus.SENT_FOR_REPAIR.name || it.status == TicketStatus.IN_PROGRESS.name
            }
            TicketStatus.REINSTALLED -> tickets.filter {
                it.status == TicketStatus.REINSTALLED.name || it.status == TicketStatus.CLOSED.name
            }
            else -> tickets.filter { it.status == selectedFilter.name }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = selectedFilter == null,
                onClick = { onSelectFilter(null) },
                label = { Text("सर्व (${tickets.size})") },
            )
            FilterChip(
                selected = selectedFilter == TicketStatus.REPORTED,
                onClick = { onSelectFilter(TicketStatus.REPORTED) },
                label = { Text("नवीन बिघाड") },
            )
            FilterChip(
                selected = selectedFilter == TicketStatus.SENT_FOR_REPAIR,
                onClick = { onSelectFilter(TicketStatus.SENT_FOR_REPAIR) },
                label = { Text("दुरुस्तीस बाहेर") },
            )
            FilterChip(
                selected = selectedFilter == TicketStatus.READY_RETURN,
                onClick = { onSelectFilter(TicketStatus.READY_RETURN) },
                label = { Text("दुरुस्त / आले") },
            )
            FilterChip(
                selected = selectedFilter == TicketStatus.REINSTALLED,
                onClick = { onSelectFilter(TicketStatus.REINSTALLED) },
                label = { Text("बसवले / पूर्ण") },
            )
        }

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                EmptyStateCard(
                    icon = Icons.Filled.Build,
                    title = "या प्रकारात बिघाड नोंद नाही",
                    subtitle = "एखादी वस्तू खराब झाल्यास त्वरित खालील बटणावरून नोंदवा.",
                    actionLabel = "बिघाड नोंदवा",
                    onAction = onReportFaultClick,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(filtered, key = { it.id }) { ticket ->
                    TicketListCard(
                        ticket = ticket,
                        onClick = { onOpenTicket(ticket.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TicketListCard(
    ticket: FaultTicket,
    onClick: () -> Unit,
) {
    val status = TicketStatus.fromRaw(ticket.status)
    val priority = TicketPriority.fromRaw(ticket.priority)
    val (bg, fg) = ticketStatusColors(status)
    val pColor = priorityColor(priority)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("ticket_card_${ticket.assetCode}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    AssetCodeBadge(code = ticket.assetCode)
                    Text(
                        text = ticket.assetName,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                StatusPill(label = status.marathiLabel, backgroundColor = bg, contentColor = fg)
            }

            Text(
                text = ticket.faultDescription,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                InfoRow(icon = Icons.Filled.LocationOn, text = "कुठून काढली: ${ticket.removedFromLocation}")
                if (ticket.vendorOrDestination.isNotBlank()) {
                    InfoRow(
                        icon = Icons.Filled.LocalShipping,
                        text = "कोठे पाठवली: ${ticket.vendorOrDestination}",
                    )
                }
                if (ticket.workRequired.isNotBlank()) {
                    InfoRow(
                        icon = Icons.Filled.Build,
                        text = "काम: ${ticket.workRequired}",
                    )
                }
                if (ticket.expectedReturnDate.isNotBlank()) {
                    InfoRow(
                        icon = Icons.Filled.CalendarToday,
                        text = "कधी येईल (ETA): ${ticket.expectedReturnDate}",
                        tint = AmberSecondary,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "नोंद: ${ticket.reportedByName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Surface(
                    color = pColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        text = priority.marathiLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = pColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    tint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportFaultSheet(
    assets: List<ElectricalAsset>,
    preselectedAssetId: String?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmitExisting: (asset: ElectricalAsset, location: String, description: String, priority: TicketPriority) -> Unit,
    onSubmitNewAsset: (code: String, name: String, category: AssetCategory, location: String, description: String, priority: TicketPriority) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var useNewAsset by remember { mutableStateOf(assets.isEmpty()) }
    var selectedAsset by remember(assets, preselectedAssetId) {
        mutableStateOf(assets.firstOrNull { it.id == preselectedAssetId } ?: assets.firstOrNull())
    }
    var assetDropdownOpen by remember { mutableStateOf(false) }

    var newCode by remember { mutableStateOf("") }
    var newName by remember { mutableStateOf("") }
    var newCategory by remember { mutableStateOf(AssetCategory.MOTOR) }
    var location by remember(selectedAsset) { mutableStateOf(selectedAsset?.currentLocation.orEmpty()) }
    var description by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf(TicketPriority.HIGH) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "बिघाडाची नवीन नोंद करा",
                    style = MaterialTheme.typography.titleLarge,
                )
            }

            if (assets.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !useNewAsset,
                        onClick = { useNewAsset = false },
                        label = { Text("नोंदणीकृत वस्तू") },
                    )
                    FilterChip(
                        selected = useNewAsset,
                        onClick = { useNewAsset = true },
                        label = { Text("नवीन वस्तू जोडून नोंद") },
                    )
                }
            }

            if (!useNewAsset && assets.isNotEmpty()) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedCard(
                        onClick = { assetDropdownOpen = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "खराब झालेली वस्तू *",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = selectedAsset?.let { "${it.assetCode} — ${it.name}" } ?: "वस्तू निवडा",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                            }
                            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "वस्तू निवडा")
                        }
                    }
                    DropdownMenu(
                        expanded = assetDropdownOpen,
                        onDismissRequest = { assetDropdownOpen = false },
                    ) {
                        assets.forEach { asset ->
                            DropdownMenuItem(
                                text = {
                                    Text("${asset.assetCode} — ${asset.name} (${asset.currentLocation})")
                                },
                                onClick = {
                                    selectedAsset = asset
                                    location = asset.currentLocation
                                    assetDropdownOpen = false
                                },
                            )
                        }
                    }
                }
            } else {
                OutlinedTextField(
                    value = newCode,
                    onValueChange = { newCode = it.uppercase() },
                    label = { Text("वस्तू कोड * (उदा. MTR-104)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("वस्तूचे नाव * (उदा. १५ HP मोटर)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AssetCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = newCategory == cat,
                            onClick = { newCategory = cat },
                            label = { Text(cat.marathiLabel) },
                        )
                    }
                }
            }

            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text("कुठे लागली होती / कुठून काढली *") },
                placeholder = { Text("उदा. लाईन २ - कॉम्प्रेशर युनिट") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fault_location_input"),
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("काय खराब झाले / अडचण *") },
                placeholder = { Text("उदा. बेअरिंग आवाज, मोटर गरम होत आहे, ट्रिप होते") },
                minLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fault_description_input"),
            )

            Text(
                text = "तातडीची पातळी",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TicketPriority.entries.forEach { p ->
                    FilterChip(
                        selected = priority == p,
                        onClick = { priority = p },
                        label = { Text(p.marathiLabel) },
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = {
                    if (!useNewAsset && selectedAsset != null) {
                        onSubmitExisting(selectedAsset!!, location, description, priority)
                    } else {
                        onSubmitNewAsset(newCode, newName, newCategory, location, description, priority)
                    }
                },
                enabled = !isBusy && location.isNotBlank() && description.isNotBlank() &&
                    (if (!useNewAsset) selectedAsset != null else (newCode.isNotBlank() && newName.isNotBlank())),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_fault_button"),
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text("बिघाड नोंदवा व टीमला कळवा", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
