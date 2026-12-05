package com.example.colorlink.core.audio

import com.example.colorlink.core.resources.Res
import com.example.colorlink.domain.repository.SettingsRepository
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import platform.AVFAudio.AVAudioPlayer
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryAmbient
import platform.Foundation.NSData
import platform.Foundation.dataWithBytes

@OptIn(ExperimentalForeignApi::class)
class IosAudioController(
    private val settingsRepository: SettingsRepository
) : AudioController {

    private var soundEnabled = true
    private val players = mutableMapOf<String, AVAudioPlayer>()

    init {
        val session = AVAudioSession.sharedInstance()
        session.setCategory(AVAudioSessionCategoryAmbient, error = null)

        CoroutineScope(Dispatchers.Main).launch {
            settingsRepository.getSettings().collectLatest { settings ->
                soundEnabled = settings.soundEnabled
            }
        }

        CoroutineScope(Dispatchers.Main).launch {
            val soundNames = listOf(
                "tap", "click", "connect_1", "connect_2", "connect_3",
                "connect_4", "connect_5", "connect_6", "undo", "mixer", "win", "star"
            )
            soundNames.forEach { name ->
                try {
                    val bytes = Res.readBytes("files/sounds/$name.wav")
                    val nsData = bytesToNsData(bytes)
                    val player = AVAudioPlayer(data = nsData, error = null)
                    player.prepareToPlay()
                    players[name] = player
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun bytesToNsData(bytes: ByteArray): NSData {
        return bytes.usePinned { pinned ->
            NSData.dataWithBytes(pinned.addressOf(0), bytes.size.toULong())
        }
    }

    private fun play(name: String) {
        if (!soundEnabled) return
        val player = players[name] ?: return
        player.currentTime = 0.0
        player.play()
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
