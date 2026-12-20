package com.quicksilver.launcher.data

/**
 * Fast, allocation-light fuzzy scorer for instant app drawer filtering.
 * Prioritizes:
 * 1. Exact prefix matches
 * 2. Word-boundary / acronym matches (e.g. "yt" -> "YouTube", "gm" -> "Google Maps")
 * 3. Contiguous substring matches
 * 4. Ordered subsequence matches
 */
object FuzzyMatcher {

    /**
     * Returns a positive score if [query] matches [target], or null if it does not match.
     * Higher scores indicate stronger matches.
     */
    fun score(query: String, target: String, fuzzy: Boolean = true): Int? {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return 0
        val t = target.lowercase()
        if (t.isEmpty()) return null

        // Exact match
        if (t == q) return 10_000

        // Prefix match
        if (t.startsWith(q)) {
            return 5_000 - (t.length - q.length).coerceAtMost(500)
        }

        // Contiguous substring match
        val subIndex = t.indexOf(q)
        if (subIndex >= 0) {
            val isWordBoundary = subIndex == 0 || !t[subIndex - 1].isLetterOrDigit()
            val boundaryBonus = if (isWordBoundary) 1_200 else 0
            return 2_500 + boundaryBonus - subIndex * 10
        }

        if (!fuzzy) return null

        // Subsequence match with word-boundary & consecutive-run bonuses
        var qi = 0
        var score = 500
        var consecutive = 0
        var firstMatchIndex = -1

        for (ti in t.indices) {
            if (t[ti] == q[qi]) {
                if (firstMatchIndex == -1) firstMatchIndex = ti
                val isBoundary = ti == 0 || !t[ti - 1].isLetterOrDigit() ||
                    (ti < target.length && target[ti].isUpperCase() && !target[ti - 1].isUpperCase())
                if (isBoundary) score += 180
                if (consecutive > 0) score += 90 * consecutive
                consecutive++
                qi++
                if (qi == q.length) break
            } else {
                consecutive = 0
            }
        }

        if (qi < q.length) return null

        // Favor tighter matches near the start of the label
        return (score - firstMatchIndex * 8 - (t.length - q.length)).coerceAtLeast(1)
    }

    fun <T> filterAndRank(
        items: List<T>,
        query: String,
        fuzzy: Boolean = true,
        labelSelector: (T) -> String
    ): List<T> {
        if (query.isBlank()) return items
        return items
            .mapNotNull { item ->
                val s = score(query, labelSelector(item), fuzzy = fuzzy)
                if (s != null) Pair(item, s) else null
            }
            .sortedWith(
                compareByDescending<Pair<T, Int>> { it.second }
                    .thenBy { labelSelector(it.first).lowercase() }
            )
            .map { it.first }
    }
}
