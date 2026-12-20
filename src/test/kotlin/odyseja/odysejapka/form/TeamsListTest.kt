package odyseja.odysejapka.form

import org.assertj.core.api.Assertions.assertThat
import kotlin.test.Test

class TeamsListTest : FormTestBase() {

    @Test
    fun `should not list junior teams`() {
        val team = team(city(), 0, name = "Junior Team", age = 0)
        val summaries = summaries(null)
        assertThat(summaries.map { it.key }).doesNotContain(team.performanceId)
    }
}