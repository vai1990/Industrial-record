package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.ElectricMeter
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.SettingsInputComponent
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AssetCategory
import com.example.data.model.AssetHistoryEvent
import com.example.data.model.AssetStatus
import com.example.data.model.HistoryEventType
import com.example.data.model.MemberRole
import com.example.data.model.TicketPriority
import com.example.data.model.TicketStatus
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonFault
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NavyContainer
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.OnAmberContainer
import com.example.ui.theme.OnCrimsonContainer
import com.example.ui.theme.OnEmeraldContainer
import com.example.ui.theme.OnNavyContainer
import com.example.ui.theme.OnSteelContainer
import com.example.ui.theme.SteelContainer
import com.example.ui.theme.SteelTertiary
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

fun formatTimestamp(ts: Timestamp?): String {
    if (ts == null) return "आत्ताच"
    val formatter = SimpleDateFormat("dd MMM, hh:mm a", Locale.forLanguageTag("mr-IN"))
    return formatter.format(ts.toDate())
}

fun todayIsoDate(): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return fmt.format(Date())
}

fun copyToClipboard(context: Context, label: String, value: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, value))
}

fun shareJoinCode(context: Context, factoryName: String, joinCode: String) {
    val text = buildString {
        append("इलेक्ट्रो ट्रॅक ॲपवर '$factoryName' टीममध्ये सामील व्हा!\n")
        append("जॉईन कोड: $joinCode\n")
        append("हा कोड वापरून बिघाड नोंद, दुरुस्ती पाठपुरावा आणि वस्तूंचा इतिहास एकत्र ट्रॅक करा.")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "जॉईन कोड शेअर करा"))
}

fun assetCategoryIcon(category: AssetCategory): ImageVector = when (category) {
    AssetCategory.MOTOR -> Icons.Filled.ElectricBolt
    AssetCategory.VFD -> Icons.Filled.Speed
    AssetCategory.STARTER -> Icons.Filled.Power
    AssetCategory.SENSOR -> Icons.Filled.Sensors
    AssetCategory.PLC -> Icons.Filled.Memory
    AssetCategory.PANEL -> Icons.Filled.ElectricMeter
    AssetCategory.PUMP -> Icons.Filled.WaterDrop
    AssetCategory.CABLE -> Icons.Filled.SettingsInputComponent
    AssetCategory.OTHER -> Icons.Filled.Build
}

fun assetStatusColors(status: AssetStatus): Pair<Color, Color> = when (status) {
    AssetStatus.INSTALLED -> EmeraldContainer to OnEmeraldContainer
    AssetStatus.FAULTY -> CrimsonContainer to OnCrimsonContainer
    AssetStatus.IN_REPAIR -> AmberContainer to OnAmberContainer
    AssetStatus.STORE -> SteelContainer to OnSteelContainer
    AssetStatus.SCRAPPED -> Color(0xFFE2E8F0) to Color(0xFF334155)
}

fun ticketStatusColors(status: TicketStatus): Pair<Color, Color> = when (status) {
    TicketStatus.REPORTED -> CrimsonContainer to OnCrimsonContainer
    TicketStatus.SENT_FOR_REPAIR -> AmberContainer to OnAmberContainer
    TicketStatus.IN_PROGRESS -> SteelContainer to OnSteelContainer
    TicketStatus.READY_RETURN -> NavyContainer to OnNavyContainer
    TicketStatus.REINSTALLED -> EmeraldContainer to OnEmeraldContainer
    TicketStatus.CLOSED -> Color(0xFFE2E8F0) to Color(0xFF334155)
}

fun priorityColor(priority: TicketPriority): Color = when (priority) {
    TicketPriority.CRITICAL -> CrimsonFault
    TicketPriority.HIGH -> AmberSecondary
    TicketPriority.MEDIUM -> SteelTertiary
    TicketPriority.LOW -> EmeraldOk
}

