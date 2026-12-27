package dev.home.samsungtv

import kotlin.random.Random
import java.time.format.DateTimeFormatter
import java.util.Locale

val DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("M월 d일 EEEE", Locale.KOREAN)
val TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm")

// Pure logic only: no Android imports, so the JVM tests can run it.

class Slot(val from: Int, val lines: List<String>)

class Greetings(
    val name: String,
    private val slots: List<Slot>,
    private val weekendHours: IntRange,
    private val weekend: List<String>,
) {
    fun slotStart(hour: Int) = slots.last { it.from <= hour }.from

    fun pick(hour: Int, isWeekend: Boolean, previous: String?, random: Random = Random): String {
        val lines = slots.last { it.from <= hour }.lines +
            if (isWeekend && hour in weekendHours) weekend else emptyList()
        return lines.filter { it != previous }.ifEmpty { lines }.random(random)
    }
}

enum class Light { MORNING, DAY, EVENING, NIGHT }

fun lightFor(hour: Int) = when (hour) {
    in 6..10 -> Light.MORNING
    in 11..17 -> Light.DAY
    in 18..20 -> Light.EVENING
    else -> Light.NIGHT
}

enum class Sky(val text: String) {
    CLEAR("맑음"), PARTLY("구름 조금"), CLOUDY("흐림"), FOG("안개"),
    DRIZZLE("이슬비"), RAIN("비"), SNOW("눈"), THUNDER("천둥번개")
}

/** WMO weather codes, as Open-Meteo returns them. */
fun skyOf(code: Int) = when (code) {
    0, 1 -> Sky.CLEAR
    2 -> Sky.PARTLY
    45, 48 -> Sky.FOG
    in 51..57 -> Sky.DRIZZLE
    in 61..67, in 80..82 -> Sky.RAIN
    in 71..77, 85, 86 -> Sky.SNOW
    in 95..99 -> Sky.THUNDER
    else -> Sky.CLOUDY
}

/**
 * The picture of the screen saver at this [minute] of the day, for sunrise [rise] and sunset [set] in minutes.
 * Grey weather has its own pictures; the ones for the dark end in n.
 */
fun sceneFor(minute: Int, rise: Int, set: Int, sky: Sky?): String {
    val dark = if (minute in rise - 20..set + 20) "" else "n"
    return when (sky) {
        Sky.CLOUDY, Sky.FOG -> "cloud$dark"
        Sky.DRIZZLE, Sky.RAIN, Sky.THUNDER -> "rain$dark"
        Sky.SNOW -> "snow$dark"
        else -> when (minute) {
            in rise - 40..rise + 60 -> "dawn"
            in rise + 61..set - 61 -> "day"
            in set - 60..set + 40 -> "dusk"
            else -> "night"
        }
    }
}

/** 0 at new moon, .5 at full moon. Counted from the new moon of 2000-01-06 18:14 UTC; good to about half a day. */
fun moonAge(millis: Long) = ((millis - 947_182_440_000L) / 86_400_000.0 / 29.530588853).mod(1.0)

/** Known apps first, in the order of [known]; the others follow by name. */
fun <T> appOrder(known: List<String>, id: (T) -> String, name: (T) -> String): Comparator<T> =
    compareBy<T> { known.indexOf(id(it)).let { n -> if (n < 0) known.size else n } }.thenBy { name(it).lowercase() }

/** Follows the copy protection level of the HDMI link, as MediaDrm reports it: 0 unknown, 1 none, Int.MAX_VALUE no link. */
class TvPower {
    private var dark = OFF // off until the first protected link, so that a TV without protection never counts as switched off

    /** true: the TV went off. false: it came on. null: no change. */
    fun read(level: Int): Boolean? = when (level) {
        0 -> null
        1, Int.MAX_VALUE -> if (dark < OFF && ++dark == OFF) true else null
        else -> (if (dark >= OFF) false else null).also { dark = 0 }
    }

    private companion object {
        const val OFF = 3 // readings in a row: the link also drops for a moment when the picture mode changes
    }
}
