package odyseja.odysejapka.rak

import odyseja.odysejapka.gad.Team
import odyseja.odysejapka.pdf.TypstRenderer
import odyseja.odysejapka.problem.ProblemService
import org.springframework.stereotype.Service
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/** Final results of a competition as a PDF, one page (or more, for big groups) per problem and age group. */
@Service
class ResultsPdfService(
    private val problemService: ProblemService,
    private val typst: TypstRenderer
) {

    fun generatePdf(teams: List<Team>, isRegion: Boolean = false, contestName: String? = null): ByteArray =
        typst.render("results.typ", data(teams, isRegion, contestName, Int.MAX_VALUE))

    fun generateShortPdf(teams: List<Team>, isRegion: Boolean = false, contestName: String? = null): ByteArray =
        typst.render("results.typ", data(teams, isRegion, contestName, SHORT_MAX_PLACE))

    private fun data(teams: List<Team>, isRegion: Boolean, contestName: String?, maxPlace: Int): Map<String, Any> {
        val groups = RakCalculator().calculateScores(teams, isRegion)
            .sortedWith(compareBy({ it.problem }, { it.division }))
            .flatMap { splitLargeGroup(it) }
            .map { group -> group.copy(teamScores = group.teamScores.filter { it.place <= maxPlace }) }
            .filter { it.teamScores.isNotEmpty() }
        val problems = problemService.getProblems().filterNotNull()
        return mapOf(
            "contestName" to (contestName?.takeIf { it.isNotBlank() } ?: DEFAULT_CONTEST_NAME),
            "groups" to groups.map { group ->
                val problemName = problems.find { it.id == group.problem }?.name?.takeIf { it.isNotBlank() }
                    ?: "Problem ${group.problem}"
                mapOf(
                    "problem" to group.problem,
                    "division" to group.division,
                    "problemName" to problemName,
                    "showWeight" to (group.problem == BALSA_PROBLEM),
                    "teams" to group.teamScores.map { toRow(it, group.problem) },
                )
            },
        )
    }

    private fun splitLargeGroup(group: FinalScoreGroup): List<FinalScoreGroup> {
        if (group.teamScores.size <= 20) return listOf(group)
        return group.teamScores.chunked(20).map { teamScores ->
            FinalScoreGroup(
                problem = group.problem,
                division = group.division,
                league = group.league,
                teamScores = teamScores
            )
        }
    }

    private fun toRow(score: FinalTeamScore, problem: Int): Map<String, Any> {
        val showWeight = problem == BALSA_PROBLEM
        val penalty = score.team.penaltyScore ?: 0f
        return mapOf(
            "place" to score.place,
            "winner" to score.isWinner,
            "ranatra" to score.team.ranatra,
            "team" to score.team.shortTeamName,
            "city" to score.team.city,
            "weightHeld" to if (showWeight) num(score.team.weightHeld ?: 0f) else "",
            "balsaScore" to if (showWeight) num(score.balsaScore) else "",
            "longTerm" to num(score.longTermScore),
            "style" to num(score.styleScore),
            "spontaneous" to num(score.spontaneousScore),
            "total" to num(score.total),
            "rawLongTerm" to num(score.team.longTermScore ?: 0f),
            "rawStyle" to num(score.team.styleScore ?: 0f),
            "rawSpontaneous" to num(score.team.spontaneousScore ?: 0f),
            "penalty" to integer(penalty),
            "hasPenalty" to (penalty != 0f),
        )
    }

    private fun num(value: Float) = num(value.toDouble())
    private fun num(value: Double): String = DecimalFormat("0.00", SYMBOLS).format(value)
    private fun integer(value: Float): String = DecimalFormat("0", SYMBOLS).format(value.toDouble())

    private companion object {
        const val BALSA_PROBLEM = 4
        const val SHORT_MAX_PLACE = 4
        const val DEFAULT_CONTEST_NAME = "34. Ogólnopolski Finał Odysei Umysłu"
        val SYMBOLS = DecimalFormatSymbols(Locale.forLanguageTag("pl-PL"))
    }
}
