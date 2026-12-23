package odyseja.odysejapka.dashboard

import odyseja.odysejapka.form.sheet.SheetSummary
import odyseja.odysejapka.form.submission.FormState
import odyseja.odysejapka.form.submission.TeamResultEntity
import odyseja.odysejapka.spontan.SpontanResultEntity
import odyseja.odysejapka.timetable.Performance
import odyseja.odysejapka.timetable.PerformanceGroup

data class TeamListPerformance(
    val id: Int,
    val city: String,
    val team: String,
    val problem: Int,
    val age: Int,
    val stage: Int,
    val performance: String,
    val performanceDay: String,
    val league: String?,
    val actualPerformanceAt: String? = null,
    val formState: String = FormState.NOT_SCORED.name,
    val formStateLabel: String = FormState.NOT_SCORED.label,
    val rawDt: Double? = null,
    val rawStyle: Double? = null,
    val rawPenalty: Double? = null,
    val rawWeight: Double? = null,
    val rawSpontan: Double? = null,
    val rawTotal: Double? = null,
    val ranatra: Boolean = false,
) {
    companion object {
        fun from(
            performance: Performance,
            teamResult: TeamResultEntity?,
            sheet: SheetSummary?,
            spontanResult: SpontanResultEntity? = null
        ): TeamListPerformance {
            val state = sheet?.state ?: FormState.NOT_SCORED
            val scores = sheet?.scores
            return TeamListPerformance(
                id = performance.id,
                city = performance.city,
                team = performance.team,
                problem = performance.problem,
                age = performance.age,
                stage = performance.stage,
                performance = performance.performance,
                performanceDay = performance.performanceDay,
                league = performance.league,
                actualPerformanceAt = teamResult?.performanceAt,
                formState = state.name,
                formStateLabel = sheet?.stateLabel ?: state.label,
                rawDt = scores?.dt,
                rawStyle = scores?.style,
                rawPenalty = scores?.penalty,
                rawWeight = scores?.weight,
                rawSpontan = spontanResult?.rawSpontan,
                rawTotal = scores?.total,
                ranatra = teamResult?.ranatra ?: false,
            )
        }
    }
}

data class TeamListGroup(
    val group: PerformanceGroup.Group,
    val performances: List<TeamListPerformance>
)
