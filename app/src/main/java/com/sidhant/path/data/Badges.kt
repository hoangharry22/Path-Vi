package com.sidhant.path.data

/**
 * Badges are derived from records that only ever grow (lifetime steps, best day, best streak),
 * so an earned badge is never lost and nothing extra has to be stored.
 */
enum class BadgeCategory(val thresholds: List<Int>) {
    LIFETIME(listOf(10_000, 100_000, 500_000, 1_000_000, 5_000_000)),
    BEST_DAY(listOf(5_000, 10_000, 15_000, 20_000, 30_000)),
    STREAK(listOf(3, 7, 30, 100, 365))
}

data class BadgeProgress(val category: BadgeCategory, val value: Int) {
    val earnedCount: Int = category.thresholds.count { value >= it }

    /** Next threshold to reach, or null when every badge of the category is earned. */
    val next: Int? = category.thresholds.getOrNull(earnedCount)

    val remaining: Int = next?.let { it - value } ?: 0

    val fraction: Float = next?.let { (value.toFloat() / it).coerceIn(0f, 1f) } ?: 1f
}
