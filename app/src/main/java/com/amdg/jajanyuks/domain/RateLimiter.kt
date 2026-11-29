package com.amdg.jajanyuks.domain

// Allows at most `max` actions in any `windowMillis`. Used to slow down browsing other areas.
// ponytail: in-app only (a modified app can skip it); real protection needs a server-side check.
class RateLimiter(private val max: Int, private val windowMillis: Long) {
    // `ArrayDeque` = a list that is cheap to add to at the end and remove from the front.
    private val times = ArrayDeque<Long>()

    // Returns true and records the action if it is allowed right now.
    fun tryAcquire(now: Long = System.currentTimeMillis()): Boolean {
        while (times.isNotEmpty() && now - times.first() >= windowMillis) times.removeFirst()
        if (times.size >= max) return false
        times.addLast(now)
        return true
    }
}
