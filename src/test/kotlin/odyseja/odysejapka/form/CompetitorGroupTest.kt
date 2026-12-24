package odyseja.odysejapka.form

import odyseja.odysejapka.competitor.CompetitorGroupRepository
import odyseja.odysejapka.form.definition.JudgeCount
import odyseja.odysejapka.spontan.GroupId
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired

class CompetitorGroupTest : FormTestBase() {

    @Autowired
    lateinit var competitorGroupRepository: CompetitorGroupRepository

    private fun groups(cityId: Int) = competitorGroupClient.getGroups(cityId)

    private fun group(cityId: Int, problem: Int = PROBLEM_ID, age: Int = 1, league: String = "", stage: Int = 1) =
        groups(cityId).single { it.groupId == GroupId(problem, age, league, stage) }

    @Test
    fun `group from the timetable has one judge of each kind and the stage of its performances`() {
        val city = city()
        createPerformance(city.id, stage = 2)

        assertThat(groups(city.id)).singleElement().satisfies({
            assertThat(it.groupId).isEqualTo(GroupId(PROBLEM_ID, 1, "", 2))
            assertThat(it.stage).isEqualTo(2)
            assertThat(it.judgeCount).isEqualTo(JudgeCount(1, 1, 1))
        })
    }

    @Test
    fun `teams of one problem, age and league make a single group`() {
        val city = city()
        createPerformance(city.id, team = "A")
        createPerformance(city.id, team = "B")

        assertThat(groups(city.id)).hasSize(1)
    }

    @Test
    fun `sets judge counts of a group`() {
        val city = city()
        createPerformance(city.id, stage = 1)

        judges(city, dtA = 2, dtB = 1, style = 3)

        assertThat(group(city.id).judgeCount).isEqualTo(JudgeCount(2, 1, 3))
    }

    @Test
    fun `updates judge counts`() {
        val city = city()
        createPerformance(city.id, stage = 1)
        judges(city, dtA = 2, dtB = 2, style = 2)

        judges(city, dtA = 1, dtB = 3, style = 1)

        assertThat(group(city.id).judgeCount).isEqualTo(JudgeCount(1, 3, 1))
    }

    @Test
    fun `groups differing in age or league have separate judge counts`() {
        val city = city()
        createPerformance(city.id, age = 1)
        createPerformance(city.id, age = 2)
        createPerformance(city.id, age = 2, league = "A")

        judges(city, dtA = 2, age = 1)
        judges(city, dtA = 3, age = 2)
        judges(city, dtA = 4, age = 2, league = "A")

        assertThat(groups(city.id).map { it.judgeCount.dtA }).containsExactlyInAnyOrder(2, 3, 4)
        assertThat(group(city.id, age = 2, league = "A").judgeCount.dtA).isEqualTo(4)
    }

    @Test
    fun `judge counts of groups in different cities are separate`() {
        val first = city()
        val second = city()
        createPerformance(first.id)
        createPerformance(second.id)

        judges(first, dtA = 3)

        assertThat(group(first.id).judgeCount.dtA).isEqualTo(3)
        assertThat(group(second.id).judgeCount.dtA).isEqualTo(1)
    }

    @Test
    fun `sets judge counts of several groups at once`() {
        val city = city()
        createPerformance(city.id, problem = 1)
        createPerformance(city.id, problem = 2)

        competitorGroupClient.setJudgeCounts(
            city.id, odyseja.odysejapka.competitor.SetJudgeCountsRequest(
                listOf(
                    odyseja.odysejapka.competitor.GroupJudgeCount(GroupId(1, 1, "", 1), JudgeCount(2, 2, 2)),
                    odyseja.odysejapka.competitor.GroupJudgeCount(GroupId(2, 1, "", 1), JudgeCount(3, 1, 1)),
                )
            )
        )

        assertThat(group(city.id, problem = 1).judgeCount).isEqualTo(JudgeCount(2, 2, 2))
        assertThat(group(city.id, problem = 2).judgeCount).isEqualTo(JudgeCount(3, 1, 1))
    }

    @Test
    fun `team sheet uses the judge count of its group`() {
        val city = city()
        val team = team(city)
        judges(city, dtA = 3, dtB = 2, style = 4)

        assertThat(formClient.getJudgeCount(team.performanceId)).isEqualTo(JudgeCount(3, 2, 4))
    }

    @Test
    fun `competitor groups are kept but hidden when their city is deleted`() {
        val city = city()
        createPerformance(city.id)
        judges(city, dtA = 2)

        cityClient.deleteCity(city.id)

        assertThat(competitorGroupRepository.findAll().map { it.city?.id }).contains(city.id)
        assertThat(getCityWithRespondingClient(city.id).status).isEqualTo(404)
    }
}
