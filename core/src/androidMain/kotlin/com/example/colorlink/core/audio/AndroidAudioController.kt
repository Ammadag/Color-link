package com.example.colorlink.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.example.colorlink.core.resources.Res
import com.example.colorlink.domain.repository.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.io.File

class AndroidAudioController(
    private val context: Context,
    private val settingsRepository: SettingsRepository
) : AudioController {

    private var soundEnabled = true
    private val soundPool: SoundPool
    private val soundMap = mutableMapOf<String, Int>()

    init {
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        soundPool = SoundPool.Builder()
            .setMaxStreams(4)
            .setAudioAttributes(audioAttributes)
            .build()

        CoroutineScope(Dispatchers.IO).launch {
            settingsRepository.getSettings().collectLatest { settings ->
                soundEnabled = settings.soundEnabled
            }
        }

        CoroutineScope(Dispatchers.IO).launch {
            val soundFiles = listOf(
                "tap", "click", "connect_1", "connect_2", "connect_3",
                "connect_4", "connect_5", "connect_6", "undo", "mixer", "win", "star"
            )
            val cacheDir = File(context.cacheDir, "sounds").apply { mkdirs() }

            soundFiles.forEach { name ->
                try {
                    val file = File(cacheDir, "$name.wav")
                    if (!file.exists()) {
                        val bytes = Res.readBytes("files/sounds/$name.wav")
                        file.writeBytes(bytes)
                    }
                    val soundId = soundPool.load(file.absolutePath, 1)
                    soundMap[name] = soundId
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun play(name: String) {
        if (!soundEnabled) return
        val soundId = soundMap[name] ?: return
        soundPool.play(soundId, 0.8f, 0.8f, 1, 0, 1.0f)
    }

    override fun playPathStart() {
        play("tap")
    }

    override fun playPathConnect(linkIndex: Int) {
        val clampedIndex = linkIndex.coerceIn(1, 6)
        play("connect_$clampedIndex")
    }

    override fun playUndo() {
        play("undo")
    }

    override fun playMixer() {
        play("mixer")
    }

    override fun playLevelWin() {
        play("win")
    }

    override fun playStar() {
        play("star")
    }

    override fun playButtonClick() {
        play("click")
    }
}
