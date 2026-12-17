package odyseja.odysejapka.form

import odyseja.odysejapka.OdysejaDsl
import odyseja.odysejapka.city.CityEntity
import odyseja.odysejapka.city.KonkursLevel
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.security.test.context.support.WithMockUser
import java.util.concurrent.atomic.AtomicInteger

@WithMockUser(username = "testuser", roles = ["ADMINISTRATOR"])
abstract class FormTestBase : OdysejaDsl() {

    @Autowired
    lateinit var teamResultService: TeamResultService

    fun defineForm(problem: Int = PROBLEM_ID, block: FormDefinitionBuilder.() -> Unit): FormData {
        formClient.setFormData(problem, formDefinition(block))
        return getForm(problem)
    }

    fun getForm(problem: Int = PROBLEM_ID): FormData = formClient.getFormData(problem)

    fun city(level: KonkursLevel = KonkursLevel.FINAL): CityEntity =
        createCity("Miasto ${cityCounter.incrementAndGet()}-${System.nanoTime()}", level)

    fun judges(city: CityEntity, dtA: Int = 1, dtB: Int = 1, style: Int = 1, problem: Int = PROBLEM_ID) {
        formClient.setJudgeTeams(problem, listOf(JudgeTeam(problem, city.id, JudgeCount(dtA, dtB, style))))
    }

    fun team(city: CityEntity = city(), problem: Int = PROBLEM_ID, name: String = "Sample Team"): Team =
        Team(createPerformance(city.id, team = name, problem = problem), problem)

    inner class Team(val performanceId: Int, val problem: Int) {

        fun submit(block: ResultsBuilder.() -> Unit = {}) {
            val request = ResultsBuilder(getForm(problem)).apply(block).build()
            formClient.setTeamResults(performanceId, request, null)
        }

        fun sheet(): TeamForm = formClient.getTeamResults(performanceId, null)

        fun approve() = formClient.approveForm(performanceId, null)

        fun toggleRanatra(): Boolean = formClient.toggleRanatra(performanceId, null).getValue("ranatra")

        /** What is persisted for this performance: form state, approval and raw scores. */
        fun stored(): TeamResultEntity = teamResultService.getTeamResult(performanceId)

        val state: FormState get() = stored().formState

        fun pdfPreviewStatus(): Int = controllerClientFactory.respondingClient(FormController::class.java)
            .executeConsumer { it.getTeamFormPdf(performanceId, null) }
            .mockHttpServletResponse.status
    }

    companion object {
        private val cityCounter = AtomicInteger()
    }
}
