package com.heatpumper.deutschapp.data

import android.util.AtomicFile
import android.util.Log
import com.heatpumper.deutschapp.domain.AppData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileNotFoundException

/**
 * Einstellungen und Lernstand in einer JSON-Datei. Jede Änderung wird sofort und in einem Stück geschrieben,
 * damit z. B. eine Auswertung nie nur halb gespeichert ist. Nur vom Haupt-Thread benutzen.
 */
class AppStore(private val file: File) {
    private val json = Json { ignoreUnknownKeys = true }
    private val atomic = AtomicFile(file)
    private val state = MutableStateFlow(load())
    val data: StateFlow<AppData> = state.asStateFlow()

    fun update(change: (AppData) -> AppData) {
        val next = change(state.value)
        if (next == state.value) return
        val out = atomic.startWrite()
        try {
            out.write(json.encodeToString(AppData.serializer(), next).toByteArray())
            atomic.finishWrite(out)
        } catch (e: Exception) {
            atomic.failWrite(out)
            throw e
        }
        state.value = next
    }

    private fun load(): AppData = try {
        json.decodeFromString(AppData.serializer(), atomic.readFully().decodeToString())
    } catch (e: FileNotFoundException) {
        AppData()
    } catch (e: IllegalArgumentException) {
        // Datei unlesbar: zur Seite legen statt überschreiben, die App startet dann neu
        Log.e("AppStore", "Lernstand nicht lesbar", e)
        file.copyTo(File(file.path + ".defekt"), overwrite = true)
        AppData()
    }
}
