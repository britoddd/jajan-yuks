package com.amdg.jajanyuks.domain

import com.amdg.jajanyuks.ui.components.formatStars
import com.amdg.jajanyuks.ui.components.starsText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RatingTest {
    @Test
    fun noRatingsMeansNoSummary() {
        assertNull(summarizeRatings(emptyList()))
    }

    @Test
    fun averagesStarsAndCountsBuyers() {
        val summary = summarizeRatings(listOf(5, 4, 4))!!
        assertEquals(4.333, summary.average, 0.001)
        assertEquals(3, summary.count)
        assertEquals("4,3", formatStars(summary.average))
    }

    @Test
    fun starsTextFillsGivenStars() {
        assertEquals("★★★★☆", starsText(4))
        assertEquals("★☆☆☆☆", starsText(1))
    }
}
