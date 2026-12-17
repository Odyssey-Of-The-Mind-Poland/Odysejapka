package odyseja.odysejapka.form

import odyseja.odysejapka.form.LongTermFormEntry.EntryType
import odyseja.odysejapka.form.LongTermFormEntry.JudgesType
import odyseja.odysejapka.form.LongTermFormEntry.ScoringType
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Disabled
import org.junit.jupiter.api.Test

class FormDefinitionTest : FormTestBase() {

    @Test
    fun `stores all kinds of entries with their scoring settings`() {
        val form = defineForm {
            subjective("Kreatywność", range = SubjectiveRanges.ONE_TO_TWENTY, judges = JudgesType.A_PLUS_B)
            objective("Pomiar", bucket = ObjectiveBuckets.ZERO_FIVE_TEN_FIFTEEN, judges = JudgesType.B, noElement = true)
            style("Kostiumy")
            freeStyle("Wolny wybór")
            penalty("Spóźnienie", min = 1.0, max = 5.0)
            discretePenalty("Bałagan", 5.0, 10.0)
            singlePenalty("Niesportowe zachowanie", 25.5)
            zeroBalsa("Zero balsy")
        }

        val creativity = form.dt("Kreatywność")
        assertThat(creativity.type).isEqualTo(EntryType.SCORING)
        assertThat(creativity.scoring!!.scoringType).isEqualTo(ScoringType.SUBJECTIVE)
        assertThat(creativity.scoring!!.subjectiveRange).isEqualTo(SubjectiveRanges.ONE_TO_TWENTY)
        assertThat(creativity.scoring!!.judges).isEqualTo(JudgesType.A_PLUS_B)

        val measurement = form.dt("Pomiar").scoring!!
        assertThat(measurement.scoringType).isEqualTo(ScoringType.OBJECTIVE)
        assertThat(measurement.objectiveBucket).isEqualTo(ObjectiveBuckets.ZERO_FIVE_TEN_FIFTEEN)
        assertThat(measurement.judges).isEqualTo(JudgesType.B)
        assertThat(measurement.noElementEnabled).isTrue()

        assertThat(form.style("Kostiumy").styleType).isEqualTo(StyleFormEntry.StyleType.PREDEFINED)
        assertThat(form.style("Wolny wybór").styleType).isEqualTo(StyleFormEntry.StyleType.FREE_TEAM_CHOICE)

        assertThat(form.penalty("Spóźnienie").penaltyRange).isEqualTo(PenaltyFormEntry.RangeData(1.0, 5.0))
        assertThat(form.penalty("Bałagan").penaltyDiscrete!!.values).containsExactly(5.0, 10.0)
        assertThat(form.penalty("Niesportowe zachowanie").penaltySingle!!.value).isEqualTo(25.5)
        assertThat(form.penalty("Zero balsy").penaltyType).isEqualTo(PenaltyFormEntry.PenaltyType.ZERO_BALSA)
    }

    @Test
    fun `stores nested sections and scoring groups`() {
        val form = defineForm {
            section("Pojazd") {
                subjective("Wygląd")
                group("Przejazd") {
                    objective("Start")
                    objective("Meta")
                }
            }
        }

        val vehicle = form.dt("Pojazd")
        assertThat(vehicle.type).isEqualTo(EntryType.SECTION)
        assertThat(vehicle.entries.map { it.name }).containsExactly("Wygląd", "Przejazd")
        assertThat(form.dt("Przejazd").type).isEqualTo(EntryType.SCORING_GROUP)
        assertThat(form.dt("Przejazd").entries.map { it.name }).containsExactly("Start", "Meta")
    }

    @Test
    fun `stores translations`() {
        val form = defineForm {
            subjective("Kreatywność", translation = "Creativity")
            style("Kostiumy", translation = "Costumes")
            penalty("Spóźnienie", translation = "Late arrival")
        }

        assertThat(form.dt("Kreatywność").translation).isEqualTo("Creativity")
        assertThat(form.style("Kostiumy").translation).isEqualTo("Costumes")
        assertThat(form.penalty("Spóźnienie").translation).isEqualTo("Late arrival")
    }

    @Test
    fun `assigns a unique id to every entry, nested ones included`() {
        val form = defineForm {
            section("Sekcja") {
                subjective("A")
                group("Grupa") { objective("B") }
            }
            style("Styl")
            penalty("Kara")
        }

        val ids = form.allDtEntries().map { it.id } + form.styleEntries.map { it.id } + form.penaltyEntries.map { it.id }
        assertThat(ids).hasSize(6).doesNotContainNull().doesNotHaveDuplicates()
    }

