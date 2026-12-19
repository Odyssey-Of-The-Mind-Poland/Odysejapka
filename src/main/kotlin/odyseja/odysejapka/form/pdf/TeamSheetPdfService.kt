package odyseja.odysejapka.form.pdf

import odyseja.odysejapka.form.sheet.TeamSheet
import odyseja.odysejapka.pdf.TypstRenderer
import org.springframework.stereotype.Service
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

@Service
class TeamSheetPdfService(
    private val typst: TypstRenderer
) {

    fun generatePdf(sheet: TeamSheet, english: Boolean = false): ByteArray =
        typst.render("team-form.typ", data(sheet, english))

    private fun data(sheet: TeamSheet, english: Boolean): Map<String, Any?> {
        val rows = TeamSheetPdfRows.of(sheet, english)
        val scores = sheet.scores
        val format = formatter(english)
        val labels = if (english) Labels.EN else Labels.PL

        fun row(row: TeamSheetPdfRows.Row, penalty: Boolean = false, number: Int? = null): Map<String, Any?> {
            val received = when {
                row.isSectionHeader -> ""
                row.noElement -> labels.noElement
                row.flagged -> labels.yes
                row.score == null -> "—"
                penalty && row.score != 0.0 -> "−" + format(row.score)
                else -> format(row.score)
            }
            return mapOf(
                "name" to if (number != null) "$number. ${row.name}" else row.name,
                "possible" to row.possible,
                "score" to received,
                "section" to row.isSectionHeader,
                "muted" to (row.noElement || row.score == null && !row.flagged),
                "comment" to row.comment,
            )
        }

        return mapOf(
            "labels" to labels.toMap(),
            "teamName" to sheet.performance.teamName,
            "cityName" to sheet.performance.cityName,
            "problem" to sheet.performance.problem,
            "age" to sheet.performance.age,
            "performanceAt" to sheet.performanceAt,
            "performanceTime" to sheet.performanceTime.takeUnless { it.isZero() }?.toString().orEmpty(),
            "dt" to rows.dt.map { row(it) },
            "dtSum" to format(scores.dt),
            "style" to rows.style.mapIndexed { i, it -> row(it, number = i + 1) },
            "styleSum" to format(scores.style),
            "penalties" to rows.penalties.mapIndexed { i, it -> row(it, penalty = true, number = i + 1) },
            "penaltySum" to (if (scores.penalty > 0) "−" else "") + format(scores.penalty),
        )
    }

    /** Polish sheets use the decimal comma, English ones the point. */
    private fun formatter(english: Boolean): (Double) -> String {
        val symbols = DecimalFormatSymbols(if (english) Locale.ENGLISH else Locale.forLanguageTag("pl-PL"))
        val decimal = DecimalFormat("0.00", symbols)
        return { value -> decimal.format(value) }
    }

    private class Labels(
        val dt: String, val style: String, val penalties: String,
        val entry: String, val possiblePoints: String, val receivedPoints: String,
        val possiblePenalty: String, val givenPenalty: String,
        val sumDt: String, val sumStyle: String, val sumPenalties: String,
        val performanceAt: String, val duration: String, val minutes: String,
        val problem: String, val ageGroup: String, val noElement: String, val yes: String,
        val comment: String, val footer: String,
    ) {
        fun toMap() = mapOf(
            "dt" to dt, "style" to style, "penalties" to penalties,
            "entry" to entry, "possiblePoints" to possiblePoints, "receivedPoints" to receivedPoints,
            "possiblePenalty" to possiblePenalty, "givenPenalty" to givenPenalty,
            "sumDt" to sumDt, "sumStyle" to sumStyle, "sumPenalties" to sumPenalties,
            "performanceAt" to performanceAt, "duration" to duration, "minutes" to minutes,
            "problem" to problem, "ageGroup" to ageGroup, "comment" to comment, "footer" to footer,
        )

        companion object {
            val PL = Labels(
                dt = "Długoterminowe (DT)", style = "Styl", penalties = "Punkty karne",
                entry = "Wpis", possiblePoints = "Możliwe punkty", receivedPoints = "Otrzymane punkty",
                possiblePenalty = "Możliwa kara", givenPenalty = "Naliczona kara",
                sumDt = "SUMA PUNKTÓW ZA ROZWIĄZANIE PROBLEMU", sumStyle = "SUMA PUNKTÓW ZA STYL",
                sumPenalties = "SUMA PUNKTÓW KARNYCH",
                performanceAt = "Godzina występu", duration = "Czas trwania", minutes = "min",
                problem = "Problem", ageGroup = "Grupa wiekowa", noElement = "brak elementu", yes = "tak",
                comment = "Komentarz", footer = "FORMULARZ",
            )
            val EN = Labels(
                dt = "Long-term (LT)", style = "Style", penalties = "Penalties",
                entry = "Entry", possiblePoints = "Possible points", receivedPoints = "Points awarded",
                possiblePenalty = "Possible penalty", givenPenalty = "Penalty given",
                sumDt = "LONG-TERM TOTAL", sumStyle = "STYLE TOTAL", sumPenalties = "PENALTIES TOTAL",
                performanceAt = "Performance time", duration = "Duration", minutes = "min",
                problem = "Problem", ageGroup = "Age division", noElement = "no element", yes = "yes",
                comment = "Comment", footer = "SCORE SHEET",
            )
        }
    }
}
