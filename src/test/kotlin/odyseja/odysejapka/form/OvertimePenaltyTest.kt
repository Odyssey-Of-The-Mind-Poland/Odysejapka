package odyseja.odysejapka.form

import odyseja.odysejapka.form.definition.OvertimeRule
import odyseja.odysejapka.form.sheet.PerformanceTime
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource

class OvertimePenaltyTest : FormTestBase() {

    @ParameterizedTest
    @ValueSource(ints = [3, 5])
    fun `artistic problems have the default overtime penalty until set`(problem: Int) {
        defineForm(problem) { }

        assertThat(getForm(problem).overtime).isEqualTo(OvertimeRule(points = 1, seconds = 2.0))
    }

    @ParameterizedTest
    @ValueSource(ints = [1, 2, 4])
    fun `technical problems have no overtime penalty`(problem: Int) {
        defineForm(problem) { overtime(points = 3) }

        assertThat(getForm(problem).overtime).isNull()
    }

    @Test
    fun `overtime penalty can be changed`() {
        defineForm(3) { overtime(points = 2, seconds = 5.0) }

        assertThat(getForm(3).overtime).isEqualTo(OvertimeRule(points = 2, seconds = 5.0))
    }

    @ParameterizedTest(name = "{0}:{1} with {2} point(s) per {3}s -> {4}")
    @CsvSource(
        delimiter = '|',
        textBlock = """
        7  | 59 | 1 | 2.0 | 
        8  | 0  | 1 | 2.0 | 
        8  | 1  | 1 | 2.0 | 1
        8  | 7  | 1 | 2.0 | 4
        8  | 27 | 1 | 2.0 | 14
        8  | 10 | 2 | 5.0 | 4
        10 | 0  | 1 | 2.0 | 30"""
    )
    fun `overtime points are computed from the performance time`(
        minutes: Int, seconds: Int, points: Int, perSeconds: Double, expected: Long?
    ) {
        defineForm(3) { overtime(points, perSeconds) }
        val team = team(problem = 3)

        team.submit { performanceTime = PerformanceTime(minutes, seconds) }

        assertThat(team.sheet().overtimePoints).isEqualTo(expected)
    }

    @Test
    fun `overtime counts into penalties and the total`() {
        defineForm(3) {
            subjective("DT")
            penalty("Spóźnienie")
        }
        val team = team(problem = 3)

        team.submit {
            dtA("DT", 10)
            penalty("Spóźnienie", 1, comment = "Spóźnili się")
            performanceTime = PerformanceTime(8, 10)
        }

        val scores = team.sheet().scores
        assertThat(scores.penalty).isEqualTo(6.0)
        assertThat(scores.total).isEqualTo(4.0)
    }

    @Test
    fun `overtime needs no comment`() {
        defineForm(3) { subjective("DT") }
        val team = team(problem = 3)

        team.submit {
            dtA("DT", 10)
            performanceTime = PerformanceTime(8, 10)
        }

        assertThat(team.view().errors()).isEmpty()
    }
}
