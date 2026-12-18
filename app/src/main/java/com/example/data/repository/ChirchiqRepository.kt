package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.AdminEmail
import com.example.data.model.AdminReceipt
import com.example.data.model.AppSettings
import com.example.data.model.CartItem
import com.example.data.model.DEFAULT_LOCAL_SERVER_URL
import com.example.data.model.DEFAULT_PUBLIC_SERVER_URL
import com.example.data.model.Order
import com.example.data.model.OrderItemSnapshot
import com.example.data.model.OrderStatus
import com.example.data.model.Product
import com.example.data.model.ProductCategory
import com.example.data.model.RegionChatMessage
import com.example.data.model.SUPER_ADMIN_EMAIL
import com.example.data.model.StarterCatalog
import com.example.data.model.TripBatch
import com.example.data.model.TripStatus
import com.example.data.model.UserProfile
import com.example.data.model.UzbekistanRegions
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

class ChirchiqRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUser(): FirebaseUser =
        auth.currentUser ?: throw IllegalStateException("Google hisob bilan kirish talab etiladi")

    private fun requireUserId(): String = requireUser().uid

    private fun sanitizeId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")

    // --- ADMIN ROLE RESOLUTION ---

    suspend fun checkIsAdmin(user: FirebaseUser): Boolean {
        val email = user.email?.lowercase(Locale.ROOT)?.trim().orEmpty()
        if (email.isBlank() || !user.isEmailVerified) return false
        if (email == SUPER_ADMIN_EMAIL) return true
        return try {
            val doc = db.collection("admin_emails").document(email).get().await()
            doc.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "admin_emails/$email")
            false
        }
    }

    // --- USER PROFILE ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        require(uid == userId) { "Faqat o'z profilingizni kuzatishingiz mumkin" }
        val docRef = db.collection("users").document(uid)
        emitAll(
            docRef.snapshots()
                .map { snap ->
                    snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, docRef.path, uid)
                    throw error
                }
        )
    }

    suspend fun ensureUserProfileExists(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        val docPath = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to (user.displayName?.takeIf { it.isNotBlank() } ?: "Mijoz"),
                    "email" to (user.email ?: "user@gmail.com"),
                    "photoUrl" to user.photoUrl?.toString(),
                    "phone" to "",
                    "defaultRegionId" to "toshkent_vil",
                    "defaultDistrict" to "Chirchiq sh.",
                    "defaultAddress" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        displayName: String,
        phone: String,
        defaultRegionId: String,
        defaultDistrict: String,
        defaultAddress: String
    ): Result<Unit> {
        var docPath = "users"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            require(displayName.trim().length in 1..100) { "Ism 1-100 belgi bo'lishi kerak" }
            require(phone.trim().length <= 30) { "Telefon raqami juda uzun" }
            val payload = mapOf(
                "displayName" to displayName.trim().take(100),
                "phone" to phone.trim().take(30),
                "defaultRegionId" to defaultRegionId.trim().take(64),
                "defaultDistrict" to defaultDistrict.trim().take(100),
                "defaultAddress" to defaultAddress.trim().take(250),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- PRODUCTS CATALOG ---

    fun observeProducts(): Flow<List<Product>> = flow {
        val uid = requireUserId()
        val path = "products"
        emitAll(
            db.collection(path)
                .whereIn("category", listOf(ProductCategory.PROFILE.name, ProductCategory.ACCESSORY.name))
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.sortOrder }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun seedStarterCatalog(): Result<Int> {
        val path = "products"
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            val items = StarterCatalog.items(uid)
            items.forEach { product ->
                val docId = sanitizeId(product.id)
                val docRef = db.collection(path).document(docId)
                val payload = mapOf(
                    "name" to product.name,
                    "category" to product.category,
                    "subCategory" to product.subCategory,
                    "sku" to product.sku,
                    "unit" to product.unit,
                    "priceUzs" to product.priceUzs,
                    "specs" to product.specs,
                    "description" to product.description,
                    "imageKey" to product.imageKey,
                    "imageUrl" to product.imageUrl,
                    "inStock" to product.inStock,
                    "sortOrder" to product.sortOrder,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                batch.set(docRef, payload)
            }
            batch.commit().await()
            Result.success(items.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveProduct(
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
        sortOrder: Long
    ): Result<Unit> {
        var docPath = "products"
        return try {
            val uid = requireUserId()
            require(name.trim().length in 2..120) { "Mahsulot nomi 2-120 belgi bo'lishi kerak" }
            require(priceUzs >= 0L) { "Narx manfiy bo'lmasligi kerak" }
            val cleanImageUrl = imageUrl?.trim()?.takeIf { it.isNotBlank() && it.length <= 600 }
            if (productId.isNullOrBlank()) {
                val docRef = db.collection("products").document()
                docPath = docRef.path
                val payload = mapOf(
                    "name" to name.trim().take(120),
                    "category" to category.name,
                    "subCategory" to subCategory.trim().ifBlank { category.labelUz }.take(60),
                    "sku" to sku.trim().ifBlank { "CP-${System.currentTimeMillis() % 10000}" }.take(40),
                    "unit" to unit.trim().ifBlank { "dona" }.take(30),
                    "priceUzs" to priceUzs,
                    "specs" to specs.trim().take(200),
                    "description" to description.trim().take(600),
                    "imageKey" to imageKey.ifBlank {
                        if (category == ProductCategory.PROFILE) "img_profiles_category" else "img_accessories_category"
                    },
                    "imageUrl" to cleanImageUrl,
                    "inStock" to inStock,
                    "sortOrder" to sortOrder.coerceIn(0L, 100000L),
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            } else {
                val cleanId = sanitizeId(productId)
                val docRef = db.collection("products").document(cleanId)
                docPath = docRef.path
                val updateMap = mutableMapOf<String, Any>(
                    "name" to name.trim().take(120),
                    "category" to category.name,
                    "subCategory" to subCategory.trim().ifBlank { category.labelUz }.take(60),
                    "sku" to sku.trim().ifBlank { "CP-01" }.take(40),
                    "unit" to unit.trim().ifBlank { "dona" }.take(30),
                    "priceUzs" to priceUzs,
                    "specs" to specs.trim().take(200),
                    "description" to description.trim().take(600),
                    "imageKey" to imageKey,
                    "inStock" to inStock,
                    "sortOrder" to sortOrder.coerceIn(0L, 100000L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanImageUrl != null) {
                    updateMap["imageUrl"] = cleanImageUrl
                }
                docRef.update(updateMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(productId: String): Result<Unit> {
        val cleanId = sanitizeId(productId)
        val docPath = "products/$cleanId"
        return try {
            requireUserId()
            db.collection("products").document(cleanId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- ORDERS, REGIONAL CHAT RECEIPTS & ADMIN INBOX ---

    suspend fun placeOrder(
        cartItems: List<CartItem>,
        customerName: String,
        customerPhone: String,
        regionId: String,
        district: String,
        customLocation: String?,
        addressNote: String?
    ): Result<Pair<Order, List<OrderItemSnapshot>>> {
        val orderRef = db.collection("orders").document()
        return try {
            val user = requireUser()
            val uid = user.uid
            require(cartItems.isNotEmpty() && cartItems.size <= 50) { "Savatda 1 dan 50 tagacha mahsulot bo'lishi kerak" }
            require(customerName.trim().isNotBlank()) { "Ismingizni kiriting" }
            require(customerPhone.trim().length >= 5) { "Telefon raqamini kiriting" }

            val region = UzbekistanRegions.byId(regionId)
            val snapshots = cartItems.map { item ->
                OrderItemSnapshot(
                    productId = item.product.id,
                    productName = item.product.name,
                    category = item.product.category,
                    sku = item.product.sku,
                    unit = item.product.unit,
                    unitPrice = item.product.priceUzs,
                    quantity = item.quantity.toLong(),
                    lineTotal = item.lineTotal
                )
            }
            val totalAmount = snapshots.sumOf { it.lineTotal }
            val totalQuantity = snapshots.sumOf { it.quantity }
            val receiptNumber = "CP-${(System.currentTimeMillis() % 900000L) + 100000L}"
            val itemsSummary = snapshots.joinToString("\n") {
                "${it.productName} (${it.quantity} ${it.unit}) — ${it.lineTotal} so'm"
            }.take(3900)

            val cleanCustomerName = customerName.trim().take(100)
            val cleanPhone = customerPhone.trim().take(30)
            val cleanEmail = (user.email ?: "user@gmail.com").take(128)
            val cleanDistrict = district.trim().ifBlank { region.districts.first() }.take(100)
            val cleanCustomLoc = customLocation?.trim()?.takeIf { it.isNotBlank() }?.take(200)
            val cleanNote = addressNote?.trim()?.takeIf { it.isNotBlank() }?.take(300)

            val orderPayload = mapOf(
                "userId" to uid,
                "receiptNumber" to receiptNumber,
                "customerName" to cleanCustomerName,
                "customerPhone" to cleanPhone,
                "customerEmail" to cleanEmail,
                "regionId" to region.id,
                "regionName" to region.name,
                "district" to cleanDistrict,
                "customLocation" to cleanCustomLoc,
                "addressNote" to cleanNote,
                "itemsSummary" to itemsSummary,
                "items" to snapshots.map { it.toMap() },
                "totalAmount" to totalAmount,
                "totalQuantity" to totalQuantity,
                "status" to OrderStatus.PENDING.name,
                "serverSynced" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            val receiptRef = db.collection("admin_receipts").document()
            val receiptPayload = mapOf(
                "orderId" to orderRef.id,
                "receiptNumber" to receiptNumber,
                "userId" to uid,
                "customerName" to cleanCustomerName,
                "customerPhone" to cleanPhone,
                "customerEmail" to cleanEmail,
                "regionId" to region.id,
                "regionName" to region.name,
                "district" to cleanDistrict,
                "customLocation" to cleanCustomLoc,
                "addressNote" to cleanNote,
                "itemsSummary" to itemsSummary,
                "totalAmount" to totalAmount,
                "totalQuantity" to totalQuantity,
                "status" to OrderStatus.PENDING.name,
                "viewedByAdmin" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            val chatRef = db.collection("region_chats")
                .document(region.id)
                .collection("messages")
                .document()
            val chatText = buildString {
                append("Buyurtma cheki #$receiptNumber\n")
                append("Buyurtmachi: $cleanCustomerName\n")
                append("Manzil: ${region.name}, $cleanDistrict")
                if (cleanCustomLoc != null) append(" ($cleanCustomLoc)")
                append("\n")
                append(itemsSummary)
                append("\nJami: $totalQuantity dona/m • $totalAmount so'm")
            }.take(3900)

            val chatPayload = mapOf(
                "regionId" to region.id,
                "regionName" to region.name,
                "userId" to uid,
                "senderName" to cleanCustomerName,
                "senderRole" to "CUSTOMER",
                "messageType" to "ORDER_RECEIPT",
                "district" to cleanDistrict,
                "customLocation" to cleanCustomLoc,
                "text" to chatText,
                "orderId" to orderRef.id,
                "receiptNumber" to receiptNumber,
                "totalAmount" to totalAmount,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            val batch = db.batch()
            batch.set(orderRef, orderPayload)
            batch.set(receiptRef, receiptPayload)
            batch.set(chatRef, chatPayload)
            batch.commit().await()

            val createdOrder = Order(
                id = orderRef.id,
                userId = uid,
                receiptNumber = receiptNumber,
                customerName = cleanCustomerName,
                customerPhone = cleanPhone,
                customerEmail = cleanEmail,
                regionId = region.id,
                regionName = region.name,
                district = cleanDistrict,
                customLocation = cleanCustomLoc,
                addressNote = cleanNote,
                itemsSummary = itemsSummary,
                items = snapshots.map { it.toMap() },
                totalAmount = totalAmount,
                totalQuantity = totalQuantity,
                status = OrderStatus.PENDING.name,
                serverSynced = false
            )
            Result.success(createdOrder to snapshots)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, orderRef.path)
            Result.failure(e)
        }
    }

    suspend fun markOrderServerSynced(orderId: String, synced: Boolean): Result<Unit> {
        val docPath = "orders/$orderId"
        return try {
            requireUserId()
            db.collection("orders").document(orderId).update(
                mapOf(
                    "serverSynced" to synced,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeMyOrders(userId: String): Flow<List<Order>> = flow {
        val uid = requireUserId()
        require(uid == userId) { "Faqat o'z buyurtmalaringizni ko'rishingiz mumkin" }
        val path = "orders"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun cancelMyPendingOrder(orderId: String): Result<Unit> {
        val docPath = "orders/$orderId"
        return try {
            requireUserId()
            db.collection("orders").document(orderId).update(
                mapOf(
                    "status" to OrderStatus.CANCELLED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- REGIONAL CHAT ---

    fun observeRegionChat(regionId: String): Flow<List<RegionChatMessage>> = flow {
        val uid = requireUserId()
        val cleanRegionId = sanitizeId(regionId)
        val path = "region_chats/$cleanRegionId/messages"
        emitAll(
            db.collection("region_chats")
                .document(cleanRegionId)
                .collection("messages")
                .whereEqualTo("regionId", cleanRegionId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(RegionChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun sendRegionMessage(
        regionId: String,
        district: String,
        customLocation: String?,
        text: String,
        isAdminSender: Boolean
    ): Result<Unit> {
        val cleanRegionId = sanitizeId(regionId)
        val docRef = db.collection("region_chats").document(cleanRegionId).collection("messages").document()
        return try {
            val user = requireUser()
            require(text.trim().isNotBlank()) { "Xabar matnini kiriting" }
            val region = UzbekistanRegions.byId(cleanRegionId)
            val cleanCustom = customLocation?.trim()?.takeIf { it.isNotBlank() }?.take(200)
            val payload = mapOf(
                "regionId" to region.id,
                "regionName" to region.name,
                "userId" to user.uid,
                "senderName" to (user.displayName?.takeIf { it.isNotBlank() } ?: user.email ?: "Foydalanuvchi").take(100),
                "senderRole" to if (isAdminSender) "ADMIN" else "CUSTOMER",
                "messageType" to "TEXT",
                "district" to district.trim().ifBlank { region.districts.first() }.take(100),
                "customLocation" to cleanCustom,
                "text" to text.trim().take(3900),
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- ADMIN STREAMS & OPERATIONS ---

    fun observeAllOrdersAdmin(): Flow<List<Order>> = flow {
        val uid = requireUserId()
        val path = "orders"
        emitAll(
            db.collection(path)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeAdminReceipts(): Flow<List<AdminReceipt>> = flow {
        val uid = requireUserId()
        val path = "admin_receipts"
        emitAll(
            db.collection(path)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AdminReceipt::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun markReceiptViewedAndUpdateStatus(
        receiptId: String,
        orderId: String,
        newStatus: OrderStatus
    ): Result<Unit> {
        val receiptPath = "admin_receipts/$receiptId"
        return try {
            requireUserId()
            val batch = db.batch()
            batch.update(
                db.collection("admin_receipts").document(receiptId),
                mapOf(
                    "viewedByAdmin" to true,
                    "status" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("orders").document(orderId),
                mapOf(
                    "status" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, receiptPath)
            Result.failure(e)
        }
    }

    fun observeTripsAdmin(): Flow<List<TripBatch>> = flow {
        val uid = requireUserId()
        val path = "trips"
        emitAll(
            db.collection(path)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(TripBatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun createDispatchTrip(
        regionId: String,
        dispatchDate: String,
        driverName: String,
        vehicleInfo: String,
        selectedOrders: List<Order>,
        allReceipts: List<AdminReceipt>
    ): Result<TripBatch> {
        val tripRef = db.collection("trips").document()
        return try {
            val user = requireUser()
            require(selectedOrders.isNotEmpty() && selectedOrders.size <= 100) {
                "Reys uchun kamida 1 ta buyurtma tanlang"
            }
            require(dispatchDate.trim().length >= 4) { "Reys sanasini kiriting" }
            val region = UzbekistanRegions.byId(regionId)
            val totalAmount = selectedOrders.sumOf { it.totalAmount }

            // Aggregate items across all selected orders in this region
            val aggregatedByProduct = linkedMapOf<String, Pair<String, Long>>()
            selectedOrders.forEach { order ->
                order.parsedItems().forEach { item ->
                    val key = "${item.productName}|${item.unit}"
                    val current = aggregatedByProduct[key]?.second ?: 0L
                    aggregatedByProduct[key] = (item.unit) to (current + item.quantity)
                }
            }
            val goodsSummary = aggregatedByProduct.entries.joinToString("\n") { (key, pair) ->
                val name = key.substringBefore("|")
                "• $name: ${pair.second} ${pair.first}"
            }
            val customersSummary = selectedOrders.joinToString("\n") {
                "- ${it.customerName} (${it.district}): #${it.receiptNumber} • ${it.totalAmount} so'm"
            }
            val manifestSummary = buildString {
                append("UMUMIY YUK:\n")
                append(goodsSummary)
                append("\n\nMIJOZLAR (${selectedOrders.size} ta):\n")
                append(customersSummary)
            }.take(5800)

            val cleanDriver = driverName.trim().takeIf { it.isNotBlank() }?.take(100)
            val cleanVehicle = vehicleInfo.trim().takeIf { it.isNotBlank() }?.take(100)
            val cleanDate = dispatchDate.trim().take(40)

            val tripPayload = mapOf(
                "regionId" to region.id,
                "regionName" to region.name,
                "dispatchDate" to cleanDate,
                "driverName" to cleanDriver,
                "vehicleInfo" to cleanVehicle,
                "orderIds" to selectedOrders.map { it.id },
                "orderCount" to selectedOrders.size.toLong(),
                "totalAmount" to totalAmount,
                "manifestSummary" to manifestSummary,
                "status" to TripStatus.PLANNED.name,
                "serverSynced" to false,
                "createdBy" to user.uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            val batch = db.batch()
            batch.set(tripRef, tripPayload)

            val selectedIds = selectedOrders.map { it.id }.toSet()
            selectedOrders.forEach { order ->
                batch.update(
                    db.collection("orders").document(order.id),
                    mapOf(
                        "status" to OrderStatus.DISPATCHED.name,
                        "tripId" to tripRef.id,
                        "tripDate" to cleanDate,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            allReceipts.filter { it.orderId in selectedIds }.forEach { receipt ->
                batch.update(
                    db.collection("admin_receipts").document(receipt.id),
                    mapOf(
                        "status" to OrderStatus.DISPATCHED.name,
                        "viewedByAdmin" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            // Post trip announcement to the region's chat
            val chatRef = db.collection("region_chats")
                .document(region.id)
                .collection("messages")
                .document()
            val noticeText = buildString {
                append("REYS E'LONI (${region.name})\n")
                append("Jo'nash sanasi: $cleanDate\n")
                append("Yuklangan buyurtmalar: ${selectedOrders.size} ta\n")
                if (cleanDriver != null) append("Haydovchi: $cleanDriver\n")
                if (cleanVehicle != null) append("Avto: $cleanVehicle\n")
                append("Buyurtmalar: ${selectedOrders.joinToString(", ") { "#${it.receiptNumber}" }}")
            }.take(3900)

            val chatPayload = mapOf(
                "regionId" to region.id,
                "regionName" to region.name,
                "userId" to user.uid,
                "senderName" to (user.displayName?.takeIf { it.isNotBlank() } ?: "Chirchiq Profil Admin"),
                "senderRole" to "ADMIN",
                "messageType" to "TRIP_NOTICE",
                "district" to region.shortName,
                "text" to noticeText,
                "tripId" to tripRef.id,
                "tripDate" to cleanDate,
                "totalAmount" to totalAmount,
                "createdAt" to FieldValue.serverTimestamp()
            )
            batch.set(chatRef, chatPayload)

            batch.commit().await()

            Result.success(
                TripBatch(
                    id = tripRef.id,
                    regionId = region.id,
                    regionName = region.name,
                    dispatchDate = cleanDate,
                    driverName = cleanDriver,
                    vehicleInfo = cleanVehicle,
                    orderIds = selectedOrders.map { it.id },
                    orderCount = selectedOrders.size.toLong(),
                    totalAmount = totalAmount,
                    manifestSummary = manifestSummary,
                    status = TripStatus.PLANNED.name,
                    serverSynced = false,
                    createdBy = user.uid
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, tripRef.path)
            Result.failure(e)
        }
    }

    suspend fun markTripStatus(tripId: String, status: TripStatus, synced: Boolean? = null): Result<Unit> {
        val docPath = "trips/$tripId"
        return try {
            requireUserId()
            val updateMap = mutableMapOf<String, Any>(
                "status" to status.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (synced != null) {
                updateMap["serverSynced"] = synced
            }
            db.collection("trips").document(tripId).update(updateMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- APPOINTED ADMINS ---

    fun observeAdminEmails(): Flow<List<AdminEmail>> = flow {
        val uid = requireUserId()
        val path = "admin_emails"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AdminEmail::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun addAppointedAdmin(emailRaw: String, displayName: String, roleLabel: String): Result<Unit> {
        val email = emailRaw.trim().lowercase(Locale.ROOT)
        val docPath = "admin_emails/$email"
        return try {
            val uid = requireUserId()
            require(email.matches(Regex("^[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}$"))) {
                "To'g'ri Gmail / email manzil kiriting"
            }
            val payload = mapOf(
                "email" to email,
                "addedBy" to uid,
                "displayName" to displayName.trim().takeIf { it.isNotBlank() }?.take(100),
                "roleLabel" to roleLabel.trim().ifBlank { "Admin Menejer" }.take(60),
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            db.collection("admin_emails").document(email).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeAppointedAdmin(email: String): Result<Unit> {
        val clean = email.trim().lowercase(Locale.ROOT)
        val docPath = "admin_emails/$clean"
        return try {
            requireUserId()
            require(clean != SUPER_ADMIN_EMAIL) { "Asosiy adminni o'chirib bo'lmaydi" }
            db.collection("admin_emails").document(clean).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- SERVER & TELEGRAM SETTINGS ---

    fun observeAppSettings(): Flow<AppSettings> = flow {
        val uid = requireUserId()
        val docRef = db.collection("app_settings").document("server")
        emitAll(
            docRef.snapshots()
                .map { snap ->
                    snap.toObject(AppSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: AppSettings(
                            id = "server",
                            serverBaseUrl = DEFAULT_PUBLIC_SERVER_URL,
                            localServerUrl = DEFAULT_LOCAL_SERVER_URL
                        )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, docRef.path, uid)
                    throw error
                }
        )
    }

    suspend fun saveAppSettings(settings: AppSettings): Result<Unit> {
        val docPath = "app_settings/server"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "serverBaseUrl" to settings.serverBaseUrl.trim().ifBlank { DEFAULT_PUBLIC_SERVER_URL }.take(300),
                "localServerUrl" to settings.localServerUrl.trim().ifBlank { DEFAULT_LOCAL_SERVER_URL }.take(300),
                "useLocalServer" to settings.useLocalServer,
                "telegramBotToken" to settings.telegramBotToken.trim().take(200),
                "telegramDefaultChatId" to settings.telegramDefaultChatId.trim().take(64),
                "telegramRegionChatIds" to settings.telegramRegionChatIds,
                "autoSyncToServer" to settings.autoSyncToServer,
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("app_settings").document("server").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private fun handleFlowError(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }
}
