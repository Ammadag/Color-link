package com.example.colorlink.core.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.colorlink.domain.repository.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AndroidHapticsController(
    private val context: Context,
    private val settingsRepository: SettingsRepository
) : HapticsController {

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    override fun vibrateLight() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrate(VibrationEffect.createOneShot(20, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            vibrateLegacy(20)
        }
    }

    override fun vibrateSuccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK))
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrate(VibrationEffect.createOneShot(60, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            vibrateLegacy(60)
        }
    }

    private fun vibrate(effect: VibrationEffect) {
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val settings = settingsRepository.getSettings().first()
                if (settings.hapticsEnabled) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        vibrator?.vibrate(effect)
                    }
                }
            } catch (_: Exception) {
            }
        }
    }

    private fun vibrateLegacy(millis: Long) {
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val settings = settingsRepository.getSettings().first()
                if (settings.hapticsEnabled) {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(millis)
                }
            } catch (_: Exception) {
            }
        }
    }
}
