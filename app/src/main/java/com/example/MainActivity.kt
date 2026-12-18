package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.remote.ServerSyncClient
import com.example.data.repository.ChirchiqRepository
import com.example.data.repository.authStateFlow
import com.example.data.repository.signOutUser
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CartCheckoutSheet
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.ProfileAndHistoryScreen
import com.example.ui.screens.RegionalChatScreen
import com.example.ui.theme.ChirchiqProfilTheme
import com.example.ui.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class MainNavTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    CATALOG("Katalog", Icons.Filled.Storefront, Icons.Outlined.Storefront),
    CHAT("Viloyat chati", Icons.Filled.Forum, Icons.Outlined.Forum),
    PROFILE("Profil", Icons.Filled.Person, Icons.Outlined.Person)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ChirchiqProfilTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            ChirchiqMainApp(
                currentUserId = user.uid,
                userEmail = user.email.orEmpty(),
                userDisplayName = user.displayName ?: "Mijoz",
                userPhotoUrl = user.photoUrl?.toString()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChirchiqMainApp(
    currentUserId: String,
    userEmail: String,
    userDisplayName: String,
    userPhotoUrl: String?
) {
    val viewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MainViewModel(
                    repository = ChirchiqRepository(db),
                    serverSyncClient = ServerSyncClient(),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val roleState by viewModel.roleState.collectAsStateWithLifecycle()
    val userProfileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val productsState by viewModel.productsState.collectAsStateWithLifecycle()
    val hasFirestoreProducts by viewModel.hasFirestoreProducts.collectAsStateWithLifecycle()
    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val selectedRegionId by viewModel.selectedRegionId.collectAsStateWithLifecycle()
    val regionChatState by viewModel.regionChatState.collectAsStateWithLifecycle()
    val myOrdersState by viewModel.myOrdersState.collectAsStateWithLifecycle()
    val adminOrdersState by viewModel.adminOrdersState.collectAsStateWithLifecycle()
    val adminReceiptsState by viewModel.adminReceiptsState.collectAsStateWithLifecycle()
    val adminTripsState by viewModel.adminTripsState.collectAsStateWithLifecycle()
    val adminEmailsState by viewModel.adminEmailsState.collectAsStateWithLifecycle()
    val appSettings by viewModel.appSettingsState.collectAsStateWithLifecycle()
    val isSubmittingOrder by viewModel.isSubmittingOrder.collectAsStateWithLifecycle()
    val isTestingServer by viewModel.isTestingServer.collectAsStateWithLifecycle()
    val serverTestResult by viewModel.serverTestResult.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(MainNavTab.CATALOG) }
    var showCheckoutSheet by remember { mutableStateOf(false) }
    var showAdminPanel by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearSnackbar()
    }

    val unreadReceiptsCount = remember(adminReceiptsState) {
        (adminReceiptsState as? UiState.Success)?.data?.count { !it.viewedByAdmin } ?: 0
    }
    val cartCount = remember(cartItems) { cartItems.sumOf { it.quantity } }

    if (showAdminPanel && roleState.isAdmin) {
        AdminPanelScreen(
            roleState = roleState,
            productsState = productsState,
            hasFirestoreProducts = hasFirestoreProducts,
            ordersState = adminOrdersState,
            receiptsState = adminReceiptsState,
            tripsState = adminTripsState,
            adminEmailsState = adminEmailsState,
            appSettings = appSettings,
            isTestingServer = isTestingServer,
            serverTestResult = serverTestResult,
            onBack = { showAdminPanel = false },
            onSeedCatalog = viewModel::seedCatalogToFirestore,
            onSaveProduct = viewModel::saveProduct,
            onDeleteProduct = viewModel::deleteProduct,
            onCreateTrip = viewModel::createRegionalDispatchTrip,
            onUpdateTripStatus = viewModel::updateTripStatus,
            onAppointAdmin = viewModel::appointAdmin,
            onRemoveAdmin = viewModel::removeAdmin,
            onSaveSettings = viewModel::saveServerSettings,
            onTestServer = viewModel::testServerConnection
        )
        return
    }

    if (currentTab != MainNavTab.CATALOG) {
        BackHandler { currentTab = MainNavTab.CATALOG }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 720.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "Chirchiq Profil",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = when (currentTab) {
                                    MainNavTab.CATALOG -> "Profillar va aksessuarlar"
                                    MainNavTab.CHAT -> "Viloyatlar buyurtma chati"
                                    MainNavTab.PROFILE -> "Profil va cheklar tarixi"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        titleContentColor = MaterialTheme.colorScheme.onPrimary,
                        actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    actions = {
                        if (roleState.isAdmin) {
                            IconButton(
                                onClick = { showAdminPanel = true },
                                modifier = Modifier.testTag("topbar_admin_button")
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (unreadReceiptsCount > 0) {
                                            Badge(containerColor = MaterialTheme.colorScheme.secondary) {
                                                Text("$unreadReceiptsCount", color = Color.White)
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AdminPanelSettings,
                                        contentDescription = "Admin paneli"
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = { showCheckoutSheet = true },
                            modifier = Modifier.testTag("topbar_cart_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (cartCount > 0) {
                                        Badge(containerColor = MaterialTheme.colorScheme.secondary) {
                                            Text("$cartCount", color = Color.White)
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ShoppingCart,
                                    contentDescription = "Savat"
                                )
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        MainNavTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (tab == MainNavTab.PROFILE && roleState.isAdmin && unreadReceiptsCount > 0) {
                                                Badge { Text("$unreadReceiptsCount") }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    Surface(tonalElevation = 2.dp) {
                        NavigationRail {
                            MainNavTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) }
                                )
                            }
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (currentTab) {
                        MainNavTab.CATALOG -> CatalogScreen(
                            productsState = productsState,
                            cartItems = cartItems,
                            onAddToCart = viewModel::addToCart,
                            onOpenCheckout = { showCheckoutSheet = true }
                        )
                        MainNavTab.CHAT -> RegionalChatScreen(
                            selectedRegionId = selectedRegionId,
                            currentUserId = currentUserId,
                            chatState = regionChatState,
                            onSelectRegion = viewModel::selectRegion,
                            onSendMessage = viewModel::sendChatMessage
                        )
                        MainNavTab.PROFILE -> ProfileAndHistoryScreen(
                            userEmail = userEmail,
                            userDisplayName = userDisplayName,
                            userPhotoUrl = userPhotoUrl,
                            roleState = roleState,
                            userProfileState = userProfileState,
                            myOrdersState = myOrdersState,
                            adminReceiptsState = adminReceiptsState,
                            onSaveProfile = viewModel::saveProfile,
                            onCancelPendingOrder = viewModel::cancelPendingOrder,
                            onUpdateReceiptStatus = viewModel::updateReceiptAndOrderStatus,
                            onOpenAdminPanel = { showAdminPanel = true },
                            onSignOut = {
                                signOutUser(credentialManager, scope)
                            }
                        )
                    }
                }
            }
        }
    }

    if (showCheckoutSheet) {
        val profile: UserProfile? = (userProfileState as? UiState.Success)?.data
        CartCheckoutSheet(
            cartItems = cartItems,
            userProfile = profile,
            isSubmitting = isSubmittingOrder,
            onUpdateQuantity = viewModel::setCartQuantity,
            onClearCart = viewModel::clearCart,
            onDismiss = { showCheckoutSheet = false },
            onSubmitOrder = { name, phone, regionId, district, customLoc, note ->
                viewModel.submitOrder(
                    customerName = name,
                    customerPhone = phone,
                    regionId = regionId,
                    district = district,
                    customLocation = customLoc,
                    addressNote = note,
                    onSuccess = {
                        showCheckoutSheet = false
                        currentTab = MainNavTab.CHAT
                    }
                )
            }
        )
    }
}
