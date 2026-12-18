package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.RegionChatMessage
import com.example.data.model.UiState
import com.example.data.model.UzbekistanRegions
import com.example.ui.components.formatShortTime
import com.example.ui.components.formatUzs
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun RegionalChatScreen(
    selectedRegionId: String,
    currentUserId: String,
    chatState: UiState<List<RegionChatMessage>>,
    onSelectRegion: (String) -> Unit,
    onSendMessage: (regionId: String, district: String, customLocation: String?, text: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeRegion = remember(selectedRegionId) { UzbekistanRegions.byId(selectedRegionId) }
    var selectedDistrict by remember(selectedRegionId) { mutableStateOf(activeRegion.districts.first()) }
    var customLocation by remember { mutableStateOf("") }
    var showNewLocationDialog by remember { mutableStateOf(false) }
    var messageText by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Region Selector Header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .padding(top = 10.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "${activeRegion.name} chati",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Faqat shu viloyat buyurtmalari va reys xabarlari",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (customLocation.isNotBlank()) customLocation else selectedDistrict,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                // 14 Regions + Boshqa horizontal chips
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(UzbekistanRegions.all, key = { it.id }) { region ->
                        FilterChip(
                            selected = region.id == selectedRegionId,
                            onClick = {
                                onSelectRegion(region.id)
                                selectedDistrict = region.districts.first()
                            },
                            label = { Text(region.shortName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("chat_region_${region.id}")
                        )
                    }
                }

                // District selector inside selected region + Add New Location
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(activeRegion.districts) { dist ->
                        val isCustomBtn = dist == UzbekistanRegions.CUSTOM_DISTRICT_OPTION
                        FilterChip(
                            selected = if (isCustomBtn) customLocation.isNotBlank() else (selectedDistrict == dist && customLocation.isBlank()),
                            onClick = {
                                if (isCustomBtn) {
                                    showNewLocationDialog = true
                                } else {
                                    selectedDistrict = dist
                                    customLocation = ""
                                }
                            },
                            leadingIcon = if (isCustomBtn) {
                                { Icon(Icons.Filled.AddLocationAlt, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            label = { Text(if (isCustomBtn && customLocation.isNotBlank()) "Yangi: $customLocation" else dist) }
                        )
                    }
                }
            }
        }

        // Chat Stream
        Box(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 720.dp)
                .fillMaxWidth()
        ) {
            when (chatState) {
                UiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                is UiState.Error -> {
                    Text(
                        text = chatState.message,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.align(Alignment.Center).padding(20.dp)
                    )
                }
                is UiState.Success -> {
                    val messages = chatState.data
                    if (messages.isEmpty()) {
                        Column(
                            modifier = Modifier.align(Alignment.Center).padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Forum,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = "${activeRegion.name} chatida hali xabar yo'q",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Bu viloyatga berilgan buyurtma cheklari va haydovchi reyslari avtomatik shu yerda chiqadi.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(messages, key = { it.id }) { msg ->
                                ChatMessageCard(
                                    msg = msg,
                                    isMine = msg.userId == currentUserId
                                )
                            }
                        }
                    }
                }
            }
        }

        // Message Composer
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = messageText,
                    onValueChange = { messageText = it },
                    placeholder = {
                        val loc = customLocation.ifBlank { selectedDistrict }
                        Text("${activeRegion.shortName} ($loc) chatiga yozing...")
                    },
                    maxLines = 3,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).testTag("region_chat_input")
                )
                IconButton(
                    onClick = {
                        val trimmed = messageText.trim()
                        if (trimmed.isNotEmpty()) {
                            val effectiveDistrict = customLocation.ifBlank { selectedDistrict }
                            onSendMessage(
                                selectedRegionId,
                                effectiveDistrict,
                                customLocation.takeIf { it.isNotBlank() },
                                trimmed
                            )
                            messageText = ""
                        }
                    },
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.size(48.dp).testTag("region_chat_send")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Yuborish")
                }
            }
        }
    }

    if (showNewLocationDialog) {
        var tempLocation by remember { mutableStateOf(customLocation) }
        AlertDialog(
            onDismissRequest = { showNewLocationDialog = false },
            title = { Text("Yangi / boshqa joy kiritish") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${activeRegion.name} ichidagi yangi qishloq, mahalla yoki sanoat hududini kiriting:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = tempLocation,
                        onValueChange = { tempLocation = it },
                        label = { Text("Joy nomi") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        customLocation = tempLocation.trim()
                        if (customLocation.isNotBlank()) {
                            selectedDistrict = UzbekistanRegions.CUSTOM_DISTRICT_OPTION
                        }
                        showNewLocationDialog = false
                    }
                ) {
                    Text("Saqlash")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewLocationDialog = false }) {
                    Text("Bekor qilish")
                }
            }
        )
    }
}

@Composable
private fun ChatMessageCard(
    msg: RegionChatMessage,
    isMine: Boolean
) {
    val isReceipt = msg.messageType == "ORDER_RECEIPT"
    val isTrip = msg.messageType == "TRIP_NOTICE"

    val containerColor = when {
        isTrip -> MaterialTheme.colorScheme.tertiaryContainer
        isReceipt -> MaterialTheme.colorScheme.secondaryContainer
        isMine -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surface
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMine && !isReceipt && !isTrip) Alignment.End else Alignment.Start
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = containerColor),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.widthIn(max = 520.dp)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isReceipt) {
                            Icon(
                                Icons.Filled.Receipt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                        } else if (isTrip) {
                            Icon(
                                Icons.Filled.LocalShipping,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = if (msg.senderRole == "ADMIN") "${msg.senderName} • ADMIN" else msg.senderName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = formatShortTime(msg.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Location tag
                Surface(
                    color = Color.Black.copy(alpha = 0.06f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    val locLabel = buildString {
                        append(msg.district)
                        if (!msg.customLocation.isNullOrBlank()) append(" • ${msg.customLocation}")
                    }
                    Text(
                        text = locLabel,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Text(
                    text = msg.text,
                    style = MaterialTheme.typography.bodyMedium
                )

                if (msg.totalAmount != null && msg.totalAmount > 0L) {
                    Text(
                        text = "Summa: ${formatUzs(msg.totalAmount)}",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
