package odyseja.odysejapka.form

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
            performanceTime = ""
        }

        assertThat(team.state).isEqualTo(FormState.NOT_SCORED)
    }

    @Test
    fun `filling in only the performance time starts the form`() {
        val team = team()

        team.submit { performanceAt = "10:00" }

        assertThat(team.state).isEqualTo(FormState.ERROR)
    }

    @Test
    fun `clearing all results makes the form not scored again`() {
        val team = team()
        team.submit { scoreEverything() }

        team.submit {
            performanceAt = ""
            performanceTime = ""
        }

        assertThat(team.state).isEqualTo(FormState.NOT_SCORED)
    }

    @Test
    fun `complete form is scored`() {
        val team = team()

        team.submit { scoreEverything() }

        assertThat(team.state).isEqualTo(FormState.SCORED)
        assertThat(team.sheet().anomalies).isEmpty()
    }

    @Test
    fun `form with validation errors is in error`() {
        val team = team()

        team.submit {
            scoreEverything()
            performanceAt = ""
        }

        assertThat(team.state).isEqualTo(FormState.ERROR)
    }

    @Test
    fun `no element is an anomaly`() {
        val team = team()

        team.submit {
            scoreEverything()
            noElement("Pomiar", comment = "Nie było")
        }

        assertThat(team.sheet().anomalies()).containsExactly("Pomiar" to "no-element-selected")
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

        assertThat(team.sheet().anomalies()).containsExactlyInAnyOrder(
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
            penalty("Spóźnienie", 2)
        }

        assertThat(team.sheet().errors()).containsExactly("Spóźnienie" to "penalty-comment-required")
        assertThat(team.sheet().anomalies()).containsExactly("Spóźnienie" to "penalty-points-given")
        assertThat(team.state).isEqualTo(FormState.ERROR)
    }

    @Test
    fun `approving marks the form approved`() {
        val team = team()
        team.submit { scoreEverything() }

        team.approve()

        assertThat(team.state).isEqualTo(FormState.APPROVED)
        assertThat(team.sheet().approved).isTrue()
    }

    @Test
    fun `approving stores raw scores`() {
        val city = city()
        judges(city, dtA = 2, style = 2)
        val team = team(city)
        team.submit {
            dtA("Kreatywność", 6, 9)
            dtA("Pomiar", 5, 5)
            style("Kostiumy", 3, 4)
            penalty("Spóźnienie", 2, comment = "Spóźnili się")
        }

        team.approve()

        val stored = team.stored()
        assertThat(stored.rawDt).isEqualTo(12.5)
        assertThat(stored.rawStyle).isEqualTo(3.5)
        assertThat(stored.rawPenalty).isEqualTo(2.0)
        assertThat(stored.rawTotal).isEqualTo(14.0)
        assertThat(stored.rawWeight).isNull()
    }

    @Test
    fun `no element scores zero in raw scores`() {
        val team = team()
        team.submit {
            scoreEverything()
            noElement("Pomiar", comment = "Nie było")
        }

        team.approve()

        assertThat(team.stored().rawDt).isEqualTo(8.0)
    }

    @Test
    fun `weight held is kept apart from raw DT and total`() {
        defineForm(problem = 4) { subjective("Konstrukcja") }
        val team = team(problem = 4)
        team.submit {
            dtA("Konstrukcja", 5)
            weightsHeld(2.5, 5.0)
        }

        team.approve()

        val stored = team.stored()
        assertThat(stored.rawWeight).isEqualTo(7.5)
        assertThat(stored.rawDt).isEqualTo(5.0)
        assertThat(stored.rawTotal).isEqualTo(5.0)
    }

    @Test
    fun `approving a problem 4 form stores total weight held`() {
        defineForm(problem = 4) { subjective("Konstrukcja") }
        val team = team(problem = 4)
        team.submit {
            dtA("Konstrukcja", 5)
            weightsHeld(2.5, 5.0, 10.0)
        }

        team.approve()

        assertThat(team.stored().rawWeight).isEqualTo(17.5)
    }

    @Test
    fun `resubmitting an approved form withdraws the approval`() {
        val team = team()
        team.submit { scoreEverything() }
        team.approve()

        team.submit { scoreEverything() }

        assertThat(team.sheet().approved).isFalse()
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
        assertThat(team.sheet().ranatra).isTrue()

        assertThat(team.toggleRanatra()).isFalse()
        assertThat(team.sheet().ranatra).isFalse()
    }

    @Test
    fun `ranatra survives submitting results`() {
        val team = team()
        team.toggleRanatra()

        team.submit { scoreEverything() }

        assertThat(team.sheet().ranatra).isTrue()
    }
}
