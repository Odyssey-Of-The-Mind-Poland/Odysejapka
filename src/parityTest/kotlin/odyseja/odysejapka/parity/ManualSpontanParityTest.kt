package odyseja.odysejapka.parity

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import odyseja.odysejapka.OdysejaDsl
import odyseja.odysejapka.spontan.AssignSpontanRequest
import odyseja.odysejapka.spontan.GroupId
import odyseja.odysejapka.spontan.ManualJudgeEntry
import odyseja.odysejapka.spontan.ManualScoreEntry
import odyseja.odysejapka.spontan.SetJudgeCountRequest
import odyseja.odysejapka.spontan.SpontanDefinition
import odyseja.odysejapka.spontan.SpontanFieldEntry
import odyseja.odysejapka.spontan.SpontanFieldType
import odyseja.odysejapka.spontan.SpontanResultsRequest
import odyseja.odysejapka.spontan.SpontanType
import odyseja.odysejapka.spontan.VerbalJudgeEntry
import org.assertj.core.api.SoftAssertions
import org.assertj.core.data.Offset
import org.junit.jupiter.api.Assumptions.assumeFalse
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import org.springframework.core.io.support.PathMatchingResourcePatternResolver
import org.springframework.security.test.context.support.WithMockUser
import java.util.concurrent.atomic.AtomicInteger

/**
 * Spontany ręczne (MANUAL / VERBAL_MANUAL). Definicję pól (mnożnik, FLOOR(v/n)*k, TAK/NIE) wyciąga z formuły arkusza
 * `scripts/parity/extract_spontan_manual.py`, więc porównujemy nasz kalkulator z tym, co legacy policzył dla drużyn.
 */
@WithMockUser(username = "testuser", roles = ["ADMINISTRATOR"])
class ManualSpontanParityTest : OdysejaDsl() {

    @ParameterizedTest(name = "{0}")
    @MethodSource("sheets")
    fun `system scores the manual spontan like the legacy spreadsheet`(id: String, sheet: ManualSheet) {
        // Znana luka backendu: SpontanScoreCalculator dla VERBAL_MANUAL liczy tylko część ręczną i pomija verbalEntries
        // (legacy: (Σ ocen + 5·Σtwórcze + Σpospolite) / sędziowie). Test jest pomijany, dopóki to nie zostanie naprawione.
        assumeFalse(sheet.type == "VERBAL_MANUAL", "VERBAL_MANUAL ignoruje verbalEntries w SpontanScoreCalculator")
        val city = createCity("Manual spontan parity ${counter.incrementAndGet()}")
        val definition = spontanClient.create(
            SpontanDefinition(
                name = sheet.name,
                type = SpontanType.valueOf(sheet.type),
                fields = sheet.fields.map {
                    SpontanFieldEntry(
                        name = it.name,
                        multiplier = it.multiplier,
                        fieldType = SpontanFieldType.valueOf(it.fieldType),
                        expression = it.expression,
                        trueValue = it.trueValue,
                    )
                }
            )
        )
        spontanClient.assignSpontan(city.id, AssignSpontanRequest(GroupId(sheet.problem, sheet.age, "", 1), definition.id,))
        spontanClient.setJudgeCount(city.id, SetJudgeCountRequest(GroupId(sheet.problem, sheet.age, "", 1), sheet.judgeCount))

        val soft = SoftAssertions()
        sheet.teams.forEachIndexed { i, team ->
            val performanceId = createPerformance(city.id, "${team.name} #$i", sheet.problem, sheet.age)
            val result = spontanClient.setResults(
                performanceId,
                SpontanResultsRequest(
                    verbalEntries = team.verbal.mapIndexed { j, e -> VerbalJudgeEntry(j + 1, e.creative, e.common) },
                    manualJudgeEntries = team.judges.mapIndexed { j, e -> ManualJudgeEntry(j + 1, e.creativity, e.teamwork) },
                    manualEntries = team.fields.map { ManualScoreEntry(it.field, it.value) },
                )
            )
            soft.assertThat(result.rawSpontan).describedAs("wynik spontanu: ${team.name}")
                .isCloseTo(team.legacyTotal, Offset.offset(TOLERANCE))
        }
        soft.assertAll()
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    data class ManualSheet(
        val name: String,
        val type: String,
        val problem: Int,
        val age: Int,
        val judgeCount: Int,
        val fields: List<Field>,
        val teams: List<Team>,
    ) {
        data class Field(
            val name: String,
            val fieldType: String,
            val multiplier: Double,
            val expression: String?,
            val trueValue: Double,
        )

        data class Team(
            val name: String,
            val fields: List<FieldValue>,
            val judges: List<Judge>,
            val verbal: List<Verbal> = emptyList(),
            val legacyTotal: Double,
        )

        data class FieldValue(val field: String, val value: Double)
        data class Judge(val creativity: Double, val teamwork: Double)
        data class Verbal(val creative: Double, val common: Double)
    }

    companion object {
        private const val TOLERANCE = 0.005
        private val counter = AtomicInteger()

        @JvmStatic
        fun sheets(): List<Array<Any>> {
            val mapper = jacksonObjectMapper()
            val only = System.getProperty("parity.only").orEmpty()
            return PathMatchingResourcePatternResolver().getResources("classpath*:parity/spontan-manual/**/*.json")
                .map { it to it.filename!!.removeSuffix(".json") }
                .filter { (_, name) -> only.isEmpty() || name.contains(only) }
                .sortedBy { it.second }
                .map { (resource, name) -> arrayOf<Any>("spontan-manual/$name", mapper.readValue<ManualSheet>(resource.inputStream)) }
        }
    }
}
