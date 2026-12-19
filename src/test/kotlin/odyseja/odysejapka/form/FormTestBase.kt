package odyseja.odysejapka.form

import odyseja.odysejapka.OdysejaDsl
import odyseja.odysejapka.city.CityEntity
import odyseja.odysejapka.city.KonkursLevel
import odyseja.odysejapka.form.definition.JudgeCount
import odyseja.odysejapka.competitor.GroupJudgeCount
import odyseja.odysejapka.competitor.SetJudgeCountsRequest
import odyseja.odysejapka.spontan.GroupId
import odyseja.odysejapka.form.definition.ProblemForm
import odyseja.odysejapka.form.sheet.SheetSummary
import odyseja.odysejapka.form.sheet.TeamSheet
import odyseja.odysejapka.form.sheet.TeamSheetService
import odyseja.odysejapka.form.sheet.TeamSheetView
import odyseja.odysejapka.form.submission.FormState
import odyseja.odysejapka.form.submission.TeamResultEntity
import odyseja.odysejapka.form.submission.TeamResultService
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.security.test.context.support.WithMockUser
import java.util.concurrent.atomic.AtomicInteger

@WithMockUser(username = "testuser", roles = ["ADMINISTRATOR"])
abstract class FormTestBase : OdysejaDsl() {

    @Autowired
    lateinit var teamResultService: TeamResultService

    @Autowired
    lateinit var teamSheetService: TeamSheetService

    fun defineForm(problem: Int = PROBLEM_ID, block: FormDefinitionBuilder.() -> Unit): ProblemForm {
        formClient.setFormData(problem, formDefinition(block))
        return getForm(problem)
    }

    fun getForm(problem: Int = PROBLEM_ID): ProblemForm = formClient.getFormData(problem)

    fun city(level: KonkursLevel = KonkursLevel.FINAL): CityEntity =
        createCity("Miasto ${cityCounter.incrementAndGet()}-${System.nanoTime()}", level)

    /** Judge counts of the competitor group that [team] puts its performance in (age 1, no league by default). */
    fun judges(
        city: CityEntity, dtA: Int = 1, dtB: Int = 1, style: Int = 1,
        problem: Int = PROBLEM_ID, age: Int = 1, league: String = "",
    ) {
        competitorGroupClient.setJudgeCounts(
            city.id,
            SetJudgeCountsRequest(listOf(GroupJudgeCount(GroupId(problem, age, league), JudgeCount(dtA, dtB, style))))
        )
    }

    fun team(city: CityEntity = city(), problem: Int = PROBLEM_ID, name: String = "Sample Team"): Team =
        Team(createPerformance(city.id, team = name, problem = problem), problem)

    inner class Team(val performanceId: Int, val problem: Int) {

        fun submit(block: ResultsBuilder.() -> Unit = {}) {
            val request = ResultsBuilder(getForm(problem)).apply(block).build()
            formClient.setTeamResults(performanceId, request, null)
        }

        /** The sheet with its issues and approval status, as the API returns it. */
        fun view(): TeamSheetView = formClient.getTeamResults(performanceId, null)

        fun sheet(): TeamSheet = view().sheet

        fun approve() = formClient.approveForm(performanceId, null)

        fun toggleRanatra(): Boolean = formClient.toggleRanatra(performanceId, null).getValue("ranatra")

        /** What is persisted for this performance. */
        fun stored(): TeamResultEntity = teamResultService.getTeamResult(performanceId)

        /** Scores and state as the dashboard and the results (RAK) see them. */
        fun summary(): SheetSummary = teamSheetService.summaries(listOf(performanceId)).getValue(performanceId)

        val state: FormState get() = view().state

        fun pdfPreviewStatus(): Int = controllerClientFactory.respondingClient(FormController::class.java)
            .executeConsumer { it.getTeamFormPdf(performanceId, null) }
            .mockHttpServletResponse.status
    }

    companion object {
        private val cityCounter = AtomicInteger()
    }
}
