package odyseja.odysejapka.form

import odyseja.odysejapka.OdysejaDsl
import org.assertj.core.api.Assertions
import org.junit.jupiter.api.Test
import org.springframework.security.test.context.support.WithMockUser

@WithMockUser(username = "testuser", roles = ["ADMINISTRATOR"])
class FormTeamResultsBasicTest : OdysejaDsl() {

    @Test
    fun `should add new team results and fetch them`() {
        val (dtId, styleId, _) = seedDefaultFormWithIds()
        val city = createCity("Rzeszów")
        val perfId = createPerformance(city.id)

        setTeamResults(perfId, listOf(
            performanceResult(dtId, 50),
            performanceResult(styleId, 30, judgeType = JudgeType.STYLE)
        ))

        val saved = getTeamResults(perfId)
        val allEntries = saved.dtEntries.size + saved.styleEntries.size + saved.penaltyEntries.size
        Assertions.assertThat(allEntries).isEqualTo(3) // All form entries (dt, style, penalty)
        val dtEntry = saved.dtEntries.first { it.entry.id == dtId }
        val styleEntry = saved.styleEntries.first { it.entry.id == styleId }
        Assertions.assertThat(dtEntry.results[JudgeType.DT_A]).containsEntry(1, 50L)
        Assertions.assertThat(styleEntry.results[JudgeType.STYLE]).containsEntry(1, 30L)
    }

    @Test
    fun `should update existing result and add another judge`() {
        val (dtId, styleId, _) = seedDefaultFormWithIds()
        val city = createCity("Gdynia")

        setJudgeTeams(
            listOf(JudgeTeam(PROBLEM_ID, city.id, JudgeCount(2, 2, 2)))
        )
        
        val perfId = createPerformance(city.id)

        setTeamResults(perfId, listOf(
            performanceResult(dtId, 10),
            performanceResult(styleId, 20, judgeType = JudgeType.STYLE)
        ))

        setTeamResults(perfId, listOf(
            performanceResult(dtId, 15),
            performanceResult(styleId, 22, judge = 2, judgeType = JudgeType.STYLE),
            performanceResult(styleId, 20, judgeType = JudgeType.STYLE)
        ))

        val after = getTeamResults(perfId)
        val allEntries = after.dtEntries.size + after.styleEntries.size + after.penaltyEntries.size

        Assertions.assertThat(allEntries).isEqualTo(3) // All form entries (dt, style, penalty)
        val dtEntry = after.dtEntries.first { it.entry.id == dtId }
        val styleEntry = after.styleEntries.first { it.entry.id == styleId }
        Assertions.assertThat(dtEntry.results[JudgeType.DT_A]?.keys).containsExactlyInAnyOrder(1, 2)
        Assertions.assertThat(dtEntry.results[JudgeType.DT_A]).containsEntry(1, 15L)
        Assertions.assertThat(styleEntry.results[JudgeType.STYLE]?.keys).containsExactlyInAnyOrder(1, 2)
        Assertions.assertThat(styleEntry.results[JudgeType.STYLE]).containsEntry(1, 20L)
        Assertions.assertThat(styleEntry.results[JudgeType.STYLE]).containsEntry(2, 22L)
    }

    @Test
    fun `should be idempotent when sending unchanged values`() {
        val (dtId, styleId, _) = seedDefaultFormWithIds()
        val city = createCity("Białystok")
        val perfId = createPerformance(city.id)

        val payload = listOf(
            performanceResult(dtId, 44),
            performanceResult(styleId, 66, judgeType = JudgeType.STYLE)
        )

        setTeamResults(perfId, payload)
        val first = getTeamResults(perfId)
        val firstAll = first.dtEntries.size + first.styleEntries.size + first.penaltyEntries.size
        Assertions.assertThat(firstAll).isEqualTo(3) // All form entries (dt, style, penalty)

        setTeamResults(perfId, payload)
        val second = getTeamResults(perfId)
        val secondAll = second.dtEntries.size + second.styleEntries.size + second.penaltyEntries.size
        Assertions.assertThat(secondAll).isEqualTo(3)
        val dtEntry = second.dtEntries.first { it.entry.id == dtId }
        val styleEntry = second.styleEntries.first { it.entry.id == styleId }
        Assertions.assertThat(dtEntry.results[JudgeType.DT_A]).containsEntry(1, 44L)
        Assertions.assertThat(styleEntry.results[JudgeType.STYLE]).containsEntry(1, 66L)
    }

