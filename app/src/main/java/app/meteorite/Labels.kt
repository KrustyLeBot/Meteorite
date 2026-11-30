package app.meteorite

import app.meteorite.data.Day
import app.meteorite.data.Forecast
import app.meteorite.data.Hour
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/** How hard it rains, in plain words instead of millimetres. */
enum class Rain(val drops: String) {
    NONE(""), LIGHT("💧"), MODERATE("💧💧"), HEAVY("💧💧💧")
}

fun dayRain(mm: Double) = when {
    mm < 0.5 -> Rain.NONE
    mm < 3 -> Rain.LIGHT
    mm < 10 -> Rain.MODERATE
    else -> Rain.HEAVY
}

fun hourRain(mm: Double) = when {
    mm < 0.1 -> Rain.NONE
    mm < 0.7 -> Rain.LIGHT
    mm < 2.5 -> Rain.MODERATE
    else -> Rain.HEAVY
}

fun rainLabel(rain: Rain) = when (rain) {
    Rain.NONE -> "Pas de pluie"
    Rain.LIGHT -> "Petite pluie"
    Rain.MODERATE -> "Pluie modérée"
    Rain.HEAVY -> "Grosse pluie"
}

/** "Pluie modérée", or "Petite pluie à grosse pluie" when the level changes. */
fun rainRangeLabel(min: Rain, max: Rain) = rangeLabel(min, max, ::rainLabel)

fun snowRangeLabel(min: Rain, max: Rain) = rangeLabel(min, max, ::snowLabel)

private fun rangeLabel(min: Rain, max: Rain, label: (Rain) -> String) =
    if (min == max) label(max) else "${label(min)} à ${label(max).replaceFirstChar { it.lowercase() }}"

/** Snow is measured in centimetres; the same levels are reused for the wording. */
fun daySnow(cm: Double) = when {
    cm < 0.5 -> Rain.NONE
    cm < 2 -> Rain.LIGHT
    cm < 8 -> Rain.MODERATE
    else -> Rain.HEAVY
}

fun hourSnow(cm: Double) = when {
    cm < 0.1 -> Rain.NONE
    cm < 0.5 -> Rain.LIGHT
    cm < 2 -> Rain.MODERATE
    else -> Rain.HEAVY
}

fun snowLabel(level: Rain) = when (level) {
    Rain.NONE -> "Pas de neige"
    Rain.LIGHT -> "Un peu de neige"
    Rain.MODERATE -> "Neige"
    Rain.HEAVY -> "Forte neige"
}

/** "2,5 cm" below 10 cm, whole centimetres above. */
fun formatCm(cm: Double) =
    if (cm < 10) String.format(Locale.FRENCH, "%.1f cm", cm) else "${cm.roundToInt()} cm"

fun windLabel(kmh: Int) = when {
    kmh < 20 -> "Vent faible"
    kmh < 40 -> "Vent modéré"
    kmh < 60 -> "Vent fort"
    else -> "Vent très fort"
}

/** Drizzle, rain, freezing rain, snow and showers: the codes whose icon shows something falling. */
private fun falls(code: Int) = code in 51..67 || code in 71..77 || code in 80..86

/**
 * The weather code to draw, agreeing with the rain and snow text. The model's code may say drizzle
 * for an hour whose amount stays under the "Petite pluie" level, and a day's code is its worst hour,
 * so an icon with drops sat next to "Pas de pluie": a precipitation code with nothing to show is drawn
 * as overcast instead.
 */
fun shownCode(code: Int, wet: Boolean) = if (!wet && falls(code)) 3 else code

fun Hour.isWet() = hourRain(rainMm) != Rain.NONE || hourSnow(snowCm) != Rain.NONE

/** Same rule as the day's rain text: its hours when there are any, else the day's totals. */
fun Day.isWet() = if (hours.isNotEmpty()) hours.any { it.isWet() }
else dayRain(rainMm) != Rain.NONE || daySnow(snowCm) != Rain.NONE

fun Hour.shownCode() = shownCode(code, isWet())

fun Day.shownCode() = shownCode(code, isWet())

