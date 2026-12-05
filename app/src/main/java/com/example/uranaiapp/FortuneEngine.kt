package com.example.uranaiapp

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.text.textclassifier.TextClassifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.MonthDay

// --- データモデル ---
data class FortuneRecord(
    val date: String,      // YYYY-MM-DD
    val sign: String,      // aries, taurus, etc.
    val score: Int,        // 0 ~ 100
    val horoscope: String
)

// --- 生年月日 -> 星座変換 ---
object ZodiacConverter {
    fun fromMonthDay(month: Int, day: Int): String {
        val md = MonthDay.of(month, day)
        return when {
            !md.isBefore(MonthDay.of(3, 21)) && !md.isAfter(MonthDay.of(4, 19)) -> "aries"
            !md.isBefore(MonthDay.of(4, 20)) && !md.isAfter(MonthDay.of(5, 20)) -> "taurus"
            !md.isBefore(MonthDay.of(5, 21)) && !md.isAfter(MonthDay.of(6, 21)) -> "gemini"
            !md.isBefore(MonthDay.of(6, 22)) && !md.isAfter(MonthDay.of(7, 22)) -> "cancer"
            !md.isBefore(MonthDay.of(7, 23)) && !md.isAfter(MonthDay.of(8, 22)) -> "leo"
            !md.isBefore(MonthDay.of(8, 23)) && !md.isAfter(MonthDay.of(9, 22)) -> "virgo"
            !md.isBefore(MonthDay.of(9, 23)) && !md.isAfter(MonthDay.of(10, 23)) -> "libra"
            !md.isBefore(MonthDay.of(10, 24)) && !md.isAfter(MonthDay.of(11, 22)) -> "scorpio"
            !md.isBefore(MonthDay.of(11, 23)) && !md.isAfter(MonthDay.of(12, 21)) -> "sagittarius"
            !md.isBefore(MonthDay.of(12, 22)) || !md.isAfter(MonthDay.of(1, 19)) -> "capricorn"
            !md.isBefore(MonthDay.of(1, 20)) && !md.isAfter(MonthDay.of(2, 18)) -> "aquarius"
            else -> "pisces"
        }
    }

    fun toJapaneseName(sign: String): String = when (sign.lowercase()) {
        "aries" -> "おひつじ座"
        "taurus" -> "おうし座"
        "gemini" -> "ふたご座"
        "cancer" -> "かに座"
        "leo" -> "しし座"
        "virgo" -> "おとめ座"
        "libra" -> "てんびん座"
        "scorpio" -> "さそり座"
        "sagittarius" -> "いて座"
        "capricorn" -> "やぎ座"
        "aquarius" -> "みずがめ座"
        "pisces" -> "うお座"
        else -> sign
    }
}

// --- JSONパーサー ---
object FortuneJsonParser {
    private val statusRegex = """"status"\s*:\s*"([^"]+)"""".toRegex()
    private val horoscopeRegex = """"horoscope"\s*:\s*"((?:\\.|[^"\\])*)"""".toRegex()
    private val errorRegex = """"error"\s*:\s*"([^"]+)"""".toRegex()

    fun parseHoroscope(jsonBody: String): String {
        val status = statusRegex.find(jsonBody)?.groupValues?.get(1)
        if (status != "ok") {
            val err = errorRegex.find(jsonBody)?.groupValues?.get(1) ?: "Unknown error"
            throw IllegalStateException("API Error: $err")
        }
        val rawHoroscope = horoscopeRegex.find(jsonBody)?.groupValues?.get(1).orEmpty()
        val horoscope = rawHoroscope.replace("\\\"", "\"").replace("\\n", "\n")
        if (horoscope.isBlank()) {
            throw IllegalStateException("占い結果のテキストが空です")
        }
        return horoscope
    }
}

