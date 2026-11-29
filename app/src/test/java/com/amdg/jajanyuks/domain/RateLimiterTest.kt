package com.amdg.jajanyuks.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RateLimiterTest {
    @Test
    fun allowsMaxPerWindowThenFreesUp() {
        val limiter = RateLimiter(max = 2, windowMillis = 60_000)
        assertTrue(limiter.tryAcquire(0))
        assertTrue(limiter.tryAcquire(10_000))
        assertFalse(limiter.tryAcquire(20_000)) // 3rd within a minute
        assertTrue(limiter.tryAcquire(60_000)) // the first one has expired
    }
}
