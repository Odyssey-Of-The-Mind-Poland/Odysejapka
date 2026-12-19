package odyseja.odysejapka.form

import odyseja.odysejapka.form.definition.OvertimeRule
import odyseja.odysejapka.form.definition.PenaltyEntry
import odyseja.odysejapka.form.sheet.PerformanceTime
import odyseja.odysejapka.form.sheet.TeamSheet
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource

class OvertimePenaltyTest : FormTestBase() {

    private fun TeamSheet.overtimePoints() = penaltyEntries.singleOrNull { it.entry is PenaltyEntry.Overtime }?.points

    private fun getOvertime(problem: Int) = getForm(problem).penaltyEntries.filterIsInstance<PenaltyEntry.Overtime>()

    @ParameterizedTest
    @ValueSource(ints = [3, 5])
    fun `artistic problems have the default overtime penalty until set`(problem: Int) {
        defineForm(problem) { }

        assertThat(getOvertime(problem).map { it.penaltyOvertime }).containsExactly(OvertimeRule(points = 1, seconds = 2.0))
    }

    @ParameterizedTest
    @ValueSource(ints = [1, 2, 4])
    fun `technical problems have no overtime penalty`(problem: Int) {
        defineForm(problem) { overtime(points = 3) }

        assertThat(getOvertime(problem)).isEmpty()
    }

    @Test
    fun `overtime penalty can be changed`() {
        defineForm(3) { overtime(points = 2, seconds = 5.0) }

        assertThat(getOvertime(3).map { it.penaltyOvertime }).containsExactly(OvertimeRule(points = 2, seconds = 5.0))
    }

    @Test
    fun `overtime penalty is sorted among the other penalties`() {
        defineForm(3) {
            penalty("Pierwsza")
            overtime()
            penalty("Ostatnia")
        }

        assertThat(getForm(3).penaltyEntries.map { it.name })
            .containsExactly("Pierwsza", PenaltyEntry.Overtime.DEFAULT_NAME, "Ostatnia")
    }

    @Test
    fun `overtime penalty sits among the given penalties where the form defines it`() {
        defineForm(3) {
            subjective("DT")
            penalty("Pierwsza")
            overtime()
            penalty("Ostatnia")
        }
        val team = team(problem = 3)

        team.submit {
            dtA("DT", 10)
            penalty("Ostatnia", 1, comment = "Za późno")
            penalty("Pierwsza", 2, comment = "Za wcześnie")
            performanceTime = PerformanceTime(8, 10)
        }

        assertThat(team.sheet().penaltyEntries.map { it.entry.name })
            .containsExactly("Pierwsza", PenaltyEntry.Overtime.DEFAULT_NAME, "Ostatnia")
    }

    @Test
    fun `a form has at most one overtime penalty`() {
        defineForm(3) {
            overtime(points = 2)
            overtime(points = 3)
        }

        assertThat(getOvertime(3).map { it.penaltyOvertime.points }).containsExactly(2)
    }

    @Test
    fun `missing overtime penalty is added after the other penalties`() {
        defineForm(3) { penalty("Spóźnienie") }

        assertThat(getForm(3).penaltyEntries.map { it.name }).containsExactly("Spóźnienie", PenaltyEntry.Overtime.DEFAULT_NAME)
    }

    @Test
    fun `overtime penalty is not one judges give`() {
        defineForm(3) { subjective("DT") }
        val team = team(problem = 3)

        team.submit {
            dtA("DT", 10)
            performanceTime = PerformanceTime(8, 10)
        }

        val penalty = team.sheet().penaltyEntries.single()
        assertThat(penalty.points).isEqualTo(5L)
        assertThat(penalty.isTouched()).isFalse()
        assertThat(penalty.isGiven()).isFalse()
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

        assertThat(team.sheet().overtimePoints()).isEqualTo(expected)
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
