package odyseja.odysejapka.form

import odyseja.odysejapka.OdysejaDsl
import org.assertj.core.api.Assertions
import org.junit.jupiter.api.Test
import org.springframework.security.test.context.support.WithMockUser

@WithMockUser(username = "testuser", roles = ["ADMINISTRATOR"])
class TeamResultsPenaltyEntriesTest : OdysejaDsl() {

    @Test
    fun `should create overtime penalty entry when there is none`() {
        val artisticProblems = listOf(3, 5)

        for (problem in artisticProblems) {
            setForm(problem, listOf(), listOf(), listOf())
            val newForm = form(problem)
            val overtimeEntry = newForm.penaltyEntries.filter { it.penaltyType == PenaltyFormEntry.PenaltyType.OVERTIME }

            Assertions.assertThat(overtimeEntry.size).isEqualTo(1)
            Assertions.assertThat(overtimeEntry[0].penaltyType).isEqualTo(PenaltyFormEntry.PenaltyType.OVERTIME)
            Assertions.assertThat(overtimeEntry[0].penaltyOvertime).isNotNull
            Assertions.assertThat(overtimeEntry[0].penaltyOvertime!!.points).isEqualTo(1)
            Assertions.assertThat(overtimeEntry[0].penaltyOvertime!!.seconds).isEqualTo(2.0)
            Assertions.assertThat(overtimeEntry[0].name).isEqualTo("Przekroczenie regulaminowego czasu")
            Assertions.assertThat(overtimeEntry[0].translation).isEqualTo("Over time limit")
        }
    }

    @Test
    fun `should not create overtime penalty entry when there is one`() {
        val (dt, style, penalty) = form(3)
        val oldOvertimeEntry = penalty.find { it.penaltyType == PenaltyFormEntry.PenaltyType.OVERTIME }
        Assertions.assertThat(oldOvertimeEntry).isNotNull

        setForm(3, dt, style, penalty)
        val newOvertimeEntry = form(3).penaltyEntries.find { it.penaltyType == PenaltyFormEntry.PenaltyType.OVERTIME }
        Assertions.assertThat(oldOvertimeEntry === newOvertimeEntry)
    }

    @Test
    fun `should not create overtime penalty for technical problems`() {
        val technicalProblems = listOf(1, 2, 4)
        for (problem in technicalProblems) {
        setForm(problem, listOf(), listOf(), listOf())
        val newForm = form(problem)
        val overtimeEntry = newForm.penaltyEntries.filter { it.penaltyType == PenaltyFormEntry.PenaltyType.OVERTIME }

        Assertions.assertThat(overtimeEntry).isEmpty()
        }
    }

    @Test
    fun `should calculate overtime penalty`() {
        val city = createCity("Zadłużno")
        setForm(3, listOf(), listOf(), listOf(
            PenaltyFormEntry(
                id = null,
                name = "Przekroczenie regulaminowego czasu",
                type = PenaltyFormEntry.EntryType.PENALTY,
                penaltyType = PenaltyFormEntry.PenaltyType.OVERTIME,
                penaltyOvertime = PenaltyFormEntry.OvertimeData(1, 2.0)
            )
        ))

        val performance = createPerformance(city.id, problem = 3)
        val results = PerformanceResultsRequest(listOf(),
            performanceAt = "12:00",
            performanceTime = TeamForm.PerformanceTime(8, 7)
        )

        formClient.setTeamResults(performance, results, null)
        val retrievedResults = getTeamResults(performance)
        Assertions.assertThat(retrievedResults.penaltyEntries).isNotEmpty

        val overtimePenalty = retrievedResults.penaltyEntries.find {
            it.entry.penaltyType == PenaltyFormEntry.PenaltyType.OVERTIME
        }
        Assertions.assertThat(overtimePenalty).isNotNull
        Assertions.assertThat(overtimePenalty!!.result).isEqualTo(4)
    }

    @Test
    fun `should not assign more than 30 overtime points`() {
        val city = createCity("Maksymilianów")
        val form = form(3)
        setForm(3, listOf(), listOf(), form.penaltyEntries)

        val performance = createPerformance(city.id, problem = 3)
        val results = PerformanceResultsRequest(listOf(),
            performanceTime = TeamForm.PerformanceTime(10, 0)
        )
        formClient.setTeamResults(performance, results, null)
        val retrievedResults = getTeamResults(performance)
        Assertions.assertThat(retrievedResults.penaltyEntries).isNotEmpty

        val overtimePenalty = retrievedResults.penaltyEntries.find {
            it.entry.penaltyType == PenaltyFormEntry.PenaltyType.OVERTIME
        }
        Assertions.assertThat(overtimePenalty).isNotNull
        Assertions.assertThat(overtimePenalty?.result).isNotEqualTo(60)
        Assertions.assertThat(overtimePenalty?.result).isEqualTo(30)
    }
}

