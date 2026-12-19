package odyseja.odysejapka.rak

import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import odyseja.odysejapka.gad.Team
import odyseja.odysejapka.pdf.TypstRenderer
import odyseja.odysejapka.problem.ProblemService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import java.io.File

class ResultsPdfServiceTest {

    @Test
    fun `renders results with and without the weight column`() {
        val teams = (1..25).map { team("0402-$it", problem = 4, score = 100f - it) } +
                (1..6).map { team("0102-$it", problem = 1, score = 90f - it) }

        val pdf = service.generatePdf(teams, contestName = "Test: ŁÓDŹ & co")
        File("build/test-output").apply { mkdirs() }.resolve("results.pdf").writeBytes(pdf)
        val short = service.generateShortPdf(teams)
        File("build/test-output").resolve("results-short.pdf").writeBytes(short)

        assertThat(String(pdf, 0, 5)).isEqualTo("%PDF-")
        assertThat(pages(pdf)).isGreaterThan(pages(short))
    }

    private fun team(code: String, problem: Int, score: Float) = Team(
        performanceHour = "10:00", spontanHour = "11:00",
        code = "P${problem}A2".let { "0${problem}0" + "2" } + code.takeLast(1),
        membershipNumber = "1", league = "0", part = "1",
        teamName = "Drużyna $code", shortTeamName = "Drużyna $code", city = "Łódź",
        zspRow = 1, day = "sobota", stage = 1, zspSheet = null,
        longTermScore = score, styleScore = score / 2, penaltyScore = if (code.endsWith("3")) -5f else 0f,
        weightHeld = if (problem == 4) score / 10 else null, spontaneousScore = score / 4, ranatra = code.endsWith("2"),
    )

    private fun pages(pdf: ByteArray) = Regex("/Type\\s*/Page(?![s\\w])").findAll(String(pdf, Charsets.ISO_8859_1)).count()

    companion object {
        private val renderer = TypstRenderer(jacksonObjectMapper())
        private val problems = mock(ProblemService::class.java).also {
            org.mockito.Mockito.`when`(it.getProblems()).thenReturn(emptyList())
        }
        private val service = ResultsPdfService(problems, renderer)

        @JvmStatic
        @AfterAll
        fun close() = renderer.destroy()
    }
}
