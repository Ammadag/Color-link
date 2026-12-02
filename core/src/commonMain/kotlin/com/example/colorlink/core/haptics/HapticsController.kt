package com.example.colorlink.core.haptics

interface HapticsController {
    fun vibrateLight()
    fun vibrateSuccess()
}

class NoOpHapticsController : HapticsController {
    override fun vibrateLight() {}
    override fun vibrateSuccess() {}
}
