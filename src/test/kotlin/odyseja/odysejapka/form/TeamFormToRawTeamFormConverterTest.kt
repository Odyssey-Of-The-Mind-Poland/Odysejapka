package odyseja.odysejapka.form

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.within
import org.junit.jupiter.api.Test

class TeamFormToRawTeamFormConverterTest {

    private fun TeamForm.raw(english: Boolean = false) = TeamFormToRawTeamFormConverter.convert(this, useTranslation = english)

    private fun RawTeamForm.dtRows() = dtEntries.map { it.name to it.averageScore }

    @Test
    fun `copies team details`() {
        val raw = teamForm {
            teamName = "Drużyna"
            cityName = "Gdańsk"
            problem = 3
            age = 2
            performanceAt = "12:00"
            performanceTime = "7:30"
        }.raw()

        assertThat(raw.teamName).isEqualTo("Drużyna")
        assertThat(raw.cityName).isEqualTo("Gdańsk")
        assertThat(raw.problem).isEqualTo(3)
        assertThat(raw.age).isEqualTo(2)
        assertThat(raw.performanceAt).isEqualTo("12:00")
        assertThat(raw.performanceTime).isEqualTo("7:30")
    }

    @Test
    fun `entry score is the average of all its judges`() {
        val raw = teamForm {
            dt("DT", a = listOf(10, 20, 30), b = listOf(15, 25))
            style("Styl", 5, 10, 15)
        }.raw()

        assertThat(raw.dtEntries.single().averageScore).isEqualTo(20.0)
        assertThat(raw.styleEntries.single().averageScore).isEqualTo(10.0)
    }

    @Test
    fun `missing judge scores are left out of the average`() {
        val raw = teamForm {
            dt("DT", a = listOf(10, null, 30), b = listOf(null, 25))
        }.raw()

        assertThat(raw.dtEntries.single().averageScore).isCloseTo(65.0 / 3, within(1e-9))
    }

    @Test
    fun `unscored DT counts as zero, unscored style and penalty stay empty`() {
        val raw = teamForm {
            dt("DT")
            style("Styl")
            penalty("Kara", null)
        }.raw()

        assertThat(raw.dtEntries.single().averageScore).isZero()
        assertThat(raw.styleEntries.single().averageScore).isNull()
        assertThat(raw.penaltyEntries.single().averageScore).isNull()
        assertThat(listOf(raw.dtSum, raw.styleSum, raw.penaltySum, raw.totalSum)).containsOnly(0.0)
    }

    @Test
    fun `penalties are subtracted from the total`() {
        val raw = teamForm {
            dt("DT 1", a = listOf(10))
            dt("DT 2", a = listOf(20))
            style("Styl 1", 5)
            style("Styl 2", 15)
            penalty("Kara 1", 1)
            penalty("Kara 2", 3)
        }.raw()

        assertThat(raw.dtSum).isEqualTo(30.0)
        assertThat(raw.styleSum).isEqualTo(20.0)
        assertThat(raw.penaltySum).isEqualTo(4.0)
        assertThat(raw.totalSum).isEqualTo(46.0)
    }

    @Test
    fun `no element scores zero regardless of judges' scores`() {
        val raw = teamForm {
            dt("Pomiar", a = listOf(5, 5), noElement = true)
            group("Przejazd") {
                dt("Start", a = listOf(3))
                dt("Meta", a = listOf(4), noElement = true)
            }
        }.raw()

        assertThat(raw.dtRows()).containsExactly("1. Pomiar" to 0.0, "2. Przejazd" to 3.0)
        assertThat(raw.dtSum).isEqualTo(3.0)
    }

    @Test
    fun `top level DT entries are numbered`() {
        val raw = teamForm {
            dt("Pierwszy", a = listOf(1))
            dt("Drugi", a = listOf(2))
        }.raw()

        assertThat(raw.dtRows()).containsExactly("1. Pierwszy" to 1.0, "2. Drugi" to 2.0)
    }

    @Test
    fun `section becomes a header followed by lettered entries`() {
        val raw = teamForm {
            section("Pojazd") {
                dt("Wygląd", a = listOf(10))
                dt("Pomiar", a = listOf(20), noElement = true)
            }
        }.raw()

        assertThat(raw.dtRows()).containsExactly(
            "1. Pojazd" to null,
            "a. Wygląd" to 10.0,
            "b. Pomiar" to 0.0
        )
        assertThat(raw.dtEntries.map { it.isSectionHeader }).containsExactly(true, false, false)
        assertThat(raw.dtEntries.map { it.noElement }).containsExactly(false, false, true)
        assertThat(raw.dtSum).isEqualTo(10.0)
    }

    @Test
    fun `entries deeper than two levels are not numbered`() {
        val raw = teamForm {
            section("Poziom 1") {
                section("Poziom 2") {
                    dt("Poziom 3", a = listOf(10))
                }
            }
        }.raw()

        assertThat(raw.dtRows()).containsExactly("1. Poziom 1" to null, "a. Poziom 2" to null, "Poziom 3" to 10.0)
    }

    @Test
    fun `scoring group collapses into one row with the sum of its entries`() {
        val raw = teamForm {
            group("Przejazd") {
                dt("Start", a = listOf(10))
                dt("Meta", a = listOf(20))
            }
        }.raw()

        assertThat(raw.dtRows()).containsExactly("1. Przejazd" to 30.0)
        assertThat(raw.dtEntries.single().isSectionHeader).isFalse()
        assertThat(raw.dtSum).isEqualTo(30.0)
    }

    @Test
    fun `scoring group inside a section is a lettered row`() {
        val raw = teamForm {
            section("Pojazd") {
                dt("Wygląd", a = listOf(4))
                group("Przejazd") {
                    dt("Start", a = listOf(1))
                    dt("Meta", a = listOf(2))
                }
            }
        }.raw()

        assertThat(raw.dtRows()).containsExactly("1. Pojazd" to null, "a. Wygląd" to 4.0, "b. Przejazd" to 3.0)
        assertThat(raw.dtSum).isEqualTo(7.0)
    }

    @Test
    fun `numbering follows sort index of top level entries`() {
        val raw = teamForm {
            dt("DT", a = listOf(1))
            section("Sekcja") { dt("Nested", a = listOf(2)) }
            group("Grupa") { dt("W grupie", a = listOf(3)) }
        }.raw()

        assertThat(raw.dtEntries.map { it.name }).containsExactly("1. DT", "2. Sekcja", "a. Nested", "3. Grupa")
    }

    @Test
    fun `english version uses translations and falls back to the original name`() {
        val raw = teamForm {
            dt("Kreatywność", a = listOf(1), translation = "Creativity")
            dt("Bez tłumaczenia", a = listOf(1))
            style("Kostiumy", 1, translation = "Costumes")
            penalty("Spóźnienie", 1, translation = " ")
        }.raw(english = true)

        assertThat(raw.dtEntries.map { it.name }).containsExactly("1. Creativity", "2. Bez tłumaczenia")
        assertThat(raw.styleEntries.single().name).isEqualTo("Costumes")
        assertThat(raw.penaltyEntries.single().name).isEqualTo("Spóźnienie")
    }

    @Test
    fun `polish version ignores translations`() {
        val raw = teamForm {
            dt("Kreatywność", a = listOf(1), translation = "Creativity")
        }.raw()

        assertThat(raw.dtEntries.single().name).isEqualTo("1. Kreatywność")
    }
}
