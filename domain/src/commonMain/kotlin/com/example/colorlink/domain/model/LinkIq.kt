package com.example.colorlink.domain.model

enum class LinkIqTier(val minIq: Int, val label: String) {
    Curious(0, "Curious"),
    Sharp(90, "Sharp"),
    Clever(110, "Clever"),
    Brilliant(130, "Brilliant"),
    Genius(150, "Genius");

    companion object {
        fun tierFor(iq: Int): LinkIqTier {
            return entries.lastOrNull { iq >= it.minIq } ?: Curious
        }
    }
}
