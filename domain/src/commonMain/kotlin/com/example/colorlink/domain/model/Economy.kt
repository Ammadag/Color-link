package com.example.colorlink.domain.model

object Economy {
    const val STARTING_HINTS = 5
    const val LEVEL_COMPLETE_COINS = 10      // first completion only
    const val COINS_PER_NEW_STAR = 5         // for each star above the previous best
    const val PACK_BONUS_COINS = 50          // once per pack, when every level in it is completed
    const val HINT_PRICE_COINS = 50
    const val DAILY_FREE_HINTS = 1           // claimable once per calendar day
    const val STREAK_MILESTONE_DAYS = 7
    const val STREAK_MILESTONE_COINS = 100   // every 7th consecutive day
    const val DAILY_PUZZLE_COINS = 30         // first solve of today's daily puzzle
}
