package odyseja.odysejapka.form.sheet.rules

import odyseja.odysejapka.form.sheet.DtSheetEntry
import odyseja.odysejapka.form.sheet.Issue
import odyseja.odysejapka.form.sheet.PenaltySheetEntry
import odyseja.odysejapka.form.sheet.StyleSheetEntry
import odyseja.odysejapka.form.sheet.TeamSheet

/** One validation or anomaly rule of a team sheet. Only checked on sheets with something entered. */
interface SheetRule {
    /** Identifies the rule in [Issue.rule]. */
    val name: String

    fun check(sheet: TeamSheet): List<Issue>

    fun error(field: Issue.Field, message: String) = Issue(field, null, name, message, Issue.Severity.ERROR)
    fun error(entryId: Long, message: String) = Issue(Issue.Field.ENTRY, entryId, name, message, Issue.Severity.ERROR)
    fun missing(field: Issue.Field, message: String) = Issue(field, null, name, message, Issue.Severity.MISSING)
    fun missing(entryId: Long, message: String) = Issue(Issue.Field.ENTRY, entryId, name, message, Issue.Severity.MISSING)
    fun missing(penalty: PenaltySheetEntry, message: String) = penaltyIssue(penalty, message, Issue.Severity.MISSING)
    fun anomaly(entryId: Long, message: String) = Issue(Issue.Field.ENTRY, entryId, name, message, Issue.Severity.ANOMALY)
    fun error(penalty: PenaltySheetEntry, message: String) = penaltyIssue(penalty, message, Issue.Severity.ERROR)
    fun anomaly(penalty: PenaltySheetEntry, message: String) = penaltyIssue(penalty, message, Issue.Severity.ANOMALY)

    private fun penaltyIssue(penalty: PenaltySheetEntry, message: String, severity: Issue.Severity) =
        Issue(Issue.Field.PENALTY, penalty.entry.id, name, message, severity, penaltyId = penalty.id)
}

/** A rule checked on each scored DT entry, including those inside sections and groups. */
abstract class DtEntryRule : SheetRule {
    final override fun check(sheet: TeamSheet): List<Issue> =
        sheet.allDtEntries().filterIsInstance<DtSheetEntry.Scoring>().mapNotNull(::check)

    abstract fun check(entry: DtSheetEntry.Scoring): Issue?
}

/** A rule checked on each style entry. */
abstract class StyleEntryRule : SheetRule {
    final override fun check(sheet: TeamSheet): List<Issue> = sheet.styleEntries.mapNotNull { entry ->
        entry.entry.id?.let { check(it, entry) }
    }

    abstract fun check(id: Long, entry: StyleSheetEntry): Issue?
}

/** A rule checked on each given penalty. */
abstract class PenaltyEntryRule : SheetRule {
    final override fun check(sheet: TeamSheet): List<Issue> = sheet.penaltyEntries.mapNotNull(::check)

    abstract fun check(entry: PenaltySheetEntry): Issue?
}
