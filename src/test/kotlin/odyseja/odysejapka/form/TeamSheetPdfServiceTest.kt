package odyseja.odysejapka.form

import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import odyseja.odysejapka.form.definition.JudgeCount
import odyseja.odysejapka.form.definition.JudgesType
import odyseja.odysejapka.form.definition.ObjectiveBuckets
import odyseja.odysejapka.form.definition.OvertimeRule
import odyseja.odysejapka.form.definition.PenaltyEntry
import odyseja.odysejapka.form.definition.ScoringRule
import odyseja.odysejapka.form.definition.ScoringType
import odyseja.odysejapka.form.definition.StyleEntry
import odyseja.odysejapka.form.definition.SubjectiveRanges
import odyseja.odysejapka.form.pdf.TeamSheetPdfService
import odyseja.odysejapka.form.sheet.DtSheetEntry
import odyseja.odysejapka.form.sheet.PenaltySheetEntry
import odyseja.odysejapka.form.sheet.PerformanceInfo
import odyseja.odysejapka.form.sheet.PerformanceTime
import odyseja.odysejapka.form.sheet.StyleSheetEntry
import odyseja.odysejapka.form.sheet.TeamSheet
import odyseja.odysejapka.pdf.TypstRenderer
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Test
import java.io.File

class TeamSheetPdfServiceTest {

    @Test
    fun `renders the polish sheet on one page`() {
        val pdf = service.generatePdf(sheet())
        save("team-form.pdf", pdf)

        assertThat(String(pdf, 0, 5)).isEqualTo("%PDF-")
        assertThat(pages(pdf)).isEqualTo(1)
    }

    @Test
    fun `renders the english sheet on one page`() {
        val pdf = service.generatePdf(sheet(), english = true)
        save("team-form-en.pdf", pdf)

        assertThat(pages(pdf)).isEqualTo(1)
    }

    @Test
    fun `a very long sheet is still one page`() {
        val entries = (1..60).map { scoring(it.toLong(), "Wpis numer $it") }
        val pdf = service.generatePdf(sheet().copy(dtEntries = entries))
        save("team-form-long.pdf", pdf)

        assertThat(pages(pdf)).isEqualTo(1)
    }

    @Test
    fun `an empty sheet renders`() {
        val empty = sheet().copy(dtEntries = emptyList(), styleEntries = emptyList(), penaltyEntries = emptyList(),
            availablePenalties = emptyList(), performanceAt = "")

        assertThat(pages(service.generatePdf(empty))).isEqualTo(1)
    }

    private fun scoring(id: Long, name: String, a: Long? = 7, bucket: Boolean = false) = DtSheetEntry.Scoring(
        id = id, name = name, sortIndex = id.toInt() - 1,
        scoring = if (bucket) ScoringRule(ScoringType.OBJECTIVE, objectiveBucket = ObjectiveBuckets.ZERO_FIVE, judges = JudgesType.A)
        else ScoringRule(ScoringType.SUBJECTIVE, subjectiveRange = SubjectiveRanges.ONE_TO_TEN, judges = JudgesType.A),
        a = mapOf(1 to a),
    )

    private fun sheet(): TeamSheet {
        val available = listOf(
            PenaltyEntry.Range(1, "Naruszenie Sedna Zadania (każde przewinienie)", "Violation of the Spirit of the Problem", 0, PenaltyEntry.RangeData(1.0, 30.0)),
            PenaltyEntry.Range(2, "Niesportowe Zachowanie (każde przewinienie)", null, 1, PenaltyEntry.RangeData(1.0, 30.0)),
            PenaltyEntry.Single(3, "Nieprawidłowość Znaku Drużynowego", null, 2, PenaltyEntry.SingleData(2.0)),
            PenaltyEntry.Discrete(4, "Przekroczenie limitu kosztów", null, 3, PenaltyEntry.DiscreteData(listOf(1.0, 5.0, 10.0))),
            PenaltyEntry.Overtime(5, sortIndex = 4),
        )
        return TeamSheet(
            performance = PerformanceInfo(1, "Szkoła Podstawowa nr 12 w Kielcach", "Kielce", 4, 2, isFo = true),
            judges = JudgeCount(),
            performanceAt = "10:30",
            performanceTime = PerformanceTime(8, 27),
            dtEntries = listOf(
                DtSheetEntry.Section(
                    10, "Efekty specjalne", "Special effects", 0,
                    listOf(scoring(11, "polegał na manipulacji światłem", 5, bucket = true), scoring(12, "kreatywność metod", 9)),
                ),
                DtSheetEntry.Group(13, "Spadająca gwiazda", null, 1, listOf(scoring(14, "materialny obiekt", 5, bucket = true), scoring(15, "kreatywność")), ScoringRule(ScoringType.OBJECTIVE)),
                scoring(16, "Pojazd", 8).copy(sortIndex = 2),
                scoring(17, "Brakujący element", null).copy(sortIndex = 3, noElement = true, noElementComment = "Nie pokazano w trakcie występu"),
            ),
            styleEntries = (1..5).map { StyleSheetEntry(StyleEntry(20L + it, "Element stylu $it", null, sortIndex = it), mapOf(1 to it.toLong() + 4)) },
            availablePenalties = available,
            penaltyEntries = listOf(
                PenaltySheetEntry("p1", available[0], 5, comment = "Zmiana zasad po rozpoczęciu występu"),
                PenaltySheetEntry("p2", available[0], 3, comment = "Druga przewina"),
                PenaltySheetEntry("overtime-5", available[4], 14),
            ),

        )
    }

    private fun pages(pdf: ByteArray) = Regex("/Type\\s*/Page(?![s\\w])").findAll(String(pdf, Charsets.ISO_8859_1)).count()

    private fun save(name: String, pdf: ByteArray) {
        File("build/test-output").apply { mkdirs() }.resolve(name).writeBytes(pdf)
    }

    companion object {
        private val renderer = TypstRenderer(jacksonObjectMapper())
        private val service = TeamSheetPdfService(renderer)

        @JvmStatic
        @AfterAll
        fun close() = renderer.destroy()
    }
}
