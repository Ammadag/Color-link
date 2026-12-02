package com.example.colorlink

import androidx.compose.ui.window.ComposeUIViewController
import com.example.colorlink.di.initKoin
import platform.UIKit.UIViewController

private var isKoinStarted = false

@Suppress("FunctionName", "unused") // called from Swift: MainViewControllerKt.MainViewController()
fun MainViewController(): UIViewController {
    if (!isKoinStarted) {
        initKoin()
        isKoinStarted = true
    }
    return ComposeUIViewController { App() }
}