fun eventTypeVisual(type: HistoryEventType): Pair<ImageVector, Color> = when (type) {
    HistoryEventType.ASSET_ADDED -> Icons.Filled.AddBox to SteelTertiary
    HistoryEventType.FAULT_REPORTED -> Icons.Filled.Warning to CrimsonFault
    HistoryEventType.SENT_FOR_REPAIR -> Icons.Filled.LocalShipping to AmberSecondary
    HistoryEventType.REPAIR_UPDATED -> Icons.Filled.Build to SteelTertiary
    HistoryEventType.RETURNED -> Icons.Filled.CheckCircle to EmeraldOk
    HistoryEventType.MOVED_INSTALLED -> Icons.Filled.SwapHoriz to EmeraldOk
    HistoryEventType.STORED -> Icons.Filled.Inventory2 to NavyPrimary
    HistoryEventType.CLOSED -> Icons.Filled.CheckCircle to Color(0xFF475569)
    HistoryEventType.SCRAPPED -> Icons.Filled.DeleteOutline to CrimsonFault
}

@Composable
fun AssetCodeBadge(code: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier,
    ) {
        Text(
            text = code,
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun StatusPill(
    label: String,
    backgroundColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = backgroundColor,
        shape = RoundedCornerShape(999.dp),
        modifier = modifier,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

@Composable
fun KpiCard(
    title: String,
    value: String,
    accentColor: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(74.dp)
                    .background(accentColor),
            )
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 12.dp),
            ) {
                Text(
                    text = value,
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Surface(
                color = accentColor.copy(alpha = 0.14f),
                shape = CircleShape,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier
                        .padding(8.dp)
                        .size(18.dp),
                )
            }
        }
    }
}

@Composable
fun HistoryEventRow(
    event: AssetHistoryEvent,
    showAssetBadge: Boolean = true,
    onAssetClick: (() -> Unit)? = null,
) {
    val eventType = HistoryEventType.fromRaw(event.eventType)
    val (icon, color) = eventTypeVisual(eventType)
    val roleLabel = MemberRole.fromRaw(event.performedByRole).marathiLabel

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onAssetClick != null) Modifier.clickable(onClick = onAssetClick) else Modifier
            )
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Surface(
            color = color.copy(alpha = 0.15f),
            shape = CircleShape,
            modifier = Modifier.size(36.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = eventType.marathiLabel,
                    tint = color,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = eventType.marathiLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = formatTimestamp(event.createdAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (showAssetBadge) {
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AssetCodeBadge(code = event.assetCode)
                    Text(
                        text = event.assetName,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (event.fromLocation.isNotBlank() || event.toLocation.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (event.fromLocation.isNotBlank()) {
                        Text(
                            text = event.fromLocation,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                    if (event.fromLocation.isNotBlank() && event.toLocation.isNotBlank()) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = color,
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .size(14.dp),
                        )
                    }
                    if (event.toLocation.isNotBlank()) {
                        Text(
                            text = event.toLocation,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = event.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(3.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(color),
                )
                Text(
                    text = "${event.performedByName} ($roleLabel)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (event.expectedReturnDate.isNotBlank()) {
                    Text(
                        text = "• ETA: ${event.expectedReturnDate}",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberSecondary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = CircleShape,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier
                        .padding(14.dp)
                        .size(28.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(14.dp))
                androidx.compose.material3.Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IsoDatePickerDialog(
    onDismiss: () -> Unit,
    onDateSelected: (String) -> Unit,
) {
    val state = rememberDatePickerState(initialSelectedDateMillis = System.currentTimeMillis())
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = state.selectedDateMillis
                    if (millis != null) {
                        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                            timeZone = TimeZone.getTimeZone("UTC")
                        }
                        onDateSelected(fmt.format(Date(millis)))
                    }
                    onDismiss()
                }
            ) {
                Text("निवडा")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("रद्द करा")
            }
        },
    ) {
        DatePicker(state = state)
    }
}
