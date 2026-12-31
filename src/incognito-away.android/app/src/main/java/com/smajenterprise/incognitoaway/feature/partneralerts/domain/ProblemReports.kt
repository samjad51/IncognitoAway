package com.smajenterprise.incognitoaway.feature.partneralerts.domain

/**
 * Which problems the partner has been told about, by ProtectionProblem.key. Kept apart from the phone's own alerts,
 * because opening Home counts as the user having seen a problem, but not the partner.
 */
data class ProblemReports(
    /** Told about, and not fixed since. */
    val open: Set<String> = emptySet(),
    /** When each problem was last reported. */
    val reportedAt: Map<String, Long> = emptyMap()
) {
    /**
     * The problems to report now, and the reports to save. One that keeps coming and going is reported once a day.
     * If it's back but was reported too recently, it isn't marked open, so it's reported later if it lasts.
     */
    fun update(current: Set<String>, now: Long): Pair<Set<String>, ProblemReports> {
        // A time in the future means the clock was moved back, so it can't be relied on.
        val recent = reportedAt.filterValues { now - it in 0 until REPEAT_AFTER_MS }
        val due = current - open - recent.keys
        return due to ProblemReports((open intersect current) + due, recent + due.associateWith { now })
    }

    companion object {
        private const val REPEAT_AFTER_MS = 24 * 60 * 60 * 1000L
    }
}
