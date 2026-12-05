package com.example.uranaiapp

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import kotlinx.coroutines.launch
import java.time.YearMonth

// --- 占星術風カラーパレット ---
private val NightSkyTop = Color(0xFF070B19)
private val NightSkyMid = Color(0xFF10193B)
private val NightSkyBottom = Color(0xFF1B2963)
private val NebulaGlow = Color(0xFF334DA8).copy(alpha = 0.35f)
private val CardNavy = Color(0xFF16204A)
private val CardBorder = Color(0xFF384B94)
private val StarGold = Color(0xFFF5C542)
private val StarWhite = Color(0xFFEAEFFF)
private val MutedLavender = Color(0xFFA3B1E0)

private val AstroDarkColorScheme = darkColorScheme(
    primary = StarGold,
    onPrimary = NightSkyTop,
    surface = CardNavy,
    onSurface = StarWhite,
    background = NightSkyTop,
    onBackground = StarWhite,
    error = Color(0xFFFF6B8B)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        // local.properties から読み込んだAPIキーを使用
        val apiKey = BuildConfig.APIVERVE_API_KEY

        setContent {
            MaterialTheme(colorScheme = AstroDarkColorScheme) {
                FortuneApp(apiKey = apiKey)
            }
        }
    }
}

@Composable
fun FortuneApp(apiKey: String) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("user_prefs", Context.MODE_PRIVATE) }
    var savedSign by remember { mutableStateOf(prefs.getString("zodiac_sign", null)) }

    // 縦グラデーション + 上部からの放射状グラデーションで夜空の奥行きを表現
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(NightSkyTop, NightSkyMid, NightSkyBottom)
                )
            )
            .background(
                brush = Brush.radialGradient(
                    colors = listOf(NebulaGlow, Color.Transparent),
                    center = Offset(500f, 300f),
                    radius = 900f
                )
            )
    ) {
        if (savedSign == null) {
            RegistrationScreen(
                onRegistered = { sign ->
                    prefs.edit().putString("zodiac_sign", sign).apply()
                    savedSign = sign
                }
            )
        } else {
            DashboardScreen(
                sign = savedSign!!,
                apiKey = apiKey,
                onResetProfile = {
                    prefs.edit().remove("zodiac_sign").apply()
                    savedSign = null
                }
            )
        }
    }
}

