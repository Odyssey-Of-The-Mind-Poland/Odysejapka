package odyseja.odysejapka.form.sheet.rules

import odyseja.odysejapka.form.sheet.Issue
import odyseja.odysejapka.form.sheet.StyleSheetEntry

object AllStyleJudgesRequired : StyleEntryRule() {
    override val name = "all-judges-required"

    override fun check(id: Long, entry: StyleSheetEntry): Issue? {
        if (entry.scores.values.none { it == null }) return null
        return missing(id, "Wszyscy sędziowie muszą przyznać punkty")
    }
}
