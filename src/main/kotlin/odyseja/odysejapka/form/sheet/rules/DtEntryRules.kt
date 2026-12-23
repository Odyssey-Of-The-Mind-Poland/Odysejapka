package odyseja.odysejapka.form.sheet.rules

import odyseja.odysejapka.form.definition.ScoringType
import odyseja.odysejapka.form.sheet.DtSheetEntry
import odyseja.odysejapka.form.sheet.Issue

object NoElementSelected : DtEntryRule() {
    override val name = "no-element-selected"

    override fun check(entry: DtSheetEntry.Scoring): Issue? {
        if (!entry.noElement) return null
        return anomaly(entry.id, "Zaznaczono brak elementu")
    }
}

object NoElementCommentRequired : DtEntryRule() {
    override val name = "no-element-comment-required"

    override fun check(entry: DtSheetEntry.Scoring): Issue? {
        if (!entry.noElement) return null
        if (!entry.noElementComment.isNullOrBlank()) return null
        return missing(entry.id, "Komentarz jest wymagany gdy zaznaczono brak elementu")
    }
}

/** A missing element needs no scores. */
object AllDtJudgesRequired : DtEntryRule() {
    override val name = "all-judges-required"

    override fun check(entry: DtSheetEntry.Scoring): Issue? {
        if (entry.noElement) return null
        if (entry.judgeScores.none { it == null }) return null
        return missing(entry.id, "Wszyscy sędziowie muszą przyznać punkty")
    }
}

/** Objective entries are measured, so every judge must come to the same score. */
object ObjectiveSameScore : DtEntryRule() {
    override val name = "objective-same-score"

    override fun check(entry: DtSheetEntry.Scoring): Issue? {
        if (entry.noElement) return null
        if (entry.scoring.scoringType != ScoringType.OBJECTIVE) return null
        if (entry.judgeScores.filterNotNull().distinct().size <= 1) return null
        return error(entry.id, "Wszyscy sędziowie muszą przyznać tę samą liczbę punktów")
    }
}
