package com.example.colorlink.data.accessibility

import platform.UIKit.UIAccessibilityShouldDifferentiateWithoutColor

actual fun isDifferentiateWithoutColorEnabled(): Boolean = UIAccessibilityShouldDifferentiateWithoutColor()
