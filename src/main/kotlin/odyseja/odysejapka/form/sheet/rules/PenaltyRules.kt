package odyseja.odysejapka.form.sheet.rules

import odyseja.odysejapka.form.sheet.Issue
import odyseja.odysejapka.form.sheet.PenaltySheetEntry

object PenaltyPointsGiven : PenaltyEntryRule() {
    override val name = "penalty-points-given"

    override fun check(id: Long, entry: PenaltySheetEntry): Issue? {
        if (!entry.isGiven()) return null
        return anomaly(id, "Naliczono punkty karne")
    }
}

object PenaltyCommentRequired : PenaltyEntryRule() {
    override val name = "penalty-comment-required"

    override fun check(id: Long, entry: PenaltySheetEntry): Issue? {
        if (!entry.isGiven()) return null
        if (!entry.comment.isNullOrBlank()) return null
        return error(id, "Komentarz jest wymagany gdy kara jest naliczona")
    }
}
