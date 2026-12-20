package odyseja.odysejapka.form

import odyseja.odysejapka.form.sheet.PerformanceTime
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.springframework.beans.factory.annotation.Autowired
import javax.sql.DataSource

class PerformanceTimeMigrationTest : FormTestBase() {

    @Autowired
    lateinit var dataSource: DataSource

    private fun sql(sql: String, vararg params: Any?) = dataSource.connection.use { connection ->
        connection.prepareStatement(sql).use { statement ->
            params.forEachIndexed { i, param -> statement.setObject(i + 1, param) }
            statement.executeUpdate()
        }
    }

    @ParameterizedTest(name = "\"{0}\" -> {1}:{2}")
    @CsvSource(
        delimiter = '|',
        textBlock = """
        7:45     | 7 | 45
        08:00    | 8 | 0
        8        | 8 | 0
        ' 9 : 5' | 9 | 5
        0:00     |   |
        ''       |   |
        abc      |   |
        1:2:3    |   |"""
    )
    fun `splits the stored time string into minutes and seconds`(stored: String?, minutes: Int?, seconds: Int?) {
        val team = team()
        team.submit { performanceTime = null }
        sql("ALTER TABLE team_results ADD COLUMN performance_time varchar(255)")
        sql("UPDATE team_results SET performance_time = ? WHERE performance_id = ?", stored, team.performanceId)

        dataSource.runChangeSet("026-performance-time-columns.xml", "026-team-results-performance-time-columns")

        val expected = minutes?.let { PerformanceTime(it, seconds!!) } ?: PerformanceTime.ZERO
        assertThat(team.sheet().performanceTime).isEqualTo(expected)
    }
}
