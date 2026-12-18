package odyseja.odysejapka.problem

/**
 * @property maxPerformanceSeconds Longest allowed performance, `null` when there is no limit.
 */
enum class ProblemType(val maxPerformanceSeconds: Int?) {
    /**
     * Problem techniczny (standardowo 1, 2, 4)
     */
    TECHNICAL(8 * 60),

    /**
     * Problem humanistyczny (standardowo 3, 5)
     */
    ARTISTIC(9 * 60),

    /**
     * Problem dla Juniorów
     */
    PRIMARY(null);

    companion object {
        fun of(problemId: Int): ProblemType = when (problemId) {
            0 -> PRIMARY
            1, 2, 4 -> TECHNICAL
            else -> ARTISTIC
        }
    }
}
