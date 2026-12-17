package odyseja.odysejapka.form

import odyseja.odysejapka.city.KonkursLevel
import odyseja.odysejapka.form.LongTermFormEntry.JudgesType
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.entry
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class TeamResultsTest : FormTestBase() {

    @BeforeEach
    fun form() {
        defineForm {
            subjective("Kreatywność", judges = JudgesType.A_PLUS_B)
            objective("Pomiar", noElement = true)
            section("Pojazd") {
                subjective("Wygląd")
                group("Przejazd") {
                    objective("Start")
                    objective("Meta")
                }
            }
            style("Kostiumy")
            freeStyle("Wolny wybór")
            penalty("Spóźnienie")
            zeroBalsa("Zero balsy")
        }
    }

    @Test
    fun `team form contains every form entry even before any results are submitted`() {
        val sheet = team().sheet()

        assertThat(sheet.allDtEntries().map { it.entry.name })
            .containsExactly("Kreatywność", "Pomiar", "Pojazd", "Wygląd", "Przejazd", "Start", "Meta")
        assertThat(sheet.styleEntries.map { it.entry.name }).containsExactly("Kostiumy", "Wolny wybór")
        assertThat(sheet.penaltyEntries.map { it.entry.name }).containsExactly("Spóźnienie", "Zero balsy")
        assertThat(sheet.dt("Kreatywność").a).containsExactly(entry(1, null))
        assertThat(sheet.style("Kostiumy").scores).containsExactly(entry(1, null))
        assertThat(sheet.penalty("Spóźnienie").result).isNull()
    }

    @Test
    fun `team form carries performance details`() {
        val city = city(KonkursLevel.REGIONAL)
        val team = team(city, name = "Drużyna X")

        val sheet = team.sheet()

        assertThat(sheet.teamName).isEqualTo("Drużyna X")
        assertThat(sheet.cityName).isEqualTo(city.name)
        assertThat(sheet.problem).isEqualTo(PROBLEM_ID)
        assertThat(sheet.isFo).isFalse()
        assertThat(sheet.approved).isFalse()
        assertThat(sheet.ranatra).isFalse()
    }

    @Test
    fun `stores scores of every judge type`() {
        val city = city()
        judges(city, dtA = 2, dtB = 2, style = 2)
        val team = team(city)

        team.submit {
            dtA("Kreatywność", 7, 8)
            dtB("Kreatywność", 6, 5)
            style("Kostiumy", 3, 4)
        }

        val sheet = team.sheet()
        assertThat(sheet.dt("Kreatywność").a).containsExactly(entry(1, 7L), entry(2, 8L))
        assertThat(sheet.dt("Kreatywność").b).containsExactly(entry(1, 6L), entry(2, 5L))
        assertThat(sheet.style("Kostiumy").scores).containsExactly(entry(1, 3L), entry(2, 4L))
    }

    @Test
    fun `stores scores of entries nested in sections and groups`() {
        val team = team()

        team.submit {
            dtA("Wygląd", 4)
            dtA("Start", 5)
            dtA("Meta", 0)
        }

        val sheet = team.sheet()
        assertThat(sheet.dt("Wygląd").a).containsExactly(entry(1, 4L))
        assertThat(sheet.dt("Start").a).containsExactly(entry(1, 5L))
        assertThat(sheet.dt("Meta").a).containsExactly(entry(1, 0L))
    }

    @Test
    fun `stores performance time`() {
        val team = team()

        team.submit {
            performanceAt = "12:30"
            performanceTime = "7:45"
        }

        assertThat(team.sheet().performanceAt).isEqualTo("12:30")
        assertThat(team.sheet().performanceTime).isEqualTo("7:45")
    }

    @Test
    fun `stores no element flag with its comment`() {
        val team = team()

        team.submit { noElement("Pomiar", comment = "Nie pokazali pomiaru") }

        val measurement = team.sheet().dt("Pomiar")
        assertThat(measurement.noElement).isTrue()
        assertThat(measurement.noElementComment).isEqualTo("Nie pokazali pomiaru")
    }

    @Test
    fun `stores name of the free choice style element`() {
        val team = team()

        team.submit { style("Wolny wybór", 8, styleName = "Taniec z szablami") }

        assertThat(team.sheet().style("Wolny wybór").styleName).isEqualTo("Taniec z szablami")
    }

    @Test
    fun `stores penalties with comments`() {
        val team = team()

        team.submit {
            penalty("Spóźnienie", 3, comment = "5 minut po czasie")
            zeroBalsa("Zero balsy", comment = "Konstrukcja się rozpadła")
        }

        val sheet = team.sheet()
        assertThat(sheet.penalty("Spóźnienie").result).isEqualTo(3L)
        assertThat(sheet.penalty("Spóźnienie").comment).isEqualTo("5 minut po czasie")
        assertThat(sheet.penalty("Zero balsy").zeroBalsa).isTrue()
        assertThat(sheet.penalty("Zero balsy").comment).isEqualTo("Konstrukcja się rozpadła")
    }

    @Test
    fun `resubmitting replaces previous results`() {
        val city = city()
        judges(city, dtA = 2)
        val team = team(city)

        team.submit {
            dtA("Kreatywność", 1, 2)
            style("Kostiumy", 3)
            penalty("Spóźnienie", 4, comment = "x")
        }
        team.submit { dtA("Kreatywność", 9) }

        val sheet = team.sheet()
        assertThat(sheet.dt("Kreatywność").a).containsExactly(entry(1, 9L), entry(2, null))
        assertThat(sheet.style("Kostiumy").scores).containsExactly(entry(1, null))
        assertThat(sheet.penalty("Spóźnienie").result).isNull()
    }

    @Test
    fun `submitting the same results twice is idempotent`() {
        val team = team()
        val results: ResultsBuilder.() -> Unit = {
            dtA("Kreatywność", 6)
            style("Kostiumy", 4)
        }

        team.submit(results)
        val first = team.sheet()
        team.submit(results)

        assertThat(team.sheet()).isEqualTo(first)
    }

    @Test
    fun `empty submission leaves every score empty`() {
        val team = team()

        team.submit { }

        val sheet = team.sheet()
        assertThat(sheet.allDtEntries().flatMap { it.a.values + it.b.values }).containsOnlyNulls()
        assertThat(sheet.styleEntries.flatMap { it.scores.values }).containsOnlyNulls()
        assertThat(sheet.penaltyEntries.map { it.result }).containsOnlyNulls()
    }

    @Test
    fun `judge slots follow the judge team of the city`() {
        val city = city()
        judges(city, dtA = 3, dtB = 1, style = 2)

        val sheet = team(city).sheet()

        assertThat(sheet.judgeCount).isEqualTo(JudgeCount(3, 1, 2))
        assertThat(sheet.dt("Kreatywność").a.keys).containsExactly(1, 2, 3)
        assertThat(sheet.dt("Kreatywność").b.keys).containsExactly(1)
        assertThat(sheet.style("Kostiumy").scores.keys).containsExactly(1, 2)
    }

    @Test
    fun `scores of judges beyond the judge team are dropped`() {
        val team = team()

        team.submit { dtA("Kreatywność", 5, 6, 7) }

        assertThat(team.sheet().dt("Kreatywność").a).containsExactly(entry(1, 5L))
    }

    @Test
    fun `results are isolated between teams in different cities`() {
        val smallCity = city()
        val bigCity = city()
        judges(bigCity, dtA = 2)
        val small = team(smallCity)
        val big = team(bigCity)

        small.submit { dtA("Kreatywność", 1) }
        big.submit { dtA("Kreatywność", 2, 3) }

        assertThat(small.sheet().dt("Kreatywność").a).containsExactly(entry(1, 1L))
        assertThat(big.sheet().dt("Kreatywność").a).containsExactly(entry(1, 2L), entry(2, 3L))
    }

    @Test
    fun `problem 4 team form has a weight held entry`() {
        defineForm(problem = 4) { subjective("Konstrukcja") }
        val team = team(problem = 4)

        team.submit { weightsHeld(2.5, 5.0, 10.0) }

        val weightHeld = team.sheet().weightHeldEntries.single()
        assertThat(weightHeld.entry.id).isEqualTo(WeightHeldFormEntry.PROBLEM_4_ENTRY_ID)
        assertThat(weightHeld.weights).containsExactly(2.5, 5.0, 10.0)
    }

    @Test
    fun `other problems have no weight held entry`() {
        assertThat(team().sheet().weightHeldEntries).isEmpty()
    }
}
