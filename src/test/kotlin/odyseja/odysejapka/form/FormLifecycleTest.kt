package odyseja.odysejapka.form

import odyseja.odysejapka.form.sheet.SheetSummary
import odyseja.odysejapka.form.sheet.PerformanceTime
import odyseja.odysejapka.form.submission.FormState
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class FormLifecycleTest : FormTestBase() {

    @BeforeEach
    fun form() {
        defineForm {
            subjective("Kreatywność")
            objective("Pomiar", noElement = true)
            style("Kostiumy")
            penalty("Spóźnienie")
            zeroBalsa("Zero balsy")
        }
    }

    private fun ResultsBuilder.scoreEverything() {
        dtA("Kreatywność", 8)
        dtA("Pomiar", 5)
        style("Kostiumy", 4)
    }

    @Test
    fun `empty submission is not scored`() {
        val team = team()

        team.submit {
            performanceAt = ""
            performanceTime = null
        }

        assertThat(team.state).isEqualTo(FormState.NOT_SCORED)
    }

    @Test
    fun `filling in only the performance time starts the form`() {
        val team = team()

        team.submit { performanceAt = "10:00" }

        assertThat(team.state).isEqualTo(FormState.IN_PROGRESS)
    }

    @Test
    fun `clearing all results makes the form not scored again`() {
        val team = team()
        team.submit { scoreEverything() }

        team.submit {
            performanceAt = ""
            performanceTime = null
        }

        assertThat(team.state).isEqualTo(FormState.NOT_SCORED)
    }

    @Test
    fun `complete form is scored`() {
        val team = team()

        team.submit { scoreEverything() }

        assertThat(team.state).isEqualTo(FormState.SCORED)
        assertThat(team.view().anomalies()).isEmpty()
    }

    @Test
    fun `form with missing values is in progress`() {
        val team = team()

        team.submit {
            scoreEverything()
            performanceAt = ""
        }

        assertThat(team.state).isEqualTo(FormState.IN_PROGRESS)
    }

    @Test
    fun `no element is an anomaly`() {
        val team = team()

        team.submit {
            scoreEverything()
            noElement("Pomiar", comment = "Nie było")
        }

        assertThat(team.view().anomalies()).containsExactly("Pomiar" to "no-element-selected")
        assertThat(team.state).isEqualTo(FormState.ANOMALY)
    }

    @Test
    fun `penalty is an anomaly`() {
        val team = team()

        team.submit {
            scoreEverything()
            penalty("Spóźnienie", 2, comment = "Spóźnili się")
            zeroBalsa("Zero balsy", comment = "Rozpadła się")
        }

        assertThat(team.view().anomalies()).containsExactlyInAnyOrder(
            "Spóźnienie" to "penalty-points-given",
            "Zero balsy" to "penalty-points-given"
        )
        assertThat(team.state).isEqualTo(FormState.ANOMALY)
    }

    @Test
    fun `errors win over anomalies`() {
        val team = team()

        team.submit {
            scoreEverything()
            performanceTime = PerformanceTime(0, 61)
            penalty("Spóźnienie", 2, comment = "Spóźnili się")
        }

        assertThat(team.view().errors()).containsExactly("PERFORMANCE_TIME" to "performance-seconds-invalid")
        assertThat(team.view().anomalies()).containsExactly("Spóźnienie" to "penalty-points-given")
        assertThat(team.state).isEqualTo(FormState.ERROR)
    }

    @Test
    fun `approving marks the form approved`() {
        val team = team()
        team.submit { scoreEverything() }

        team.approve()

        assertThat(team.state).isEqualTo(FormState.APPROVED)
        assertThat(team.view().approved).isTrue()
    }

    @Test
    fun `scores are computed from the submission`() {
        val city = city()
        judges(city, dtA = 2, style = 2)
        val team = team(city)
        team.submit {
            dtA("Kreatywność", 6, 9)
            dtA("Pomiar", 5, 5)
            style("Kostiumy", 3, 4)
            penalty("Spóźnienie", 2, comment = "Spóźnili się")
        }

        val scores = team.summary().scores!!
        assertThat(scores.dt).isEqualTo(12.5)
        assertThat(scores.style).isEqualTo(3.5)
        assertThat(scores.penalty).isEqualTo(2.0)
        assertThat(scores.total).isEqualTo(14.0)
        assertThat(scores.weight).isNull()
    }

    @Test
    fun `no element scores zero`() {
        val team = team()
        team.submit {
            scoreEverything()
            noElement("Pomiar", comment = "Nie było")
        }

        assertThat(team.summary().scores!!.dt).isEqualTo(8.0)
    }

    @Test
    fun `weight held is kept apart from DT and total`() {
        defineForm(problem = 4) { subjective("Konstrukcja") }
        val team = team(problem = 4)
        team.submit {
            dtA("Konstrukcja", 5)
            weightsHeld(2.5, 5.0)
        }

        val scores = team.summary().scores!!
        assertThat(scores.weight).isEqualTo(7.5)
        assertThat(scores.dt).isEqualTo(5.0)
        assertThat(scores.total).isEqualTo(5.0)
    }

    @Test
    fun `nothing entered has no scores`() {
        val team = team()
        team.submit { performanceAt = ""; performanceTime = null }

        assertThat(team.summary()).isEqualTo(SheetSummary(scores = null, state = FormState.NOT_SCORED))
    }

    @Test
    fun `unapproved sheets count with their current scores`() {
        val team = team()
        team.submit { scoreEverything() }
        team.approve()

        team.submit {
            scoreEverything()
            dtA("Kreatywność", 1)
        }

        assertThat(team.summary().state).isEqualTo(FormState.SCORED)
        assertThat(team.summary().scores!!.dt).isEqualTo(team.sheet().scores.dt)
    }

    @Test
    fun `changing the form definition changes the scores`() {
        val team = team()
        team.submit { scoreEverything() }
        team.approve()
        val before = team.summary().scores!!.dt

        defineForm {
            subjective("Kreatywność", id = getForm().idOf("Kreatywność"))
        }

        assertThat(team.summary().scores!!.dt).isLessThan(before)
    }

    @Test
    fun `summaries of many teams`() {
        val city = city()
        val first = team(city)
        val second = team(city)
        val untouched = team(city)
        first.submit { scoreEverything() }
        second.submit {
            scoreEverything()
            penalty("Spóźnienie", 2, comment = "Spóźnili się")
        }

        val summaries = summaries(listOf(first.performanceId, second.performanceId, untouched.performanceId))

        assertThat(summaries.getValue(second.performanceId).scores!!.total)
            .isEqualTo(summaries.getValue(first.performanceId).scores!!.total - 2.0)
        assertThat(summaries.getValue(untouched.performanceId).scores).isNull()
    }

    @Test
    fun `resubmitting an approved form withdraws the approval`() {
        val team = team()
        team.submit { scoreEverything() }
        team.approve()

        team.submit { scoreEverything() }

        assertThat(team.view().approved).isFalse()
        assertThat(team.state).isEqualTo(FormState.SCORED)
    }

    @Test
    fun `pdf preview is not available before approval`() {
        val team = team()
        team.submit { scoreEverything() }

        assertThat(team.pdfPreviewStatus()).isEqualTo(409)
    }

    @Test
    fun `ranatra can be toggled on and off`() {
        val team = team()

        assertThat(team.toggleRanatra()).isTrue()
        assertThat(team.view().ranatra).isTrue()

        assertThat(team.toggleRanatra()).isFalse()
        assertThat(team.view().ranatra).isFalse()
    }

    @Test
    fun `ranatra survives submitting results`() {
        val team = team()
        team.toggleRanatra()

        team.submit { scoreEverything() }

        assertThat(team.view().ranatra).isTrue()
    }
}
