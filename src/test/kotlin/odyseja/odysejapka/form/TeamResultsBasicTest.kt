package odyseja.odysejapka.form

import odyseja.odysejapka.OdysejaDsl
import org.assertj.core.api.Assertions
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.springframework.security.test.context.support.WithMockUser

@WithMockUser(username = "testuser", roles = ["ADMINISTRATOR"])
class TeamResultsBasicTest : OdysejaDsl() {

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

    @ParameterizedTest
    @CsvSource(useHeadersInDisplayName = true, textBlock = """
        PROBLEM,    MINUTES,    SECONDS,    CONTAINS,   ERROR_MESSAGE
        1,          8,          1,          true,       performance-duration-too-long
        3,          8,          1,          false,      performance-duration-too-long
        3,          9,          1,          true,       performance-duration-too-long
        1,          0,          0,          true,       performance-time-required
        1,          0,          61,         true,       performance-seconds-invalid""")
    fun `should return validation failures when duration is invalid`(
        problem: Int,
        minutes: Int,
        seconds: Int,
        contains: Boolean,
        error: String
    ) {
        val form = form(problem)
        setForm(problem, form.dtEntries, form.styleEntries, form.penaltyEntries)

        val city = createCity("Sierakowice")
        val performance = createPerformance(city.id, problem = problem)
        val request = PerformanceResultsRequest(
            results = listOf(),
            performanceAt = "12:00", // Bez tego test z 0 sekundami nie przejdzie, bo formularz jest pusty.
            performanceTime = TeamForm.PerformanceTime(minutes, seconds)
        )
        formClient.setTeamResults(performance, request, null)
        val errors = getTeamResults(performance).validationErrors

        if (contains) {
            Assertions.assertThat(errors.map { it.rule }).contains(error)
        }
        if (!contains) {
            Assertions.assertThat(errors.map { it.rule }).doesNotContain(error)
        }
    }
}