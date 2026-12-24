package com.heatpumper.deutschapp.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.heatpumper.deutschapp.BuildConfig
import com.heatpumper.deutschapp.R
import com.heatpumper.deutschapp.domain.AppData
import com.heatpumper.deutschapp.domain.Leitner
import com.heatpumper.deutschapp.domain.Pin
import com.heatpumper.deutschapp.domain.Round
import com.heatpumper.deutschapp.domain.Stats
import com.heatpumper.deutschapp.domain.WordList
import com.heatpumper.deutschapp.speech.SpeechStatus

@Composable
fun AppContent(vm: MainViewModel) {
    val data by vm.data.collectAsStateWithLifecycle()
    val screen by vm.screen.collectAsStateWithLifecycle()
    val speech by vm.speech.collectAsStateWithLifecycle()

    if (data.pin == null) {
        SetupScreen(onPin = vm::setPin)
        return
    }
    BackHandler(enabled = screen != Screen.Home, onBack = vm::back)
    when (val s = screen) {
        Screen.Home -> HomeScreen(vm, data, speech)
        is Screen.Dictation -> data.progress(s.list).round?.let { DictationScreen(vm, s.list, it, speech) }
        is Screen.Done -> DoneScreen(
            onReview = { vm.requestReview(s.list) },
            onListenAgain = { vm.listenAgain(s.list) },
            onBack = vm::back,
        )
        is Screen.EnterPin -> PinScreen(onSubmit = vm::submitPin, onBack = vm::back)
        is Screen.Review -> data.progress(s.list).round?.let { round ->
            ReviewScreen(round.words, onSave = { vm.evaluate(s.list, it) }, onBack = vm::back)
        }
        is Screen.Result -> ResultScreen(s, onHome = vm::back)
        Screen.Settings -> SettingsScreen(vm, data, speech)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Page(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Zurück") }
                    }
                },
                actions = { actions() },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Auf Tablets nicht über die ganze Breite ziehen
            Column(
                Modifier.widthIn(max = 560.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                content = content,
            )
        }
    }
}

@Composable
private fun Hint(text: String) =
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

// ---- Ersteinrichtung und PIN ----

@Composable
private fun SetupScreen(onPin: (String) -> Boolean) {
    Page("Willkommen") {
        Text("Für Erwachsene: Bitte zuerst eine PIN festlegen.", style = MaterialTheme.typography.titleMedium)
        Hint("Mit der PIN werden Diktate ausgewertet und die Einstellungen geöffnet. Bitte gut merken: Sie lässt sich nicht wiederherstellen.")
        NewPinFields("PIN festlegen", onPin)
    }
}

@Composable
private fun NewPinFields(button: String, onPin: (String) -> Boolean) {
    var pin by remember { mutableStateOf("") }
    var repeat by remember { mutableStateOf("") }
    val problem = when {
        pin.isNotEmpty() && !Pin.isValid(pin) -> "Die PIN braucht ${Pin.LENGTH.first} bis ${Pin.LENGTH.last} Ziffern."
        repeat.isNotEmpty() && !pin.startsWith(repeat) -> "Die beiden Eingaben sind verschieden."
        else -> null
    }
    PinField(pin, "Neue PIN", ImeAction.Next) { pin = it }
    PinField(repeat, "PIN wiederholen", ImeAction.Done) { repeat = it }
    problem?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    Button(
        onClick = { if (onPin(pin)) { pin = ""; repeat = "" } },
        enabled = Pin.isValid(pin) && pin == repeat,
        modifier = Modifier.fillMaxWidth(),
    ) { Text(button) }
}

