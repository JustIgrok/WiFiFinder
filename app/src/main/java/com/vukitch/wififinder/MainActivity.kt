package com.vukitch.wififinder

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.wifi.WifiManager
import android.net.wifi.WifiNetworkSuggestion
import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

private val Bg = Color(0xFF0B1114)
private val Surface = Color(0xFF141F23)
private val Surface2 = Color(0xFF1B2A2F)
private val Mint = Color(0xFF65E6C1)
private val Muted = Color(0xFF91A5A7)
private val White = Color(0xFFEAF4F2)

private data class WifiNetwork(
    val ssid: String,
    val bssid: String,
    val rssi: Int,
    val frequency: Int,
    val security: String
) {
    val signalPercent: Int get() = ((rssi + 100) * 2).coerceIn(0, 100)
    val band: String get() = when {
        frequency in 2400..2500 -> "2.4 GHz"
        frequency in 4900..5900 -> "5 GHz"
        frequency in 5925..7125 -> "6 GHz"
        else -> "$frequency MHz"
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { WifiFinderApp() }
    }
}

@Composable
private fun WifiFinderApp() {
    val context = LocalContext.current
    val wifiManager = remember {
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
    }
    var language by remember { mutableStateOf("RU") }
    var tab by remember { mutableIntStateOf(0) }
    var networks by remember { mutableStateOf<List<WifiNetwork>>(emptyList()) }
    var scanMessage by remember { mutableStateOf<String?>(null) }
    var scanning by remember { mutableStateOf(false) }
    var scanCompleted by remember { mutableStateOf(false) }
    var selectedNetwork by remember { mutableStateOf<WifiNetwork?>(null) }
    var passwordInput by remember { mutableStateOf("") }
    var showConnectDialog by remember { mutableStateOf(false) }
    var connectionMessage by remember { mutableStateOf<String?>(null) }
    val ru = language == "RU"

    val addNetworkLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        connectionMessage = if (result.resultCode == Activity.RESULT_OK) {
            if (ru) "Сеть добавлена в сохранённые. Дальше Android сам управляет подключением; проверь значок Wi-Fi." else "Network saved. Android now manages the connection; check the Wi-Fi status."
        } else {
            if (ru) "Добавление сети отменено. Подключение не выполнено." else "Adding the network was cancelled. No connection was made."
        }
    }

    fun submitConnection(network: WifiNetwork, password: String) {
        val normalizedSecurity = network.security.uppercase(Locale.ROOT)
        if ((normalizedSecurity == "WPA2" || normalizedSecurity == "WPA3") && password.length !in 8..63) {
            connectionMessage = if (ru) "Пароль WPA должен содержать от 8 до 63 символов." else "A WPA password must contain 8 to 63 characters."
            return
        }
        val builder = WifiNetworkSuggestion.Builder().setSsid(network.ssid)
        when (normalizedSecurity) {
            "OPEN" -> Unit
            "WPA2" -> builder.setWpa2Passphrase(password)
            "WPA3" -> builder.setWpa3Passphrase(password)
            else -> {
                connectionMessage = if (ru) "Этот тип защиты (" + normalizedSecurity + ") пока не поддерживается для добавления." else "This security type (" + normalizedSecurity + ") is not supported yet."
                return
            }
        }
        val suggestion = runCatching { builder.build() }.getOrElse {
            connectionMessage = if (ru) "Не удалось подготовить параметры сети: проверь пароль." else "Could not prepare the network configuration. Check the password."
            return
        }
        showConnectDialog = false
        passwordInput = ""
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val intent = Intent(Settings.ACTION_WIFI_ADD_NETWORKS).apply {
                putParcelableArrayListExtra(Settings.EXTRA_WIFI_NETWORK_LIST, arrayListOf(suggestion))
            }
            runCatching { addNetworkLauncher.launch(intent) }.onFailure {
                connectionMessage = if (ru) "Не удалось открыть системное окно добавления Wi-Fi." else "Could not open Android's Wi-Fi add-network screen."
            }
        } else {
            val status = runCatching { wifiManager.addNetworkSuggestions(listOf(suggestion)) }
                .getOrElse { WifiManager.STATUS_NETWORK_SUGGESTIONS_ERROR_INTERNAL }
            connectionMessage = when (status) {
                WifiManager.STATUS_NETWORK_SUGGESTIONS_SUCCESS ->
                    if (ru) "Запрос передан Android. Система сама решит, когда подключиться; это не мгновенная гарантия подключения." else "Suggestion submitted to Android. The system decides when to connect; this does not guarantee an immediate connection."
                WifiManager.STATUS_NETWORK_SUGGESTIONS_ERROR_APP_DISALLOWED ->
                    if (ru) "Android не разрешил WiFi Finder управлять предложениями сетей. Проверь специальный доступ Wi-Fi Control." else "Android denied Wi-Fi suggestions for WiFi Finder. Check special Wi-Fi Control access."
                else ->
                    if (ru) "Android отклонил сеть (код " + status + ")." else "Android rejected the network (code " + status + ")."
            }
        }
    }

    fun readResults() {
        val results = runCatching { wifiManager.scanResults }.getOrDefault(emptyList())
        networks = results
            .filter { it.SSID.isNotBlank() && it.SSID != "<unknown ssid>" }
            .distinctBy { it.BSSID }
            .sortedByDescending { it.level }
            .map {
                val caps = it.capabilities.uppercase(Locale.ROOT)
                val security = when {
                    "SAE" in caps || "WPA3" in caps -> "WPA3"
                    "WPA2" in caps -> "WPA2"
                    "WPA" in caps -> "WPA"
                    "WEP" in caps -> "WEP"
                    else -> if (caps.isBlank() || "ESS" in caps) "Open" else caps
                }
                WifiNetwork(it.SSID, it.BSSID ?: "", it.level, it.frequency, security)
            }
        scanCompleted = true
    }

    fun scanNow() {
        if (context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            scanMessage = if (ru) "Нужно разрешение на геолокацию: Android использует его для показа результатов Wi-Fi-сканирования." else "Location permission is required by Android to show Wi-Fi scan results."
            return
        }
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as android.location.LocationManager
        if (!locationManager.isLocationEnabled) {
            scanMessage = if (ru) "Включи геолокацию в настройках Android и повтори сканирование." else "Turn on Android Location services and scan again."
            return
        }
        scanning = true
        scanMessage = if (ru) "Запрашиваем сканирование…" else "Requesting a scan…"
        val accepted = runCatching { wifiManager.startScan() }.getOrDefault(false)
        if (!accepted) {
            scanning = false
            readResults()
            scanMessage = if (ru) "Android ограничил новый запрос сканирования. Показаны доступные системные результаты; попробуй позже." else "Android throttled the scan request. Showing available system results; try again later."
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) scanNow()
        else scanMessage = if (ru) "Без разрешения Android не отдаёт приложению список найденных сетей." else "Android does not provide nearby scan results without this permission."
    }

    DisposableEffect(context, wifiManager) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val updated = intent?.getBooleanExtra(WifiManager.EXTRA_RESULTS_UPDATED, false) ?: false
                readResults()
                scanning = false
                scanMessage = when {
                    updated -> if (ru) "Сканирование завершено." else "Scan complete."
                    else -> if (ru) "Новые результаты недоступны; показан последний системный список." else "Fresh results are unavailable; showing the last system list."
                }
            }
        }
        val filter = IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION)
        if (Build.VERSION.SDK_INT >= 33) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            context.registerReceiver(receiver, filter)
        }
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = Mint, onPrimary = Bg, background = Bg, surface = Surface, onSurface = White, secondary = Mint)) {
        Scaffold(
            containerColor = Bg,
            bottomBar = {
                NavigationBar(containerColor = Surface, contentColor = White) {
                    val labels = if (ru) listOf("Сети", "Пароли", "Места", "Тест") else listOf("Nearby", "Vault", "Places", "Test")
                    val symbols = listOf("⌁", "▣", "⌖", "↗")
                    labels.forEachIndexed { index, label ->
                        NavigationBarItem(
                            selected = tab == index,
                            onClick = { tab = index },
                            icon = { Text(symbols[index], fontSize = 21.sp) },
                            label = { Text(label, fontSize = 11.sp) },
                            colors = NavigationBarItemDefaults.colors(selectedIconColor = Mint, selectedTextColor = Mint, indicatorColor = Surface2, unselectedIconColor = Muted, unselectedTextColor = Muted)
                        )
                    }
                }
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).background(Bg),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("WIFI FINDER", color = Mint, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                            Text(
                                when (tab) {
                                    0 -> if (ru) "Рядом с тобой" else "Around you"
                                    1 -> if (ru) "Хранилище паролей" else "Password vault"
                                    2 -> if (ru) "Публичные точки" else "Public hotspots"
                                    else -> if (ru) "Диагностика сети" else "Network diagnostics"
                                },
                                color = White, fontSize = 25.sp, fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(color = Surface2, shape = RoundedCornerShape(14.dp)) {
                            Row(Modifier.padding(4.dp)) {
                                listOf("RU", "EN").forEach { lang ->
                                    TextButton(onClick = { language = lang }, colors = ButtonDefaults.textButtonColors(contentColor = if (language == lang) Mint else Muted), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                                        Text(lang, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
                when (tab) {
                    0 -> {
                        item { StatusCard(ru, networks.size) }
                        item {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Text(if (ru) "Обнаруженные сети" else "Discovered networks", color = White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                TextButton(
                                    onClick = {
                                        if (context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) scanNow()
                                        else permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                                    },
                                    enabled = !scanning
                                ) { Text(if (scanning) (if (ru) "Сканируем…" else "Scanning…") else (if (ru) "Сканировать" else "Scan"), color = Mint) }
                            }
                        }
                        if (scanMessage != null) item { Hint(scanMessage!!) }
                        if (connectionMessage != null) item { Hint(connectionMessage!!) }
                        if (networks.isEmpty()) {
                            item {
                                FeatureCard("⌁", if (ru) "Пока нет результатов" else "No results yet",
                                    if (ru) "Нажми «Сканировать». Android может попросить разрешение на геолокацию и включение системной геолокации." else "Tap Scan. Android may ask for location permission and for Location services to be enabled.",
                                    if (ru) "Показываются только реальные сети поблизости" else "Only real nearby networks are shown")
                            }
                        } else {
                            items(networks, key = { it.bssid.ifBlank { it.ssid } }) { network ->
                                WifiNetworkCard(network, ru) {
                                    selectedNetwork = network
                                    passwordInput = ""
                                    showConnectDialog = true
                                }
                            }
                        }
                        item { Hint(if (ru) "Android ограничивает частоту сканирования. Поэтому иногда система возвращает кэшированные результаты — это нормально." else "Android rate-limits Wi-Fi scans, so cached results may sometimes be returned.") }
                    }
                    1 -> {
                        item { FeatureCard("▣", if (ru) "Твои сети — под защитой" else "Your networks, protected", if (ru) "Локальное хранилище для собственных паролей Wi-Fi. Данные будут шифроваться на устройстве." else "A local vault for your own Wi-Fi passwords. Data will be encrypted on-device.", if (ru) "Добавление и QR-импорт — следующий этап" else "Manual add and QR import are next") }
                        item { Hint(if (ru) "Приложение не извлекает системные сохранённые пароли и не пытается подключаться к чужим сетям." else "The app does not extract system-saved passwords or attempt to access other people's networks.") }
                    }
                    2 -> item { FeatureCard("⌖", if (ru) "Открытые точки доступа" else "Community hotspots", if (ru) "Каталог мест, где владельцы добровольно поделились данными о Wi-Fi." else "A directory of places where owners voluntarily shared Wi-Fi details.", if (ru) "Каталог подключим после подготовки источника данных" else "Directory data source comes later") }
                    else -> item { FeatureCard("↗", if (ru) "Проверка соединения" else "Connection check", if (ru) "Проверка доступности интернета, DNS и задержки без отправки личных данных." else "Check internet reachability, DNS and latency without sending personal data.", if (ru) "Диагностика — следующий этап" else "Diagnostics are next") }
                }
                item { Text("v0.3.0 • " + if (ru) "Ранняя сборка" else "Early build", color = Muted, fontSize = 11.sp, modifier = Modifier.fillMaxWidth()) }
                item {
                    if (showConnectDialog && selectedNetwork != null) {
                        val network = selectedNetwork!!
                        AlertDialog(
                            onDismissRequest = { showConnectDialog = false },
                            title = { Text((if (ru) "Подключить к " else "Connect to ") + network.ssid + "?") },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text((if (ru) "Защита: " else "Security: ") + network.security + (if (ru) ". Android покажет системное подтверждение." else ". Android will show its system confirmation."))
                                    if (network.security != "Open") {
                                        OutlinedTextField(
                                            value = passwordInput,
                                            onValueChange = { passwordInput = it },
                                            label = { Text(if (ru) "Пароль Wi-Fi" else "Wi-Fi password") },
                                            singleLine = true,
                                            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation()
                                        )
                                    } else {
                                        Text(if (ru) "Сеть открытая — пароль не требуется." else "This is an open network — no password is required.")
                                    }
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = { submitConnection(network, passwordInput) }) {
                                    Text(if (ru) "Продолжить" else "Continue", color = Mint)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showConnectDialog = false }) {
                                    Text(if (ru) "Отмена" else "Cancel", color = Muted)
                                }
                            },
                            containerColor = Surface,
                            titleContentColor = White,
                            textContentColor = Muted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusCard(ru: Boolean, networkCount: Int) {
    Surface(color = Surface, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(42.dp).background(Color(0xFF1C3B36), CircleShape), contentAlignment = Alignment.Center) {
                    Text("⌁", color = Mint, fontSize = 23.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(if (ru) "Wi-Fi Finder" else "Wi-Fi Finder", color = White, fontWeight = FontWeight.SemiBold)
                    Text(if (ru) "Реальное сканирование Wi-Fi" else "Real Wi-Fi scanning", color = Muted, fontSize = 12.sp)
                }
                Surface(color = Color(0xFF1C3B36), shape = RoundedCornerShape(50)) {
                    Text(if (ru) "$networkCount сетей" else "$networkCount networks", color = Mint, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                }
            }
            HorizontalDivider(color = Surface2)
            Text(if (ru) "Сканер использует системный Wi-Fi API Android. Результаты не подменяются демонстрационными данными." else "The scanner uses Android's Wi-Fi API. Results are never replaced with demo data.", color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
        }
    }
}

@Composable
private fun WifiNetworkCard(network: WifiNetwork, ru: Boolean, onClick: () -> Unit) {
    Surface(color = Surface, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(network.ssid, color = White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text(network.band + " • " + network.security, color = Muted, fontSize = 12.sp)
                }
                Text("${network.rssi} dBm", color = Mint, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            LinearProgressIndicator(
                progress = { network.signalPercent / 100f },
                modifier = Modifier.fillMaxWidth().height(5.dp),
                color = Mint,
                trackColor = Surface2
            )
            Text((if (ru) "BSSID: " else "BSSID: ") + network.bssid, color = Muted, fontSize = 10.sp)
            Text(if (ru) "Нажми, чтобы подключиться" else "Tap to connect", color = Mint, fontSize = 11.sp)
        }
    }
}

@Composable
private fun FeatureCard(symbol: String, title: String, description: String, action: String) {
    Surface(color = Surface, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(symbol, color = Mint, fontSize = 26.sp)
            Text(title, color = White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text(description, color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
            Surface(color = Surface2, shape = RoundedCornerShape(12.dp)) {
                Text(action, color = Mint, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp))
            }
        }
    }
}

@Composable
private fun Hint(value: String) {
    Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
        Text("ⓘ", color = Mint, fontSize = 16.sp)
        Spacer(Modifier.width(9.dp))
        Text(value, color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
    }
}
