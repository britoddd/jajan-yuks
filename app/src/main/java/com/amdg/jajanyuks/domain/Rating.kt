package com.amdg.jajanyuks.domain

const val MAX_STARS = 5

// Average stars and how many buyers rated. Null when nobody has rated yet.
data class RatingSummary(val average: Double, val count: Int)

fun summarizeRatings(stars: List<Int>): RatingSummary? =
    if (stars.isEmpty()) null else RatingSummary(stars.average(), stars.size)
