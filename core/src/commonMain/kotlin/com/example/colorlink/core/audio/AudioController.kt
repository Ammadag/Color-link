package com.example.colorlink.core.audio

interface AudioController {
    fun playPathStart()
    fun playPathConnect(linkIndex: Int)
    fun playUndo()
    fun playMixer()
    fun playLevelWin()
    fun playStar()
    fun playButtonClick()
}

class NoOpAudioController : AudioController {
    override fun playPathStart() {}
    override fun playPathConnect(linkIndex: Int) {}
    override fun playUndo() {}
    override fun playMixer() {}
    override fun playLevelWin() {}
    override fun playStar() {}
    override fun playButtonClick() {}
}