    @Test
    fun `keeps ids of existing entries and assigns new ones to added entries`() {
        val before = defineForm {
            subjective("DT")
            style("Styl")
        }

        val after = defineForm {
            subjective("DT renamed", id = before.idOf("DT"))
            subjective("DT new")
            style("Styl", id = before.idOf("Styl"))
        }

        assertThat(after.idOf("DT renamed")).isEqualTo(before.idOf("DT"))
        assertThat(after.idOf("Styl")).isEqualTo(before.idOf("Styl"))
        assertThat(after.idOf("DT new")).isNotIn(before.idOf("DT"), before.idOf("Styl"))
    }

    @Test
    fun `updates entry settings in place`() {
        val before = defineForm { subjective("DT") }

        val after = defineForm { objective("DT", noElement = true, id = before.idOf("DT")) }

        val dt = after.dt("DT")
        assertThat(dt.id).isEqualTo(before.idOf("DT"))
        assertThat(dt.scoring!!.scoringType).isEqualTo(ScoringType.OBJECTIVE)
        assertThat(dt.scoring!!.noElementEnabled).isTrue()
    }

    @Test
    fun `changes penalty type in place`() {
        val before = defineForm { penalty("Kara") }

        val after = defineForm { discretePenalty("Kara", 5.0, 10.0, id = before.idOf("Kara")) }

        val penalty = after.penalty("Kara")
        assertThat(penalty.id).isEqualTo(before.idOf("Kara"))
        assertThat(penalty.penaltyType).isEqualTo(PenaltyFormEntry.PenaltyType.DISCRETE)
        assertThat(penalty.penaltyDiscrete!!.values).containsExactly(5.0, 10.0)
    }

    @Test
    fun `removes entries omitted from the request`() {
        val before = defineForm {
            subjective("DT")
            style("Styl")
            penalty("Kara")
        }

        val after = defineForm {
            style("Styl", id = before.idOf("Styl"))
        }

        assertThat(after.dtEntries).isEmpty()
        assertThat(after.styleEntries.map { it.name }).containsExactly("Styl")
        assertThat(after.penaltyEntries).isEmpty()
    }

    @Test
    fun `keeps entry order and sort indexes`() {
        val form = defineForm {
            subjective("DT 1")
            subjective("DT 2")
            section("Sekcja") {
                subjective("Nested 1")
                subjective("Nested 2")
            }
            style("Styl 1")
            style("Styl 2")
            penalty("Kara 1")
            penalty("Kara 2")
        }

        assertThat(form.dtEntries.map { it.name to it.sortIndex })
            .containsExactly("DT 1" to 0, "DT 2" to 1, "Sekcja" to 2)
        assertThat(form.dt("Sekcja").entries.map { it.name to it.sortIndex })
            .containsExactly("Nested 1" to 0, "Nested 2" to 1)
        assertThat(form.styleEntries.map { it.name to it.sortIndex }).containsExactly("Styl 1" to 0, "Styl 2" to 1)
        assertThat(form.penaltyEntries.map { it.name to it.sortIndex }).containsExactly("Kara 1" to 0, "Kara 2" to 1)
    }

    @Test
    fun `reorders entries`() {
        val before = defineForm {
            subjective("DT 1")
            subjective("DT 2")
            subjective("DT 3")
        }

        val after = defineForm {
            subjective("DT 3", id = before.idOf("DT 3"))
            subjective("DT 1", id = before.idOf("DT 1"))
            subjective("DT 2", id = before.idOf("DT 2"))
        }

        assertThat(after.dtEntries.map { it.name to it.sortIndex })
            .containsExactly("DT 3" to 0, "DT 1" to 1, "DT 2" to 2)
        assertThat(after.idOf("DT 3")).isEqualTo(before.idOf("DT 3"))
    }

    @Test
    fun `forms of different problems are independent`() {
        defineForm(problem = 1) { subjective("Problem 1 DT") }
        defineForm(problem = 2) { subjective("Problem 2 DT") }

        assertThat(getForm(1).dtEntries.map { it.name }).containsExactly("Problem 1 DT")
        assertThat(getForm(2).dtEntries.map { it.name }).containsExactly("Problem 2 DT")
    }

    @Test
    fun `problem without a definition has an empty form`() {
        val form = getForm(problem = 5)

        assertThat(form.dtEntries).isEmpty()
        assertThat(form.styleEntries).isEmpty()
        assertThat(form.penaltyEntries).isEmpty()
    }

    @Disabled("BUG: ids are allocated from max(existing ids) + 1, so after deleting the newest entry its id is reused and old results attach to the new entry")
    @Test
    fun `does not reuse the id of a removed entry`() {
        val first = defineForm {
            subjective("Old 1")
            subjective("Old 2")
        }
        defineForm { subjective("Old 1", id = first.idOf("Old 1")) }

        val after = defineForm {
            subjective("Old 1", id = first.idOf("Old 1"))
            subjective("New")
        }

        assertThat(after.idOf("New")).isNotEqualTo(first.idOf("Old 2"))
    }
}
