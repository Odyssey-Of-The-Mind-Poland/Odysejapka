package odyseja.odysejapka.rak

import odyseja.odysejapka.gad.Team
import odyseja.odysejapka.city.CityService
import odyseja.odysejapka.form.sheet.SheetSummary
import odyseja.odysejapka.form.sheet.TeamSheetService
import odyseja.odysejapka.form.submission.TeamResultEntity
import odyseja.odysejapka.form.submission.TeamResultService
import odyseja.odysejapka.spontan.SpontanResultEntity
import odyseja.odysejapka.spontan.SpontanResultService
import odyseja.odysejapka.timetable.PerformanceEntity
import odyseja.odysejapka.timetable.PerformanceService
import org.springframework.stereotype.Service

data class ResultsStatusResponse(
    val totalPerformances: Int,
    val unapprovedForms: List<String>,
    val missingSpontans: List<String>
)

@Service
class CityResultsService(
    private val teamResultService: TeamResultService,
    private val spontanResultService: SpontanResultService,
    private val cityService: CityService,
    private val latexGeneratorService: LatexGeneratorService,
    private val performanceService: PerformanceService,
    private val teamSheetService: TeamSheetService,
) {

    fun getResultsStatus(cityId: Int): ResultsStatusResponse {
        val (performances, teamResults, spontanResults) = fetchResults(cityId)

        val unapprovedForms = performances.filter { perf ->
            val tr = teamResults[perf.id]
            tr == null || !tr.approved
        }.map { it.team }

        val missingSpontans = performances.filter { perf ->
            val sr = spontanResults[perf.id]
            sr == null || sr.rawSpontan == null
        }.map { it.team }

        return ResultsStatusResponse(
            totalPerformances = performances.size,
            unapprovedForms = unapprovedForms,
            missingSpontans = missingSpontans
        )
    }

    fun generateResultsPdf(cityId: Int): ByteArray {
        val city = cityService.getCity(cityId)
        val isRegion = !city.name.equals("finał", ignoreCase = true)
        val teams = buildTeamsFromDb(cityId, city.name)
        return latexGeneratorService.generatePdf(teams, isRegion, city.name)
    }

    private fun buildTeamsFromDb(cityId: Int, cityName: String): List<Team> {
        val (performances, teamResults, spontanResults) = fetchResults(cityId)
        // Current scores, whether approved or not.
        val sheets = teamSheetService.summaries(performances.map { it.id })

        return performances.map { perf ->
            mapToTeam(perf, teamResults[perf.id], sheets[perf.id], spontanResults[perf.id], cityName)
        }
    }

    private fun fetchResults(cityId: Int): Triple<List<PerformanceEntity>, Map<Int, TeamResultEntity>, Map<Int, SpontanResultEntity>> {
        val performances = performanceService.getPerformanceEntitiesByCity(cityId)
            .filter { !it.isExcludedFromScoring() }
        val performanceIds = performances.map { it.id }

        val teamResults = teamResultService.getTeamResults(performanceIds)
            .associateBy { it.performanceId }
        val spontanResults = spontanResultService.getSpontanResults(performanceIds)
            .associateBy { it.performanceId }
        return Triple(performances, teamResults, spontanResults)
    }

    private fun mapToTeam(
        perf: PerformanceEntity,
        tr: TeamResultEntity?,
        sheet: SheetSummary?,
        sr: SpontanResultEntity?,
        cityName: String
    ): Team {
        val scores = sheet?.scores
        val problem = perf.problemEntity.id
        val age = perf.ageEntity.id
        return Team(
            performanceHour = perf.performance,
            spontanHour = perf.spontan,
            code = "P${problem}G${age}",
            membershipNumber = "DB",
            league = perf.league ?: "",
            part = (perf.part ?: 0).toString(),
            teamName = perf.team,
            shortTeamName = perf.team,
            city = cityName,
            zspRow = perf.zspRow ?: 0,
            day = perf.performanceDay,
            stage = perf.stageEntity.number,
            zspSheet = perf.zspSheet,
            longTermScore = scores?.dt?.toFloat(),
            styleScore = scores?.style?.toFloat(),
            penaltyScore = scores?.penalty?.toFloat(),
            weightHeld = scores?.weight?.toFloat(),
            spontaneousScore = sr?.rawSpontan?.toFloat(),
            ranatra = tr?.ranatra ?: false
        )
    }
}
