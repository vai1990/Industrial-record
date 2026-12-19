package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AssetHistoryEvent
import com.example.data.model.ElectricalAsset
import com.example.data.model.Factory
import com.example.data.model.FaultTicket
import com.example.data.model.TicketStatus
import com.example.ui.components.AssetCodeBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HistoryEventRow
import com.example.ui.components.KpiCard
import com.example.ui.components.StatusPill
import com.example.ui.components.copyToClipboard
import com.example.ui.components.shareJoinCode
import com.example.ui.components.ticketStatusColors
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.CrimsonFault
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SteelTertiary

@Composable
fun DashboardScreen(
    factory: Factory,
    assets: List<ElectricalAsset>,
    tickets: List<FaultTicket>,
    history: List<AssetHistoryEvent>,
    onCopyCode: () -> Unit,
    onNavigateToTickets: (TicketStatus?) -> Unit,
    onNavigateToAssets: () -> Unit,
    onOpenTicket: (String) -> Unit,
    onOpenAsset: (String) -> Unit,
    onReportFaultClick: () -> Unit,
) {
    val context = LocalContext.current
    val newFaults = tickets.filter { it.status == TicketStatus.REPORTED.name }
    val inRepairCount = tickets.count {
        it.status == TicketStatus.SENT_FOR_REPAIR.name || it.status == TicketStatus.IN_PROGRESS.name
    }
    val completedCount = tickets.count {
        it.status == TicketStatus.REINSTALLED.name || it.status == TicketStatus.CLOSED.name
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.88f),
                                )
                            )
                        )
                        .padding(18.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = factory.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (factory.plantLocation.isNotBlank()) {
                                    Text(
                                        text = factory.plantLocation,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                                    )
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.secondary,
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Text(
                                    text = "${factory.memberUids.size} सदस्य",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }

                        Surface(
                            color = Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column {
                                    Text(
                                        text = "सहकारी जॉईन कोड",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.78f),
                                    )
                                    Text(
                                        text = factory.joinCode,
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                    )
                                }
                                Row {
                                    IconButton(
                                        onClick = {
                                            copyToClipboard(context, "Join Code", factory.joinCode)
                                            onCopyCode()
                                        },
                                        modifier = Modifier.testTag("dashboard_copy_code_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ContentCopy,
                                            contentDescription = "कोड कॉपी करा",
                                            tint = Color.White,
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            shareJoinCode(context, factory.name, factory.joinCode)
                                        },
                                        modifier = Modifier.testTag("dashboard_share_code_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Share,
                                            contentDescription = "कोड शेअर करा",
                                            tint = Color.White,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2x2 KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    KpiCard(
                        title = "एकूण वस्तू",
                        value = assets.size.toString(),
                        accentColor = SteelTertiary,
                        icon = Icons.Filled.ElectricBolt,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToAssets,
                    )
                    KpiCard(
                        title = "नवीन बिघाड",
                        value = newFaults.size.toString(),
                        accentColor = CrimsonFault,
                        icon = Icons.Filled.Warning,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateToTickets(TicketStatus.REPORTED) },
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    KpiCard(
                        title = "दुरुस्तीस बाहेर",
                        value = inRepairCount.toString(),
                        accentColor = AmberSecondary,
                        icon = Icons.Filled.LocalShipping,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateToTickets(TicketStatus.SENT_FOR_REPAIR) },
                    )
                    KpiCard(
                        title = "पुन्हा बसवलेल्या",
                        value = completedCount.toString(),
                        accentColor = EmeraldOk,
                        icon = Icons.Filled.CheckCircle,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateToTickets(TicketStatus.REINSTALLED) },
                    )
                }
            }
        }

        // Action Needed Strip (New Colleague Breakdown Reports)
        if (newFaults.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "तातडीची दुरुस्ती माहिती आवश्यक (${newFaults.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = CrimsonFault,
                    )
                    TextButton(onClick = { onNavigateToTickets(TicketStatus.REPORTED) }) {
                        Text("सर्व पहा")
                    }
                }
            }

            items(newFaults.take(3), key = { "new_${it.id}" }) { ticket ->
                val status = TicketStatus.fromRaw(ticket.status)
                val (bg, fg) = ticketStatusColors(status)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenTicket(ticket.id) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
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
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "ठिकाण: ${ticket.removedFromLocation}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "नोंद: ${ticket.reportedByName}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }

        // Recent Activity Feed
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "अलीकडील हालचाली व इतिहास",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        }

        if (history.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.Build,
                    title = "अद्याप कोणत्याही नोंदी नाहीत",
                    subtitle = "तुमच्या फॅक्टरीतील पहिली वस्तू जोडा किंवा एखादा बिघाड नोंदवून सुरुवात करा.",
                    actionLabel = "बिघाड नोंदवा",
                    onAction = onReportFaultClick,
                )
            }
        } else {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                        history.take(8).forEachIndexed { index, event ->
                            HistoryEventRow(
                                event = event,
                                showAssetBadge = true,
                                onAssetClick = { onOpenAsset(event.assetId) },
                            )
                            if (index < history.take(8).lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}
