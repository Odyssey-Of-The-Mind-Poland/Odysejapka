package odyseja.odysejapka.form

import odyseja.odysejapka.form.definition.JudgesType
import odyseja.odysejapka.form.sheet.PerformanceTime
import odyseja.odysejapka.form.submission.FormState
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class FormValidationTest : FormTestBase() {

    @BeforeEach
    fun form() {
        defineForm {
            subjective("Kreatywność")
            subjective("Pomysł B", judges = JudgesType.B)
            objective("Pomiar", judges = JudgesType.A_PLUS_B, noElement = true)
            group("Przejazd") { objective("Start") }
            style("Kostiumy")
            penalty("Spóźnienie")
            zeroBalsa("Zero balsy")
        }
    }

    private fun ResultsBuilder.scoreEverything(dtJudges: Int = 1, styleJudges: Int = 1) {
        val dt = Array<Long?>(dtJudges) { 5 }
        dtA("Kreatywność", *dt)
        dtB("Pomysł B", *dt)
        dtA("Pomiar", *dt)
        dtB("Pomiar", *dt)
        dtA("Start", *dt)
        style("Kostiumy", *Array<Long?>(styleJudges) { 5 })
    }

    @Test
    fun `untouched form has no errors`() {
        val view = team().view()

        assertThat(view.issues).isEmpty()
        assertThat(view.canPreview).isTrue()
    }

    @Test
    fun `fully scored form has no errors`() {
        val team = team()

        team.submit { scoreEverything() }

        assertThat(team.view().errors()).isEmpty()
        assertThat(team.view().canPreview).isTrue()
    }

    @Test
    fun `performance time is missing once anything is scored`() {
        val team = team()

        team.submit {
            scoreEverything()
            performanceAt = ""
            performanceTime = null
        }

        val view = team.view()
        assertThat(view.missing()).containsExactlyInAnyOrder(
            "PERFORMANCE_AT" to "performance-at-required",
            "PERFORMANCE_TIME" to "performance-time-required"
        )
        assertThat(view.canPreview).isFalse()
    }

    @ParameterizedTest(name = "problem {0}, {1}:{2} -> {3}")
    @CsvSource(
        delimiter = '|',
        textBlock = """
        1 | 8 | 0  | 
        1 | 8 | 1  | performance-duration-too-long
        3 | 8 | 1  | 
        3 | 9 | 0  | 
        3 | 9 | 1  | performance-duration-too-long
        0 | 12 | 0 | 
        1 | 0 | 61 | performance-seconds-invalid"""
    )
    fun `performance time must fit the problem limit`(problem: Int, minutes: Int, seconds: Int, rule: String?) {
        defineForm(problem) { subjective("DT") }
        val team = team(problem = problem)

        team.submit {
            dtA("DT", 5)
            performanceTime = PerformanceTime(minutes, seconds)
        }

        val timeErrors = team.view().errors().filter { it.first == "PERFORMANCE_TIME" }.map { it.second }
        assertThat(timeErrors).isEqualTo(listOfNotNull(rule))
    }

    @Test
    fun `a DT judge without a score is missing`() {
        val city = city()
        judges(city, dtA = 2, dtB = 2)
        val team = team(city)

        team.submit {
            scoreEverything(dtJudges = 2)
            dtA("Kreatywność", 5, null)
        }

        assertThat(team.view().missing()).containsExactly("Kreatywność" to "all-judges-required")
    }

    @Test
    fun `only judges of the entry's judge type are required`() {
        val team = team()

        team.submit {
            scoreEverything()
            dtA("Pomysł B", null)
        }

        assertThat(team.view().errors()).isEmpty()
    }

    @Test
    fun `A plus B entry requires both A and B judges`() {
        val team = team()

        team.submit {
            scoreEverything()
            dtB("Pomiar", null)
        }

        assertThat(team.view().missing()).containsExactly("Pomiar" to "all-judges-required")
    }

    @Test
    fun `entries nested in groups are validated`() {
        val team = team()

        team.submit {
            scoreEverything()
            dtA("Start", null)
        }

        assertThat(team.view().missing()).containsExactly("Start" to "all-judges-required")
    }

    @Test
    fun `every style judge must score`() {
        val city = city()
        judges(city, style = 2)
        val team = team(city)

        team.submit {
            scoreEverything(styleJudges = 2)
            style("Kostiumy", 5, null)
        }

        assertThat(team.view().missing()).containsExactly("Kostiumy" to "all-judges-required")
    }

    @Test
    fun `objective entry needs the same score from every judge`() {
        val team = team()

        team.submit {
            scoreEverything()
            dtA("Pomiar", 5)
            dtB("Pomiar", 0)
        }

        assertThat(team.view().errors()).containsExactly("Pomiar" to "objective-same-score")
    }

    @Test
    fun `subjective entry allows different scores`() {
        val city = city()
        judges(city, dtA = 2, dtB = 2)
        val team = team(city)

        team.submit {
            scoreEverything(dtJudges = 2)
            dtA("Kreatywność", 3, 9)
        }

        assertThat(team.view().errors()).isEmpty()
    }

    @Test
    fun `no element needs a comment`() {
        val team = team()

        team.submit {
            scoreEverything()
            noElement("Pomiar")
        }

        assertThat(team.view().missing()).containsExactly("Pomiar" to "no-element-comment-required")
    }

    @Test
    fun `no element with a comment skips judge checks`() {
        val team = team()

        team.submit {
            scoreEverything()
            dtA("Pomiar", null)
            dtB("Pomiar", null)
            noElement("Pomiar", comment = "Brak pomiaru")
        }

        assertThat(team.view().errors()).isEmpty()
    }

    @Test
    fun `penalty needs a comment`() {
        val team = team()

        team.submit {
            scoreEverything()
            penalty("Spóźnienie", 3)
            zeroBalsa("Zero balsy")
        }

        assertThat(team.view().missing()).containsExactlyInAnyOrder(
            "Spóźnienie" to "penalty-comment-required",
            "Zero balsy" to "penalty-comment-required"
        )
    }

    @Test
    fun `issues belong to the given penalty, not to its type`() {
        val team = team()

        team.submit {
            scoreEverything()
            penalty("Spóźnienie", 3, comment = "Po czasie")
            penalty("Spóźnienie", 2)
        }

        val view = team.view()
        val uncommented = view.sheet.penalties("Spóźnienie").single { it.comment == null }
        assertThat(view.issues.filter { it.rule == "penalty-comment-required" }.map { it.penaltyId })
            .containsExactly(uncommented.id)
    }

    @Test
    fun `zero penalty needs no comment`() {
        val team = team()

        team.submit {
            scoreEverything()
            penalty("Spóźnienie", 0)
        }

        assertThat(team.view().errors()).isEmpty()
    }

    @Test
    fun `first weight held must be 2,5 kg`() {
        defineForm(problem = 4) { subjective("Konstrukcja") }
        val team = team(problem = 4)

        team.submit {
            dtA("Konstrukcja", 5)
            weightsHeld(5.0, 10.0)
        }

        assertThat(team.view().errors()).containsExactly("WEIGHT_HELD" to "weight-held-first-must-be-2.5")
    }

    @Test
    fun `weights held must be allowed plates`() {
        defineForm(problem = 4) { subjective("Konstrukcja") }
        val team = team(problem = 4)

        team.submit {
            dtA("Konstrukcja", 5)
            weightsHeld(2.5, 7.0)
        }

        assertThat(team.view().errors()).containsExactly("WEIGHT_HELD" to "weight-held-invalid-value")
    }

    @Test
    fun `an incomplete sheet is in progress and cannot be previewed`() {
        val team = team()

        team.submit {
            scoreEverything()
            dtA("Kreatywność", null)
            performanceAt = ""
        }

        assertThat(team.view().errors()).isEmpty()
        assertThat(team.view().canPreview).isFalse()
        assertThat(team.summary().state).isEqualTo(FormState.IN_PROGRESS)
        assertThat(team.summary().stateLabel).isEqualTo("W trakcie 5/7")
    }

    @Test
    fun `errors win over missing values and are counted`() {
        val team = team()

        team.submit {
            scoreEverything()
            dtA("Pomiar", 5)
            dtB("Pomiar", 0)
            performanceAt = ""
        }

        assertThat(team.summary().state).isEqualTo(FormState.ERROR)
        assertThat(team.summary().stateLabel).isEqualTo("Błędy: 1")
    }
}
