package odyseja.odysejapka.parity

import odyseja.odysejapka.city.KonkursLevel
import odyseja.odysejapka.form.FormTestBase
import odyseja.odysejapka.form.definition.DtEntry
import odyseja.odysejapka.form.definition.PenaltyEntry
import odyseja.odysejapka.form.definition.ProblemForm
import odyseja.odysejapka.form.sheet.DtSheetEntry
import odyseja.odysejapka.form.sheet.PerformanceTime
import odyseja.odysejapka.form.submission.SubmissionRequest
import org.assertj.core.api.SoftAssertions
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import kotlin.math.abs

/**
 * Pipeline: szablon arkusza -> punkty wpisane przez sędziów -> porównanie z tym, co policzył legacy arkusz Google.
 * Wszystko przez publiczne endpointy (`FormController`), jak w pozostałych testach e2e.
 * Dane: `src/parityTest/resources/parity` (generuje je `scripts/parity/extract_parity.py`), zob. parity-tests.md.
 */
class FormParityTest : FormTestBase() {

    @ParameterizedTest(name = "{0}")
    @MethodSource("sheets")
    fun `system scores the sheet like the legacy spreadsheet`(id: String, sheet: ParitySheet) {
        val template = ParityData.template(sheet.template)
        val problem = sheet.problem

        // 1. szablon: formularz problemu z arkusza
        if (appliedTemplates[problem] != sheet.template) {
            formClient.setFormData(problem, template.form)
            appliedTemplates[problem] = sheet.template
        }
        val form = getForm(problem)

        // 2. drużyna w mieście z taką liczbą sędziów, jaką miał arkusz
        val level = if (sheet.source.level == "FO") KonkursLevel.FINAL else KonkursLevel.REGIONAL
        val city = city(level)
        val age = ageOf(sheet)
        val league = sheet.team.league.orEmpty()
        judges(city, sheet.judges.dtA, sheet.judges.dtB, sheet.judges.style, problem, age, league)
        val performanceId = createPerformance(city.id, sheet.team.name ?: "Team", problem, age, league = league)

        // 3. punkty sędziów
        formClient.setTeamResults(performanceId, request(sheet, form), null)
        val view = formClient.getTeamResults(performanceId, null)

        // 4. porównanie z legacy
        val soft = SoftAssertions()
        val scores = view.sheet.scores
        val legacy = sheet.legacy
        // Walidacja jest ostrzejsza niż legacy (np. wymaga ocen od wszystkich sędziów) – to nie wpływa na punkty,
        // więc zbieramy do raportu zamiast oblewać test: build/parity-report/validation-issues.txt
        reportValidation(id, view.issues.filter { it.severity == odyseja.odysejapka.form.sheet.Issue.Severity.ERROR }
            .map { "${it.field}:${it.rule}" }.filterNot { it in PLACEHOLDER_RULES && sheet.performance.at.isBlank() || it == "PERFORMANCE_TIME:performance-time-required" })
        legacy.dtTotal?.let { soft.assertThat(scores.dt).describedAs("suma DT").isCloseTo(it, TOLERANCE) }
        legacy.styleTotal?.let { soft.assertThat(scores.style).describedAs("suma stylu").isCloseTo(it, TOLERANCE) }
        legacy.penaltyTotal?.takeUnless { id in KNOWN_PENALTY_DIFFERENCES }?.let {
            soft.assertThat(scores.penalty).describedAs("suma kar").isCloseTo(abs(it), TOLERANCE)
        }
        if (problem == 4) {
            legacy.weight?.let { soft.assertThat(scores.weight).describedAs("utrzymany ciężar").isCloseTo(it, TOLERANCE) }
        }

        val ours = reportedDtScores(view.sheet.dtEntries)
        soft.assertThat(ours.size).describedAs("liczba wierszy DT").isEqualTo(legacy.dt.size)
        ours.zip(legacy.dt).forEach { (score, row) ->
            soft.assertThat(score).describedAs("DT ${row.label} ${row.name}").isCloseTo(row.value, TOLERANCE)
        }
        val styles = view.sheet.styleEntries.map { it.score ?: 0.0 }
        soft.assertThat(styles.size).describedAs("liczba wierszy stylu").isEqualTo(legacy.style.size)
        styles.zip(legacy.style).forEach { (score, row) ->
            soft.assertThat(score).describedAs("styl ${row.label} ${row.name}").isCloseTo(row.value, TOLERANCE)
        }
        soft.assertAll()
    }

    /** Wiersze DT jak w arkuszu surowym: sekcje to tylko nagłówki, grupa to jeden wiersz z sumą. */
    private fun reportedDtScores(entries: List<DtSheetEntry>): List<Double> = entries.flatMap {
        when (it) {
            is DtSheetEntry.Section -> reportedDtScores(it.entries)
            else -> listOf(it.score)
        }
    }

