package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AdminEmail
import com.example.data.model.AdminReceipt
import com.example.data.model.AppSettings
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.Product
import com.example.data.model.ProductCategory
import com.example.data.model.TripBatch
import com.example.data.model.TripStatus
import com.example.data.model.UiState
import com.example.data.model.UzbekistanRegions
import com.example.data.remote.ServerSyncResult
import com.example.ui.components.drawableForImageKey
import com.example.ui.components.formatUzs
import com.example.ui.components.tripStatusLabel
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.viewmodel.AdminRoleState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class AdminSubTab(val label: String) {
    TRIPS("Reyslar & Yuklar"),
    PRODUCTS("Mahsulotlar"),
    ROLES("Adminlar"),
    SERVER("Server & TG")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(
    roleState: AdminRoleState,
    productsState: UiState<List<Product>>,
    hasFirestoreProducts: Boolean,
    ordersState: UiState<List<Order>>,
    receiptsState: UiState<List<AdminReceipt>>,
    tripsState: UiState<List<TripBatch>>,
    adminEmailsState: UiState<List<AdminEmail>>,
    appSettings: AppSettings,
    isTestingServer: Boolean,
    serverTestResult: ServerSyncResult?,
    onBack: () -> Unit,
    onSeedCatalog: () -> Unit,
    onSaveProduct: (
        productId: String?,
        name: String,
        category: ProductCategory,
        subCategory: String,
        sku: String,
        unit: String,
        priceUzs: Long,
        specs: String,
        description: String,
        imageKey: String,
        imageUrl: String?,
        inStock: Boolean,
        sortOrder: Long,
        onDone: () -> Unit
    ) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onCreateTrip: (
        regionId: String,
        dispatchDate: String,
        driverName: String,
        vehicleInfo: String,
        selectedOrders: List<Order>,
        allReceipts: List<AdminReceipt>,
        onDone: () -> Unit
    ) -> Unit,
    onUpdateTripStatus: (String, TripStatus) -> Unit,
    onAppointAdmin: (String, String, String) -> Unit,
    onRemoveAdmin: (String) -> Unit,
    onSaveSettings: (AppSettings) -> Unit,
    onTestServer: (String) -> Unit
) {
    BackHandler { onBack() }

    var activeTab by remember { mutableStateOf(AdminSubTab.TRIPS) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Admin Boshqaruvi") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Orqaga")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PrimaryScrollableTabRow(
                selectedTabIndex = activeTab.ordinal,
                edgePadding = 12.dp,
                modifier = Modifier.widthIn(max = 720.dp)
            ) {
                AdminSubTab.entries.forEach { tab ->
                    Tab(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        text = { Text(tab.label) }
                    )
                }
            }

            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxSize()) {
                when (activeTab) {
                    AdminSubTab.TRIPS -> AdminTripsAndOrdersTab(
                        ordersState = ordersState,
                        receiptsState = receiptsState,
                        tripsState = tripsState,
                        onCreateTrip = onCreateTrip,
                        onUpdateTripStatus = onUpdateTripStatus
                    )
                    AdminSubTab.PRODUCTS -> AdminProductsTab(
                        productsState = productsState,
                        hasFirestoreProducts = hasFirestoreProducts,
                        onSeedCatalog = onSeedCatalog,
                        onSaveProduct = onSaveProduct,
                        onDeleteProduct = onDeleteProduct
                    )
                    AdminSubTab.ROLES -> AdminManageRolesTab(
                        isSuperAdmin = roleState.isSuperAdmin,
                        adminEmailsState = adminEmailsState,
                        onAppointAdmin = onAppointAdmin,
                        onRemoveAdmin = onRemoveAdmin
                    )
                    AdminSubTab.SERVER -> AdminServerAndTelegramTab(
                        settings = appSettings,
                        isTestingServer = isTestingServer,
                        serverTestResult = serverTestResult,
                        onSaveSettings = onSaveSettings,
                        onTestServer = onTestServer
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminTripsAndOrdersTab(
    ordersState: UiState<List<Order>>,
    receiptsState: UiState<List<AdminReceipt>>,
    tripsState: UiState<List<TripBatch>>,
    onCreateTrip: (String, String, String, String, List<Order>, List<AdminReceipt>, () -> Unit) -> Unit,
    onUpdateTripStatus: (String, TripStatus) -> Unit
) {
    var selectedRegionId by remember { mutableStateOf("samarqand") }
    val selectedOrderIds = remember(selectedRegionId) { mutableStateListOf<String>() }
    val todayFormatted = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    }
    var dispatchDate by remember { mutableStateOf(todayFormatted) }
    var driverName by remember { mutableStateOf("") }
    var vehicleInfo by remember { mutableStateOf("") }

    val allOrders = (ordersState as? UiState.Success)?.data.orEmpty()
    val allReceipts = (receiptsState as? UiState.Success)?.data.orEmpty()
    val regionDispatchableOrders = remember(allOrders, selectedRegionId) {
        allOrders.filter {
            it.regionId == selectedRegionId &&
                (it.statusEnum == OrderStatus.PENDING || it.statusEnum == OrderStatus.CONFIRMED)
        }
    }
    val chosenOrders = remember(regionDispatchableOrders, selectedOrderIds.toList()) {
        regionDispatchableOrders.filter { it.id in selectedOrderIds }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_delivery_logistics),
                        contentDescription = "Reys logistika",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(12.dp))
                    )
                    Text("1 kunlik Viloyat Reysini shakllantirish", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Masalan: Samarqandga 10 ta xaridor yukini tanlab, bitta reysda yuboring.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(UzbekistanRegions.all, key = { it.id }) { region ->
                    val count = allOrders.count {
                        it.regionId == region.id &&
                            (it.statusEnum == OrderStatus.PENDING || it.statusEnum == OrderStatus.CONFIRMED)
                    }
                    FilterChip(
                        selected = selectedRegionId == region.id,
                        onClick = { selectedRegionId = region.id },
                        label = { Text(if (count > 0) "${region.shortName} ($count)" else region.shortName) }
                    )
                }
            }
        }

        if (regionDispatchableOrders.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Bu viloyatda reysga tayyor yangi buyurtmalar yo'q.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Reysga qo'shiladigan buyurtmalar (${regionDispatchableOrders.size})",
                        style = MaterialTheme.typography.titleSmall
                    )
                    TextButton(onClick = {
                        if (selectedOrderIds.size == regionDispatchableOrders.size) {
                            selectedOrderIds.clear()
                        } else {
                            selectedOrderIds.clear()
                            selectedOrderIds.addAll(regionDispatchableOrders.map { it.id })
                        }
                    }) {
                        Text(
                            if (selectedOrderIds.size == regionDispatchableOrders.size) "Bekor qilish"
                            else "Hammasini tanlash"
                        )
                    }
                }
            }

            items(regionDispatchableOrders, key = { it.id }) { order ->
                val isChecked = order.id in selectedOrderIds
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (isChecked) selectedOrderIds.remove(order.id) else selectedOrderIds.add(order.id)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = { checked ->
                                if (checked) {
                                    if (!selectedOrderIds.contains(order.id)) selectedOrderIds.add(order.id)
                                } else {
                                    selectedOrderIds.remove(order.id)
                                }
                            }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${order.customerName} • ${order.district}",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "#${order.receiptNumber} • ${order.customerPhone}",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = order.itemsSummary,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 2
                            )
                            Text(
                                text = formatUzs(order.totalAmount),
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            if (chosenOrders.isNotEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Tanlangan: ${chosenOrders.size} ta buyurtma • ${formatUzs(chosenOrders.sumOf { it.totalAmount })}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            OutlinedTextField(
                                value = dispatchDate,
                                onValueChange = { dispatchDate = it },
                                label = { Text("Reys sanasi (YYYY-MM-DD)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = driverName,
                                onValueChange = { driverName = it },
                                label = { Text("Haydovchi ismi") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = vehicleInfo,
                                onValueChange = { vehicleInfo = it },
                                label = { Text("Avtomobil / Raqam (masalan: Isuzu 01 A 777)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    onCreateTrip(
                                        selectedRegionId,
                                        dispatchDate,
                                        driverName,
                                        vehicleInfo,
                                        chosenOrders,
                                        allReceipts
                                    ) {
                                        selectedOrderIds.clear()
                                        driverName = ""
                                        vehicleInfo = ""
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("create_trip_button")
                            ) {
                                Icon(Icons.Filled.LocalShipping, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("1 ta Reysga biriktirish & Yuborish")
                            }
                        }
                    }
                }
            }
        }

        // Trip History
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text("Yaratilgan reyslar", style = MaterialTheme.typography.titleMedium)
        }

        when (tripsState) {
            UiState.Loading -> item { CircularProgressIndicator() }
            is UiState.Error -> item { Text(tripsState.message, color = MaterialTheme.colorScheme.error) }
            is UiState.Success -> {
                if (tripsState.data.isEmpty()) {
                    item {
                        Text(
                            text = "Hozircha reyslar yaratilmagan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(tripsState.data, key = { it.id }) { trip ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${trip.regionName} • ${trip.dispatchDate}", style = MaterialTheme.typography.titleSmall)
                                    Surface(
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = tripStatusLabel(trip.statusEnum),
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${trip.orderCount} ta buyurtma • ${formatUzs(trip.totalAmount)}",
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(trip.manifestSummary, style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (trip.statusEnum == TripStatus.PLANNED) {
                                        OutlinedButton(onClick = { onUpdateTripStatus(trip.id, TripStatus.IN_TRANSIT) }) {
                                            Text("Yo'lga chiqdi")
                                        }
                                    }
                                    if (trip.statusEnum != TripStatus.COMPLETED) {
                                        OutlinedButton(onClick = { onUpdateTripStatus(trip.id, TripStatus.COMPLETED) }) {
                                            Text("Yakunlandi")
                                        }
                                    }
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
private fun AdminProductsTab(
    productsState: UiState<List<Product>>,
    hasFirestoreProducts: Boolean,
    onSeedCatalog: () -> Unit,
    onSaveProduct: (
        String?, String, ProductCategory, String, String, String, Long,
        String, String, String, String?, Boolean, Long, () -> Unit
    ) -> Unit,
    onDeleteProduct: (String) -> Unit
) {
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { showCreateDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("admin_add_product_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Yangi mahsulot")
                }
                if (!hasFirestoreProducts) {
                    OutlinedButton(
                        onClick = onSeedCatalog,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Filled.CloudUpload, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Katalogni yuklash")
                    }
                }
            }
        }

        val products = (productsState as? UiState.Success)?.data.orEmpty()
        items(products, key = { it.id }) { product ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        if (!product.imageUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = product.imageUrl,
                                contentDescription = product.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Image(
                                painter = painterResource(drawableForImageKey(product.imageKey)),
                                contentDescription = product.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(product.name, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "${product.categoryEnum.labelUz} • ${formatUzs(product.priceUzs)} / ${product.unit}",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (hasFirestoreProducts) {
                        IconButton(onClick = { editingProduct = product }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Tahrirlash")
                        }
                        IconButton(onClick = { onDeleteProduct(product.id) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "O'chirish", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog || editingProduct != null) {
        ProductEditorDialog(
            existing = editingProduct,
            onDismiss = {
                showCreateDialog = false
                editingProduct = null
            },
            onSave = { name, category, subCategory, sku, unit, price, specs, desc, imageKey, imageUrl, inStock, sortOrder ->
                onSaveProduct(
                    editingProduct?.id,
                    name, category, subCategory, sku, unit, price, specs, desc,
                    imageKey, imageUrl, inStock, sortOrder
                ) {
                    showCreateDialog = false
                    editingProduct = null
                }
            }
        )
    }
}

@Composable
private fun ProductEditorDialog(
    existing: Product?,
    onDismiss: () -> Unit,
    onSave: (String, ProductCategory, String, String, String, Long, String, String, String, String?, Boolean, Long) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var category by remember { mutableStateOf(existing?.categoryEnum ?: ProductCategory.PROFILE) }
    var subCategory by remember { mutableStateOf(existing?.subCategory.orEmpty()) }
    var sku by remember { mutableStateOf(existing?.sku.orEmpty()) }
    var unit by remember { mutableStateOf(existing?.unit?.ifBlank { "xoda (6m)" } ?: "xoda (6m)") }
    var priceText by remember { mutableStateOf(existing?.priceUzs?.toString().orEmpty()) }
    var specs by remember { mutableStateOf(existing?.specs.orEmpty()) }
    var description by remember { mutableStateOf(existing?.description.orEmpty()) }
    var imageUrl by remember { mutableStateOf(existing?.imageUrl.orEmpty()) }
    var inStock by remember { mutableStateOf(existing?.inStock ?: true) }
    var selectedImageKey by remember {
        mutableStateOf(
            existing?.imageKey?.ifBlank { "img_profiles_category" } ?: "img_profiles_category"
        )
    }

    // Play-policy compliant Android Photo Picker (zero storage permission)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            imageUrl = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Yangi mahsulot qo'shish" else "Mahsulotni tahrirlash") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = category == ProductCategory.PROFILE,
                        onClick = {
                            category = ProductCategory.PROFILE
                            selectedImageKey = "img_profiles_category"
                        },
                        label = { Text("Profil") }
                    )
                    FilterChip(
                        selected = category == ProductCategory.ACCESSORY,
                        onClick = {
                            category = ProductCategory.ACCESSORY
                            selectedImageKey = "img_accessories_category"
                        },
                        label = { Text("Aksessuar") }
                    )
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Mahsulot nomi *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subCategory, onValueChange = { subCategory = it }, label = { Text("Bo'lim (masalan: 70mm, Ruchka)") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = sku, onValueChange = { sku = it }, label = { Text("Artikul (SKU)") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Birlik (metr/dona)") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Narxi (so'm) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = specs, onValueChange = { specs = it }, label = { Text("Texnik xususiyatlari") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Tavsif") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = imageUrl,
                    onValueChange = { imageUrl = it },
                    label = { Text("Rasm havolasi (https://...) yoki galereya") },
                    trailingIcon = {
                        IconButton(onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }) {
                            Icon(Icons.Filled.Image, contentDescription = "Rasm tanlash")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Sotuvda mavjud")
                    Switch(checked = inStock, onCheckedChange = { inStock = it })
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val price = priceText.toLongOrNull() ?: 0L
                    if (name.trim().length >= 2) {
                        onSave(
                            name, category, subCategory, sku, unit, price, specs, description,
                            selectedImageKey, imageUrl.takeIf { it.isNotBlank() }, inStock,
                            existing?.sortOrder ?: 50L
                        )
                    }
                }
            ) {
                Text("Saqlash")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Bekor qilish") }
        }
    )
}
