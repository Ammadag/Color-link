package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.model.LinkIqTier
import kotlin.test.Test
import kotlin.test.assertEquals

class LinkIqTierTest {

    @Test
    fun tierForMapsCorrectly() {
        assertEquals(LinkIqTier.Curious, LinkIqTier.tierFor(89))
        assertEquals(LinkIqTier.Sharp, LinkIqTier.tierFor(90))
        assertEquals(LinkIqTier.Clever, LinkIqTier.tierFor(110))
        assertEquals(LinkIqTier.Brilliant, LinkIqTier.tierFor(130))
        assertEquals(LinkIqTier.Genius, LinkIqTier.tierFor(150))
    }
}
