package dev.home.samsungtv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class LogicTest {
    private val g = Greetings("근호님", listOf(Slot(0, listOf("a", "b")), Slot(7, listOf("c")), Slot(21, listOf("d", "e"))), 9 until 21, listOf("w"))

    @Test fun greetingFollowsTheHour() {
        assertEquals(0, g.slotStart(6)); assertEquals(7, g.slotStart(20)); assertEquals(21, g.slotStart(23))
        repeat(20) { assertTrue(g.pick(23, true, null, Random(it)) in listOf("d", "e")) }
    }

    @Test fun greetingDoesNotRepeat() {
        repeat(20) { assertEquals("e", g.pick(22, false, "d", Random(it))) }
        assertEquals("c", g.pick(8, false, "c")) // the only line may repeat
    }

    @Test fun weekendLinesOnlyInWeekendHours() {
        val seen = (0 until 50).map { g.pick(10, true, null, Random(it)) }.toSet()
        assertEquals(setOf("c", "w"), seen)
        assertEquals("c", g.pick(10, false, null))
    }

    @Test fun lightCoversTheDay() {
        assertEquals(listOf(Light.NIGHT, Light.MORNING, Light.DAY, Light.EVENING, Light.NIGHT), listOf(5, 6, 11, 18, 21).map(::lightFor))
    }

    @Test fun weatherCodes() {
        assertEquals(listOf(Sky.CLEAR, Sky.PARTLY, Sky.CLOUDY, Sky.RAIN, Sky.SNOW, Sky.THUNDER), listOf(0, 2, 3, 63, 75, 95).map(::skyOf))
    }

    @Test fun screenSaverFollowsSunAndWeather() {
        fun at(h: Int, m: Int, sky: Sky?) = sceneFor(h * 60 + m, 466, 1040, sky) // sunrise 7:46, sunset 17:20
        assertEquals(listOf("night", "dawn", "day", "dusk", "night"), listOf(at(2, 18, null), at(7, 52, Sky.CLEAR), at(13, 30, Sky.PARTLY), at(17, 24, null), at(22, 0, null)))
        assertEquals(listOf("snow", "snown", "rain", "cloudn"), listOf(at(9, 7, Sky.SNOW), at(22, 0, Sky.SNOW), at(12, 0, Sky.THUNDER), at(3, 0, Sky.FOG)))
    }

    @Test fun moon() {
        fun age(iso: String) = moonAge(java.time.Instant.parse(iso).toEpochMilli())
        assertEquals(.5, age("2024-01-25T17:54:00Z"), .02) // full moon
        assertEquals(.0, (age("2024-04-08T18:21:00Z") + .5).mod(1.0) - .5, .02) // new moon: a solar eclipse
    }

    @Test fun knownAppsComeFirstThenByName() {
        val order = appOrder<String>(listOf("yt", "nf"), { it }, { it })
        assertEquals(listOf("yt", "nf", "alpha", "Beta"), listOf("Beta", "nf", "alpha", "yt").sortedWith(order))
    }
}
