package app.meteorite

import app.meteorite.data.Day
import app.meteorite.data.Hour
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class LevelsTest {
    private fun hour(code: Int, rain: Double, snow: Double = 0.0, h: Int = 10) =
        Hour(LocalDateTime.of(2026, 11, 30, h, 0), 5, 3, code, rain, snow, 10, true)

    private fun day(code: Int, hours: List<Hour>, rain: Double = 0.0, snow: Double = 0.0) =
        Day(LocalDate.of(2026, 11, 30), code, 8, 2, rain, 0, snow, 10, LocalTime.of(8, 0), LocalTime.of(17, 0), hours)

    @Test
    fun anyAmountIsRain() {
        assertEquals(Rain.LIGHT, hour(3, 0.05).rainLevel())
        assertEquals(Rain.NONE, hour(3, 0.0).rainLevel())
    }

    @Test
    fun aRainIconIsNeverPairedWithNoRain() {
        assertEquals(Rain.LIGHT, hour(51, 0.0).rainLevel())
        assertEquals(Rain.LIGHT, hour(95, 0.0).rainLevel())
        assertEquals(Rain.HEAVY, hour(63, 3.0).rainLevel())
    }

    @Test
    fun snowFollowsItsIconAndAmount() {
        assertEquals(Rain.LIGHT, hour(71, 0.0).snowLevel())
        assertEquals(Rain.MODERATE, hour(3, 0.0, snow = 1.0).snowLevel())
        assertEquals("", snowAmount(0.0))
        assertEquals(" · 2,5 cm", snowAmount(2.5))
    }

    @Test
    fun aDayBeyondTheHourlyRangeUsesItsTotalsAndCode() {
        assertEquals(Rain.LIGHT, day(3, emptyList(), rain = 0.2).rainLevel())
        assertEquals(Rain.LIGHT, day(61, emptyList()).rainLevel())
        assertEquals(Rain.NONE, day(3, emptyList()).rainLevel())
        assertEquals(Rain.LIGHT, day(3, listOf(hour(73, 0.0))).snowLevel())
    }
}
