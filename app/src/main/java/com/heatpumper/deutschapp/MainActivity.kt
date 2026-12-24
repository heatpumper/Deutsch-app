package com.heatpumper.deutschapp

import android.media.AudioManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.heatpumper.deutschapp.speech.SpeechStatus
import com.heatpumper.deutschapp.ui.AppContent
import com.heatpumper.deutschapp.ui.AppTheme
import com.heatpumper.deutschapp.ui.MainViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels {
        val app = application as DeutschApp
        viewModelFactory { initializer { MainViewModel(app.store, app.words, app.speaker) } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Lautstärketasten regeln immer die Sprachausgabe
        volumeControlStream = AudioManager.STREAM_MUSIC
        setContent { AppTheme { AppContent(viewModel) } }
    }

    override fun onStart() {
        super.onStart()
        // Nach der Rückkehr aus den Android-Einstellungen kann eine deutsche Stimme vorhanden sein
        if (viewModel.speech.value in listOf(SpeechStatus.NO_ENGINE, SpeechStatus.NO_GERMAN)) viewModel.retrySpeech()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) viewModel.onLeaveApp()
    }
}