@Composable
private fun PinField(
    value: String,
    label: String,
    action: ImeAction,
    modifier: Modifier = Modifier,
    onDone: (() -> Unit)? = null,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { new -> onChange(new.filter { it in '0'..'9' }.take(Pin.LENGTH.last)) },
        label = { Text(label) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = action),
        keyboardActions = KeyboardActions(onDone = onDone?.let { { it() } }),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun PinScreen(onSubmit: (String) -> String?, onBack: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val focus = remember { FocusRequester() }
    val submit = {
        error = onSubmit(pin)
        pin = ""
    }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Page("Für Erwachsene", onBack) {
        Text("Bitte PIN eingeben", style = MaterialTheme.typography.titleMedium)
        PinField(pin, "PIN", ImeAction.Done, Modifier.focusRequester(focus), onDone = { if (Pin.isValid(pin)) submit() }) {
            pin = it
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(onClick = submit, enabled = Pin.isValid(pin), modifier = Modifier.fillMaxWidth()) { Text("Weiter") }
    }
}

// ---- Startseite ----

@Composable
private fun HomeScreen(vm: MainViewModel, data: AppData, speech: SpeechStatus) {
    Page(
        "Welche Wörter übst du?",
        actions = { IconButton(onClick = vm::openSettings) { Icon(Icons.Default.Settings, "Einstellungen") } },
    ) {
        SpeechProblem(speech)
        WordList.entries.forEach { list ->
            val stats = vm.stats(data, list)
            val round = data.progress(list).round
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(list.title, style = MaterialTheme.typography.titleMedium)
                    StageRow(stats)
                    when {
                        round?.finished == true -> Hint("Dein Diktat wartet auf die Kontrolle.")
                        round != null -> Hint("Angefangenes Diktat: Wort ${round.index + 1} von ${round.words.size}")
                        stats.available == 0 -> Hint("Super, für heute ist alles geschafft! " + nextText(vm, stats))
                        stats.due > 0 -> Hint(if (stats.due == 1) "1 Wort ist zum Wiederholen dran." else "${stats.due} Wörter sind zum Wiederholen dran.")
                    }
                    Button(
                        onClick = { vm.openRound(list) },
                        enabled = round != null || stats.available > 0,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                    ) {
                        Text(
                            when {
                                round?.finished == true -> "Zur Kontrolle"
                                round != null -> "Diktat fortsetzen"
                                else -> "Diktat starten"
                            },
                        )
                    }
                }
            }
        }
    }
}

private fun nextText(vm: MainViewModel, stats: Stats): String {
    val days = vm.daysUntil(stats.nextDue ?: return "")
    return if (days == 1L) "Morgen geht es weiter." else "In $days Tagen geht es weiter."
}

/** Karteikasten: Zahl der Wörter je Fach */
@Composable
private fun StageRow(stats: Stats) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        (listOf("Neu" to stats.new) + stats.perStage.mapIndexed { stage, n -> "$stage" to n }).forEach { (label, n) ->
            Column(
                Modifier.weight(1f)
                    .background(
                        if (n > 0) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        RoundedCornerShape(8.dp),
                    )
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val color = if (n > 0) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                Text(label, style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1)
                Text("$n", fontWeight = FontWeight.Bold, color = color, maxLines = 1)
            }
        }
    }
}

@Composable
private fun SpeechProblem(speech: SpeechStatus) {
    val text = when (speech) {
        SpeechStatus.NO_ENGINE -> "Auf diesem Gerät ist keine Sprachausgabe eingerichtet. Bitte „Sprachdienste von Google“ installieren bzw. aktivieren."
        SpeechStatus.NO_GERMAN -> "Für die Sprachausgabe fehlt die deutsche Stimme."
        else -> return
    }
    val context = LocalContext.current
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(text)
            TextButton(onClick = {
                val intent = if (speech == SpeechStatus.NO_GERMAN) Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)
                else Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=com.google.android.tts"))
                try {
                    context.startActivity(intent)
                } catch (e: ActivityNotFoundException) {
                    Toast.makeText(context, "Bitte in den Android-Einstellungen unter „Sprachausgabe“ einrichten.", Toast.LENGTH_LONG).show()
                }
            }) { Text("Jetzt einrichten") }
        }
    }
}

// ---- Diktat (zeigt die Wörter bewusst nicht an) ----

@Composable
private fun DictationScreen(vm: MainViewModel, list: WordList, round: Round, speech: SpeechStatus) {
    // Jedes Wort einmal von selbst sprechen, aber nicht erneut beim Drehen des Geräts
    var spoken by rememberSaveable { mutableStateOf(-1) }
    LaunchedEffect(round.index) {
        if (spoken != round.index) {
            spoken = round.index
            vm.speakCurrent(list)
        }
    }
    val last = round.index == round.words.lastIndex
    Page(list.title, onBack = vm::back) {
        SpeechProblem(speech)
        Text(
            "Wort ${round.index + 1} von ${round.words.size}",
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        LinearProgressIndicator(progress = { (round.index + 1f) / round.words.size }, modifier = Modifier.fillMaxWidth())
        Button(
            onClick = { vm.speakCurrent(list) },
            shape = CircleShape,
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier.padding(vertical = 24.dp).size(180.dp).align(Alignment.CenterHorizontally),
        ) { Icon(painterResource(R.drawable.ic_volume_up), "Wort anhören", Modifier.size(96.dp)) }
        Text(
            "Hör gut zu und schreibe das Wort auf dein Blatt.",
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = { vm.previous(list) },
                enabled = round.index > 0,
                modifier = Modifier.weight(1f).height(56.dp),
            ) { Text("Voriges Wort") }
            Button(onClick = { vm.next(list) }, modifier = Modifier.weight(1f).height(56.dp)) {
                Text(if (last) "Fertig" else "Nächstes Wort")
            }
        }
    }
}

