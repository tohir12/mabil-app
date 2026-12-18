package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AdminEmail
import com.example.data.model.AdminReceipt
import com.example.data.model.AppSettings
import com.example.data.model.CartItem
import com.example.data.model.DEFAULT_LOCAL_SERVER_URL
import com.example.data.model.DEFAULT_PUBLIC_SERVER_URL
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.Product
import com.example.data.model.ProductCategory
import com.example.data.model.RegionChatMessage
import com.example.data.model.SUPER_ADMIN_EMAIL
import com.example.data.model.StarterCatalog
import com.example.data.model.TripBatch
import com.example.data.model.TripStatus
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.remote.ServerSyncClient
import com.example.data.remote.ServerSyncResult
import com.example.data.repository.ChirchiqRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

data class AdminRoleState(
    val isAdmin: Boolean = false,
    val isSuperAdmin: Boolean = false,
    val resolved: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repository: ChirchiqRepository,
    private val serverSyncClient: ServerSyncClient,
    val currentUserId: String
) : ViewModel() {

    private val _roleState = MutableStateFlow(AdminRoleState())
    val roleState: StateFlow<AdminRoleState> = _roleState.asStateFlow()

    private val _selectedRegionId = MutableStateFlow("toshkent_vil")
    val selectedRegionId: StateFlow<String> = _selectedRegionId.asStateFlow()

    private val _cartItems = MutableStateFlow<Map<String, CartItem>>(emptyMap())
    val cartItems: StateFlow<List<CartItem>> = _cartItems
        .map { it.values.toList() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _isSubmittingOrder = MutableStateFlow(false)
    val isSubmittingOrder: StateFlow<Boolean> = _isSubmittingOrder.asStateFlow()

    private val _lastSyncResult = MutableStateFlow<ServerSyncResult?>(null)
    val lastSyncResult: StateFlow<ServerSyncResult?> = _lastSyncResult.asStateFlow()

    private val _serverTestResult = MutableStateFlow<ServerSyncResult?>(null)
    val serverTestResult: StateFlow<ServerSyncResult?> = _serverTestResult.asStateFlow()

    private val _isTestingServer = MutableStateFlow(false)
    val isTestingServer: StateFlow<Boolean> = _isTestingServer.asStateFlow()

    val userProfile: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .toUiStateFlow("Profilni yuklashda xatolik")

    val productsState: StateFlow<UiState<List<Product>>> =
        repository.observeProducts()
            .map { list ->
                if (list.isEmpty()) StarterCatalog.items(currentUserId) else list
            }
            .toUiStateFlow("Mahsulotlarni yuklashda xatolik")

    val hasFirestoreProducts: StateFlow<Boolean> =
        repository.observeProducts()
            .map { it.isNotEmpty() }
            .catch { emit(false) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val myOrdersState: StateFlow<UiState<List<Order>>> =
        repository.observeMyOrders(currentUserId)
            .toUiStateFlow("Buyurtmalar tarixini yuklashda xatolik")

    val regionChatState: StateFlow<UiState<List<RegionChatMessage>>> =
        _selectedRegionId
            .flatMapLatest { regionId -> repository.observeRegionChat(regionId) }
            .toUiStateFlow("Viloyat chatini yuklashda xatolik")

    val adminOrdersState: StateFlow<UiState<List<Order>>> =
        _roleState
            .flatMapLatest { role ->
                if (role.isAdmin) repository.observeAllOrdersAdmin() else flowOf(emptyList())
            }
            .toUiStateFlow("Barcha buyurtmalarni yuklashda xatolik")

    val adminReceiptsState: StateFlow<UiState<List<AdminReceipt>>> =
        _roleState
            .flatMapLatest { role ->
                if (role.isAdmin) repository.observeAdminReceipts() else flowOf(emptyList())
            }
            .toUiStateFlow("Cheklarni yuklashda xatolik")

    val adminTripsState: StateFlow<UiState<List<TripBatch>>> =
        _roleState
            .flatMapLatest { role ->
                if (role.isAdmin) repository.observeTripsAdmin() else flowOf(emptyList())
            }
            .toUiStateFlow("Reyslarni yuklashda xatolik")

    val adminEmailsState: StateFlow<UiState<List<AdminEmail>>> =
        _roleState
            .flatMapLatest { role ->
                if (role.isAdmin) repository.observeAdminEmails() else flowOf(emptyList())
            }
            .toUiStateFlow("Adminlar ro'yxatini yuklashda xatolik")

    val appSettingsState: StateFlow<AppSettings> =
        _roleState
            .flatMapLatest { role ->
                if (role.isAdmin) {
                    repository.observeAppSettings()
                } else {
                    flowOf(
                        AppSettings(
                            id = "server",
                            serverBaseUrl = DEFAULT_PUBLIC_SERVER_URL,
                            localServerUrl = DEFAULT_LOCAL_SERVER_URL
                        )
                    )
                }
            }
            .catch {
                emit(
                    AppSettings(
                        id = "server",
                        serverBaseUrl = DEFAULT_PUBLIC_SERVER_URL,
                        localServerUrl = DEFAULT_LOCAL_SERVER_URL
                    )
                )
            }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5000L),
                AppSettings(
                    id = "server",
                    serverBaseUrl = DEFAULT_PUBLIC_SERVER_URL,
                    localServerUrl = DEFAULT_LOCAL_SERVER_URL
                )
            )

    init {
        initializeSession()
    }

    private fun initializeSession() {
        val user = Firebase.auth.currentUser ?: return
        viewModelScope.launch {
            repository.ensureUserProfileExists(user)
            val email = user.email?.lowercase(Locale.ROOT)?.trim().orEmpty()
            val isSuper = email == SUPER_ADMIN_EMAIL && user.isEmailVerified
            val isAdmin = repository.checkIsAdmin(user)
            _roleState.value = AdminRoleState(
                isAdmin = isAdmin,
                isSuperAdmin = isSuper,
                resolved = true
            )
        }
    }

    fun selectRegion(regionId: String) {
        _selectedRegionId.value = regionId
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun clearLastSyncResult() {
        _lastSyncResult.value = null
    }

    // --- CART ---

    fun addToCart(product: Product, delta: Int = 1) {
        _cartItems.update { current ->
            val mutable = current.toMutableMap()
            val existing = mutable[product.id]
            val newQty = (existing?.quantity ?: 0) + delta
            if (newQty <= 0) {
                mutable.remove(product.id)
            } else {
                mutable[product.id] = CartItem(product = product, quantity = newQty)
            }
            mutable
        }
    }

    fun setCartQuantity(product: Product, quantity: Int) {
        _cartItems.update { current ->
            val mutable = current.toMutableMap()
            if (quantity <= 0) {
                mutable.remove(product.id)
            } else {
                mutable[product.id] = CartItem(product = product, quantity = quantity)
            }
            mutable
        }
    }

    fun clearCart() {
        _cartItems.value = emptyMap()
    }

    // --- CHECKOUT & ORDER ---

    fun submitOrder(
        customerName: String,
        customerPhone: String,
        regionId: String,
        district: String,
        customLocation: String?,
        addressNote: String?,
        onSuccess: () -> Unit
    ) {
        val items = _cartItems.value.values.toList()
        if (items.isEmpty()) {
            _snackbarMessage.value = "Savat bo'sh. Avval mahsulot tanlang."
            return
        }
        viewModelScope.launch {
            _isSubmittingOrder.value = true
            val result = repository.placeOrder(
                cartItems = items,
                customerName = customerName,
                customerPhone = customerPhone,
                regionId = regionId,
                district = district,
                customLocation = customLocation,
                addressNote = addressNote
            )
            result.onSuccess { (order, snapshots) ->
                // Save customer's latest contact & region preferences
                repository.updateUserProfile(
                    displayName = customerName,
                    phone = customerPhone,
                    defaultRegionId = regionId,
                    defaultDistrict = district,
                    defaultAddress = customLocation ?: addressNote.orEmpty()
                )
                _selectedRegionId.value = regionId
                _cartItems.value = emptyMap()

                // Sync to Debian server & Telegram
                val syncResult = serverSyncClient.syncOrder(
                    order = order,
                    items = snapshots,
                    settings = appSettingsState.value
                )
                _lastSyncResult.value = syncResult
                if (syncResult.serverSuccess) {
                    repository.markOrderServerSynced(order.id, true)
                }
                _snackbarMessage.value = "Buyurtma #${order.receiptNumber} qabul qilindi! ${syncResult.message}"
                _isSubmittingOrder.value = false
                onSuccess()
            }.onFailure { err ->
                _isSubmittingOrder.value = false
                _snackbarMessage.value = err.message ?: "Buyurtma yuborishda xatolik"
            }
        }
    }

    fun cancelPendingOrder(orderId: String) {
        viewModelScope.launch {
            repository.cancelMyPendingOrder(orderId)
                .onSuccess { _snackbarMessage.value = "Buyurtma bekor qilindi" }
                .onFailure { _snackbarMessage.value = it.message ?: "Bekor qilishda xatolik" }
        }
    }

    // --- PROFILE ---

    fun saveProfile(
        displayName: String,
        phone: String,
        defaultRegionId: String,
        defaultDistrict: String,
        defaultAddress: String
    ) {
        viewModelScope.launch {
            repository.updateUserProfile(
                displayName = displayName,
                phone = phone,
                defaultRegionId = defaultRegionId,
                defaultDistrict = defaultDistrict,
                defaultAddress = defaultAddress
            ).onSuccess {
                _snackbarMessage.value = "Profil ma'lumotlari saqlandi"
            }.onFailure {
                _snackbarMessage.value = it.message ?: "Profilni saqlashda xatolik"
            }
        }
    }

    // --- REGIONAL CHAT ---

    fun sendChatMessage(
        regionId: String,
        district: String,
        customLocation: String?,
        text: String
    ) {
        viewModelScope.launch {
            repository.sendRegionMessage(
                regionId = regionId,
                district = district,
                customLocation = customLocation,
                text = text,
                isAdminSender = _roleState.value.isAdmin
            ).onFailure {
                _snackbarMessage.value = it.message ?: "Xabar yuborilmadi"
            }
        }
    }

    // --- ADMIN OPERATIONS ---

    fun seedCatalogToFirestore() {
        viewModelScope.launch {
            repository.seedStarterCatalog()
                .onSuccess { count -> _snackbarMessage.value = "$count ta boshlang'ich mahsulot bazaga yuklandi" }
                .onFailure { _snackbarMessage.value = it.message ?: "Katalog yuklashda xatolik" }
        }
    }

    fun saveProduct(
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
    ) {
        viewModelScope.launch {
            repository.saveProduct(
                productId = productId,
                name = name,
                category = category,
                subCategory = subCategory,
                sku = sku,
                unit = unit,
                priceUzs = priceUzs,
                specs = specs,
                description = description,
                imageKey = imageKey,
                imageUrl = imageUrl,
                inStock = inStock,
                sortOrder = sortOrder
            ).onSuccess {
                _snackbarMessage.value = "Mahsulot saqlandi"
                onDone()
            }.onFailure {
                _snackbarMessage.value = it.message ?: "Mahsulot saqlanmadi"
            }
        }
    }

    fun deleteProduct(productId: String) {
        viewModelScope.launch {
            repository.deleteProduct(productId)
                .onSuccess { _snackbarMessage.value = "Mahsulot o'chirildi" }
                .onFailure { _snackbarMessage.value = it.message ?: "O'chirishda xatolik" }
        }
    }

    fun updateReceiptAndOrderStatus(receiptId: String, orderId: String, status: OrderStatus) {
        viewModelScope.launch {
            repository.markReceiptViewedAndUpdateStatus(receiptId, orderId, status)
                .onSuccess { _snackbarMessage.value = "Holat yangilandi: ${status.labelUz}" }
                .onFailure { _snackbarMessage.value = it.message ?: "Yangilashda xatolik" }
        }
    }

    fun createRegionalDispatchTrip(
        regionId: String,
        dispatchDate: String,
        driverName: String,
        vehicleInfo: String,
        selectedOrders: List<Order>,
        allReceipts: List<AdminReceipt>,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            repository.createDispatchTrip(
                regionId = regionId,
                dispatchDate = dispatchDate,
                driverName = driverName,
                vehicleInfo = vehicleInfo,
                selectedOrders = selectedOrders,
                allReceipts = allReceipts
            ).onSuccess { trip ->
                val syncResult = serverSyncClient.syncTrip(trip, appSettingsState.value)
                if (syncResult.serverSuccess) {
                    repository.markTripStatus(trip.id, TripStatus.PLANNED, synced = true)
                }
                _snackbarMessage.value = "Reys yaratildi (${trip.orderCount} ta buyurtma)! ${syncResult.message}"
                onDone()
            }.onFailure {
                _snackbarMessage.value = it.message ?: "Reys yaratishda xatolik"
            }
        }
    }

    fun updateTripStatus(tripId: String, status: TripStatus) {
        viewModelScope.launch {
            repository.markTripStatus(tripId, status)
                .onSuccess { _snackbarMessage.value = "Reys holati: ${status.labelUz}" }
                .onFailure { _snackbarMessage.value = it.message ?: "Xatolik" }
        }
    }

    fun appointAdmin(email: String, displayName: String, roleLabel: String) {
        viewModelScope.launch {
            repository.addAppointedAdmin(email, displayName, roleLabel)
                .onSuccess { _snackbarMessage.value = "$email admin sifatida tayinlandi" }
                .onFailure { _snackbarMessage.value = it.message ?: "Admin tayinlashda xatolik" }
        }
    }

    fun removeAdmin(email: String) {
        viewModelScope.launch {
            repository.removeAppointedAdmin(email)
                .onSuccess { _snackbarMessage.value = "$email adminlikdan olindi" }
                .onFailure { _snackbarMessage.value = it.message ?: "Adminni o'chirishda xatolik" }
        }
    }

    fun saveServerSettings(settings: AppSettings) {
        viewModelScope.launch {
            repository.saveAppSettings(settings)
                .onSuccess { _snackbarMessage.value = "Server va Telegram sozlamalari saqlandi" }
                .onFailure { _snackbarMessage.value = it.message ?: "Sozlamalar saqlanmadi" }
        }
    }

    fun testServerConnection(url: String) {
        viewModelScope.launch {
            _isTestingServer.value = true
            _serverTestResult.value = serverSyncClient.testConnection(url)
            _isTestingServer.value = false
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(fallbackMsg: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("MainViewModel", fallbackMsg, rootError)
                emit(UiState.Error(rootError.message ?: fallbackMsg))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )
}