/** The current code, checked against the hour it falls in (left as is when that hour is unknown). */
fun Forecast.currentCode(): Int {
    val hour = current.time.truncatedTo(java.time.temporal.ChronoUnit.HOURS)
    val wet = days.firstOrNull()?.hours?.firstOrNull { it.time == hour }?.isWet() ?: return current.code
    return shownCode(current.code, wet)
}

fun weatherEmoji(code: Int, isDay: Boolean = true) = when (code) {
    0 -> if (isDay) "☀️" else "🌙"
    1 -> if (isDay) "🌤️" else "🌙"
    2 -> "⛅"
    3 -> "☁️"
    45, 48 -> "🌫️"
    51, 53, 55, 80 -> "🌦️"
    56, 57, 61, 63, 65, 66, 67, 81, 82 -> "🌧️"
    71, 73, 75, 77, 85, 86 -> "❄️"
    95, 96, 99 -> "⛈️"
    else -> "☁️"
}

fun weatherLabel(code: Int) = when (code) {
    0 -> "Ciel dégagé"
    1 -> "Plutôt dégagé"
    2 -> "Partiellement nuageux"
    3 -> "Couvert"
    45, 48 -> "Brouillard"
    51, 53, 55 -> "Bruine"
    56, 57 -> "Bruine verglaçante"
    61, 63, 65 -> "Pluie"
    66, 67 -> "Pluie verglaçante"
    71, 73, 75, 77 -> "Neige"
    80, 81, 82 -> "Averses"
    85, 86 -> "Averses de neige"
    95 -> "Orage"
    96, 99 -> "Orage et grêle"
    else -> "Nuageux"
}

private val fullDate = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRENCH)
private val shortDate = DateTimeFormatter.ofPattern("d MMMM", Locale.FRENCH)
private val weekday = DateTimeFormatter.ofPattern("EEEE", Locale.FRENCH)

private fun String.capitalized() = replaceFirstChar { it.uppercase() }

fun dayTitle(date: LocalDate, today: LocalDate) = when (date) {
    today -> "Aujourd'hui"
    else -> date.format(weekday).capitalized()
}

fun daySubtitle(date: LocalDate) = date.format(shortDate)

fun fullDayTitle(date: LocalDate) = date.format(fullDate).capitalized()

/** Rain and snow wording for the hours left today, or a calm sentence when nothing is expected. */
fun restOfDaySentence(hours: List<Hour>, now: LocalDateTime): String {
    val rainHours = hours.filter { hourRain(it.rainMm) != Rain.NONE }
    val snowHours = hours.filter { hourSnow(it.snowCm) != Rain.NONE }
    val parts = listOfNotNull(
        span(rainHours, now) { h -> hourRain(h.rainMm) }
            ?.let { "${it.max.drops} ${rainRangeLabel(it.min, it.max)} ${it.text}" },
        span(snowHours, now) { h -> hourSnow(h.snowCm) }
            ?.let { "❄️ ${snowRangeLabel(it.min, it.max)} ${it.text}" },
    )
    return if (parts.isEmpty()) "Pas de pluie d'ici ce soir" else parts.joinToString("\n")
}

private class Span(val min: Rain, val max: Rain, val text: String)

/** Lowest and highest level and the time span ("de 15 h à 18 h") of [wet] hours, null when none. */
private fun span(wet: List<Hour>, now: LocalDateTime, level: (Hour) -> Rain): Span? {
    if (wet.isEmpty()) return null
    val levels = wet.map(level)
    val first = wet.first().time.hour
    val end = wet.last().time.hour + 1
    val endText = if (end == 24) "minuit" else "$end h"
    val text = when {
        first == now.hour -> "jusqu'à $endText"
        first + 1 == end -> "vers $first h"
        else -> "de $first h à $endText"
    }
    return Span(levels.min(), levels.max(), text)
}

private val clockTime = DateTimeFormatter.ofPattern("H:mm", Locale.FRENCH)

/** "Mis à jour à 14:32", with the date when it was not today. */
fun updatedText(savedAt: Long): String {
    val time = Instant.ofEpochMilli(savedAt).atZone(ZoneId.systemDefault())
    val at = time.format(clockTime)
    return if (time.toLocalDate() == LocalDate.now()) "Mis à jour à $at"
    else "Mis à jour le ${time.format(shortDate)} à $at"
}