// --- SQLite ヘルパー ---
class FortuneDbHelper(context: Context) :
    SQLiteOpenHelper(context, "fortune.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE records (
                date TEXT PRIMARY KEY,
                sign TEXT NOT NULL,
                score INTEGER NOT NULL,
                horoscope TEXT NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}

    fun upsertRecord(record: FortuneRecord) {
        val values = ContentValues().apply {
            put("date", record.date)
            put("sign", record.sign)
            put("score", record.score)
            put("horoscope", record.horoscope)
        }
        writableDatabase.insertWithOnConflict(
            "records", null, values, SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun getAllRecords(): List<FortuneRecord> {
        val list = mutableListOf<FortuneRecord>()
        val cursor = readableDatabase.rawQuery(
            "SELECT date, sign, score, horoscope FROM records ORDER BY date ASC", null
        )
        cursor.use {
            while (it.moveToNext()) {
                list.add(
                    FortuneRecord(
                        date = it.getString(0),
                        sign = it.getString(1),
                        score = it.getInt(2),
                        horoscope = it.getString(3)
                    )
                )
            }
        }
        return list
    }
}

// --- API取得 + MediaPipe スコア算出 ---
class FortuneRepository(
    context: Context,
    private val apiKey: String
) {
    private val dbHelper = FortuneDbHelper(context)
    private val classifier: TextClassifier by lazy {
        val baseOptions = BaseOptions.builder()
            .setModelAssetPath("bert_classifier.tflite")
            .build()
        val options = TextClassifier.TextClassifierOptions.builder()
            .setBaseOptions(baseOptions)
            .build()
        TextClassifier.createFromOptions(context, options)
    }

    fun loadHistory(): List<FortuneRecord> = dbHelper.getAllRecords()

    suspend fun drawAndSaveToday(sign: String): Result<FortuneRecord> =
        withContext(Dispatchers.IO) {
            runCatching {
                val horoscopeText = fetchHoroscopeText(sign)
                val score = analyzeScore(horoscopeText)
                val record = FortuneRecord(
                    date = LocalDate.now().toString(),
                    sign = sign,
                    score = score,
                    horoscope = horoscopeText
                )
                dbHelper.upsertRecord(record)
                record
            }
        }

    private fun fetchHoroscopeText(sign: String): String {
        val url = URL("https://api.apiverve.com/v1/horoscope?sign=$sign")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            setRequestProperty("x-api-key", apiKey)
            connectTimeout = 10_000
            readTimeout = 10_000
        }
        val body = conn.inputStream.bufferedReader().use { it.readText() }
        val json = JSONObject(body)
        if (json.optString("status") != "ok") {
            throw IllegalStateException("API Error: ${json.optString("error")}")
        }
        return json.getJSONObject("data").getString("horoscope")
    }

    private fun analyzeScore(text: String): Int {
        val result = classifier.classify(text)
        val categories = result.classificationResult().classifications()
            .firstOrNull()?.categories().orEmpty()
        // bert_classifier は "positive" / "negative" カテゴリを返す
        val positiveProb = categories.firstOrNull {
            it.categoryName().equals("positive", ignoreCase = true)
        }?.score() ?: 0.5f

        return (positiveProb * 100).toInt().coerceIn(0, 100)
    }

    // --- テスト用: 過去7日分のダミーデータを生成・保存 ---
    fun seedDummyData(sign: String) {
        val sampleScores = listOf(42, 78, 35, 91, 64, 85, 58)
        val today = LocalDate.now()
        sampleScores.forEachIndexed { index, score ->
            val targetDate = today.minusDays((sampleScores.size - index).toLong())
            dbHelper.upsertRecord(
                FortuneRecord(
                    date = targetDate.toString(),
                    sign = sign,
                    score = score,
                    horoscope = "Sample horoscope entry for graph testing (Score: $score)."
                )
            )
        }
    }

    // --- テスト用: 履歴全削除 ---
    fun clearHistory() {
        dbHelper.writableDatabase.execSQL("DELETE FROM records")
    }
}