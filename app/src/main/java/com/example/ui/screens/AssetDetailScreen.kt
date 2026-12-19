package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AssetCategory
import com.example.data.model.AssetHistoryEvent
import com.example.data.model.AssetStatus
import com.example.data.model.ElectricalAsset
import com.example.ui.components.AssetCodeBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HistoryEventRow
import com.example.ui.components.StatusPill
import com.example.ui.components.assetCategoryIcon
import com.example.ui.components.assetStatusColors
import com.example.ui.components.formatTimestamp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetDetailScreen(
    asset: ElectricalAsset,
    historyEvents: List<AssetHistoryEvent>,
    isOwner: Boolean,
    isBusy: Boolean,
    onBack: () -> Unit,
    onReportFaultForAsset: () -> Unit,
    onMoveAsset: (newLocation: String, newStatus: AssetStatus, note: String) -> Unit,
    onDeleteAsset: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val category = AssetCategory.fromRaw(asset.category)
    val status = AssetStatus.fromRaw(asset.status)
    val (bg, fg) = assetStatusColors(status)

    var showMoveDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (showMoveDialog) {
        MoveAssetDialog(
            currentLocation = asset.currentLocation,
            isBusy = isBusy,
            onDismiss = { showMoveDialog = false },
            onConfirm = { loc, st, note ->
                showMoveDialog = false
                onMoveAsset(loc, st, note)
            },
        )
    }
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("वस्तू हटवायची का?") },
            text = { Text("${asset.assetCode} (${asset.name}) ही वस्तू यादीतून काढली जाईल.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAsset()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text("हटवा")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("रद्द करा") }
            },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(text = asset.assetCode, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = category.marathiLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("asset_detail_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "मागे")
                    }
                },
                actions = {
                    if (isOwner) {
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "वस्तू हटवा",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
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
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.size(54.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = assetCategoryIcon(category),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    AssetCodeBadge(code = asset.assetCode)
                                    StatusPill(label = status.marathiLabel, backgroundColor = bg, contentColor = fg)
                                }
                                Text(text = asset.name, style = MaterialTheme.typography.titleMedium)
                            }
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "सध्याचे ठिकाण",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = asset.currentLocation,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }

                        if (asset.serialNumber.isNotBlank()) {
                            Text(
                                text = "सीरियल नंबर: ${asset.serialNumber}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (asset.specs.isNotBlank()) {
                            Text(
                                text = "तपशील: ${asset.specs}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (asset.lastFaultSummary.isNotBlank()) {
                            Text(
                                text = "शेवटचा बिघाड: ${asset.lastFaultSummary}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        Text(
                            text = "शेवटचे अद्यतन: ${asset.updatedByName} • ${formatTimestamp(asset.updatedAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = onReportFaultForAsset,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = MaterialTheme.colorScheme.onError,
                                ),
                            ) {
                                Icon(Icons.Filled.Warning, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("बिघाड नोंदवा")
                            }
                            OutlinedButton(
                                onClick = { showMoveDialog = true },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("स्थान बदला")
                            }
                        }
                    }
                }
            }

            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "संपूर्ण हालचाल व दुरुस्ती इतिहास (${historyEvents.size})",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }

            if (historyEvents.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.Inventory2,
                        title = "इतिहास उपलब्ध नाही",
                        subtitle = "या वस्तूचे स्थान बदलताच किंवा बिघाड नोंदवताच प्रत्येक नोंद इथे दिसेल.",
                    )
                }
            } else {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                            historyEvents.forEachIndexed { idx, event ->
                                HistoryEventRow(event = event, showAssetBadge = false)
                                if (idx < historyEvents.lastIndex) {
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
private fun MoveAssetDialog(
    currentLocation: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (newLocation: String, newStatus: AssetStatus, note: String) -> Unit,
) {
    var status by remember { mutableStateOf(AssetStatus.INSTALLED) }
    var newLocation by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("वस्तूचे स्थान बदला") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "सध्याचे ठिकाण: $currentLocation",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = status == AssetStatus.INSTALLED,
                        onClick = { status = AssetStatus.INSTALLED },
                        label = { Text("बसवली") },
                    )
                    FilterChip(
                        selected = status == AssetStatus.STORE,
                        onClick = {
                            status = AssetStatus.STORE
                            if (newLocation.isBlank()) newLocation = "इलेक्ट्रिकल स्टोअर रूम"
                        },
                        label = { Text("स्टोअर") },
                    )
                    FilterChip(
                        selected = status == AssetStatus.SCRAPPED,
                        onClick = { status = AssetStatus.SCRAPPED },
                        label = { Text("स्क्रॅप") },
                    )
                }
                OutlinedTextField(
                    value = newLocation,
                    onValueChange = { newLocation = it },
                    label = { Text("नवीन ठिकाण *") },
                    placeholder = { Text("उदा. लाईन ३ - पंप हाउस") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("कारण / टिप (पर्यायी)") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(newLocation, status, note) },
                enabled = !isBusy && newLocation.isNotBlank(),
            ) {
                Text("अद्ययावत करा")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("रद्द करा") }
        },
    )
}
