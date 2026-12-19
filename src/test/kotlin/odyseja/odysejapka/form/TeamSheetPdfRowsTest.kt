package odyseja.odysejapka.form

import odyseja.odysejapka.form.pdf.TeamSheetPdfRows
import odyseja.odysejapka.form.sheet.TeamSheet
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class TeamSheetPdfRowsTest {

    private fun TeamSheet.rows(english: Boolean = false) = TeamSheetPdfRows.of(this, english)

    private fun TeamSheetPdfRows.dtRows() = dt.map { it.name to it.score }

    @Test
    fun `top level DT entries are numbered`() {
        val rows = teamSheet {
            dt("Pierwszy", a = listOf(1))
            dt("Drugi", a = listOf(2))
        }.rows()

        assertThat(rows.dtRows()).containsExactly("1. Pierwszy" to 1.0, "2. Drugi" to 2.0)
    }

    @Test
    fun `section becomes a header followed by lettered entries`() {
        val rows = teamSheet {
            section("Pojazd") {
                dt("Wygląd", a = listOf(10))
                dt("Pomiar", a = listOf(20), noElement = true)
            }
        }.rows()

        assertThat(rows.dtRows()).containsExactly(
            "1. Pojazd" to null,
            "a. Wygląd" to 10.0,
            "b. Pomiar" to 0.0
        )
        assertThat(rows.dt.map { it.isSectionHeader }).containsExactly(true, false, false)
        assertThat(rows.dt.map { it.noElement }).containsExactly(false, false, true)
    }

    @Test
    fun `entries deeper than two levels are not numbered`() {
        val rows = teamSheet {
            section("Poziom 1") {
                section("Poziom 2") {
                    dt("Poziom 3", a = listOf(10))
                }
            }
        }.rows()

        assertThat(rows.dtRows()).containsExactly("1. Poziom 1" to null, "a. Poziom 2" to null, "Poziom 3" to 10.0)
    }

    @Test
    fun `scoring group collapses into one row with the sum of its entries`() {
        val rows = teamSheet {
            group("Przejazd") {
                dt("Start", a = listOf(10))
                dt("Meta", a = listOf(20))
            }
        }.rows()

        assertThat(rows.dtRows()).containsExactly("1. Przejazd" to 30.0)
        assertThat(rows.dt.single().isSectionHeader).isFalse()
    }

    @Test
    fun `scoring group inside a section is a lettered row`() {
        val rows = teamSheet {
            section("Pojazd") {
                dt("Wygląd", a = listOf(4))
                group("Przejazd") {
                    dt("Start", a = listOf(1))
                    dt("Meta", a = listOf(2))
                }
            }
        }.rows()

        assertThat(rows.dtRows()).containsExactly("1. Pojazd" to null, "a. Wygląd" to 4.0, "b. Przejazd" to 3.0)
    }

    @Test
    fun `numbering follows sort index of top level entries`() {
        val rows = teamSheet {
            dt("DT", a = listOf(1))
            section("Sekcja") { dt("Nested", a = listOf(2)) }
            group("Grupa") { dt("W grupie", a = listOf(3)) }
        }.rows()

        assertThat(rows.dt.map { it.name }).containsExactly("1. DT", "2. Sekcja", "a. Nested", "3. Grupa")
    }

    @Test
    fun `style and penalty rows carry their scores`() {
        val rows = teamSheet {
            style("Kostiumy", 4, 6)
            style("Bez oceny")
            penalty("Spóźnienie", 3)
        }.rows()

        assertThat(rows.style.map { it.name to it.score }).containsExactly("Kostiumy" to 5.0, "Bez oceny" to null)
        assertThat(rows.penalties.map { it.name to it.score }).containsExactly("Spóźnienie" to 3.0)
    }

    @Test
    fun `overtime penalty row sits where the form defines it`() {
        val sheet = teamSheet {
            penalty("Spóźnienie", 3)
            overtime(4)
        }

        assertThat(sheet.rows().penalties.map { it.name to it.score })
            .containsExactly("Spóźnienie" to 3.0, "Przekroczenie regulaminowego czasu" to 4.0)
        assertThat(sheet.rows(english = true).penalties.last().name).isEqualTo("Over time limit")
    }

    @Test
    fun `overtime row can be moved before other penalties`() {
        val rows = teamSheet {
            overtime(4)
            penalty("Spóźnienie", 3)
        }.rows()

        assertThat(rows.penalties.map { it.name }).containsExactly("Przekroczenie regulaminowego czasu", "Spóźnienie")
    }

    @Test
    fun `overtime row is empty when the time was not exceeded`() {
        val rows = teamSheet { overtime(null) }.rows()

        assertThat(rows.penalties.map { it.name to it.score }).containsExactly("Przekroczenie regulaminowego czasu" to null)
    }

    @Test
    fun `no overtime row for a problem without the overtime penalty`() {
        val rows = teamSheet { penalty("Spóźnienie", 3) }.rows()

        assertThat(rows.penalties.map { it.name }).containsExactly("Spóźnienie")
    }

    @Test
    fun `english version uses translations and falls back to the original name`() {
        val rows = teamSheet {
            dt("Kreatywność", a = listOf(1), translation = "Creativity")
            dt("Bez tłumaczenia", a = listOf(1))
            style("Kostiumy", 1, translation = "Costumes")
            penalty("Spóźnienie", 1, translation = " ")
        }.rows(english = true)

        assertThat(rows.dt.map { it.name }).containsExactly("1. Creativity", "2. Bez tłumaczenia")
        assertThat(rows.style.single().name).isEqualTo("Costumes")
        assertThat(rows.penalties.single().name).isEqualTo("Spóźnienie")
    }

    @Test
    fun `polish version ignores translations`() {
        val rows = teamSheet {
            dt("Kreatywność", a = listOf(1), translation = "Creativity")
        }.rows()

        assertThat(rows.dt.single().name).isEqualTo("1. Kreatywność")
    }
}
