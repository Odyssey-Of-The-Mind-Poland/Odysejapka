package odyseja.odysejapka.form.sheet

import odyseja.odysejapka.form.sheet.rules.AllDtJudgesRequired
import odyseja.odysejapka.form.sheet.rules.AllStyleJudgesRequired
import odyseja.odysejapka.form.sheet.rules.FirstWeightHeld
import odyseja.odysejapka.form.sheet.rules.NoElementCommentRequired
import odyseja.odysejapka.form.sheet.rules.NoElementSelected
import odyseja.odysejapka.form.sheet.rules.ObjectiveSameScore
import odyseja.odysejapka.form.sheet.rules.PenaltyCommentRequired
import odyseja.odysejapka.form.sheet.rules.PenaltyPointsGiven
import odyseja.odysejapka.form.sheet.rules.PerformanceAtRequired
import odyseja.odysejapka.form.sheet.rules.PerformanceDurationLimit
import odyseja.odysejapka.form.sheet.rules.PerformanceSecondsValid
import odyseja.odysejapka.form.sheet.rules.PerformanceTimeRequired
import odyseja.odysejapka.form.sheet.rules.SheetRule
import odyseja.odysejapka.form.sheet.rules.WeightHeldAllowedValues
import odyseja.odysejapka.form.submission.FormState

/** All rules a team sheet is checked against. An empty sheet has no issues. */
object SheetRules {

    val all: List<SheetRule> = listOf(
        PerformanceAtRequired,
        PerformanceTimeRequired,
        PerformanceSecondsValid,
        PerformanceDurationLimit,
        NoElementSelected,
        NoElementCommentRequired,
        AllDtJudgesRequired,
        ObjectiveSameScore,
        AllStyleJudgesRequired,
        PenaltyPointsGiven,
        PenaltyCommentRequired,
        FirstWeightHeld,
        WeightHeldAllowedValues,
    )

    fun check(sheet: TeamSheet): List<Issue> =
        if (sheet.isEmpty()) emptyList() else all.flatMap { it.check(sheet) }

    fun stateOf(sheet: TeamSheet, issues: List<Issue>, approved: Boolean): FormState = when {
        approved -> FormState.APPROVED
        sheet.isEmpty() -> FormState.NOT_SCORED
        issues.any { it.severity == Issue.Severity.ERROR } -> FormState.ERROR
        issues.any { it.severity == Issue.Severity.ANOMALY } -> FormState.ANOMALY
        else -> FormState.SCORED
    }
}
