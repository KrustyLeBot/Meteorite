package app.meteorite

import app.meteorite.data.Day
import app.meteorite.data.Hour
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class ShownCodeTest {
    private fun hour(code: Int, rain: Double, snow: Double = 0.0, h: Int = 10) =
        Hour(LocalDateTime.of(2026, 11, 30, h, 0), 5, 3, code, rain, snow, 10, true)

    private fun day(code: Int, hours: List<Hour>, rain: Double = 0.0) =
        Day(LocalDate.of(2026, 11, 30), code, 8, 2, rain, 0, 0.0, 10, LocalTime.of(8, 0), LocalTime.of(17, 0), hours)

    @Test
    fun drizzleUnderTheLightRainLevelIsOvercast() {
        val h = hour(51, 0.05)
        assertEquals(Rain.NONE, hourRain(h.rainMm))
        assertEquals(3, h.shownCode())
    }

    @Test
    fun rainThatShowsInTheTextKeepsItsIcon() {
        assertEquals(61, hour(61, 0.4).shownCode())
        assertEquals(71, hour(71, 0.0, snow = 0.3).shownCode())
    }

    @Test
    fun dryCodesAndStormsAreLeftAlone() {
        assertEquals(2, hour(2, 0.0).shownCode())
        assertEquals(95, hour(95, 0.0).shownCode())
    }

    @Test
    fun aDayFollowsItsHoursLikeItsText() {
        assertEquals(3, day(53, listOf(hour(53, 0.05, h = 9), hour(3, 0.0, h = 10))).shownCode())
        assertEquals(53, day(53, listOf(hour(53, 0.2, h = 9))).shownCode())
        // Without hours (beyond the hourly range), the day's total decides, as for its text.
        assertEquals(3, day(61, emptyList(), rain = 0.3).shownCode())
        assertEquals(61, day(61, emptyList(), rain = 1.2).shownCode())
    }
}
