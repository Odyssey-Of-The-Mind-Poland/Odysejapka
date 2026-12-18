package odyseja.odysejapka.form

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.within
import org.junit.jupiter.api.Test

class TeamSheetScoresTest {

    @Test
    fun `entry score is the average of all its judges`() {
        val sheet = teamSheet {
            dt("DT", a = listOf(10, 20, 30), b = listOf(15, 25))
            style("Styl", 5, 10, 15)
        }

        assertThat(sheet.dt("DT").score).isEqualTo(20.0)
        assertThat(sheet.style("Styl").score).isEqualTo(10.0)
    }

    @Test
    fun `missing judge scores are left out of the average`() {
        val sheet = teamSheet {
            dt("DT", a = listOf(10, null, 30), b = listOf(null, 25))
        }

        assertThat(sheet.dt("DT").score).isCloseTo(65.0 / 3, within(1e-9))
    }

    @Test
    fun `unscored DT counts as zero, unscored style and penalty stay empty`() {
        val sheet = teamSheet {
            dt("DT")
            style("Styl")
            penalty("Kara", null)
        }

        assertThat(sheet.dt("DT").score).isZero()
        assertThat(sheet.style("Styl").score).isNull()
        assertThat(sheet.penalty("Kara").points).isNull()
        assertThat(sheet.scores.total).isZero()
    }

    @Test
    fun `no element scores zero regardless of judges' scores`() {
        val sheet = teamSheet {
            dt("Pomiar", a = listOf(5, 5), noElement = true)
        }

        assertThat(sheet.dt("Pomiar").score).isZero()
    }

    @Test
    fun `scoring group is worth the sum of its entries`() {
        val sheet = teamSheet {
            group("Przejazd") {
                dt("Start", a = listOf(10))
                dt("Meta", a = listOf(20), noElement = true)
                dt("Powrót", a = listOf(5))
            }
        }

        assertThat(sheet.dtEntry("Przejazd").score).isEqualTo(15.0)
        assertThat(sheet.scores.dt).isEqualTo(15.0)
    }

    @Test
    fun `entries in sections count towards DT`() {
        val sheet = teamSheet {
            dt("DT", a = listOf(1))
            section("Pojazd") {
                dt("Wygląd", a = listOf(4))
                group("Przejazd") { dt("Start", a = listOf(2)) }
            }
        }

        assertThat(sheet.scores.dt).isEqualTo(7.0)
    }

    @Test
    fun `total is DT plus style minus penalties`() {
        val sheet = teamSheet {
            dt("DT 1", a = listOf(10))
            dt("DT 2", a = listOf(20))
            style("Styl 1", 5)
            style("Styl 2", 15)
            penalty("Kara 1", 1)
            penalty("Kara 2", 3)
        }

        val scores = sheet.scores
        assertThat(scores.dt).isEqualTo(30.0)
        assertThat(scores.style).isEqualTo(20.0)
        assertThat(scores.penalty).isEqualTo(4.0)
        assertThat(scores.total).isEqualTo(46.0)
    }

    @Test
    fun `weight held is reported apart from the total`() {
        val sheet = teamSheet {
            dt("DT", a = listOf(10))
            weightsHeld = listOf(2.5, 5.0)
        }

        assertThat(sheet.scores.weight).isEqualTo(7.5)
        assertThat(sheet.scores.total).isEqualTo(10.0)
    }

    @Test
    fun `sheet without weight held has no weight`() {
        assertThat(teamSheet { dt("DT") }.scores.weight).isNull()
    }
}
