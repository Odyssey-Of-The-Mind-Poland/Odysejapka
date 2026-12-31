package odyseja.odysejapka.form.sheet

import odyseja.odysejapka.form.definition.DtEntry
import odyseja.odysejapka.form.definition.JudgeCount
import odyseja.odysejapka.form.definition.PenaltyEntry
import odyseja.odysejapka.form.definition.ProblemForm
import odyseja.odysejapka.form.submission.Submission

/** Fills the problem's form with what the judges entered. Entries without an id are skipped. */
object TeamSheetAssembler {

    const val BALSA_PROBLEM = 4

    fun assemble(
        performance: PerformanceInfo,
        form: ProblemForm,
        submission: Submission,
        judges: JudgeCount,
        performanceAt: String = "",
        performanceTime: PerformanceTime = PerformanceTime.ZERO,
    ) = TeamSheet(
        performance = performance,
        judges = judges,
        performanceAt = performanceAt,
        performanceTime = performanceTime,
        dtEntries = form.dtEntries.mapNotNull { dtEntry(it, submission, judges) },
        styleEntries = form.styleEntries.filter { it.id != null }.map { entry ->
            val input = submission.style[entry.id] ?: Submission.StyleInput()
            StyleSheetEntry(entry, slots(judges.style, input.scores), input.styleName)
        },
        availablePenalties = form.penaltyEntries,
        penaltyEntries = form.penaltyEntries.flatMap { penaltyEntries(it, submission, performanceTime) },
        weightHeld = if (performance.problem == BALSA_PROBLEM) WeightHeld(submission.weightsHeld) else null,
    )

    private fun penaltyEntries(entry: PenaltyEntry, submission: Submission, performanceTime: PerformanceTime) = when {
        // Not entered by judges: computed from the performance time, and only once it was exceeded.
        entry is PenaltyEntry.Overtime -> listOfNotNull(
            entry.penaltyOvertime.pointsFor(performanceTime.toSeconds())
                ?.let { PenaltySheetEntry("overtime-${entry.id}", entry, it) }
        )
        entry.id == null -> emptyList()
        else -> (submission.penalties[entry.id] ?: listOf()).map {
            PenaltySheetEntry(it.id, entry, it.points, it.zeroBalsa, it.comment)
        }
    }

    private fun dtEntry(entry: DtEntry, submission: Submission, judges: JudgeCount): DtSheetEntry? {
        val id = entry.id ?: return null
        return when (entry) {
            is DtEntry.Scoring -> {
                val input = submission.dt[id] ?: Submission.DtInput()
                DtSheetEntry.Scoring(
                    id = id, name = entry.name, translation = entry.translation, sortIndex = entry.sortIndex,
                    scoring = entry.scoring,
                    a = if (entry.scoring.judges.a) slots(judges.dtA, input.a) else emptyMap(),
                    b = if (entry.scoring.judges.b) slots(judges.dtB, input.b) else emptyMap(),
                    noElement = input.noElement,
                    noElementComment = input.comment.takeIf { input.noElement },
                )
            }

            is DtEntry.Section -> DtSheetEntry.Section(
                id, entry.name, entry.translation, entry.sortIndex,
                entry.entries.mapNotNull { dtEntry(it, submission, judges) }
            )

            is DtEntry.Group -> DtSheetEntry.Group(
                id, entry.name, entry.translation, entry.sortIndex,
                entry.entries.mapNotNull { dtEntry(it, submission, judges) },
                entry.scoring ?: entry.update().scoring!!, entry.subjectiveRange, entry.objectiveBucket
            )
        }
    }

    /** One slot per judge of the team; scores of judges beyond it are dropped. */
    private fun slots(judgeCount: Int, scores: Map<Int, Long>): Map<Int, Long?> =
        (1..judgeCount).associateWith { scores[it] }
}