    private fun request(sheet: ParitySheet, form: ProblemForm): SubmissionRequest {
        val dtLeaves = form.allDtEntries().filterIsInstance<DtEntry.Scoring>()
        require(dtLeaves.size == sheet.input.dt.size) { "DT: formularz ma ${dtLeaves.size} pozycji, arkusz ${sheet.input.dt.size}" }
        val dt = dtLeaves.zip(sheet.input.dt).map { (entry, input) ->
            require(entry.name == input.name) { "DT: '${entry.name}' != '${input.name}'" }
            SubmissionRequest.DtResult(
                entryId = entry.id!!,
                a = judgeMap(input.a),
                b = judgeMap(input.b),
                noElement = input.noElement,
                comment = if (input.noElement) LEGACY_COMMENT else null,
            )
        }
        require(form.styleEntries.size == sheet.input.style.size) { "styl: ${form.styleEntries.size} != ${sheet.input.style.size}" }
        val style = form.styleEntries.zip(sheet.input.style).map { (entry, input) ->
            SubmissionRequest.StyleResult(entry.id!!, judgeMap(input.scores), styleName = LEGACY_COMMENT)
        }
        val formPenalties = form.penaltyEntries.filter { it !is PenaltyEntry.Overtime }
        val inputPenalties = sheet.input.penalties.filter { it.type != "OVERTIME" }
        require(formPenalties.size == inputPenalties.size) { "kary: ${formPenalties.size} != ${inputPenalties.size}" }
        val penalties = formPenalties.zip(inputPenalties).mapNotNull { (entry, input) -> penalty(entry, input) }
        // Legacy nie wymagał godziny ani czasu (np. w problemie 4); system tak, więc wstawiamy neutralne wartości
        val time = sheet.performance.time
        return SubmissionRequest(
            performanceAt = sheet.performance.at.ifBlank { "00:00" },
            performanceTime = time?.let { PerformanceTime(it.minutes, it.seconds) } ?: PerformanceTime(8, 0),
            dt = dt,
            style = style,
            penalties = penalties,
            weightsHeld = sheet.input.weights.orEmpty(),
        )
    }

    private fun penalty(entry: PenaltyEntry, input: ParitySheet.Penalty): SubmissionRequest.PenaltyResult? {
        val points = input.points?.takeIf { it > 0 }
        return when (entry) {
            is PenaltyEntry.ZeroBalsa ->
                if (input.checked) SubmissionRequest.PenaltyResult(entry.id!!, zeroBalsa = true, comment = LEGACY_COMMENT) else null
            is PenaltyEntry.Single ->
                if (input.checked || points != null) {
                    SubmissionRequest.PenaltyResult(entry.id!!, points = entry.penaltySingle.value.toLong(), comment = LEGACY_COMMENT)
                } else null
            else -> points?.let { SubmissionRequest.PenaltyResult(entry.id!!, points = it.toLong(), comment = LEGACY_COMMENT) }
        }
    }

    /** Sędziowie numerowani od 1; pusty slot zostaje pusty. */
    private fun judgeMap(scores: List<Double?>): Map<Int, Long?> =
        scores.mapIndexed { i, v -> (i + 1) to v?.also { require(it == Math.rint(it)) { "ułamkowa ocena sędziego: $it" } }?.toLong() }.toMap()

    /** Kod drużyny `P3G2_POZ_039`: cyfra po `G` to grupa wiekowa. */
    private fun ageOf(sheet: ParitySheet): Int =
        Regex("""P\d+G(\d)""").find(sheet.team.code.orEmpty())?.groupValues?.get(1)?.toInt() ?: 1

    private fun reportValidation(id: String, issues: List<String>) {
        if (issues.isEmpty()) return
        synchronized(validationReport) {
            validationReport.parentFile.mkdirs()
            validationReport.appendText("$id: ${issues.joinToString()}\n")
        }
    }

    companion object {
        private const val LEGACY_COMMENT = "legacy"

        /**
         * Znane różnice (sprawdzone ręcznie), pomijamy porównanie sumy kar:
         * - P5G2_TRZ_048: czas 8:10, reguła „-1 pkt za każde napoczęte 2 s powyżej 8 min" daje 5, arkusz ma 6
         *   (sędzia najpewniej zmierzył 8:11 – czas w arkuszu jest zaokrąglony do 10 s).
         */
        private val KNOWN_PENALTY_DIFFERENCES = setOf("2026-FR-Trzebnica/P5G2_TRZ_048-1JSC_f")
        private val PLACEHOLDER_RULES = setOf("PERFORMANCE_AT:performance-at-required")
        private val validationReport = java.io.File("build/parity-report/validation-issues.txt").also {
            it.parentFile.mkdirs()
            it.writeText("")
        }
        private val TOLERANCE = org.assertj.core.data.Offset.offset(0.005)
        private val appliedTemplates = mutableMapOf<Int, String>()

        @JvmStatic
        fun sheets() = ParityData.sheets().map { org.junit.jupiter.params.provider.Arguments.of(it.path, it) }
    }
}
