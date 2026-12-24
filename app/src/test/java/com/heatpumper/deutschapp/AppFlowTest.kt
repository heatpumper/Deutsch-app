package com.heatpumper.deutschapp

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.heatpumper.deutschapp.data.AppStore
import com.heatpumper.deutschapp.data.WordSource
import com.heatpumper.deutschapp.domain.Card
import com.heatpumper.deutschapp.domain.WordList
import com.heatpumper.deutschapp.speech.Speaker
import com.heatpumper.deutschapp.speech.SpeechStatus
import com.heatpumper.deutschapp.ui.AppContent
import com.heatpumper.deutschapp.ui.AppTheme
import com.heatpumper.deutschapp.ui.MainViewModel
import com.heatpumper.deutschapp.ui.Screen
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Spielt den ganzen Ablauf durch: PIN festlegen, Diktat, Kontrolle, Einstellungen. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h850dp-xhdpi", application = android.app.Application::class)
class AppFlowTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val tmp = TemporaryFolder()

    private val list = WordList.KLASSE_1_2
    private val spoken = mutableListOf<String>()
    private val speaker = object : Speaker {
        override val status = MutableStateFlow(SpeechStatus.READY)
        override fun speak(word: String, hint: String?) { spoken += word }
        override fun stop() = Unit
        override fun retry() = Unit
    }
    private val source by lazy { WordSource(ApplicationProvider.getApplicationContext()) }
    private var today = 20_000L
    private var now = 0L

    private fun file() = File(tmp.root, "lernstand.json")
    private fun viewModel(store: AppStore) = MainViewModel(store, source, speaker, { today }, { now })

    /** Bildschirmfoto nach build/screenshots, zum Ansehen (wird nicht verglichen). */
    private fun shot(name: String) {
        compose.waitForIdle()
        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { view.draw(Canvas(bitmap)) }
        val out = File("build/screenshots").apply { mkdirs() }
        File(out, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun tap(text: String) = compose.onNodeWithText(text).performScrollTo().performClick()

    @Test fun ganzerAblauf() {
        val store = AppStore(file())
        val vm = viewModel(store)
        compose.setContent { AppTheme { AppContent(vm) } }

        // Ersteinrichtung
        shot("1-pin-festlegen")
        compose.onNodeWithText("Neue PIN").performTextInput("1234")
        compose.onNodeWithText("PIN wiederholen").performTextInput("1234")
        tap("PIN festlegen")
        shot("2-start")

        // Diktat: standardmäßig 7 Wörter, jedes wird gesprochen, keines angezeigt
        compose.onAllNodesWithText("Diktat starten").onFirst().performClick()
        compose.onNodeWithText("Wort 1 von 7").assertIsDisplayed()
        shot("3-diktat")
        repeat(6) { tap("Nächstes Wort") }
        compose.waitForIdle()
        val words = store.data.value.progress(list).round!!.words
        assertEquals(words, spoken)
        words.forEach { compose.onAllNodes(hasText(it)).assertCountEquals(0) }
        tap("Fertig")
        shot("4-fertig")

        // Kontrolle nur mit PIN
        tap("Kontrollieren (mit PIN)")
        compose.onNodeWithText("PIN").performTextInput("9999")
        tap("Weiter")
        compose.onNodeWithText("Falsche PIN").assertIsDisplayed()
        compose.onNodeWithText("PIN").performTextInput("1234")
        shot("5-pin")
        tap("Weiter")
        tap("1.  ${words[0]}")
        tap("3.  ${words[2]}")
        shot("6-kontrolle")
        tap("Speichern: 5 richtig, 2 falsch")
        compose.onNodeWithText("5 von 7 richtig").assertIsDisplayed()
        shot("7-ergebnis")

        // Gespeichert (neu aus der Datei gelesen): falsche auf Stufe 0, richtige auf Stufe 1
        val saved = AppStore(file()).data.value.progress(list)
        assertNull(saved.round)
        assertEquals(setOf(words[0], words[2]), saved.cards.filterValues { it == Card(0, today) }.keys)
        assertEquals(5, saved.cards.values.count { it == Card(1, today + 1) })
        tap("Zur Startseite")
        shot("8-start-danach")

        // Einstellungen: Anzahl ändern
        compose.onNodeWithContentDescription("Einstellungen").performClick()
        compose.onNodeWithText("PIN").performTextInput("1234")
        tap("Weiter")
        compose.onNodeWithText("Anzahl").performTextReplacement("3")
        shot("9-einstellungen")
        compose.onNodeWithContentDescription("Zurück").performClick()
        vm.openRound(list)
        val second = store.data.value.progress(list).round!!.words
        assertEquals(3, second.size)
        assertTrue(second.containsAll(listOf(words[0], words[2])))
    }

    @Test fun angefangenesDiktatUeberlebtNeustart() {
        val first = viewModel(AppStore(file()))
        first.setPin("1234")
        first.openRound(list)
        first.next(list)
        val round = first.data.value.progress(list).round
        val second = viewModel(AppStore(file()))
        second.openRound(list)
        assertEquals(round, second.data.value.progress(list).round)
        assertEquals(1, round!!.index)
    }

    @Test fun pinSchuetztAuswertungUndEinstellungen() {
        val vm = viewModel(AppStore(file()))
        vm.setPin("1234")
        assertEquals(false, vm.setPin("0000"))
        vm.openRound(list)
        repeat(7) { vm.next(list) }
        vm.evaluate(list, emptySet())
        assertNotNull(vm.data.value.progress(list).round)

        vm.requestReview(list)
        repeat(5) { assertNotNull(vm.submitPin("0000")) }
        assertNotNull("gesperrt trotz richtiger PIN", vm.submitPin("1234"))
        now += 60_000
        assertNull(vm.submitPin("1234"))
        assertEquals(Screen.Review(list), vm.screen.value)
        vm.onLeaveApp()
        assertEquals(Screen.Done(list), vm.screen.value)
    }

    @Test fun wortlisten() {
        assertEquals(278, source.words(WordList.KLASSE_1_2).size)
        assertEquals(322, source.words(WordList.KLASSE_3_4).size)
        WordList.entries.forEach { l -> assertEquals(source.words(l).size, source.words(l).toSet().size) }
        assertTrue(source.words(WordList.KLASSE_3_4).containsAll(listOf("Geschichte", "Nächte", "schnitten", "Laib")))
        assertEquals("Ein Laib Brot.", source.hint("Laib"))
    }
}
