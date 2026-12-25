package com.vukitch.wififinder

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Bg = Color(0xFF0B1114)
private val Surface = Color(0xFF141F23)
private val Surface2 = Color(0xFF1B2A2F)
private val Mint = Color(0xFF65E6C1)
private val Muted = Color(0xFF91A5A7)
private val White = Color(0xFFEAF4F2)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { WifiFinderApp() }
    }
}

@Composable
private fun WifiFinderApp() {
    var language by remember { mutableStateOf("RU") }
    var tab by remember { mutableIntStateOf(0) }
    val ru = language == "RU"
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
                        item { StatusCard(ru) }
                        item { SectionTitle(if (ru) "Обнаружение сетей" else "Network discovery") }
                        item { FeatureCard("⌁", if (ru) "Сканирование Wi-Fi" else "Wi-Fi scanning", if (ru) "Покажет SSID, уровень сигнала, частоту и тип защиты после выдачи разрешений Android." else "Shows SSID, signal strength, frequency and security after Android permissions.", if (ru) "Сканер будет активирован в следующем обновлении" else "Scanner will be enabled in the next update") }
                        item { Hint(if (ru) "Никаких фальшивых сетей: список появится только после реального сканирования устройства." else "No fake networks: results will appear only after an actual device scan.") }
                    }
                    1 -> {
                        item { FeatureCard("▣", if (ru) "Твои сети — под защитой" else "Your networks, protected", if (ru) "Локальное хранилище для собственных паролей Wi-Fi. Данные будут шифроваться на устройстве." else "A local vault for your own Wi-Fi passwords. Data will be encrypted on-device.", if (ru) "Добавление и QR-импорт готовятся" else "Manual add and QR import are in progress") }
                        item { Hint(if (ru) "Приложение не читает системные сохранённые пароли без участия владельца." else "The app does not extract system-saved passwords without the owner's action.") }
                    }
                    2 -> item { FeatureCard("⌖", if (ru) "Открытые точки доступа" else "Community hotspots", if (ru) "Каталог мест, где владельцы добровольно поделились данными о Wi-Fi." else "A directory of places where owners voluntarily shared Wi-Fi details.", if (ru) "Каталог подключим после подготовки источника данных" else "Directory data source is coming next") }
                    else -> item { FeatureCard("↗", if (ru) "Проверка соединения" else "Connection check", if (ru) "Проверка доступности интернета, DNS и задержки без отправки личных данных." else "Check internet reachability, DNS and latency without sending personal data.", if (ru) "Диагностика будет добавлена следующим этапом" else "Diagnostics will be added in the next stage") }
                }
                item { Text("v0.1.0 • " + if (ru) "Ранняя сборка" else "Early build", color = Muted, fontSize = 11.sp, modifier = Modifier.fillMaxWidth()) }
            }
        }
    }
}

@Composable
private fun StatusCard(ru: Boolean) {
    Surface(color = Surface, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(42.dp).background(Color(0xFF1C3B36), CircleShape), contentAlignment = Alignment.Center) {
                    Text("⌁", color = Mint, fontSize = 23.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(if (ru) "Wi-Fi Finder готов" else "Wi-Fi Finder is ready", color = White, fontWeight = FontWeight.SemiBold)
                    Text(if (ru) "Инструменты сети в одном месте" else "Network tools in one place", color = Muted, fontSize = 12.sp)
                }
                Surface(color = Color(0xFF1C3B36), shape = RoundedCornerShape(50)) {
                    Text("BETA", color = Mint, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                }
            }
            HorizontalDivider(color = Surface2)
            Text(if (ru) "Выбери раздел ниже — функции будут постепенно появляться в обновлениях." else "Choose a section below — features will arrive in upcoming updates.", color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
        }
    }
}

@Composable
private fun SectionTitle(value: String) {
    Text(value, color = White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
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
