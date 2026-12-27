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

    @Test fun knownAppsComeFirstThenByName() {
        val order = appOrder<String>(listOf("yt", "nf"), { it }, { it })
        assertEquals(listOf("yt", "nf", "alpha", "Beta"), listOf("Beta", "nf", "alpha", "yt").sortedWith(order))
    }
}
