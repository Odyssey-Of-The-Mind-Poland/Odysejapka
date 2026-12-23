package odyseja.odysejapka.form.sheet

import odyseja.odysejapka.form.definition.PenaltyEntry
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
        issues.any { it.severity == Issue.Severity.MISSING } -> FormState.IN_PROGRESS
        issues.any { it.severity == Issue.Severity.ANOMALY } -> FormState.ANOMALY
        else -> FormState.SCORED
    }

    /** [state] as shown on the teams list, with the number of errors or how far the sheet is filled in. */
    fun labelOf(state: FormState, sheet: TeamSheet, issues: List<Issue>): String = when (state) {
        FormState.ERROR -> "Błędy: ${issues.count { it.severity == Issue.Severity.ERROR }}"
        FormState.IN_PROGRESS -> "${state.label} ${progress(sheet, issues)}"
        else -> state.label
    }

    /**
     * Filled in and all positions to fill in: performance time of day and duration, every DT and style entry
     * and every given penalty.
     */
    private fun progress(sheet: TeamSheet, issues: List<Issue>): String {
        val total = 2 +
                sheet.allDtEntries().count { it is DtSheetEntry.Scoring } +
                sheet.styleEntries.size +
                sheet.penaltyEntries.count { it.entry !is PenaltyEntry.Overtime }
        val missing = issues.filter { it.severity == Issue.Severity.MISSING }
            .distinctBy { Triple(it.field, it.entryId, it.penaltyId) }
            .size
        return "${total - missing}/$total"
    }
}
