package com.heatpumper.deutschapp.ui

import androidx.lifecycle.ViewModel
import com.heatpumper.deutschapp.data.AppStore
import com.heatpumper.deutschapp.data.WordSource
import com.heatpumper.deutschapp.domain.AppData
import com.heatpumper.deutschapp.domain.Leitner
import com.heatpumper.deutschapp.domain.Pin
import com.heatpumper.deutschapp.domain.Round
import com.heatpumper.deutschapp.domain.Stats
import com.heatpumper.deutschapp.domain.WordList
import com.heatpumper.deutschapp.speech.Speaker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

/** Alle Bildschirme. [adult] = nur nach PIN-Eingabe erreichbar. */
sealed interface Screen {
    val adult: Boolean get() = false

    data object Home : Screen
    data class Dictation(val list: WordList) : Screen
    /** Diktat fertig: das Kind zeigt sein Blatt einem Erwachsenen */
    data class Done(val list: WordList) : Screen
    data class EnterPin(val target: Screen, val back: Screen) : Screen
    data class Review(val list: WordList) : Screen { override val adult get() = true }
    data class Result(val total: Int, val wrong: List<String>) : Screen
    data object Settings : Screen { override val adult get() = true }
}

/**
 * Hält den aktuellen Bildschirm bewusst nur im Speicher: Nach einem Neustart der App geht es immer auf der
 * Startseite los, die PIN lässt sich so nicht umgehen. Laufende Diktate liegen im [AppStore].
 */
class MainViewModel(
    private val store: AppStore,
    private val source: WordSource,
    private val speaker: Speaker,
    private val today: () -> Long = { LocalDate.now().toEpochDay() },
    private val now: () -> Long = System::currentTimeMillis,
) : ViewModel() {
    val data = store.data
    val speech = speaker.status

    private val _screen = MutableStateFlow<Screen>(Screen.Home)
    val screen = _screen.asStateFlow()

    fun stats(data: AppData, list: WordList): Stats =
        Leitner.stats(source.words(list), data.progress(list).cards, today())

    fun daysUntil(epochDay: Long) = epochDay - today()

    // ---- Diktat ----

    /** Neues Diktat beginnen oder ein angefangenes fortsetzen. */
    fun openRound(list: WordList) {
        val progress = data.value.progress(list)
        if (progress.round == null) {
            val words = Leitner.pick(source.words(list), progress.cards, today(), data.value.wordsPerRound)
            if (words.isEmpty()) return
            updateRound(list) { Round(words) }
        }
        val finished = data.value.progress(list).round?.finished == true
        _screen.value = if (finished) Screen.Done(list) else Screen.Dictation(list)
    }

    fun speakCurrent(list: WordList) {
        val round = data.value.progress(list).round ?: return
        val word = round.words[round.index]
        speaker.speak(word, source.hint(word))
    }

    fun next(list: WordList) {
        val round = data.value.progress(list).round ?: return
        if (round.index < round.words.lastIndex) {
            updateRound(list) { round.copy(index = round.index + 1) }
        } else {
            updateRound(list) { round.copy(finished = true) }
            speaker.stop()
            _screen.value = Screen.Done(list)
        }
    }

    fun previous(list: WordList) = updateRound(list) { it?.copy(index = (it.index - 1).coerceAtLeast(0)) }

    /** Fertiges Diktat noch einmal von vorn anhören. */
    fun listenAgain(list: WordList) {
        updateRound(list) { it?.copy(index = 0, finished = false) }
        _screen.value = Screen.Dictation(list)
    }

    private fun updateRound(list: WordList, change: (Round?) -> Round?) = store.update { d ->
        val p = d.progress(list)
        d.withProgress(list, p.copy(round = change(p.round)))
    }

    // ---- Erwachsene ----

    fun requestReview(list: WordList) { _screen.value = Screen.EnterPin(Screen.Review(list), Screen.Done(list)) }

    fun openSettings() { _screen.value = Screen.EnterPin(Screen.Settings, Screen.Home) }

    /** Erste PIN festlegen bzw. PIN ändern; false = ungültig. */
    fun setPin(pin: String): Boolean {
        // Ändern geht nur aus den (geschützten) Einstellungen heraus
        if (!Pin.isValid(pin) || (data.value.pin != null && _screen.value != Screen.Settings)) return false
        store.update { it.copy(pin = Pin.hash(pin), pinFailures = 0, pinLockedUntil = 0) }
        return true
    }

    /** Prüft die PIN und öffnet bei Erfolg das Ziel. Rückgabe: Fehlertext oder null. */
    fun submitPin(pin: String): String? {
        val target = _screen.value as? Screen.EnterPin ?: return null
        val d = data.value
        // Obergrenze, falls die Uhr des Geräts zurückgestellt wurde
        val wait = (d.pinLockedUntil - now()).coerceAtMost(Pin.LOCK_MILLIS)
        if (wait > 0) return "Zu viele Versuche. Bitte ${(wait + 999) / 1000} Sekunden warten."
        if (d.pin != null && Pin.matches(pin, d.pin)) {
            store.update { it.copy(pinFailures = 0, pinLockedUntil = 0) }
            _screen.value = target.target
            return null
        }
        val failures = d.pinFailures + 1
        val locked = failures >= Pin.MAX_FAILURES
        store.update {
            it.copy(pinFailures = if (locked) 0 else failures, pinLockedUntil = if (locked) now() + Pin.LOCK_MILLIS else 0)
        }
        return if (locked) "Zu viele Versuche. Bitte ${Pin.LOCK_MILLIS / 1000} Sekunden warten." else "Falsche PIN"
    }

    fun evaluate(list: WordList, wrong: Set<String>) {
        if (_screen.value != Screen.Review(list)) return
        val words = data.value.progress(list).round?.words ?: return
        store.update { it.withProgress(list, Leitner.evaluate(it.progress(list), wrong, today())) }
        _screen.value = Screen.Result(words.size, words.filter { it in wrong })
    }

    fun setWordsPerRound(count: Int) {
        if (_screen.value == Screen.Settings && count in 1..AppData.MAX_WORDS) store.update { it.copy(wordsPerRound = count) }
    }

    fun testSpeech() = speaker.speak("Hallo", "So klingt die Stimme beim Diktat.")

    fun retrySpeech() = speaker.retry()

    // ---- Navigation ----

    fun back() {
        speaker.stop()
        _screen.value = when (val s = _screen.value) {
            is Screen.EnterPin -> s.back
            is Screen.Review -> Screen.Done(s.list)
            else -> Screen.Home
        }
    }

    /** App verlassen: geschützte Bildschirme schließen, damit das Kind sie nicht offen vorfindet. */
    fun onLeaveApp() {
        speaker.stop()
        if (_screen.value.adult) back()
    }
}
