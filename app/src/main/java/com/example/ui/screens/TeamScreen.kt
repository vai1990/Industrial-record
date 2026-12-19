package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AssetHistoryEvent
import com.example.data.model.Factory
import com.example.data.model.MemberActivityStats
import com.example.data.model.MemberRole
import com.example.ui.components.HistoryEventRow
import com.example.ui.components.StatusPill
import com.example.ui.components.copyToClipboard
import com.example.ui.components.formatTimestamp
import com.example.ui.components.shareJoinCode
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.OnAmberContainer
import com.example.ui.theme.SteelContainer
import com.example.ui.theme.OnSteelContainer

@Composable
fun TeamScreen(
    factory: Factory,
    allFactories: List<Factory>,
    statsList: List<MemberActivityStats>,
    history: List<AssetHistoryEvent>,
    currentUserDisplayName: String,
    onCopyCode: () -> Unit,
    onSelectFactory: (Factory) -> Unit,
    onCreateFactory: (name: String, location: String, displayName: String, designation: String) -> Unit,
    onJoinFactory: (code: String, displayName: String, designation: String) -> Unit,
    onOpenAsset: (String) -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    var selectedMemberUid by remember { mutableStateOf<String?>(null) }
    var showSwitchDialog by remember { mutableStateOf(false) }

    val filteredHistory = remember(history, selectedMemberUid) {
        if (selectedMemberUid == null) history
        else history.filter { it.performedByUid == selectedMemberUid }
    }

    if (showSwitchDialog) {
        SwitchFactoryDialog(
            currentFactory = factory,
            allFactories = allFactories,
            defaultDisplayName = currentUserDisplayName,
            onDismiss = { showSwitchDialog = false },
            onSelectFactory = {
                showSwitchDialog = false
                onSelectFactory(it)
            },
            onCreate = { name, loc, display, desig ->
                showSwitchDialog = false
                onCreateFactory(name, loc, display, desig)
            },
            onJoin = { code, display, desig ->
                showSwitchDialog = false
                onJoinFactory(code, display, desig)
            },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Invite Colleagues Card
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "सहकाऱ्यांना टीममध्ये जोडा",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    Text(
                        text = "खालील जॉईन कोड तुमच्या सहकाऱ्यांना शेअर करा. ते या कोडने सामील होताच त्यांच्या सर्व नोंदी तुम्हाला इथे दिसतील.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = factory.joinCode,
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Row {
                                IconButton(
                                    onClick = {
                                        copyToClipboard(context, "Join Code", factory.joinCode)
                                        onCopyCode()
                                    },
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "कोड कॉपी करा")
                                }
                                IconButton(
                                    onClick = {
                                        shareJoinCode(context, factory.name, factory.joinCode)
                                    },
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = "कोड शेअर करा")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Colleague Work Tracker Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "सहकाऱ्यांचे काम ट्रॅक करा (${statsList.size})",
                    style = MaterialTheme.typography.titleMedium,
                )
                if (selectedMemberUid != null) {
                    TextButton(onClick = { selectedMemberUid = null }) {
                        Text("सर्व दाखवा")
                    }
                }
            }
        }

        items(statsList, key = { it.member.userId }) { stats ->
            val role = MemberRole.fromRaw(stats.member.role)
            val isSelected = selectedMemberUid == stats.member.userId
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        selectedMemberUid = if (isSelected) null else stats.member.userId
                    }
                    .testTag("member_card_${stats.member.displayName}"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = CircleShape,
                                modifier = Modifier.size(40.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    )
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = stats.member.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = stats.member.designation.ifBlank { role.marathiLabel },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        StatusPill(
                            label = role.marathiLabel,
                            backgroundColor = if (role == MemberRole.LEAD) AmberContainer else SteelContainer,
                            contentColor = if (role == MemberRole.LEAD) OnAmberContainer else OnSteelContainer,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        StatMini("बिघाड नोंदी", stats.faultsReported.toString())
                        StatMini("दुरुस्ती कामे", stats.repairsHandled.toString())
                        StatMini("एकूण कृती", stats.totalActions.toString())
                    }
                    Text(
                        text = "शेवटची नोंद: ${stats.lastActionTime?.let { formatTimestamp(it) } ?: "अद्याप नाही"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Filtered Colleague Activity Feed
        item {
            val selectedName = statsList.firstOrNull { it.member.userId == selectedMemberUid }?.member?.displayName
            Text(
                text = if (selectedName != null) "$selectedName यांच्या नोंदी (${filteredHistory.size})"
                else "संपूर्ण टीमच्या नोंदी (${filteredHistory.size})",
                style = MaterialTheme.typography.titleMedium,
            )
        }

        if (filteredHistory.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                        filteredHistory.take(30).forEachIndexed { idx, event ->
                            HistoryEventRow(
                                event = event,
                                showAssetBadge = true,
                                onAssetClick = { onOpenAsset(event.assetId) },
                            )
                            if (idx < filteredHistory.take(30).lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }
        }

        // Factory Switcher & Sign Out
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { showSwitchDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Filled.Factory, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("दुसरी फॅक्टरी बदला / नवीन जोडा")
                }
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("team_signout_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("खात्यातून बाहेर पडा (Sign Out)")
                }
            }
        }
    }
}

@Composable
private fun StatMini(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SwitchFactoryDialog(
    currentFactory: Factory,
    allFactories: List<Factory>,
    defaultDisplayName: String,
    onDismiss: () -> Unit,
    onSelectFactory: (Factory) -> Unit,
    onCreate: (String, String, String, String) -> Unit,
    onJoin: (String, String, String) -> Unit,
) {
    var mode by remember { mutableStateOf(0) } // 0=list, 1=create, 2=join
    var name by remember { mutableStateOf("") }
    var loc by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("फॅक्टरी निवडा किंवा जोडा") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = mode == 0, onClick = { mode = 0 }, label = { Text("माझ्या") })
                    FilterChip(selected = mode == 1, onClick = { mode = 1 }, label = { Text("नवीन") })
                    FilterChip(selected = mode == 2, onClick = { mode = 2 }, label = { Text("कोडने") })
                }
                when (mode) {
                    0 -> allFactories.forEach { f ->
                        Surface(
                            color = if (f.id == currentFactory.id) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectFactory(f) },
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(text = f.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "कोड: ${f.joinCode}",
                                    fontFamily = MonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }
                    }
                    1 -> {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("फॅक्टरीचे नाव") },
                            singleLine = true,
                        )
                        OutlinedTextField(
                            value = loc,
                            onValueChange = { loc = it },
                            label = { Text("ठिकाण (पर्यायी)") },
                            singleLine = true,
                        )
                    }
                    2 -> {
                        OutlinedTextField(
                            value = code,
                            onValueChange = { code = it.uppercase().filter { c -> c.isLetterOrDigit() }.take(6) },
                            label = { Text("६ अक्षरांचा कोड") },
                            singleLine = true,
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (mode == 1) {
                Button(
                    onClick = { onCreate(name, loc, defaultDisplayName, "मुख्य इलेक्ट्रिशन") },
                    enabled = name.trim().length >= 2,
                ) { Text("तयार करा") }
            } else if (mode == 2) {
                Button(
                    onClick = { onJoin(code, defaultDisplayName, "सहकारी") },
                    enabled = code.length == 6,
                ) { Text("सामील व्हा") }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("बंद करा") }
        },
    )
}
