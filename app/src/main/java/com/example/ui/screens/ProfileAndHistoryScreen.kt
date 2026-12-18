package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AdminReceipt
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.UzbekistanRegions
import com.example.ui.components.formatTimestamp
import com.example.ui.components.formatUzs
import com.example.ui.components.orderStatusEmojiLabel
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.viewmodel.AdminRoleState

@Composable
fun ProfileAndHistoryScreen(
    userEmail: String,
    userDisplayName: String,
    userPhotoUrl: String?,
    roleState: AdminRoleState,
    userProfileState: UiState<UserProfile?>,
    myOrdersState: UiState<List<Order>>,
    adminReceiptsState: UiState<List<AdminReceipt>>,
    onSaveProfile: (name: String, phone: String, regionId: String, district: String, address: String) -> Unit,
    onCancelPendingOrder: (String) -> Unit,
    onUpdateReceiptStatus: (receiptId: String, orderId: String, status: OrderStatus) -> Unit,
    onOpenAdminPanel: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = (userProfileState as? UiState.Success)?.data
    var showEditDialog by remember { mutableStateOf(false) }
    var receiptRegionFilter by remember { mutableStateOf("ALL") }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Identity & Role Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(20.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (!userPhotoUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = userPhotoUrl,
                                    contentDescription = "Profil rasmi",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(56.dp).clip(CircleShape)
                                )
                            } else {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = CircleShape,
                                    modifier = Modifier.size(56.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Filled.Person,
                                            contentDescription = "Profil",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile?.displayName?.ifBlank { userDisplayName } ?: userDisplayName,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = userEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Surface(
                                    color = when {
                                        roleState.isSuperAdmin -> MaterialTheme.colorScheme.secondary
                                        roleState.isAdmin -> MaterialTheme.colorScheme.tertiary
                                        else -> MaterialTheme.colorScheme.primaryContainer
                                    },
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = when {
                                            roleState.isSuperAdmin -> "ASOSIY ADMIN"
                                            roleState.isAdmin -> "TAYINLANGAN ADMIN"
                                            else -> "MIJOZ PROFILI"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (roleState.isAdmin) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            IconButton(onClick = { showEditDialog = true }, modifier = Modifier.testTag("edit_profile_button")) {
                                Icon(Icons.Filled.Edit, contentDescription = "Profilni tahrirlash")
                            }
                        }

                        HorizontalDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Telefon", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = profile?.phone?.ifBlank { "Kiritilmagan" } ?: "Kiritilmagan",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Asosiy hudud", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                val regName = UzbekistanRegions.byId(profile?.defaultRegionId ?: "toshkent_vil").shortName
                                Text(
                                    text = "$regName, ${profile?.defaultDistrict.orEmpty()}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (roleState.isAdmin) {
                                Button(
                                    onClick = onOpenAdminPanel,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("open_admin_panel_button")
                                ) {
                                    Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Admin Boshqaruv", maxLines = 1)
                                }
                            }
                            OutlinedButton(
                                onClick = onSignOut,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(48.dp).testTag("sign_out_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Chiqish", modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Chiqish")
                            }
                        }
                    }
                }
            }

            // ADMIN INBOX: Incoming customer receipts delivered directly to admin profile
            if (roleState.isAdmin) {
                item {
                    val receipts = (adminReceiptsState as? UiState.Success)?.data.orEmpty()
                    val unreadCount = receipts.count { !it.viewedByAdmin }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Mijozlardan kelgan Cheklar",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "Chatga borgan barcha cheklar shu yerda jamlanadi",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (unreadCount > 0) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondary,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = "$unreadCount yangi",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = receiptRegionFilter == "ALL",
                                onClick = { receiptRegionFilter = "ALL" },
                                label = { Text("Barcha viloyatlar") }
                            )
                        }
                        items(UzbekistanRegions.all, key = { it.id }) { region ->
                            FilterChip(
                                selected = receiptRegionFilter == region.id,
                                onClick = { receiptRegionFilter = region.id },
                                label = { Text(region.shortName) }
                            )
                        }
                    }
                }

                when (adminReceiptsState) {
                    UiState.Loading -> item {
                        CircularProgressIndicator(modifier = Modifier.padding(16.dp))
                    }
                    is UiState.Error -> item {
                        Text(adminReceiptsState.message, color = MaterialTheme.colorScheme.error)
                    }
                    is UiState.Success -> {
                        val filteredReceipts = if (receiptRegionFilter == "ALL") {
                            adminReceiptsState.data
                        } else {
                            adminReceiptsState.data.filter { it.regionId == receiptRegionFilter }
                        }
                        if (filteredReceipts.isEmpty()) {
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Tanlangan hudud bo'yicha cheklar hozircha yo'q.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(18.dp)
                                    )
                                }
                            }
                        } else {
                            items(filteredReceipts, key = { it.id }) { receipt ->
                                AdminReceiptCard(
                                    receipt = receipt,
                                    onConfirm = {
                                        onUpdateReceiptStatus(receipt.id, receipt.orderId, OrderStatus.CONFIRMED)
                                    },
                                    onDeliver = {
                                        onUpdateReceiptStatus(receipt.id, receipt.orderId, OrderStatus.DELIVERED)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // CUSTOMER ORDER HISTORY
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Mening buyurtmalar tarixim",
                    style = MaterialTheme.typography.titleLarge
                )
            }

            when (myOrdersState) {
                UiState.Loading -> item {
                    CircularProgressIndicator(modifier = Modifier.padding(16.dp))
                }
                is UiState.Error -> item {
                    Text(myOrdersState.message, color = MaterialTheme.colorScheme.error)
                }
                is UiState.Success -> {
                    val orders = myOrdersState.data
                    if (orders.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp).fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_delivery_logistics),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(12.dp))
                                    )
                                    Icon(Icons.Filled.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text("Hali buyurtmalar yo'q", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "Katalogdan profil va aksessuarlar tanlab birinchi buyurtmangizni bering.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(orders, key = { it.id }) { order ->
                            CustomerOrderHistoryCard(
                                order = order,
                                onCancel = { onCancelPendingOrder(order.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        EditProfileDialog(
            initialName = profile?.displayName?.ifBlank { userDisplayName } ?: userDisplayName,
            initialPhone = profile?.phone.orEmpty(),
            initialRegionId = profile?.defaultRegionId?.ifBlank { "toshkent_vil" } ?: "toshkent_vil",
            initialDistrict = profile?.defaultDistrict.orEmpty(),
            initialAddress = profile?.defaultAddress.orEmpty(),
            onDismiss = { showEditDialog = false },
            onSave = { name, phone, regionId, district, address ->
                onSaveProfile(name, phone, regionId, district, address)
                showEditDialog = false
            }
        )
    }
}

@Composable
private fun AdminReceiptCard(
    receipt: AdminReceipt,
    onConfirm: () -> Unit,
    onDeliver: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (!receipt.viewedByAdmin) {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Chek #${receipt.receiptNumber}",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                StatusPill(receipt.statusEnum)
            }

            Text(
                text = "${receipt.regionName} • ${receipt.district}" +
                    if (!receipt.customLocation.isNullOrBlank()) " (${receipt.customLocation})" else "",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.secondary
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                Text(
                    text = "${receipt.customerName} • ${receipt.customerPhone}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (!receipt.addressNote.isNullOrBlank()) {
                Text(
                    text = "Mo'ljal: ${receipt.addressNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.background,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = receipt.itemsSummary,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(10.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = formatUzs(receipt.totalAmount),
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = formatTimestamp(receipt.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (receipt.statusEnum == OrderStatus.PENDING) {
                        Button(
                            onClick = onConfirm,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Tasdiqlash", style = MaterialTheme.typography.labelMedium)
                        }
                    } else if (receipt.statusEnum == OrderStatus.CONFIRMED || receipt.statusEnum == OrderStatus.DISPATCHED) {
                        OutlinedButton(
                            onClick = onDeliver,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Filled.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Yetkazildi", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerOrderHistoryCard(
    order: Order,
    onCancel: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "#${order.receiptNumber}",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                StatusPill(order.statusEnum)
            }

            Text(
                text = "${order.regionName}, ${order.district}" +
                    if (!order.customLocation.isNullOrBlank()) " (${order.customLocation})" else "",
                style = MaterialTheme.typography.titleSmall
            )

            Text(
                text = order.itemsSummary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!order.tripDate.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Reys sanasi: ${order.tripDate}",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = formatUzs(order.totalAmount),
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = formatTimestamp(order.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (order.statusEnum == OrderStatus.PENDING) {
                    TextButton(onClick = onCancel) {
                        Text("Bekor qilish", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
fun StatusPill(status: OrderStatus) {
    val bgColor = when (status) {
        OrderStatus.PENDING -> StatusWarning.copy(alpha = 0.16f)
        OrderStatus.CONFIRMED -> MaterialTheme.colorScheme.primaryContainer
        OrderStatus.DISPATCHED -> MaterialTheme.colorScheme.tertiaryContainer
        OrderStatus.DELIVERED -> StatusSuccess.copy(alpha = 0.16f)
        OrderStatus.CANCELLED -> StatusError.copy(alpha = 0.16f)
    }
    val textColor = when (status) {
        OrderStatus.PENDING -> StatusWarning
        OrderStatus.CONFIRMED -> MaterialTheme.colorScheme.primary
        OrderStatus.DISPATCHED -> MaterialTheme.colorScheme.tertiary
        OrderStatus.DELIVERED -> StatusSuccess
        OrderStatus.CANCELLED -> StatusError
    }
    Surface(color = bgColor, shape = RoundedCornerShape(8.dp)) {
        Text(
            text = orderStatusEmojiLabel(status),
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditProfileDialog(
    initialName: String,
    initialPhone: String,
    initialRegionId: String,
    initialDistrict: String,
    initialAddress: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var phone by remember { mutableStateOf(initialPhone) }
    var regionId by remember { mutableStateOf(initialRegionId) }
    val region = UzbekistanRegions.byId(regionId)
    var district by remember { mutableStateOf(initialDistrict.ifBlank { region.districts.first() }) }
    var address by remember { mutableStateOf(initialAddress) }
    var regionExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Profilni tahrirlash") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Ism") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Telefon (+998...)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                ExposedDropdownMenuBox(
                    expanded = regionExpanded,
                    onExpandedChange = { regionExpanded = !regionExpanded }
                ) {
                    OutlinedTextField(
                        value = region.name,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Asosiy viloyat") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = regionExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = regionExpanded,
                        onDismissRequest = { regionExpanded = false }
                    ) {
                        UzbekistanRegions.all.forEach { reg ->
                            DropdownMenuItem(
                                text = { Text(reg.name) },
                                onClick = {
                                    regionId = reg.id
                                    district = reg.districts.first()
                                    regionExpanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = district,
                    onValueChange = { district = it },
                    label = { Text("Tuman / Shahar") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Manzil / Mo'ljal") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, phone, regionId, district, address) }) {
                Text("Saqlash")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Bekor qilish")
            }
        }
    )
}
