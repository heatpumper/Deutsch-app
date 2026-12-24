package com.heatpumper.deutschapp

import com.heatpumper.deutschapp.domain.Card
import com.heatpumper.deutschapp.domain.Leitner
import com.heatpumper.deutschapp.domain.ListProgress
import com.heatpumper.deutschapp.domain.Pin
import com.heatpumper.deutschapp.domain.Round
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainTest {
    private val today = 20_000L

    @Test fun richtigGehtEineStufeWeiter() {
        assertEquals(Card(1, today + 1), Leitner.grade(null, true, today))
        assertEquals(Card(3, today + 7), Leitner.grade(Card(2, today), true, today))
        assertEquals(Card(6, today + 60), Leitner.grade(Card(6, today), true, today))
    }

    @Test fun falschGehtZurueckAufStufe0UndIstSofortWiederDran() {
        val card = Leitner.grade(Card(5, today), false, today)
        assertEquals(Card(0, today), card)
        assertEquals(listOf("a"), Leitner.pick(listOf("a"), mapOf("a" to card), today, 7))
    }

    @Test fun auswahlNimmtFaelligeZuerstUndNieZuFrueh() {
        val words = ('a'..'z').map { it.toString() }
        val cards = mapOf("a" to Card(1, today), "b" to Card(2, today - 3), "c" to Card(1, today + 1))
        repeat(50) {
            val picked = Leitner.pick(words, cards, today, 7)
            assertEquals(7, picked.toSet().size)
            assertTrue(picked.containsAll(listOf("a", "b")))
            assertFalse("c" in picked)
        }
        assertEquals(setOf("a", "b", "c"), Leitner.pick(listOf("a", "b", "c"), cards, today + 1, 7).toSet())
    }

    @Test fun auswertungBeendetDasDiktat() {
        val before = ListProgress(mapOf("x" to Card(4, today + 9), "b" to Card(3, today)), Round(listOf("a", "b"), 1, true))
        val after = Leitner.evaluate(before, setOf("b"), today)
        assertEquals(mapOf("x" to Card(4, today + 9), "a" to Card(1, today + 1), "b" to Card(0, today)), after.cards)
        assertEquals(null, after.round)
    }

    @Test fun pin() {
        val stored = Pin.hash("1234")
        assertTrue(Pin.matches("1234", stored))
        assertFalse(Pin.matches("1235", stored))
        assertFalse("1234" in stored)
        assertFalse(Pin.isValid("123"))
        assertFalse(Pin.isValid("12a4"))
    }
}
