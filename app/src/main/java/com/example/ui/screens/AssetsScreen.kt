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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import com.example.data.model.AssetStatus
import com.example.data.model.ElectricalAsset
import com.example.ui.components.AssetCodeBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.assetCategoryIcon
import com.example.ui.components.assetStatusColors

@Composable
fun AssetsScreen(
    assets: List<ElectricalAsset>,
    onOpenAsset: (String) -> Unit,
    onAddAssetClick: () -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<AssetCategory?>(null) }

    val filtered = remember(assets, searchQuery, selectedCategory) {
        assets.filter { asset ->
            val catOk = selectedCategory == null || asset.category == selectedCategory!!.name
            val q = searchQuery.trim().lowercase()
            val qOk = q.isBlank() ||
                asset.assetCode.lowercase().contains(q) ||
                asset.name.lowercase().contains(q) ||
                asset.currentLocation.lowercase().contains(q)
            catOk && qOk
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("कोड, नाव किंवा ठिकाण शोधा") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f),
            )
            Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .height(52.dp)
                    .clickable(onClick = onAddAssetClick)
                    .testTag("add_asset_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "नवीन वस्तू जोडा",
                        tint = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = selectedCategory == null,
                onClick = { selectedCategory = null },
                label = { Text("सर्व (${assets.size})") },
            )
            AssetCategory.entries.forEach { category ->
                FilterChip(
                    selected = selectedCategory == category,
                    onClick = { selectedCategory = category },
                    label = { Text(category.marathiLabel) },
                )
            }
        }

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                EmptyStateCard(
                    icon = Icons.Filled.ElectricBolt,
                    title = "कोणतीही वस्तू सापडली नाही",
                    subtitle = "तुमच्या फॅक्टरीतील मोटर, VFD, स्टार्टर, सेन्सर जोडून ट्रॅकिंग सुरू करा.",
                    actionLabel = "पहिली वस्तू जोडा",
                    onAction = onAddAssetClick,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filtered, key = { it.id }) { asset ->
                    AssetRowCard(asset = asset, onClick = { onOpenAsset(asset.id) })
                }
            }
        }
    }
}

@Composable
private fun AssetRowCard(
    asset: ElectricalAsset,
    onClick: () -> Unit,
) {
    val category = AssetCategory.fromRaw(asset.category)
    val status = AssetStatus.fromRaw(asset.status)
    val (bg, fg) = assetStatusColors(status)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("asset_card_${asset.assetCode}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(46.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = assetCategoryIcon(category),
                        contentDescription = category.marathiLabel,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp),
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
                Text(
                    text = asset.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = asset.currentLocation,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddAssetSheet(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        assetCode: String,
        name: String,
        category: AssetCategory,
        location: String,
        status: AssetStatus,
        serialNumber: String,
        specs: String,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var category by remember { mutableStateOf(AssetCategory.MOTOR) }
    var code by remember { mutableStateOf("MTR-") }
    var name by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var status by remember { mutableStateOf(AssetStatus.INSTALLED) }
    var serialNumber by remember { mutableStateOf("") }
    var specs by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(text = "नवीन इलेक्ट्रिकल वस्तू जोडा", style = MaterialTheme.typography.titleLarge)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AssetCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = {
                            category = cat
                            if (code.endsWith("-") && code.length <= 4) {
                                code = "${cat.codePrefix}-"
                            }
                        },
                        label = { Text(cat.marathiLabel) },
                    )
                }
            }

            OutlinedTextField(
                value = code,
                onValueChange = { code = it.uppercase() },
                label = { Text("वस्तू कोड / टॅग * (उदा. MTR-104)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("asset_code_input"),
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("वस्तूचे नाव * (उदा. १५ HP इंडक्शन मोटर)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("asset_name_input"),
            )
            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text("सध्याचे ठिकाण * (उदा. लाईन २ - कॉम्प्रेशर)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("asset_location_input"),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = status == AssetStatus.INSTALLED,
                    onClick = { status = AssetStatus.INSTALLED },
                    label = { Text("चालू / बसवलेली") },
                )
                FilterChip(
                    selected = status == AssetStatus.STORE,
                    onClick = { status = AssetStatus.STORE },
                    label = { Text("स्टोअरमध्ये") },
                )
            }

            OutlinedTextField(
                value = serialNumber,
                onValueChange = { serialNumber = it },
                label = { Text("सीरियल नंबर (पर्यायी)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = specs,
                onValueChange = { specs = it },
                label = { Text("तपशील / रेटिंग (उदा. 15 HP, 415V, 3-Phase)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = {
                    onSubmit(code, name, category, location, status, serialNumber, specs)
                },
                enabled = !isBusy && code.isNotBlank() && name.isNotBlank() && location.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_asset_button"),
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text("वस्तू जतन करा", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
