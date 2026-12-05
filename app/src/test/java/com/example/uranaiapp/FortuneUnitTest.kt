package com.example.uranaiapp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.DateTimeException

class FortuneUnitTest {

    // --- 1. 入力値・星座変換の検証 ---
    @Test
    fun zodiacConverter_validDates_returnsExpectedSign() {
        // 境界値テスト
        assertEquals("aries", ZodiacConverter.fromMonthDay(3, 21))
        assertEquals("aries", ZodiacConverter.fromMonthDay(4, 19))
        assertEquals("taurus", ZodiacConverter.fromMonthDay(4, 20))
        // 年またぎ（やぎ座）の境界テスト
        assertEquals("capricorn", ZodiacConverter.fromMonthDay(12, 22))
        assertEquals("capricorn", ZodiacConverter.fromMonthDay(1, 19))
        // うるう年（2月29日）のテスト
        assertEquals("pisces", ZodiacConverter.fromMonthDay(2, 29))
    }

    @Test
    fun zodiacConverter_invalidDates_throwsException() {
        // 存在しない月日（0月、13月、2月30日、4月31日など）で例外が出るか
        assertThrows(DateTimeException::class.java) {
            ZodiacConverter.fromMonthDay(0, 10)
        }
        assertThrows(DateTimeException::class.java) {
            ZodiacConverter.fromMonthDay(13, 1)
        }
        assertThrows(DateTimeException::class.java) {
            ZodiacConverter.fromMonthDay(2, 30)
        }
        assertThrows(DateTimeException::class.java) {
            ZodiacConverter.fromMonthDay(4, 31)
        }
    }

    @Test
    fun zodiacConverter_japaneseName_returnsCorrectLabel() {
        assertEquals("おひつじ座", ZodiacConverter.toJapaneseName("aries"))
        assertEquals("うお座", ZodiacConverter.toJapaneseName("PISCES"))
    }

    // --- 2. 占い結果JSONの有無・異常系検証 ---
    @Test
    fun jsonParser_validResponse_extractsHoroscope() {
        val sampleJson = """
            {
              "status": "ok",
              "error": null,
              "data": {
                "date": "2026-12-03",
                "sign": "aries",
                "horoscope": "Today is a great day for new beginnings."
              }
            }
        """.trimIndent()

        val result = FortuneJsonParser.parseHoroscope(sampleJson)
        assertEquals("Today is a great day for new beginnings.", result)
    }

    @Test
    fun jsonParser_emptyHoroscopeOrErrorStatus_throwsException() {
        // 占い本文が空の場合
        val emptyHoroscopeJson = """{"status": "ok", "data": {"horoscope": ""}}"""
        assertThrows(IllegalStateException::class.java) {
            FortuneJsonParser.parseHoroscope(emptyHoroscopeJson)
        }

        // API側がエラーステータスを返した場合
        val errorJson = """{"status": "error", "error": "Invalid API key"}"""
        assertThrows(IllegalStateException::class.java) {
            FortuneJsonParser.parseHoroscope(errorJson)
        }
    }
}