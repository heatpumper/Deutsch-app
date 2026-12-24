package com.heatpumper.deutschapp.data

import android.content.Context
import com.heatpumper.deutschapp.domain.WordList

/** Liest die mitgelieferten Wortlisten (erzeugt mit tools/wortlisten.py) und die Beispielsätze. */
class WordSource(private val context: Context) {
    private val lists by lazy { WordList.entries.associateWith { lines(it.asset) } }
    private val hints by lazy { lines("hinweise.txt").associate { it.substringBefore('|') to it.substringAfter('|') } }

    fun words(list: WordList): List<String> = lists.getValue(list)

    /** Beispielsatz für Wörter, die allein gehört nicht eindeutig sind */
    fun hint(word: String): String? = hints[word]

    private fun lines(asset: String) = context.assets.open(asset).bufferedReader().useLines { all ->
        all.map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }.toList()
    }
}
