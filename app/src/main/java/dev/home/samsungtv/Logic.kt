package dev.home.samsungtv

import kotlin.random.Random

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

/** Known apps first, in the order of [known]; the others follow by name. */
fun <T> appOrder(known: List<String>, id: (T) -> String, name: (T) -> String): Comparator<T> =
    compareBy<T> { known.indexOf(id(it)).let { n -> if (n < 0) known.size else n } }.thenBy { name(it).lowercase() }
