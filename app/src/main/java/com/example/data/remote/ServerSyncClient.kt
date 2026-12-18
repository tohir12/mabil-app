package com.example.data.remote

import android.util.Log
import com.example.data.model.AppSettings
import com.example.data.model.Order
import com.example.data.model.OrderItemSnapshot
import com.example.data.model.TripBatch
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class ServerOrderItemPayload(
    val productId: String,
    val productName: String,
    val category: String,
    val sku: String,
    val unit: String,
    val unitPrice: Long,
    val quantity: Long,
    val lineTotal: Long
)

@JsonClass(generateAdapter = true)
data class ServerOrderPayload(
    val orderId: String,
    val receiptNumber: String,
    val regionId: String,
    val regionName: String,
    val district: String,
    val customLocation: String?,
    val addressNote: String?,
    val customerName: String,
    val customerPhone: String,
    val customerEmail: String,
    val items: List<ServerOrderItemPayload>,
    val totalQuantity: Long,
    val totalAmount: Long,
    val status: String,
    val telegramText: String
)

@JsonClass(generateAdapter = true)
data class ServerTripPayload(
    val tripId: String,
    val regionId: String,
    val regionName: String,
    val dispatchDate: String,
    val driverName: String?,
    val vehicleInfo: String?,
    val orderIds: List<String>,
    val orderCount: Long,
    val totalAmount: Long,
    val manifestSummary: String,
    val telegramText: String
)

@JsonClass(generateAdapter = true)
data class TelegramMessagePayload(
    val chat_id: String,
    val text: String
)

data class ServerSyncResult(
    val serverSuccess: Boolean,
    val telegramSuccess: Boolean,
    val message: String,
    val endpointUsed: String = ""
)

class ServerSyncClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    fun resolveActiveBaseUrl(settings: AppSettings): String {
        val raw = if (settings.useLocalServer) settings.localServerUrl else settings.serverBaseUrl
        return raw.trim().trimEnd('/')
    }

    private fun isAllowedServerUrl(baseUrl: String): Boolean {
        val parsed = baseUrl.toHttpUrlOrNull() ?: return false
        return parsed.scheme == "https" ||
            (parsed.scheme == "http" && parsed.host == "192.168.0.114")
    }

    suspend fun testConnection(baseUrl: String): ServerSyncResult = withContext(Dispatchers.IO) {
        val cleanUrl = baseUrl.trim().trimEnd('/')
        if (!isAllowedServerUrl(cleanUrl)) {
            return@withContext ServerSyncResult(
                serverSuccess = false,
                telegramSuccess = false,
                message = "Faqat HTTPS yoki lokal 192.168.0.114 manzili ruxsat etilgan",
                endpointUsed = cleanUrl
            )
        }
        val targets = listOf("$cleanUrl/api/health", cleanUrl)
        var lastError = "Javob olinmadi"
        for (url in targets) {
            try {
                val request = Request.Builder().url(url).get().build()
                client.newCall(request).execute().use { resp ->
                    if (resp.isSuccessful || resp.code in 200..499) {
                        return@withContext ServerSyncResult(
                            serverSuccess = true,
                            telegramSuccess = false,
                            message = "Server ulandi (HTTP ${resp.code})",
                            endpointUsed = url
                        )
                    } else {
                        lastError = "HTTP ${resp.code}"
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e.localizedMessage ?: "Tarmoq xatosi"
            }
        }
        ServerSyncResult(
            serverSuccess = false,
            telegramSuccess = false,
            message = "Server javob bermadi: $lastError",
            endpointUsed = cleanUrl
        )
    }

    suspend fun syncOrder(
        order: Order,
        items: List<OrderItemSnapshot>,
        settings: AppSettings
    ): ServerSyncResult = withContext(Dispatchers.IO) {
        val baseUrl = resolveActiveBaseUrl(settings)
        val telegramText = buildOrderTelegramText(order, items)

        var serverOk = false
        var serverMsg = "Serverga yuborilmadi"

        if (settings.autoSyncToServer && isAllowedServerUrl(baseUrl)) {
            val payload = ServerOrderPayload(
                orderId = order.id,
                receiptNumber = order.receiptNumber,
                regionId = order.regionId,
                regionName = order.regionName,
                district = order.district,
                customLocation = order.customLocation,
                addressNote = order.addressNote,
                customerName = order.customerName,
                customerPhone = order.customerPhone,
                customerEmail = order.customerEmail,
                items = items.map {
                    ServerOrderItemPayload(
                        productId = it.productId,
                        productName = it.productName,
                        category = it.category,
                        sku = it.sku,
                        unit = it.unit,
                        unitPrice = it.unitPrice,
                        quantity = it.quantity,
                        lineTotal = it.lineTotal
                    )
                },
                totalQuantity = order.totalQuantity,
                totalAmount = order.totalAmount,
                status = order.status,
                telegramText = telegramText
            )
            val json = moshi.adapter(ServerOrderPayload::class.java).toJson(payload)
            try {
                val request = Request.Builder()
                    .url("$baseUrl/api/orders")
                    .post(json.toRequestBody(jsonMediaType))
                    .build()
                client.newCall(request).execute().use { resp ->
                    serverOk = resp.isSuccessful
                    serverMsg = if (resp.isSuccessful) {
                        "Debian serverga yuborildi"
                    } else {
                        "Server HTTP ${resp.code}"
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("ServerSync", "Order sync to $baseUrl failed: ${e.message}")
                serverMsg = "Server oflayn (Firestore'da saqlandi)"
            }
        }

        val tgOk = sendTelegramIfConfigured(
            botToken = settings.telegramBotToken,
            chatId = settings.telegramRegionChatIds[order.regionId]?.takeIf { it.isNotBlank() }
                ?: settings.telegramDefaultChatId,
            text = telegramText
        )

        val combined = buildString {
            append(serverMsg)
            if (tgOk) append(" • Telegram botga yuborildi")
        }
        ServerSyncResult(
            serverSuccess = serverOk,
            telegramSuccess = tgOk,
            message = combined,
            endpointUsed = baseUrl
        )
    }

    suspend fun syncTrip(
        trip: TripBatch,
        settings: AppSettings
    ): ServerSyncResult = withContext(Dispatchers.IO) {
        val baseUrl = resolveActiveBaseUrl(settings)
        val telegramText = buildTripTelegramText(trip)
        var serverOk = false
        var serverMsg = "Serverga yuborilmadi"

        if (isAllowedServerUrl(baseUrl)) {
            val payload = ServerTripPayload(
                tripId = trip.id,
                regionId = trip.regionId,
                regionName = trip.regionName,
                dispatchDate = trip.dispatchDate,
                driverName = trip.driverName,
                vehicleInfo = trip.vehicleInfo,
                orderIds = trip.orderIds,
                orderCount = trip.orderCount,
                totalAmount = trip.totalAmount,
                manifestSummary = trip.manifestSummary,
                telegramText = telegramText
            )
            val json = moshi.adapter(ServerTripPayload::class.java).toJson(payload)
            try {
                val request = Request.Builder()
                    .url("$baseUrl/api/trips")
                    .post(json.toRequestBody(jsonMediaType))
                    .build()
                client.newCall(request).execute().use { resp ->
                    serverOk = resp.isSuccessful
                    serverMsg = if (resp.isSuccessful) {
                        "Reys serverga yuborildi"
                    } else {
                        "Server HTTP ${resp.code}"
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("ServerSync", "Trip sync to $baseUrl failed: ${e.message}")
                serverMsg = "Server oflayn (Firestore'da saqlandi)"
            }
        }

        val tgOk = sendTelegramIfConfigured(
            botToken = settings.telegramBotToken,
            chatId = settings.telegramRegionChatIds[trip.regionId]?.takeIf { it.isNotBlank() }
                ?: settings.telegramDefaultChatId,
            text = telegramText
        )

        ServerSyncResult(
            serverSuccess = serverOk,
            telegramSuccess = tgOk,
            message = if (tgOk) "$serverMsg • Telegramga yuborildi" else serverMsg,
            endpointUsed = baseUrl
        )
    }

    private fun sendTelegramIfConfigured(
        botToken: String,
        chatId: String,
        text: String
    ): Boolean {
        val token = botToken.trim()
        val chat = chatId.trim()
        if (token.isBlank() || chat.isBlank()) return false
        return try {
            val payload = TelegramMessagePayload(chat_id = chat, text = text)
            val json = moshi.adapter(TelegramMessagePayload::class.java).toJson(payload)
            val request = Request.Builder()
                .url("https://api.telegram.org/bot$token/sendMessage")
                .post(json.toRequestBody(jsonMediaType))
                .build()
            client.newCall(request).execute().use { resp ->
                resp.isSuccessful
            }
        } catch (e: Exception) {
            Log.w("ServerSync", "Telegram send failed: ${e.message}")
            false
        }
    }

    private fun buildOrderTelegramText(order: Order, items: List<OrderItemSnapshot>): String {
        val locationLine = buildString {
            append("${order.regionName}, ${order.district}")
            if (!order.customLocation.isNullOrBlank()) append(" (${order.customLocation})")
        }
        val itemsBlock = items.joinToString("\n") {
            "• ${it.productName} — ${it.quantity} ${it.unit} = ${formatPricePlain(it.lineTotal)} so'm"
        }
        return """
            |YANGI BUYURTMA #${order.receiptNumber}
            |Hudud: $locationLine
            |Mijoz: ${order.customerName}
            |Telefon: ${order.customerPhone}
            |${if (!order.addressNote.isNullOrBlank()) "Mo'ljal: ${order.addressNote}\n" else ""}
            |Tovarlar:
            |$itemsBlock
            |
            |Jami miqdor: ${order.totalQuantity}
            |Jami summa: ${formatPricePlain(order.totalAmount)} so'm
        """.trimMargin()
    }

    private fun buildTripTelegramText(trip: TripBatch): String {
        return """
            |YANGI REYS (YUK JO'NATMASI)
            |Viloyat: ${trip.regionName}
            |Sana: ${trip.dispatchDate}
            |Buyurtmalar soni: ${trip.orderCount} ta
            |${if (!trip.driverName.isNullOrBlank()) "Haydovchi: ${trip.driverName}\n" else ""}${if (!trip.vehicleInfo.isNullOrBlank()) "Transport: ${trip.vehicleInfo}\n" else ""}
            |Tafsilotlar:
            |${trip.manifestSummary}
            |
            |Umumiy reys summasi: ${formatPricePlain(trip.totalAmount)} so'm
        """.trimMargin()
    }

    private fun formatPricePlain(amount: Long): String {
        return amount.toString().reversed().chunked(3).joinToString(" ").reversed()
    }
}