@Composable
private fun DoneScreen(onReview: () -> Unit, onListenAgain: () -> Unit, onBack: () -> Unit) {
    Page("Geschafft!", onBack) {
        Text("Zeig dein Blatt jetzt einem Erwachsenen.", style = MaterialTheme.typography.headlineSmall)
        Button(onClick = onReview, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("Kontrollieren (mit PIN)") }
        OutlinedButton(onClick = onListenAgain, modifier = Modifier.fillMaxWidth().height(56.dp)) {
            Text("Wörter noch einmal anhören")
        }
    }
}

// ---- Auswertung ----

@Composable
private fun ReviewScreen(words: List<String>, onSave: (Set<String>) -> Unit, onBack: () -> Unit) {
    var wrong by rememberSaveable { mutableStateOf(listOf<String>()) }
    Page("Kontrolle", onBack) {
        Text("Falsch geschriebene Wörter antippen", style = MaterialTheme.typography.titleMedium)
        words.forEachIndexed { i, word ->
            val isWrong = word in wrong
            val colors = MaterialTheme.colorScheme
            Card(
                Modifier.fillMaxWidth().toggleable(isWrong, role = Role.Checkbox) { wrong = if (it) wrong + word else wrong - word },
                colors = CardDefaults.cardColors(
                    containerColor = if (isWrong) colors.errorContainer else colors.surface,
                    contentColor = if (isWrong) colors.onErrorContainer else colors.onSurface,
                ),
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${i + 1}.  $word", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    Text(if (isWrong) "falsch" else "richtig", Modifier.padding(end = 8.dp))
                    Icon(if (isWrong) Icons.Default.Close else Icons.Default.Check, contentDescription = null)
                }
            }
        }
        Button(onClick = { onSave(wrong.toSet()) }, modifier = Modifier.fillMaxWidth().height(56.dp)) {
            Text("Speichern: ${words.size - wrong.size} richtig, ${wrong.size} falsch")
        }
    }
}

@Composable
private fun ResultScreen(result: Screen.Result, onHome: () -> Unit) {
    Page("Ergebnis") {
        Text(
            "${result.total - result.wrong.size} von ${result.total} richtig",
            style = MaterialTheme.typography.headlineMedium,
        )
        if (result.wrong.isEmpty()) {
            Text("Toll, alles richtig!")
        } else {
            Text("Diese Wörter kommen bald wieder dran:")
            result.wrong.forEach { Text(it, style = MaterialTheme.typography.titleLarge) }
        }
        Button(onClick = onHome, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("Zur Startseite") }
    }
}

// ---- Einstellungen ----

@Composable
private fun SettingsScreen(vm: MainViewModel, data: AppData, speech: SpeechStatus) {
    val context = LocalContext.current
    val open = { url: String ->
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, "Kein Browser gefunden", Toast.LENGTH_LONG).show()
        }
    }
    Page("Einstellungen", onBack = vm::back) {
        Section("Wörter pro Diktat") {
            var text by rememberSaveable { mutableStateOf(data.wordsPerRound.toString()) }
            val valid = text.toIntOrNull()?.let { it in 1..AppData.MAX_WORDS } == true
            OutlinedTextField(
                value = text,
                onValueChange = { new ->
                    text = new.filter { it in '0'..'9' }.take(2)
                    text.toIntOrNull()?.let(vm::setWordsPerRound)
                },
                label = { Text("Anzahl") },
                isError = !valid,
                supportingText = {
                    Text(if (valid) "Gilt ab dem nächsten neuen Diktat" else "Bitte eine Zahl von 1 bis ${AppData.MAX_WORDS} eingeben")
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Section("PIN ändern") {
            NewPinFields("PIN ändern") { pin ->
                vm.setPin(pin).also { if (it) Toast.makeText(context, "PIN geändert", Toast.LENGTH_SHORT).show() }
            }
        }
        Section("Sprachausgabe") {
            SpeechProblem(speech)
            OutlinedButton(onClick = vm::testSpeech, enabled = speech == SpeechStatus.READY) { Text("Stimme testen") }
        }
        Section("Karteikasten") {
            Hint("Richtig geschrieben: eine Stufe weiter. Falsch: zurück auf Stufe 0.")
            Leitner.INTERVAL_DAYS.forEachIndexed { stage, days ->
                Text(
                    "Stufe $stage: " + when (days) {
                        0 -> "gleich im nächsten Diktat"
                        1 -> "nach 1 Tag"
                        else -> "nach $days Tagen"
                    },
                )
            }
        }
        Section("Offizielle Listen (PDF)") {
            Hint("LehrplanPLUS Grundschule, Bayern")
            WordList.entries.forEach { list -> TextButton(onClick = { open(list.pdfUrl) }) { Text(list.title) } }
        }
        Section("App") {
            Hint("Version ${BuildConfig.VERSION_NAME}")
            TextButton(onClick = { open(BuildConfig.UPDATE_URL) }) { Text("Neueste Version herunterladen") }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}
