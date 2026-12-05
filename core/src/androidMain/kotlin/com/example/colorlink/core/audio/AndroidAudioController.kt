package com.example.colorlink.core.audio

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import com.example.colorlink.domain.repository.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AndroidAudioController(
    private val context: Context,
    private val settingsRepository: SettingsRepository
) : AudioController {

    private val toneGenerator: ToneGenerator? by lazy {
        try {
            ToneGenerator(AudioManager.STREAM_MUSIC, 80)
        } catch (e: Exception) {
            null
        }
    }

    override fun playPathStart() {
        playTone(ToneGenerator.TONE_PROP_BEEP, 30)
    }

    override fun playPathConnect() {
        playTone(ToneGenerator.TONE_PROP_PROMPT, 50)
    }

    override fun playMixer() {
        playTone(ToneGenerator.TONE_PROP_PROMPT, 50)
    }

    override fun playLevelWin() {
        playTone(ToneGenerator.TONE_PROP_ACK, 120)
    }

    override fun playButtonClick() {
        playTone(ToneGenerator.TONE_PROP_BEEP2, 20)
    }

    private fun playTone(toneType: Int, durationMs: Int) {
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val settings = settingsRepository.getSettings().first()
                if (settings.soundEnabled) {
                    toneGenerator?.startTone(toneType, durationMs)
                }
            } catch (_: Exception) {
            }
        }
    }
}
