package com.example.uranaiapp

import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class FortuneDbTest {

    private lateinit var dbHelper: FortuneDbHelper

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        // テスト実行前に既存のDBファイルを消してクリーンな状態にする
        context.deleteDatabase("fortune.db")
        dbHelper = FortuneDbHelper(context)
    }

    @After
    fun tearDown() {
        dbHelper.close()
    }

    @Test
    fun insertAndLoadRecords_returnsSortedByDate() {
        dbHelper.upsertRecord(FortuneRecord("2026-12-03", "aries", 85, "Text 3"))
        dbHelper.upsertRecord(FortuneRecord("2026-12-01", "aries", 40, "Text 1"))
        dbHelper.upsertRecord(FortuneRecord("2026-12-02", "aries", 65, "Text 2"))

        val records = dbHelper.getAllRecords()

        assertEquals(3, records.size)
        assertEquals("2026-12-01", records[0].date)
        assertEquals(40, records[0].score)
        assertEquals("2026-12-03", records[2].date)
        assertEquals(85, records[2].score)
    }

    @Test
    fun upsertSameDate_overwritesExistingRecord() {
        dbHelper.upsertRecord(FortuneRecord("2026-12-03", "aries", 50, "First"))
        dbHelper.upsertRecord(FortuneRecord("2026-12-03", "aries", 92, "Second"))

        val records = dbHelper.getAllRecords()
        assertEquals(1, records.size)
        assertEquals(92, records[0].score)
        assertEquals("Second", records[0].horoscope)
    }

    @Test
    fun clearDatabase_removesAllRecords() {
        dbHelper.upsertRecord(FortuneRecord("2026-12-03", "aries", 70, "Sample"))
        dbHelper.writableDatabase.execSQL("DELETE FROM records")

        val records = dbHelper.getAllRecords()
        assertTrue(records.isEmpty())
    }
}