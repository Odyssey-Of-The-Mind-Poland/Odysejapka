package odyseja.odysejapka.parity

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import odyseja.odysejapka.OdysejaDsl
import odyseja.odysejapka.spontan.AssignSpontanRequest
import odyseja.odysejapka.spontan.GroupId
import odyseja.odysejapka.spontan.SetJudgeCountRequest
import odyseja.odysejapka.spontan.SpontanDefinition
import odyseja.odysejapka.spontan.SpontanResultsRequest
import odyseja.odysejapka.spontan.SpontanType
import odyseja.odysejapka.spontan.VerbalJudgeEntry
import org.assertj.core.api.SoftAssertions
import org.assertj.core.data.Offset
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import org.springframework.core.io.support.PathMatchingResourcePatternResolver
import org.springframework.security.test.context.support.WithMockUser
import java.util.concurrent.atomic.AtomicInteger

/**
 * Spontany słowne: sędziowie wpisują sumy odpowiedzi twórczych i pospolitych, wynik = (Σtwórcze·5 + Σpospolite) / sędziowie.
 * Pipeline jak w FormParityTest: definicja spontanu -> grupa -> punkty sędziów -> porównanie z „Ostateczną sumą punktów" z arkusza.
 */
@WithMockUser(username = "testuser", roles = ["ADMINISTRATOR"])
class SpontanParityTest : OdysejaDsl() {

    @ParameterizedTest(name = "{0}")
    @MethodSource("sheets")
    fun `system scores the spontan like the legacy spreadsheet`(id: String, sheet: SpontanSheet) {
        val city = createCity("Spontan parity ${counter.incrementAndGet()}")
        val spontan = spontanClient.create(SpontanDefinition(name = sheet.source.title, type = SpontanType.VERBAL))
        spontanClient.assignSpontan(city.id, AssignSpontanRequest(GroupId(sheet.problem, sheet.age, "", 1), spontan.id,))
        spontanClient.setJudgeCount(city.id, SetJudgeCountRequest(GroupId(sheet.problem, sheet.age, "", 1), sheet.judgeCount))

        val soft = SoftAssertions()
        sheet.teams.forEachIndexed { i, team ->
            val performanceId = createPerformance(city.id, "${team.name} #$i", sheet.problem, sheet.age)
            val result = spontanClient.setResults(
                performanceId,
                SpontanResultsRequest(verbalEntries = team.entries.mapIndexed { j, e ->
                    VerbalJudgeEntry(judge = j + 1, creative = e.creative, common = e.common)
                })
            )
            soft.assertThat(result.rawSpontan).describedAs("wynik spontanu: ${team.name}")
                .isCloseTo(team.legacyTotal, Offset.offset(TOLERANCE))
        }
        soft.assertAll()
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    data class SpontanSheet(
        val source: Source,
        val problem: Int,
        val age: Int,
        val judgeCount: Int,
        val teams: List<Team>,
    ) {
        lateinit var path: String

        data class Source(val id: String, val title: String)
        data class Team(val name: String, val entries: List<Entry>, val legacyTotal: Double)
        data class Entry(val creative: Double, val common: Double)
    }

    companion object {
        private const val TOLERANCE = 0.005
        private val counter = AtomicInteger()

        @JvmStatic
        fun sheets(): List<Array<Any>> {
            val mapper = jacksonObjectMapper()
            val only = System.getProperty("parity.only").orEmpty()
            return PathMatchingResourcePatternResolver().getResources("classpath*:parity/spontan/**/*.json")
                .map { it to it.filename!!.removeSuffix(".json") }
                .filter { (_, name) -> only.isEmpty() || name.contains(only) }
                .sortedBy { it.second }
                .map { (resource, name) ->
                    val sheet = mapper.readValue<SpontanSheet>(resource.inputStream).also { it.path = name }
                    arrayOf<Any>("spontan/$name", sheet)
                }
        }
    }
}
