package odyseja.odysejapka.form.pdf

import odyseja.odysejapka.form.definition.OvertimeRule
import odyseja.odysejapka.form.definition.PenaltyEntry
import odyseja.odysejapka.form.definition.ScoringRule
import odyseja.odysejapka.form.definition.ScoringType
import odyseja.odysejapka.form.sheet.DtSheetEntry
import odyseja.odysejapka.form.sheet.PenaltySheetEntry
import odyseja.odysejapka.form.sheet.TeamSheet
import odyseja.odysejapka.util.PolishCase
import odyseja.odysejapka.util.declineInPolish

/** The team sheet laid out as rows of the printed form. Scores are read from the sheet, never computed here. */
data class TeamSheetPdfRows(
    val dt: List<Row>,
    val style: List<Row>,
    val penalties: List<Row>,
) {
    /**
     * [possible] is what is specified in the scoring brackets. It should reflect the actual scoring in the problem.
     * [comment] is the judges' explanation for penalties. A `null` [score] means nothing was entered.
     */
    data class Row(
        val name: String,
        val score: Double?,
        val noElement: Boolean = false,
        val isSectionHeader: Boolean = false,
        val possible: String = "",
        val comment: String? = null,
        /** A penalty without points that was given (zero balsa). */
        val flagged: Boolean = false,
    )

    companion object {
        private const val MINUS = "−"
        private const val STYLE_RANGE = "1 do 10 punktów"

        /**
         * DT entries are flattened:
         * - section: a header row, then its entries,
         * - scoring group: one row worth the sum of its entries, which are not listed,
         * - top level rows are numbered "1.", their children "a.", deeper ones not at all.
         *
         * Every penalty the problem defines gets a row, even when it was not given.
         */
        fun of(sheet: TeamSheet, english: Boolean = false): TeamSheetPdfRows {
            fun name(name: String, translation: String?) =
                if (english) translation?.takeIf { it.isNotBlank() } ?: name else name

            val isFo = sheet.performance.isFo

            fun dtRows(entry: DtSheetEntry, level: Int, index: Int): List<Row> {
                val prefix = when (level) {
                    0 -> "${entry.sortIndex + 1}."
                    1 -> "${'a' + index}."
                    else -> ""
                }
                val label = listOf(prefix, name(entry.name, entry.translation)).filter { it.isNotEmpty() }.joinToString(" ")
                return when (entry) {
                    is DtSheetEntry.Scoring -> listOf(
                        Row(
                            label, entry.score, noElement = entry.noElement,
                            possible = possible(entry.scoring),
                            comment = entry.noElementComment?.takeIf { entry.noElement && it.isNotBlank() },
                        )
                    )
                    is DtSheetEntry.Group -> listOf(Row(label, entry.score, possible = groupPossible(entry, isFo, english)))
                    is DtSheetEntry.Section -> listOf(Row(label, null, isSectionHeader = true)) +
                            entry.entries.flatMapIndexed { i, child -> dtRows(child, level + 1, i) }
                }
            }

            return TeamSheetPdfRows(
                dt = sheet.dtEntries.flatMapIndexed { i, entry -> dtRows(entry, 0, i) },
                style = sheet.styleEntries.map { Row(name(it.entry.name, it.entry.translation), it.score, possible = STYLE_RANGE) },
                penalties = penaltyRows(sheet, english, ::name),
            )
        }

        private fun penaltyRows(sheet: TeamSheet, english: Boolean, name: (String, String?) -> String): List<Row> {
            fun row(entry: PenaltyEntry, given: PenaltySheetEntry?) = Row(
                name = name(entry.name, entry.translation),
                score = given?.let { if (entry is PenaltyEntry.ZeroBalsa) null else it.points?.toDouble() },
                possible = possible(entry, english),
                comment = if (entry is PenaltyEntry.Overtime) given?.points?.let { overtimeComment(sheet, english) }
                else given?.comment?.takeIf { it.isNotBlank() },
                flagged = given?.zeroBalsa == true,
            )

            val availableIds = sheet.availablePenalties.mapNotNull { it.id }.toSet()
            val fromDefinition = sheet.availablePenalties.flatMap { available ->
                val given = sheet.penaltyEntries.filter {
                    it.entry.id == available.id && (it.isTouched() || it.entry is PenaltyEntry.Overtime)
                }
                if (given.isEmpty()) listOf(row(available, null)) else given.map { row(available, it) }
            }
            val others = sheet.penaltyEntries.filter { it.entry.id !in availableIds && it.entry !is PenaltyEntry.Overtime }.map { row(it.entry, it) }
            return fromDefinition + others
        }

        private fun overtimeComment(sheet: TeamSheet, english: Boolean): String {
            val over = sheet.performanceTime.toSeconds() - OvertimeRule.REGULAR_SECONDS
            return if (english) "Performance time ${sheet.performanceTime}, $over s over the limit"
            else "Czas występu ${sheet.performanceTime}, przekroczenie o $over s"
        }

        private fun overtimePossible(rule: OvertimeRule, english: Boolean): String {
            val seconds = number(rule.seconds)
            val max = "$MINUS${OvertimeRule.MAX_POINTS}"
            return if (english) "$MINUS${rule.points} for every $seconds seconds or fraction thereof over 8 minutes (max $max)"
            else "$MINUS${rule.points} ${
                "punkt".declineInPolish(rule.points, PolishCase.NOMINATIVE)} za ${
                    "każdą ".declineInPolish("każde ","każde ",rule.seconds.toInt())} ${
                        "napoczętą ".declineInPolish("napoczęte ", "napoczęte ", rule.seconds.toInt())} $seconds ${
                            "sekunda".declineInPolish(rule.seconds.toInt(), PolishCase.ACCUSATIVE)} powyżej 8 minut (maks. $max)"
        }

        private fun possible(rule: ScoringRule): String = when (rule.scoringType) {
            ScoringType.OBJECTIVE -> rule.objectiveBucket?.buckets?.joinToString("; ")
                ?.replace(Regex("; ([^;]*)$"), " albo $1 ") +
                    "punkt".declineInPolish(rule.objectiveBucket?.buckets?.last() ?: 0, PolishCase.NOMINATIVE)
                        .orEmpty()
            ScoringType.SUBJECTIVE -> rule.subjectiveRange?.displayName
                ?.replace(Regex("-([0-9]+)"), " do $1 ") +
                    "punkt".declineInPolish(
                        rule.subjectiveRange?.displayName?.split("-")?.last()?.toInt(),
                        PolishCase.NOMINATIVE
                    ).orEmpty()
        }

        private fun maxPossible(rule: ScoringRule, isFo: Boolean): Int = when (rule.scoringType) {
            ScoringType.OBJECTIVE -> rule.objectiveBucket?.buckets?.max() ?: 0
            ScoringType.SUBJECTIVE -> rule.subjectiveRange?.let { if (isFo) it.foRanges.max else it.frValues.values.max() } ?: 0
        }

        private fun groupPossible(group: DtSheetEntry.Group, isFo: Boolean, english: Boolean): String {
            fun max(entry: DtSheetEntry): Int = when (entry) {
                is DtSheetEntry.Scoring -> maxPossible(entry.scoring, isFo)
                is DtSheetEntry.Group -> entry.entries.sumOf(::max)
                is DtSheetEntry.Section -> entry.entries.sumOf(::max)
            }
            return (if (english) "max " else "maks. ") + group.entries.sumOf(::max)
        }

        private fun possible(entry: PenaltyEntry, english: Boolean): String = when (entry) {
            is PenaltyEntry.Range -> "$MINUS${number(entry.penaltyRange.min)} ${if (english) "to" else "do"} $MINUS${number(entry.penaltyRange.max)} " +
                    "punkt".declineInPolish(entry.penaltyRange.max.toInt(), PolishCase.GENITIVE)
            is PenaltyEntry.Discrete -> entry.penaltyDiscrete.values.joinToString("; ") { "$MINUS${number(it)}" }
            is PenaltyEntry.Single -> "$MINUS${number(entry.penaltySingle.value)} " +
                    "punkt".declineInPolish(entry.penaltySingle.value.toInt(), PolishCase.NOMINATIVE)
            is PenaltyEntry.ZeroBalsa -> ""
            is PenaltyEntry.Overtime -> overtimePossible(entry.penaltyOvertime, english)
        }

        private fun number(value: Double): String =
            if (value % 1.0 == 0.0) value.toLong().toString() else value.toString().replace('.', ',')
    }
}
