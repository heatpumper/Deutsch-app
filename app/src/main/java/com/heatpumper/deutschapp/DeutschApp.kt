package com.heatpumper.deutschapp

import android.app.Application
import com.heatpumper.deutschapp.data.AppStore
import com.heatpumper.deutschapp.data.WordSource
import com.heatpumper.deutschapp.speech.AndroidSpeaker
import com.heatpumper.deutschapp.speech.Speaker
import java.io.File

/** Einfacher manueller Dependency-Container. */
class DeutschApp : Application() {
    val store by lazy { AppStore(File(filesDir, "lernstand.json")) }
    val words by lazy { WordSource(this) }
    val speaker: Speaker by lazy { AndroidSpeaker(this) }
}