    @Test
    fun `empty payload is a no-op`() {
        seedDefaultFormWithIds()
        val city = createCity("Słupsk")
        val perfId = createPerformance(city.id)

        setTeamResults(perfId, emptyList())

        val after = getTeamResults(perfId)
        val allEntries = after.dtEntries.size + after.styleEntries.size + after.penaltyEntries.size
        Assertions.assertThat(allEntries).isEqualTo(3) // All form entries (dt, style, penalty) but with null judge results
        Assertions.assertThat(after.dtEntries.all { 
            it.results[JudgeType.DT_A]?.values?.all { it == null } == true && 
            it.results[JudgeType.DT_B]?.values?.all { it == null } == true 
        }).isTrue()
        Assertions.assertThat(after.styleEntries.all { it.results[JudgeType.STYLE]?.values?.all { it == null } == true }).isTrue()
        Assertions.assertThat(after.penaltyEntries.all { it.result == null }).isTrue()
    }

    @Test
    fun `should accept time and duration inputs`() {
        val city = createCity("Sopot")
        val perfId = createPerformance(city.id)

        val request = PerformanceResultsRequest(
            problem = PROBLEM_ID,
            results = listOf(),
            performanceAt = "12:00",
            performanceTime = TeamForm.PerformanceTime(8, 0)
        )

        formClient.setTeamResults(perfId, request, null)
        val results = getTeamResults(perfId)

        Assertions.assertThat(results.performanceAt).isEqualTo("12:00")
        Assertions.assertThat(results.performanceTime).isEqualTo(TeamForm.PerformanceTime(8, 0))
        Assertions.assertThat(results.performanceTime.toSeconds()).isEqualTo(8*60)
        Assertions.assertThat(results.performanceTime.toTimeString()).isEqualTo("8:00")
    }

    @Test
    fun `should return validation failures when duration is invalid`() {
        val form1 = form(1)
        val form3 = form(3)
        setForm(1, form1.dtEntries, form1.styleEntries, form1.penaltyEntries)
        setForm(3, form3.dtEntries, form3.styleEntries, form3.penaltyEntries)

        val city = createCity("Sierakowice")
        val perfTech = createPerformance(city.id, problem = 1)
        val perfArtGood = createPerformance(city.id, problem = 3)
        val perfArtBad = createPerformance(city.id, problem = 3)
        val perfZero = createPerformance(city.id, problem = PROBLEM_ID)
        val perfInvalidSeconds = createPerformance(city.id, problem = PROBLEM_ID)

        val requestTech = PerformanceResultsRequest(
            problem = 1,
            results = listOf(),
            performanceTime = TeamForm.PerformanceTime(8, 1)
        )
        val requestArtGood = PerformanceResultsRequest(
            problem = 3,
            results = listOf(),
            performanceTime = TeamForm.PerformanceTime(8, 1)
        )
        val requestArtBad = PerformanceResultsRequest(
            problem = 3,
            results = listOf(),
            performanceTime = TeamForm.PerformanceTime(9, 1)
        )
        val requestZero = PerformanceResultsRequest(
            problem = PROBLEM_ID,
            results = listOf(),
            performanceAt = "12:00", // Bez tego walidacja zostanie pominięta, bo wyniki są puste
            performanceTime = TeamForm.PerformanceTime(0, 0)
        )
        val requestInvalidSeconds = PerformanceResultsRequest(
            problem = PROBLEM_ID,
            results = listOf(),
            performanceTime = TeamForm.PerformanceTime(1, 61)
        )

        formClient.setTeamResults(perfTech, requestTech, null)
        formClient.setTeamResults(perfArtGood, requestArtGood, null)
        formClient.setTeamResults(perfArtBad, requestArtBad, null)
        formClient.setTeamResults(perfZero, requestZero, null)
        formClient.setTeamResults(perfInvalidSeconds, requestInvalidSeconds, null)

        val errorsTech = getTeamResults(perfTech).validationErrors
        val errorsArtGood = getTeamResults(perfArtGood).validationErrors
        val errorsArtBad = getTeamResults(perfArtBad).validationErrors
        val errorsZero = getTeamResults(perfZero).validationErrors
        val errorsInvalidSeconds = getTeamResults(perfInvalidSeconds).validationErrors

        Assertions.assertThat(errorsTech.map { it.rule }).contains("performance-duration-too-long")
        Assertions.assertThat(errorsArtGood.map { it.rule }).doesNotContain("performance-duration-too-long")
        Assertions.assertThat(errorsArtBad.map { it.rule }).contains("performance-duration-too-long")
        Assertions.assertThat(errorsZero.map { it.rule }).contains("performance-time-required")
        Assertions.assertThat(errorsInvalidSeconds.map { it.rule }).contains("performance-seconds-invalid")
    }
}