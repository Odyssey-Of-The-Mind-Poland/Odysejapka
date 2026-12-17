package odyseja.odysejapka.form

import odyseja.odysejapka.form.LongTermFormEntry.JudgesType
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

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
        val sheet = team().sheet()

        assertThat(sheet.validationErrors).isEmpty()
        assertThat(sheet.canPreview).isTrue()
    }

    @Test
    fun `fully scored form has no errors`() {
        val team = team()

        team.submit { scoreEverything() }

        assertThat(team.sheet().validationErrors).isEmpty()
        assertThat(team.sheet().canPreview).isTrue()
    }

    @Test
    fun `performance time is required once anything is scored`() {
        val team = team()

        team.submit {
            scoreEverything()
            performanceAt = ""
            performanceTime = ""
        }

        val sheet = team.sheet()
        assertThat(sheet.errors()).containsExactlyInAnyOrder(
            "${FormValidationService.PERFORMANCE_AT_ENTRY_ID}" to "performance-at-required",
            "${FormValidationService.PERFORMANCE_TIME_ENTRY_ID}" to "performance-time-required"
        )
        assertThat(sheet.canPreview).isFalse()
    }

    @Test
    fun `every DT judge must score`() {
        val city = city()
        judges(city, dtA = 2, dtB = 2)
        val team = team(city)

        team.submit {
            scoreEverything(dtJudges = 2)
            dtA("Kreatywność", 5, null)
        }

        assertThat(team.sheet().errors()).containsExactly("Kreatywność" to "all-judges-required")
    }

    @Test
    fun `only judges of the entry's judge type are required`() {
        val team = team()

        team.submit {
            scoreEverything()
            dtA("Pomysł B", null)
        }

        assertThat(team.sheet().validationErrors).isEmpty()
    }

    @Test
    fun `A plus B entry requires both A and B judges`() {
        val team = team()

        team.submit {
            scoreEverything()
            dtB("Pomiar", null)
        }

        assertThat(team.sheet().errors()).containsExactly("Pomiar" to "all-judges-required")
    }

    @Test
    fun `entries nested in groups are validated`() {
        val team = team()

        team.submit {
            scoreEverything()
            dtA("Start", null)
        }

        assertThat(team.sheet().errors()).containsExactly("Start" to "all-judges-required")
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

        assertThat(team.sheet().errors()).containsExactly("Kostiumy" to "all-judges-required")
    }

    @Test
    fun `objective entry needs the same score from every judge`() {
        val team = team()

        team.submit {
            scoreEverything()
            dtA("Pomiar", 5)
            dtB("Pomiar", 0)
        }

        assertThat(team.sheet().errors()).containsExactly("Pomiar" to "objective-same-score")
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

        assertThat(team.sheet().validationErrors).isEmpty()
    }

    @Test
    fun `no element needs a comment`() {
        val team = team()

        team.submit {
            scoreEverything()
            noElement("Pomiar")
        }

        assertThat(team.sheet().errors()).containsExactly("Pomiar" to "no-element-comment-required")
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

        assertThat(team.sheet().validationErrors).isEmpty()
    }

    @Test
    fun `penalty needs a comment`() {
        val team = team()

        team.submit {
            scoreEverything()
            penalty("Spóźnienie", 3)
            zeroBalsa("Zero balsy")
        }

        assertThat(team.sheet().errors()).containsExactlyInAnyOrder(
            "Spóźnienie" to "penalty-comment-required",
            "Zero balsy" to "penalty-comment-required"
        )
    }

    @Test
    fun `zero penalty needs no comment`() {
        val team = team()

        team.submit {
            scoreEverything()
            penalty("Spóźnienie", 0)
        }

        assertThat(team.sheet().validationErrors).isEmpty()
    }

    @Test
    fun `first weight held must be 2,5 kg`() {
        defineForm(problem = 4) { subjective("Konstrukcja") }
        val team = team(problem = 4)

        team.submit {
            dtA("Konstrukcja", 5)
            weightsHeld(5.0, 10.0)
        }

        assertThat(team.sheet().errorRules).containsExactly("weight-held-first-must-be-2.5")
    }

    @Test
    fun `weights held must be allowed plates`() {
        defineForm(problem = 4) { subjective("Konstrukcja") }
        val team = team(problem = 4)

        team.submit {
            dtA("Konstrukcja", 5)
            weightsHeld(2.5, 7.0)
        }

        assertThat(team.sheet().errorRules).containsExactly("weight-held-invalid-value")
    }
}
