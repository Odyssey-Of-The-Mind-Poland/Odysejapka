package odyseja.odysejapka.form.sheet.rules

import odyseja.odysejapka.form.sheet.Issue
import odyseja.odysejapka.form.sheet.TeamSheet
import odyseja.odysejapka.problem.ProblemType

object PerformanceAtRequired : SheetRule {
    override val name = "performance-at-required"

    override fun check(sheet: TeamSheet): List<Issue> {
        if (sheet.performanceAt.isNotBlank()) return emptyList()
        return listOf(missing(Issue.Field.PERFORMANCE_AT, "Godzina występu jest wymagana"))
    }
}

object PerformanceTimeRequired : SheetRule {
    override val name = "performance-time-required"

    override fun check(sheet: TeamSheet): List<Issue> {
        if (!sheet.performanceTime.isZero()) return emptyList()
        return listOf(missing(Issue.Field.PERFORMANCE_TIME, "Czas trwania występu jest wymagany"))
    }
}

object PerformanceSecondsValid : SheetRule {
    override val name = "performance-seconds-invalid"

    override fun check(sheet: TeamSheet): List<Issue> {
        if (sheet.performanceTime.seconds in 0..59) return emptyList()
        return listOf(error(Issue.Field.PERFORMANCE_TIME, "Należy wpisać poprawną liczbę sekund"))
    }
}

/** Performances longer than the problem type allows. */
object PerformanceDurationLimit : SheetRule {
    override val name = "performance-duration-too-long"

    override fun check(sheet: TeamSheet): List<Issue> {
        val problemType = ProblemType.of(sheet.performance.problem)
        val maxSeconds = problemType.maxPerformanceSeconds ?: return emptyList()
        if (sheet.performanceTime.toSeconds() <= maxSeconds) return emptyList()
        return listOf(error(Issue.Field.PERFORMANCE_TIME, message(problemType)))
    }

    private fun message(problemType: ProblemType) = when (problemType) {
        ProblemType.TECHNICAL -> "Problemy techniczne mogą trwać maksymalnie 8:00"
        ProblemType.ARTISTIC -> "Problemy humanistyczne mogą trwać maksymalnie 9:00"
        ProblemType.PRIMARY -> ""
    }
}