// --- 画面1: 生年月日登録画面（範囲制限付きドロップダウン） ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegistrationScreen(onRegistered: (String) -> Unit) {
    var selectedMonth by remember { mutableIntStateOf(4) }
    var selectedDay by remember { mutableIntStateOf(1) }

    // 選択された月に応じて最大日数を制限（2月は29日まで許容）
    val maxDaysInMonth = remember(selectedMonth) {
        val referenceYear = if (selectedMonth == 2) 2024 else 2025
        YearMonth.of(referenceYear, selectedMonth).lengthOfMonth()
    }
    LaunchedEffect(maxDaysInMonth) {
        if (selectedDay > maxDaysInMonth) {
            selectedDay = maxDaysInMonth
        }
    }

    val previewSign = remember(selectedMonth, selectedDay) {
        ZodiacConverter.fromMonthDay(selectedMonth, selectedDay)
    }

    var monthExpanded by remember { mutableStateOf(false) }
    var dayExpanded by remember { mutableStateOf(false) }

    Scaffold(containerColor = Color.Transparent) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "✦ ASTROLOGY TRACKER ✦",
                style = MaterialTheme.typography.labelLarge,
                color = StarGold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "星座プロフィール登録",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = StarWhite
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "誕生日を選択してください",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedLavender
            )
            Spacer(Modifier.height(28.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 月選択ドロップダウン (1〜12)
                ExposedDropdownMenuBox(
                    expanded = monthExpanded,
                    onExpandedChange = { monthExpanded = !monthExpanded },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = "${selectedMonth}月",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("月") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = monthExpanded) },
                        modifier = Modifier.menuAnchor(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = StarGold,
                            unfocusedBorderColor = CardBorder
                        )
                    )
                    ExposedDropdownMenu(
                        expanded = monthExpanded,
                        onDismissRequest = { monthExpanded = false }
                    ) {
                        (1..12).forEach { m ->
                            DropdownMenuItem(
                                text = { Text("${m}月") },
                                onClick = {
                                    selectedMonth = m
                                    monthExpanded = false
                                }
                            )
                        }
                    }
                }

                // 日選択ドロップダウン (1〜maxDaysInMonth)
                ExposedDropdownMenuBox(
                    expanded = dayExpanded,
                    onExpandedChange = { dayExpanded = !dayExpanded },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = "${selectedDay}日",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("日") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dayExpanded) },
                        modifier = Modifier.menuAnchor(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = StarGold,
                            unfocusedBorderColor = CardBorder
                        )
                    )
                    ExposedDropdownMenu(
                        expanded = dayExpanded,
                        onDismissRequest = { dayExpanded = false }
                    ) {
                        (1..maxDaysInMonth).forEach { d ->
                            DropdownMenuItem(
                                text = { Text("${d}日") },
                                onClick = {
                                    selectedDay = d
                                    dayExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = "判定星座: ${previewSign.uppercase()}",
                style = MaterialTheme.typography.titleMedium,
                color = StarGold,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(28.dp))

            Button(
                onClick = { onRegistered(previewSign) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("星図を開く", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// --- 画面2: 管理・グラフ閲覧画面 ---
@Composable
fun DashboardScreen(
    sign: String,
    apiKey: String,
    onResetProfile: () -> Unit
) {
    val context = LocalContext.current
    val repository = remember { FortuneRepository(context, apiKey) }
    val scope = rememberCoroutineScope()

    var records by remember { mutableStateOf(repository.loadHistory()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val latestRecord = records.lastOrNull()

    Scaffold(containerColor = Color.Transparent) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "✦ DAILY HOROSCOPE",
                        style = MaterialTheme.typography.labelSmall,
                        color = StarGold
                    )
                    Text(
                        text = "運勢トラッカー (${sign.uppercase()})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = StarWhite
                    )
                }
                OutlinedButton(
                    onClick = onResetProfile,
                    border = BorderStroke(1.dp, CardBorder),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("誕生日変更", color = MutedLavender, style = MaterialTheme.typography.labelMedium)
                }
            }

            // 今日の運勢取得ボタン
            Button(
                onClick = {
                    if (apiKey.isBlank()) {
                        errorText = "local.properties に APIVERVE_API_KEY が設定されていません"
                        return@Button
                    }
                    scope.launch {
                        isLoading = true
                        errorText = null
                        repository.drawAndSaveToday(sign)
                            .onSuccess {
                                records = repository.loadHistory()
                            }
                            .onFailure { e ->
                                errorText = e.message ?: "取得に失敗しました"
                            }
                        isLoading = false
                    }
                },
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = if (isLoading) "星の啓示を受信中..." else "今日の運勢を引く",
                    fontWeight = FontWeight.Bold
                )
            }

            errorText?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            // 最新スコアカード
            latestRecord?.let { rec ->
                val jpSign = remember(rec.sign) { ZodiacConverter.toJapaneseName(rec.sign) }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CardNavy.copy(alpha = 0.85f)),
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "記録日: ${rec.date}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedLavender
                        )
                        Spacer(Modifier.height(10.dp))

                        // リード文（小さめ・控えめな色）
                        Text(
                            text = "${jpSign}のあなたの今日の運勢は",
                            style = MaterialTheme.typography.bodyMedium,
                            color = StarWhite.copy(alpha = 0.85f)
                        )
                        Spacer(Modifier.height(6.dp))

                        // スコア数値（大きく強調してジャンプ率を確保）
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "${rec.score}",
                                fontSize = androidx.compose.ui.unit.TextUnit(56f, androidx.compose.ui.unit.TextUnitType.Sp),
                                lineHeight = androidx.compose.ui.unit.TextUnit(60f, androidx.compose.ui.unit.TextUnitType.Sp),
                                fontWeight = FontWeight.ExtraBold,
                                color = StarGold
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "点",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = StarWhite,
                                modifier = Modifier.padding(bottom = 10.dp)
                            )
                        }
                    }
                }
            }
            // 推移グラフカード（テスト用ボタン付き）
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CardNavy.copy(alpha = 0.85f)),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "運勢スコア推移 (0〜100)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = StarWhite
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(
                                onClick = {
                                    repository.seedDummyData(sign)
                                    records = repository.loadHistory()
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text("テスト投入", style = MaterialTheme.typography.labelSmall, color = StarGold)
                            }
                            TextButton(
                                onClick = {
                                    repository.clearHistory()
                                    records = repository.loadHistory()
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text("クリア", style = MaterialTheme.typography.labelSmall, color = MutedLavender)
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    if (records.isEmpty()) {
                        Text(
                            text = "まだ記録がありません（「テスト投入」でグラフ動作を確認できます）",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedLavender
                        )
                    } else {
                        ScoreLineChart(
                            records = records.takeLast(14),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                        )
                    }
                }
            }
        }
    }
}

// --- Compose Canvas による折れ線グラフ ---
@Composable
fun ScoreLineChart(
    records: List<FortuneRecord>,
    modifier: Modifier = Modifier
) {
    val lineColor = StarGold
    val haloColor = StarGold.copy(alpha = 0.25f)
    val gridColor = CardBorder.copy(alpha = 0.7f)

    Canvas(modifier = modifier.padding(12.dp)) {
        val width = size.width
        val height = size.height

        // 基準線 (100, 50, 0)
        listOf(0f, 0.5f, 1f).forEach { ratio ->
            val y = height * ratio
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(width, y),
                strokeWidth = 2f
            )
        }

        if (records.size == 1) {
            val center = Offset(width / 2f, height * (1f - records[0].score / 100f))
            drawCircle(color = haloColor, radius = 20f, center = center)
            drawCircle(color = lineColor, radius = 9f, center = center)
            return@Canvas
        }

        val stepX = width / (records.size - 1).coerceAtLeast(1)
        val path = Path()
        val points = mutableListOf<Offset>()

        records.forEachIndexed { index, record ->
            val x = stepX * index
            val y = height * (1f - record.score / 100f)
            val pt = Offset(x, y)
            points.add(pt)
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }

        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 5f, cap = StrokeCap.Round)
        )

        points.forEach { pt ->
            drawCircle(color = haloColor, radius = 16f, center = pt)
            drawCircle(color = lineColor, radius = 7f, center = pt)
        }
    }
}