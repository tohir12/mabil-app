package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CartItem
import com.example.data.model.Product
import com.example.data.model.UserProfile
import com.example.data.model.UzbekistanRegions
import com.example.ui.components.formatUzs
import com.example.ui.theme.JetBrainsMonoFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartCheckoutSheet(
    cartItems: List<CartItem>,
    userProfile: UserProfile?,
    isSubmitting: Boolean,
    onUpdateQuantity: (Product, Int) -> Unit,
    onClearCart: () -> Unit,
    onDismiss: () -> Unit,
    onSubmitOrder: (
        customerName: String,
        customerPhone: String,
        regionId: String,
        district: String,
        customLocation: String?,
        addressNote: String?
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var customerName by remember(userProfile) {
        mutableStateOf(userProfile?.displayName.orEmpty())
    }
    var customerPhone by remember(userProfile) {
        mutableStateOf(userProfile?.phone?.ifBlank { "+998" } ?: "+998")
    }
    var selectedRegionId by remember(userProfile) {
        mutableStateOf(userProfile?.defaultRegionId?.ifBlank { "toshkent_vil" } ?: "toshkent_vil")
    }
    val selectedRegion = remember(selectedRegionId) { UzbekistanRegions.byId(selectedRegionId) }
    var selectedDistrict by remember(selectedRegionId, userProfile) {
        val saved = userProfile?.defaultDistrict
        mutableStateOf(
            if (saved != null && selectedRegion.districts.contains(saved)) saved
            else selectedRegion.districts.first()
        )
    }
    var customLocation by remember(userProfile) {
        mutableStateOf(userProfile?.defaultAddress.orEmpty())
    }
    var addressNote by remember { mutableStateOf("") }

    var regionExpanded by remember { mutableStateOf(false) }
    var districtExpanded by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val totalAmount = remember(cartItems) { cartItems.sumOf { it.lineTotal } }
    val totalQty = remember(cartItems) { cartItems.sumOf { it.quantity } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Buyurtma Savati ($totalQty)",
                    style = MaterialTheme.typography.headlineSmall
                )
                if (cartItems.isNotEmpty()) {
                    TextButton(onClick = onClearCart) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Tozalash")
                    }
                }
            }

            cartItems.forEach { item ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.product.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${formatUzs(item.product.priceUzs)} / ${item.product.unit} = ${formatUzs(item.lineTotal)}",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onUpdateQuantity(item.product, item.quantity - 1) }) {
                                Icon(Icons.Filled.Remove, contentDescription = "Kamaytirish")
                            }
                            Text(
                                text = "${item.quantity}",
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = { onUpdateQuantity(item.product, item.quantity + 1) }) {
                                Icon(Icons.Filled.Add, contentDescription = "Ko'paytirish")
                            }
                        }
                    }
                }
            }

            HorizontalDivider()

            Text(
                text = "Yetkazib berish va mijoz ma'lumotlari",
                style = MaterialTheme.typography.titleMedium
            )

            OutlinedTextField(
                value = customerName,
                onValueChange = { customerName = it },
                label = { Text("Ism / Kompaniya nomi") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("checkout_name_input")
            )

            OutlinedTextField(
                value = customerPhone,
                onValueChange = { customerPhone = it },
                label = { Text("Telefon raqam (+998...)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("checkout_phone_input")
            )

            // Region Selector
            ExposedDropdownMenuBox(
                expanded = regionExpanded,
                onExpandedChange = { regionExpanded = !regionExpanded }
            ) {
                OutlinedTextField(
                    value = selectedRegion.name,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Viloyat / Hududni tanlang") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = regionExpanded) },
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                        .testTag("checkout_region_dropdown")
                )
                ExposedDropdownMenu(
                    expanded = regionExpanded,
                    onDismissRequest = { regionExpanded = false }
                ) {
                    UzbekistanRegions.all.forEach { region ->
                        DropdownMenuItem(
                            text = { Text(region.name) },
                            onClick = {
                                selectedRegionId = region.id
                                selectedDistrict = region.districts.first()
                                regionExpanded = false
                            }
                        )
                    }
                }
            }

            // District Selector
            ExposedDropdownMenuBox(
                expanded = districtExpanded,
                onExpandedChange = { districtExpanded = !districtExpanded }
            ) {
                OutlinedTextField(
                    value = selectedDistrict,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Tuman / Shahar (Rayon)") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = districtExpanded) },
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                        .testTag("checkout_district_dropdown")
                )
                ExposedDropdownMenu(
                    expanded = districtExpanded,
                    onDismissRequest = { districtExpanded = false }
                ) {
                    selectedRegion.districts.forEach { dist ->
                        DropdownMenuItem(
                            text = { Text(dist) },
                            onClick = {
                                selectedDistrict = dist
                                districtExpanded = false
                            }
                        )
                    }
                }
            }

            // Custom / New Location field (mandatory if CUSTOM_DISTRICT_OPTION or "boshqa" chosen)
            val requiresCustomLoc = selectedDistrict == UzbekistanRegions.CUSTOM_DISTRICT_OPTION ||
                selectedRegionId == "boshqa"

            OutlinedTextField(
                value = customLocation,
                onValueChange = { customLocation = it },
                label = {
                    Text(
                        if (requiresCustomLoc) "Yangi / Boshqa joy nomini yozing *"
                        else "Aniq manzil / Yangi joy nomi (ixtiyoriy)"
                    )
                },
                placeholder = { Text("Masalan: Pastdarg'om, Juma shahri, 14-sex") },
                modifier = Modifier.fillMaxWidth().testTag("checkout_custom_location_input")
            )

            OutlinedTextField(
                value = addressNote,
                onValueChange = { addressNote = it },
                label = { Text("Mo'ljal yoki buyurtma izohi") },
                modifier = Modifier.fillMaxWidth()
            )

            if (validationError != null) {
                Text(
                    text = validationError.orEmpty(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Jami to'lov summasi",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Chek ${selectedRegion.shortName} chatiga & adminga yuboriladi",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                    Text(
                        text = formatUzs(totalAmount),
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Button(
                onClick = {
                    val cleanName = customerName.trim()
                    val cleanPhone = customerPhone.trim()
                    val cleanCustom = customLocation.trim()
                    val effectiveDistrict = if (selectedDistrict == UzbekistanRegions.CUSTOM_DISTRICT_OPTION) {
                        cleanCustom.ifBlank { "Yangi hudud" }
                    } else {
                        selectedDistrict
                    }
                    when {
                        cleanName.isBlank() -> validationError = "Iltimos, ismingizni kiriting"
                        cleanPhone.length < 7 -> validationError = "To'g'ri telefon raqamini kiriting"
                        requiresCustomLoc && cleanCustom.isBlank() ->
                            validationError = "Yangi / boshqa joy nomini kiriting"
                        else -> {
                            validationError = null
                            onSubmitOrder(
                                cleanName,
                                cleanPhone,
                                selectedRegionId,
                                effectiveDistrict,
                                cleanCustom.takeIf { it.isNotBlank() },
                                addressNote.trim().takeIf { it.isNotBlank() }
                            )
                        }
                    }
                },
                enabled = !isSubmitting && cartItems.isNotEmpty(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("submit_order_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = MaterialTheme.colorScheme.onSecondary,
                        strokeWidth = 2.5.dp
                    )
                } else {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null)
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Buyurtmani yuborish", style = MaterialTheme.typography.labelLarge)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
