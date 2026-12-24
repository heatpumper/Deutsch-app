package com.heatpumper.deutschapp.speech

import android.content.Context
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale

enum class SpeechStatus { STARTING, READY, NO_ENGINE, NO_GERMAN }

interface Speaker {
    val status: StateFlow<SpeechStatus>

    /** Spricht das Wort und danach, falls vorhanden, den Beispielsatz. */
    fun speak(word: String, hint: String?)
    fun stop()

    /** Sprachausgabe neu verbinden, z. B. nachdem eine deutsche Stimme installiert wurde */
    fun retry()
}

/** Sprachausgabe von Android: läuft auf dem Gerät, bei installierter deutscher Stimme auch ohne Internet. */
class AndroidSpeaker(private val context: Context) : Speaker {
    override val status = MutableStateFlow(SpeechStatus.STARTING)
    private var tts: TextToSpeech? = null
    private var pending: Pair<String, String?>? = null

    init { connect() }

    private fun connect() {
        status.value = SpeechStatus.STARTING
        var created: TextToSpeech? = null
        created = TextToSpeech(context.applicationContext) { result ->
            // Ohne Sprachausgabe auf dem Gerät kommt der Rückruf noch während des Konstruktors (created == null)
            val engine = created
            status.value = when {
                result != TextToSpeech.SUCCESS || engine == null -> SpeechStatus.NO_ENGINE
                engine.setLanguage(Locale.GERMANY) < TextToSpeech.LANG_AVAILABLE -> SpeechStatus.NO_GERMAN
                else -> SpeechStatus.READY
            }
            if (status.value == SpeechStatus.READY) {
                engine?.setSpeechRate(0.8f)
                pending?.let { (word, hint) -> speak(word, hint) }
            }
            pending = null
        }
        tts = created
    }

    override fun speak(word: String, hint: String?) {
        val engine = tts
        if (engine == null || status.value != SpeechStatus.READY) {
            pending = (word to hint).takeIf { status.value == SpeechStatus.STARTING }
            return
        }
        engine.speak(word, TextToSpeech.QUEUE_FLUSH, null, "wort")
        if (hint != null) {
            engine.playSilentUtterance(700, TextToSpeech.QUEUE_ADD, "pause")
            engine.speak(hint, TextToSpeech.QUEUE_ADD, null, "satz")
        }
    }

    override fun stop() {
        pending = null
        tts?.stop()
    }

    override fun retry() {
        tts?.shutdown()
        connect()
    }
}
