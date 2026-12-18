package odyseja.odysejapka.form

import odyseja.odysejapka.form.definition.JudgeCount
import odyseja.odysejapka.form.definition.JudgeTeam
import odyseja.odysejapka.form.definition.JudgeTeamRepository
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired

class JudgeTeamTest : FormTestBase() {

    @Autowired
    lateinit var judgeTeamRepository: JudgeTeamRepository

    private fun judgeCount(cityId: Int, problem: Int = PROBLEM_ID) = formClient.getJudgeCount(problem, cityId)

    private fun judgeTeams(problem: Int = PROBLEM_ID) = formClient.getJudgeTeams(problem)

    @Test
    fun `city without a judge team has one judge of each kind`() {
        val city = city()

        assertThat(judgeCount(city.id)).isEqualTo(JudgeCount(1, 1, 1))
    }

    @Test
    fun `sets judge team for a city`() {
        val city = city()

        judges(city, dtA = 2, dtB = 1, style = 3)

        assertThat(judgeCount(city.id)).isEqualTo(JudgeCount(2, 1, 3))
        assertThat(judgeTeams()).contains(JudgeTeam(PROBLEM_ID, city.id, JudgeCount(2, 1, 3)))
    }

    @Test
    fun `updates judge team`() {
        val city = city()
        judges(city, dtA = 2, dtB = 2, style = 2)

        judges(city, dtA = 1, dtB = 3, style = 1)

        assertThat(judgeCount(city.id)).isEqualTo(JudgeCount(1, 3, 1))
    }

    @Test
    fun `sets judge teams of several cities at once`() {
        val first = city()
        val second = city()

        formClient.setJudgeTeams(
            PROBLEM_ID, listOf(
                JudgeTeam(PROBLEM_ID, first.id, JudgeCount(2, 2, 2)),
                JudgeTeam(PROBLEM_ID, second.id, JudgeCount(3, 1, 1))
            )
        )

        assertThat(judgeCount(first.id)).isEqualTo(JudgeCount(2, 2, 2))
        assertThat(judgeCount(second.id)).isEqualTo(JudgeCount(3, 1, 1))
    }

    @Test
    fun `lists a judge team for every city`() {
        val withTeam = city()
        val withoutTeam = city()
        judges(withTeam, dtA = 2, dtB = 2, style = 2)

        assertThat(judgeTeams()).contains(
            JudgeTeam(PROBLEM_ID, withTeam.id, JudgeCount(2, 2, 2)),
            JudgeTeam(PROBLEM_ID, withoutTeam.id, JudgeCount(1, 1, 1))
        )
    }

    @Test
    fun `judge teams are separate per problem`() {
        val city = city()

        judges(city, dtA = 2, dtB = 2, style = 2, problem = 1)
        judges(city, dtA = 1, dtB = 2, style = 1, problem = 2)

        assertThat(judgeCount(city.id, problem = 1)).isEqualTo(JudgeCount(2, 2, 2))
        assertThat(judgeCount(city.id, problem = 2)).isEqualTo(JudgeCount(1, 2, 1))
    }

    @Test
    fun `judge team is removed together with its city`() {
        val city = city()
        judges(city, dtA = 2, dtB = 2, style = 2)

        cityClient.deleteCity(city.id)

        assertThat(judgeTeamRepository.findAll().map { it.city?.id }).doesNotContain(city.id)
    }
}
