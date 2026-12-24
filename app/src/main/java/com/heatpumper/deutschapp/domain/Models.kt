package com.heatpumper.deutschapp.domain

import kotlinx.serialization.Serializable

/** Die amtlichen Wortlisten (LehrplanPLUS Grundschule Bayern). Der Lernstand wird je Liste getrennt geführt. */
enum class WordList(val title: String, val asset: String, val pdfUrl: String) {
    KLASSE_1_2(
        "Grundwortschatz Klasse 1 und 2",
        "grundwortschatz_1_2.txt",
        "https://www.lehrplanplus.bayern.de/fm/71/5_Grundwortschatz%201_2.pdf",
    ),
    KLASSE_3_4(
        "Grundwortschatz Klasse 3 und 4",
        "grundwortschatz_3_4.txt",
        "https://www.lehrplanplus.bayern.de/fm/71/6_Grundwortschatz%203_4.pdf",
    ),
}

/** Karteikarte eines schon abgefragten Wortes. [due] ist der Tag (epochDay), ab dem es wieder drankommt. */
@Serializable
data class Card(val stage: Int, val due: Long)

/** Laufendes Diktat. Bleibt gespeichert, bis ein Erwachsener es ausgewertet hat. */
@Serializable
data class Round(
    val words: List<String>,
    val index: Int = 0,
    /** Alle Wörter gehört, wartet auf die Auswertung */
    val finished: Boolean = false,
)

@Serializable
data class ListProgress(
    val cards: Map<String, Card> = emptyMap(),
    val round: Round? = null,
)

/** Alles, was die App dauerhaft speichert. */
@Serializable
data class AppData(
    val wordsPerRound: Int = DEFAULT_WORDS,
    /** Salz und Hash der PIN, null = noch keine PIN festgelegt */
    val pin: String? = null,
    val pinFailures: Int = 0,
    /** Bis dahin (Unix-Millisekunden) werden keine PIN-Eingaben angenommen */
    val pinLockedUntil: Long = 0,
    val lists: Map<WordList, ListProgress> = emptyMap(),
) {
    fun progress(list: WordList) = lists[list] ?: ListProgress()

    fun withProgress(list: WordList, progress: ListProgress) = copy(lists = lists + (list to progress))

    companion object {
        const val DEFAULT_WORDS = 7
        const val MAX_WORDS = 50
    }
}
