package odyseja.odysejapka.form

import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import odyseja.odysejapka.form.definition.DtEntry
import odyseja.odysejapka.form.definition.PenaltyEntry
import odyseja.odysejapka.form.definition.ProblemForm
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Forms are stored as jsonb and edited by forms-ui, both in the shape of the old `FormData`. */
class ProblemFormJsonTest {

    private val mapper = jacksonObjectMapper()

    private val oldFormJson = """
        {
          "dtEntries": [
            {"id": 1, "name": "DT", "type": "SCORING", "translation": null, "sortIndex": 0, "entries": [],
             "scoring": {"scoringType": "OBJECTIVE", "noElementEnabled": true, "judges": "A_PLUS_B",
                         "subjectiveRange": null, "objectiveBucket": "ZERO_FIVE"}},
            {"id": 2, "name": "Sekcja", "type": "SECTION", "scoring": null, "sortIndex": 1, "entries": [
              {"id": 3, "name": "Grupa", "type": "SCORING_GROUP", "scoring": null, "scoringGroup": {"pointsMin": 0}, "sortIndex": 0, "entries": []}
            ]}
          ],
          "styleEntries": [{"id": 4, "name": "Styl", "styleType": "FREE_TEAM_CHOICE", "entries": [], "sortIndex": 0, "type": "STYLE"}],
          "penaltyEntries": [
            {"id": 5, "name": "Zakres", "penaltyType": "RANGE", "penaltyRange": {"min": 1.0, "max": 3.0}, "penaltyDiscrete": null, "penaltySingle": null, "sortIndex": 0},
            {"id": 6, "name": "Lista", "penaltyType": "DISCRETE", "penaltyRange": null, "penaltyDiscrete": {"values": [5.0]}, "sortIndex": 1},
            {"id": 7, "name": "Jedna", "penaltyType": "SINGLE", "penaltySingle": {"value": 2.0}, "sortIndex": 2},
            {"id": 8, "name": "Zero balsy", "penaltyType": "ZERO_BALSA", "sortIndex": 3, "type": "PENALTY"}
          ]
        }
    """

    @Test
    fun `ignores legacy top-level fields such as judge teams`() {
        val form = mapper.readValue<ProblemForm>(
            """{"dtEntries": [], "styleEntries": [], "penaltyEntries": [], "bigJudgesTeam": [0, 52], "smallJudgesTeam": [2]}"""
        )

        assertThat(form).isEqualTo(ProblemForm())
    }

    @Test
    fun `reads forms saved in the old format`() {
        val form = mapper.readValue<ProblemForm>(oldFormJson)

        assertThat(form.dtEntries[0]).isInstanceOf(DtEntry.Scoring::class.java)
        assertThat((form.dtEntries[0] as DtEntry.Scoring).scoring.noElementEnabled).isTrue()
        assertThat(form.dtEntries[1]).isInstanceOf(DtEntry.Section::class.java)
        assertThat((form.dtEntries[1] as DtEntry.Section).entries.single()).isInstanceOf(DtEntry.Group::class.java)
        assertThat(form.styleEntries.single().name).isEqualTo("Styl")
        assertThat(form.penaltyEntries.map { it::class }).containsExactly(
            PenaltyEntry.Range::class, PenaltyEntry.Discrete::class, PenaltyEntry.Single::class, PenaltyEntry.ZeroBalsa::class
        )
        assertThat((form.penaltyEntries[0] as PenaltyEntry.Range).penaltyRange).isEqualTo(PenaltyEntry.RangeData(1.0, 3.0))
    }

    @Test
    fun `writes entry kinds where the editor expects them`() {
        val json = mapper.readTree(mapper.writeValueAsString(mapper.readValue<ProblemForm>(oldFormJson)))

        assertThat(json["dtEntries"].map { it["type"].asText() }).containsExactly("SCORING", "SECTION")
        assertThat(json["dtEntries"][1]["entries"][0]["type"].asText()).isEqualTo("SCORING_GROUP")
        assertThat(json["penaltyEntries"].map { it["penaltyType"].asText() }).containsExactly("RANGE", "DISCRETE", "SINGLE", "ZERO_BALSA")
        assertThat(json["penaltyEntries"][0]["penaltyRange"]["max"].asDouble()).isEqualTo(3.0)
    }

    @Test
    fun `penalty without a type is a range`() {
        val form = mapper.readValue<ProblemForm>("""{"penaltyEntries": [{"id": 1, "name": "Kara", "penaltyRange": {"min": 0, "max": 5}}]}""")

        assertThat(form.penaltyEntries.single()).isInstanceOf(PenaltyEntry.Range::class.java)
    }
}
