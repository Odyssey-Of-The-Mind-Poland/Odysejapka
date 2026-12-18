package odyseja.odysejapka.form.sheet.rules

import odyseja.odysejapka.form.sheet.Issue
import odyseja.odysejapka.form.sheet.TeamSheet
import odyseja.odysejapka.form.sheet.WeightHeld

/** Problem 4: weights are added starting from the 2.5 kg one. */
object FirstWeightHeld : SheetRule {
    override val name = "weight-held-first-must-be-2.5"

    override fun check(sheet: TeamSheet): List<Issue> {
        val first = sheet.weightHeld?.weights?.firstOrNull() ?: return emptyList()
        if (first == WeightHeld.FIRST_WEIGHT) return emptyList()
        return listOf(error(Issue.Field.WEIGHT_HELD, "Pierwszy ciężar musi wynosić 2,5 kg"))
    }
}

object WeightHeldAllowedValues : SheetRule {
    override val name = "weight-held-invalid-value"

    override fun check(sheet: TeamSheet): List<Issue> {
        val weights = sheet.weightHeld?.weights ?: return emptyList()
        val invalid = weights.firstOrNull { it !in WeightHeld.ALLOWED_WEIGHTS } ?: return emptyList()
        return listOf(error(Issue.Field.WEIGHT_HELD, "Niedozwolona wartość ciężaru: $invalid"))
    }
}
