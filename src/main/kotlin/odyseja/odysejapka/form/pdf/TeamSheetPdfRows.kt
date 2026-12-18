package odyseja.odysejapka.form.pdf

import odyseja.odysejapka.form.sheet.DtSheetEntry
import odyseja.odysejapka.form.sheet.TeamSheet

/** The team sheet laid out as rows of the printed form. Scores are read from the sheet, never computed here. */
data class TeamSheetPdfRows(
    val dt: List<Row>,
    val style: List<Row>,
    val penalties: List<Row>,
) {
    data class Row(
        val name: String,
        val score: Double?,
        val noElement: Boolean = false,
        val isSectionHeader: Boolean = false,
    )

    companion object {
        private const val OVERTIME_NAME = "Przekroczenie regulaminowego czasu"
        private const val OVERTIME_TRANSLATION = "Over time limit"

        /**
         * DT entries are flattened:
         * - section: a header row, then its entries,
         * - scoring group: one row worth the sum of its entries, which are not listed,
         * - top level rows are numbered "1.", their children "a.", deeper ones not at all.
         */
        fun of(sheet: TeamSheet, english: Boolean = false): TeamSheetPdfRows {
            fun name(name: String, translation: String?) =
                if (english) translation?.takeIf { it.isNotBlank() } ?: name else name

            fun dtRows(entry: DtSheetEntry, level: Int, index: Int): List<Row> {
                val prefix = when (level) {
                    0 -> "${entry.sortIndex + 1}."
                    1 -> "${'a' + index}."
                    else -> ""
                }
                val label = listOf(prefix, name(entry.name, entry.translation)).filter { it.isNotEmpty() }.joinToString(" ")
                return when (entry) {
                    is DtSheetEntry.Scoring -> listOf(Row(label, entry.score, noElement = entry.noElement))
                    is DtSheetEntry.Group -> listOf(Row(label, entry.score))
                    is DtSheetEntry.Section -> listOf(Row(label, null, isSectionHeader = true)) +
                            entry.entries.flatMapIndexed { i, child -> dtRows(child, level + 1, i) }
                }
            }

            return TeamSheetPdfRows(
                dt = sheet.dtEntries.flatMapIndexed { i, entry -> dtRows(entry, 0, i) },
                style = sheet.styleEntries.map { Row(name(it.entry.name, it.entry.translation), it.score) },
                penalties = sheet.penaltyEntries.map { Row(name(it.entry.name, it.entry.translation), it.points?.toDouble()) } +
                        listOfNotNull(sheet.overtimePoints?.let { Row(name(OVERTIME_NAME, OVERTIME_TRANSLATION), it.toDouble()) }),
            )
        }
    }
}
