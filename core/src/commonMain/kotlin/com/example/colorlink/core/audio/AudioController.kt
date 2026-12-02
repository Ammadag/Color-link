package com.example.colorlink.core.audio

interface AudioController {
    fun playPathStart()
    fun playPathConnect()
    fun playLevelWin()
    fun playButtonClick()
}

class NoOpAudioController : AudioController {
    override fun playPathStart() {}
    override fun playPathConnect() {}
    override fun playLevelWin() {}
    override fun playButtonClick() {}
}
