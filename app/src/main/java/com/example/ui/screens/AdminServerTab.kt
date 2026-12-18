package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import com.example.data.model.AdminEmail
import com.example.data.model.AppSettings
import com.example.data.model.DEFAULT_LOCAL_SERVER_URL
import com.example.data.model.DEFAULT_PUBLIC_SERVER_URL
import com.example.data.model.SUPER_ADMIN_EMAIL
import com.example.data.model.UiState
import com.example.data.remote.ServerSyncResult
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.StatusSuccess

@Composable
fun AdminManageRolesTab(
    isSuperAdmin: Boolean,
    adminEmailsState: UiState<List<AdminEmail>>,
    onAppointAdmin: (email: String, displayName: String, roleLabel: String) -> Unit,
    onRemoveAdmin: (email: String) -> Unit
) {
    var newEmail by remember { mutableStateOf("") }
    var newName by remember { mutableStateOf("") }
    var newRoleLabel by remember { mutableStateOf("Admin Menejer") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Filled.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text(
                        text = "Asosiy Super Admin",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = SUPER_ADMIN_EMAIL,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "Mahsulot qo'shish, reys tuzish va yangi adminlarni tayinlash huquqiga ega.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }
            }
        }

        if (isSuperAdmin) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Yangi admin tayinlash", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = newEmail,
                        onValueChange = { newEmail = it },
                        label = { Text("Gmail manzil (masalan: menejer@gmail.com)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("appoint_admin_email_input")
                    )
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Ism (ixtiyoriy)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newRoleLabel,
                        onValueChange = { newRoleLabel = it },
                        label = { Text("Lavozim (masalan: Samarqand admini)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            if (newEmail.isNotBlank()) {
                                onAppointAdmin(newEmail, newName, newRoleLabel)
                                newEmail = ""
                                newName = ""
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("appoint_admin_submit")
                    ) {
                        Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Admin sifatida tayinlash")
                    }
                }
            }
        } else {
            Text(
                text = "Faqat asosiy admin ($SUPER_ADMIN_EMAIL) yangi adminlarni tayinlashi mumkin.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Text("Tayinlangan adminlar", style = MaterialTheme.typography.titleMedium)

        when (adminEmailsState) {
            UiState.Loading -> CircularProgressIndicator()
            is UiState.Error -> Text(adminEmailsState.message, color = MaterialTheme.colorScheme.error)
            is UiState.Success -> {
                if (adminEmailsState.data.isEmpty()) {
                    Text(
                        text = "Hozircha qo'shimcha adminlar tayinlanmagan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    adminEmailsState.data.forEach { admin ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = admin.displayName?.ifBlank { admin.email } ?: admin.email,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = admin.email,
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = admin.roleLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                if (isSuperAdmin && admin.email != SUPER_ADMIN_EMAIL) {
                                    IconButton(onClick = { onRemoveAdmin(admin.email) }) {
                                        Icon(
                                            Icons.Filled.DeleteOutline,
                                            contentDescription = "Adminni o'chirish",
                                            tint = MaterialTheme.colorScheme.error
                                        )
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
fun AdminServerAndTelegramTab(
    settings: AppSettings,
    isTestingServer: Boolean,
    serverTestResult: ServerSyncResult?,
    onSaveSettings: (AppSettings) -> Unit,
    onTestServer: (String) -> Unit
) {
    var publicUrl by remember(settings) { mutableStateOf(settings.serverBaseUrl.ifBlank { DEFAULT_PUBLIC_SERVER_URL }) }
    var localUrl by remember(settings) { mutableStateOf(settings.localServerUrl.ifBlank { DEFAULT_LOCAL_SERVER_URL }) }
    var useLocal by remember(settings) { mutableStateOf(settings.useLocalServer) }
    var autoSync by remember(settings) { mutableStateOf(settings.autoSyncToServer) }
    var botToken by remember(settings) { mutableStateOf(settings.telegramBotToken) }
    var defaultChatId by remember(settings) { mutableStateOf(settings.telegramDefaultChatId) }
    var samarqandChatId by remember(settings) { mutableStateOf(settings.telegramRegionChatIds["samarqand"].orEmpty()) }
    var sirdaryoChatId by remember(settings) { mutableStateOf(settings.telegramRegionChatIds["sirdaryo"].orEmpty()) }

    val activeUrl = if (useLocal) localUrl else publicUrl

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Debian Server Integratsiyasi", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Barcha buyurtma va reyslar real vaqtda serveringizga uzatiladi",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.Filled.Wifi, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }

                OutlinedTextField(
                    value = publicUrl,
                    onValueChange = { publicUrl = it },
                    label = { Text("PUBLIC URL (Mobil internet, VPN shart emas)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = localUrl,
                    onValueChange = { localUrl = it },
                    label = { Text("LOKAL TARMOQ URL (Uy Wi-Fi)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Lokal Wi-Fi rejimini ishlatish", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (useLocal) "Faol: $localUrl" else "Faol: $publicUrl",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Switch(checked = useLocal, onCheckedChange = { useLocal = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Buyurtma berilganda avtomatik yuborish", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = autoSync, onCheckedChange = { autoSync = it })
                }

                OutlinedButton(
                    onClick = { onTestServer(activeUrl) },
                    enabled = !isTestingServer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("test_server_button")
                ) {
                    if (isTestingServer) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Tekshirilmoqda...")
                    } else {
                        Text("Server ulanishini tekshirish ($activeUrl)")
                    }
                }

                serverTestResult?.let { res ->
                    Surface(
                        color = if (res.serverSuccess) StatusSuccess.copy(alpha = 0.14f) else MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (res.serverSuccess) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                                contentDescription = null,
                                tint = if (res.serverSuccess) StatusSuccess else MaterialTheme.colorScheme.error
                            )
                            Text(res.message, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        // Optional Direct Telegram Bot Forwarding
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Telegram Bot Sozlamalari (ixtiyoriy)", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Debian serveringiz o'zi Telegramga yuborishi yoki bu yerga Bot Token va Chat ID kiritishingiz mumkin.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = botToken,
                    onValueChange = { botToken = it },
                    label = { Text("Telegram Bot Token") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = defaultChatId,
                    onValueChange = { defaultChatId = it },
                    label = { Text("Umumiy Admin Chat ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = samarqandChatId,
                    onValueChange = { samarqandChatId = it },
                    label = { Text("Samarqand Chat ID (alohida guruh)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = sirdaryoChatId,
                    onValueChange = { sirdaryoChatId = it },
                    label = { Text("Sirdaryo Chat ID (alohida guruh)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Button(
            onClick = {
                val regionChats = settings.telegramRegionChatIds.toMutableMap()
                if (samarqandChatId.isNotBlank()) regionChats["samarqand"] = samarqandChatId.trim()
                if (sirdaryoChatId.isNotBlank()) regionChats["sirdaryo"] = sirdaryoChatId.trim()
                onSaveSettings(
                    settings.copy(
                        serverBaseUrl = publicUrl.trim(),
                        localServerUrl = localUrl.trim(),
                        useLocalServer = useLocal,
                        autoSyncToServer = autoSync,
                        telegramBotToken = botToken.trim(),
                        telegramDefaultChatId = defaultChatId.trim(),
                        telegramRegionChatIds = regionChats
                    )
                )
            },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_server_settings_button")
        ) {
            Icon(Icons.Filled.Save, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Sozlamalarni saqlash")
        }

        // Server Endpoint Reference Card
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Debian Server API Yo'nalishlari", style = MaterialTheme.typography.titleSmall)
                HorizontalDivider()
                Text(
                    text = "GET  /api/health  — Ulanishni tekshirish\n" +
                        "POST /api/orders  — Yangi buyurtma + telegramText JSON\n" +
                        "POST /api/trips   — 1 ta reys manifesti + mijozlar ro'yxati",
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}
