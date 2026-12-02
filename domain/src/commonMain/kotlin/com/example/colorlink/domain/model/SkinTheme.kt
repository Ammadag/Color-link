package com.example.colorlink.domain.model

enum class DotSkin(val id: String, val title: String, val priceCoins: Int) {
    CLASSIC("classic", "Classic", 0),
    NEON_GLOW("neon_glow", "Neon Glow", 100),
    GEM("gem", "Gem", 200);

    companion object {
        fun fromId(id: String): DotSkin = entries.find { it.id == id } ?: CLASSIC
    }
}

enum class BoardTheme(val id: String, val title: String, val priceCoins: Int) {
    CLASSIC("classic", "Classic", 0),
    MIDNIGHT("midnight", "Midnight", 150),
    PAPER("paper", "Paper", 250);

    companion object {
        fun fromId(id: String): BoardTheme = entries.find { it.id == id } ?: CLASSIC
    }
}
