package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val SUPER_ADMIN_EMAIL = "zowox38@gmail.com"
const val DEFAULT_PUBLIC_SERVER_URL = "https://debian.taild79a1c.ts.net"
const val DEFAULT_LOCAL_SERVER_URL = "http://192.168.0.114"

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class ProductCategory(val labelUz: String) {
    PROFILE("Profillar"),
    ACCESSORY("Aksessuarlar");

    companion object {
        fun fromRaw(raw: String): ProductCategory =
            entries.firstOrNull { it.name == raw } ?: PROFILE
    }
}

enum class OrderStatus(val labelUz: String) {
    PENDING("Kutilmoqda"),
    CONFIRMED("Tasdiqlandi"),
    DISPATCHED("Reysda"),
    DELIVERED("Yetkazildi"),
    CANCELLED("Bekor qilindi");

    companion object {
        fun fromRaw(raw: String): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class TripStatus(val labelUz: String) {
    PLANNED("Rejalashtirildi"),
    IN_TRANSIT("Yo'lda"),
    COMPLETED("Yakunlandi");

    companion object {
        fun fromRaw(raw: String): TripStatus =
            entries.firstOrNull { it.name == raw } ?: PLANNED
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val phone: String = "",
    val defaultRegionId: String = "toshkent_vil",
    val defaultDistrict: String = "Chirchiq sh.",
    val defaultAddress: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val name: String = "",
    val category: String = ProductCategory.PROFILE.name,
    val subCategory: String = "",
    val sku: String = "",
    val unit: String = "metr",
    val priceUzs: Long = 0L,
    val specs: String = "",
    val description: String = "",
    val imageKey: String = "img_profiles_category",
    val imageUrl: String? = null,
    val inStock: Boolean = true,
    val sortOrder: Long = 0L,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: ProductCategory
        get() = ProductCategory.fromRaw(category)
}

data class CartItem(
    val product: Product,
    val quantity: Int
) {
    val lineTotal: Long get() = product.priceUzs * quantity.toLong()
}

@Keep
@IgnoreExtraProperties
data class OrderItemSnapshot(
    val productId: String = "",
    val productName: String = "",
    val category: String = ProductCategory.PROFILE.name,
    val sku: String = "",
    val unit: String = "",
    val unitPrice: Long = 0L,
    val quantity: Long = 0L,
    val lineTotal: Long = 0L
) {
    fun toMap(): Map<String, Any> = mapOf(
        "productId" to productId,
        "productName" to productName,
        "category" to category,
        "sku" to sku,
        "unit" to unit,
        "unitPrice" to unitPrice,
        "quantity" to quantity,
        "lineTotal" to lineTotal
    )
}

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val userId: String = "",
    val receiptNumber: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val customerEmail: String = "",
    val regionId: String = "",
    val regionName: String = "",
    val district: String = "",
    val customLocation: String? = null,
    val addressNote: String? = null,
    val itemsSummary: String = "",
    val items: List<Map<String, Any?>> = emptyList(),
    val totalAmount: Long = 0L,
    val totalQuantity: Long = 0L,
    val status: String = OrderStatus.PENDING.name,
    val tripId: String? = null,
    val tripDate: String? = null,
    val adminNote: String? = null,
    val serverSynced: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: OrderStatus
        get() = OrderStatus.fromRaw(status)

    fun parsedItems(): List<OrderItemSnapshot> = items.map { map ->
        OrderItemSnapshot(
            productId = (map["productId"] as? String).orEmpty(),
            productName = (map["productName"] as? String).orEmpty(),
            category = (map["category"] as? String) ?: ProductCategory.PROFILE.name,
            sku = (map["sku"] as? String).orEmpty(),
            unit = (map["unit"] as? String).orEmpty(),
            unitPrice = (map["unitPrice"] as? Number)?.toLong() ?: 0L,
            quantity = (map["quantity"] as? Number)?.toLong() ?: 0L,
            lineTotal = (map["lineTotal"] as? Number)?.toLong() ?: 0L
        )
    }
}

@Keep
@IgnoreExtraProperties
data class RegionChatMessage(
    @DocumentId val id: String = "",
    val regionId: String = "",
    val regionName: String = "",
    val userId: String = "",
    val senderName: String = "",
    val senderRole: String = "CUSTOMER",
    val messageType: String = "TEXT",
    val district: String = "",
    val customLocation: String? = null,
    val text: String = "",
    val orderId: String? = null,
    val receiptNumber: String? = null,
    val totalAmount: Long? = null,
    val tripId: String? = null,
    val tripDate: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminReceipt(
    @DocumentId val id: String = "",
    val orderId: String = "",
    val receiptNumber: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val customerEmail: String = "",
    val regionId: String = "",
    val regionName: String = "",
    val district: String = "",
    val customLocation: String? = null,
    val addressNote: String? = null,
    val itemsSummary: String = "",
    val totalAmount: Long = 0L,
    val totalQuantity: Long = 0L,
    val status: String = OrderStatus.PENDING.name,
    val viewedByAdmin: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: OrderStatus
        get() = OrderStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class TripBatch(
    @DocumentId val id: String = "",
    val regionId: String = "",
    val regionName: String = "",
    val dispatchDate: String = "",
    val driverName: String? = null,
    val vehicleInfo: String? = null,
    val orderIds: List<String> = emptyList(),
    val orderCount: Long = 0L,
    val totalAmount: Long = 0L,
    val manifestSummary: String = "",
    val status: String = TripStatus.PLANNED.name,
    val serverSynced: Boolean = false,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: TripStatus
        get() = TripStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class AdminEmail(
    @DocumentId val id: String = "",
    val email: String = "",
    val addedBy: String = "",
    val displayName: String? = null,
    val roleLabel: String = "Menejer",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppSettings(
    @DocumentId val id: String = "",
    val serverBaseUrl: String = DEFAULT_PUBLIC_SERVER_URL,
    val localServerUrl: String = DEFAULT_LOCAL_SERVER_URL,
    val useLocalServer: Boolean = false,
    val telegramBotToken: String = "",
    val telegramDefaultChatId: String = "",
    val telegramRegionChatIds: Map<String, String> = emptyMap(),
    val autoSyncToServer: Boolean = true,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object StarterCatalog {
    fun items(adminUid: String = "system_starter"): List<Product> = listOf(
        Product(
            id = "starter_prof_60_white",
            name = "PVX Profil 60mm Oq (4-kamera)",
            category = ProductCategory.PROFILE.name,
            subCategory = "60mm Seriya",
            sku = "CP-60-W",
            unit = "xoda (6m)",
            priceUzs = 148000L,
            specs = "60mm • 4 kamera • 6 metr • UV himoya",
            description = "Standart rom va eshiklar uchun mustahkam oq PVX profil. Sovuq va shovqindan yuqori darajada izolyatsiya qiladi.",
            imageKey = "img_profiles_category",
            inStock = true,
            sortOrder = 1L,
            createdBy = adminUid
        ),
        Product(
            id = "starter_prof_70_white",
            name = "PVX Profil 70mm Oq (5-kamera)",
            category = ProductCategory.PROFILE.name,
            subCategory = "70mm Termo",
            sku = "CP-70-W",
            unit = "xoda (6m)",
            priceUzs = 186000L,
            specs = "70mm • 5 kamera • 6 metr • Qalin devor",
            description = "Energiya tejamkor keng 5-kamerali premium oq profil. Katta oynalar va issiqlik talabi yuqori binolar uchun.",
            imageKey = "img_profiles_category",
            inStock = true,
            sortOrder = 2L,
            createdBy = adminUid
        ),
        Product(
            id = "starter_prof_70_antrasit",
            name = "PVX Profil 70mm Antrasit Laminatsiya",
            category = ProductCategory.PROFILE.name,
            subCategory = "Laminatsiya",
            sku = "CP-70-ANT",
            unit = "xoda (6m)",
            priceUzs = 245000L,
            specs = "70mm • 5 kamera • Antrasit kulrang • 6m",
            description = "Zamonaviy fasadlar uchun ikki tomonlama antrasit kulrang laminatsiyali 5-kamerali profil.",
            imageKey = "img_hero_banner",
            inStock = true,
            sortOrder = 3L,
            createdBy = adminUid
        ),
        Product(
            id = "starter_prof_70_oak",
            name = "PVX Profil 70mm Oltin Dub",
            category = ProductCategory.PROFILE.name,
            subCategory = "Laminatsiya",
            sku = "CP-70-OAK",
            unit = "xoda (6m)",
            priceUzs = 242000L,
            specs = "70mm • Oltin Dub • Yog'och faktura • 6m",
            description = "Tabiiy yog'och ko'rinishidagi Oltin Dub laminatsiyali mustahkam oyna va eshik profili.",
            imageKey = "img_profiles_category",
            inStock = true,
            sortOrder = 4L,
            createdBy = adminUid
        ),
        Product(
            id = "starter_prof_alu_thermo",
            name = "Alyumin Termoprofil T-65",
            category = ProductCategory.PROFILE.name,
            subCategory = "Alyumin tizim",
            sku = "AL-T65",
            unit = "xoda (6m)",
            priceUzs = 420000L,
            specs = "65mm • Poliamid termo-ko'prik • 6m",
            description = "Tijorat binolari, vitraj va og'ir eshiklar uchun issiqlik o'tkazmaydigan alyumin profil.",
            imageKey = "img_hero_banner",
            inStock = true,
            sortOrder = 5L,
            createdBy = adminUid
        ),
        Product(
            id = "starter_prof_shtapik",
            name = "Oyna Shtapiki (24mm / 32mm)",
            category = ProductCategory.PROFILE.name,
            subCategory = "Qo'shimcha profil",
            sku = "CP-SHT-24",
            unit = "xoda (6m)",
            priceUzs = 38000L,
            specs = "24mm va 32mm shisha paketi uchun • 6m",
            description = "Shisha paketini mustahkamlash uchun rezina zichlagichli original shtapik.",
            imageKey = "img_profiles_category",
            inStock = true,
            sortOrder = 6L,
            createdBy = adminUid
        ),
        Product(
            id = "starter_acc_handle_alu",
            name = "Oyna Ruchkasi Alyumin (Oq / Antrasit)",
            category = ProductCategory.ACCESSORY.name,
            subCategory = "Ruchka va Qulflar",
            sku = "AC-HDL-01",
            unit = "dona",
            priceUzs = 18500L,
            specs = "Mustahkam alyumin • 35mm shtift • Vintlar bilan",
            description = "Silliq aylanuvchi mexanizmga ega, bo'yoq ko'chmaydigan kukunli qoplamali oyna ruchkasi.",
            imageKey = "img_accessories_category",
            inStock = true,
            sortOrder = 7L,
            createdBy = adminUid
        ),
        Product(
            id = "starter_acc_furnitura",
            name = "Tugmali Furnitura Komplekt (Slavyan / Murakkab)",
            category = ProductCategory.ACCESSORY.name,
            subCategory = "Furnitura",
            sku = "AC-FRN-70",
            unit = "komplekt",
            priceUzs = 135000L,
            specs = "Tepadan va yon ochilish • 130kg yuk • Antikor",
            description = "Oyna stvorkasini ikki xil holatda ochish va mahkam yopish uchun to'liq po'lat furnitura to'plami.",
            imageKey = "img_accessories_category",
            inStock = true,
            sortOrder = 8L,
            createdBy = adminUid
        ),
        Product(
            id = "starter_acc_door_hinge",
            name = "Eshik Petlyasi 3D Og'ir Yuk (120kg)",
            category = ProductCategory.ACCESSORY.name,
            subCategory = "Petlyalar",
            sku = "AC-HNG-3D",
            unit = "dona",
            priceUzs = 46000L,
            specs = "3 o'q bo'yicha sozlash • 120kg gacha",
            description = "Kirish eshiklari uchun 3D sozlanadigan kuchaytirilgan petlya.",
            imageKey = "img_accessories_category",
            inStock = true,
            sortOrder = 9L,
            createdBy = adminUid
        ),
        Product(
            id = "starter_acc_epdm",
            name = "EPDM Zichlagich Rezina (KBE / Akfa)",
            category = ProductCategory.ACCESSORY.name,
            subCategory = "Rezina va Izolyatsiya",
            sku = "AC-EPDM-200",
            unit = "metr",
            priceUzs = 4500L,
            specs = "-40°C dan +80°C gacha • Qora / Kulrang",
            description = "Sovuq va shamolni o'tkazmaydigan elastik EPDM kauchuk zichlagich.",
            imageKey = "img_accessories_category",
            inStock = true,
            sortOrder = 10L,
            createdBy = adminUid
        ),
        Product(
            id = "starter_acc_lock_multi",
            name = "Ko'p Nuqtali Eshik Zamogi (Reyka 35/85)",
            category = ProductCategory.ACCESSORY.name,
            subCategory = "Ruchka va Qulflar",
            sku = "AC-LCK-35",
            unit = "dona",
            priceUzs = 112000L,
            specs = "35/85 • 4 nuqtali qisish • Po'lat korpus",
            description = "Eshikning butun bo'yi bo'ylab zich yopilishini ta'minlovchi reyka qulf mexanizmi.",
            imageKey = "img_accessories_category",
            inStock = true,
            sortOrder = 11L,
            createdBy = adminUid
        ),
        Product(
            id = "starter_acc_foam",
            name = "Professional Montaj Penasi 750ml",
            category = ProductCategory.ACCESSORY.name,
            subCategory = "Montaj materiallari",
            sku = "AC-FOAM-750",
            unit = "dona",
            priceUzs = 49000L,
            specs = "65 litr chiqish • Pistoletli • Barcha fasl",
            description = "Oyna va eshik romlarini o'rnatish uchun kam kengayuvchi yuqori zichlikdagi montaj penasi.",
            imageKey = "img_accessories_category",
            inStock = true,
            sortOrder = 12L,
            createdBy = adminUid
        )
    )
}
