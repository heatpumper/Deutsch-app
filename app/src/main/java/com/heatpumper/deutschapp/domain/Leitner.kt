package com.heatpumper.deutschapp.domain

import kotlin.random.Random

/** Karteikasten: richtig = eine Stufe weiter, falsch = zurück auf Stufe 0. */
object Leitner {
    /** Tage bis zur nächsten Abfrage, je Stufe (Index = Stufe). Stufe 0 ist sofort wieder dran. */
    val INTERVAL_DAYS = listOf(0, 1, 3, 7, 14, 30, 60)
    val MAX_STAGE = INTERVAL_DAYS.lastIndex

    fun grade(card: Card?, correct: Boolean, today: Long): Card {
        val stage = if (correct) ((card?.stage ?: 0) + 1).coerceAtMost(MAX_STAGE) else 0
        return Card(stage, today + INTERVAL_DAYS[stage])
    }

    /**
     * Zufällige Wörter für ein Diktat. Fällige Wiederholungen haben Vorrang, aufgefüllt wird mit neuen Wörtern.
     * Noch nicht fällige Wörter kommen nie dran, das Ergebnis kann also kürzer als [count] sein.
     */
    fun pick(words: List<String>, cards: Map<String, Card>, today: Long, count: Int, random: Random = Random): List<String> {
        val due = words.filter { w -> cards[w]?.let { it.due <= today } == true }.shuffled(random)
        val new = words.filter { it !in cards }.shuffled(random)
        return (due + new).take(count).shuffled(random)
    }

    /** Wertet ein Diktat aus und schließt es ab. */
    fun evaluate(progress: ListProgress, wrong: Set<String>, today: Long): ListProgress {
        val round = progress.round ?: return progress
        val graded = round.words.associateWith { grade(progress.cards[it], it !in wrong, today) }
        return ListProgress(cards = progress.cards + graded, round = null)
    }

    fun stats(words: List<String>, cards: Map<String, Card>, today: Long): Stats {
        val known = words.mapNotNull { cards[it] }
        return Stats(
            new = words.size - known.size,
            due = known.count { it.due <= today },
            perStage = (0..MAX_STAGE).map { s -> known.count { it.stage == s } },
            nextDue = known.minOfOrNull { it.due },
        )
    }
}

data class Stats(val new: Int, val due: Int, val perStage: List<Int>, val nextDue: Long?) {
    val available get() = new + due
}
