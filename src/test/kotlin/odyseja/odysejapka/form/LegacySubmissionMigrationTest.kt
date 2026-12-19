package odyseja.odysejapka.form

import odyseja.odysejapka.form.definition.JudgesType
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.entry
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import javax.sql.DataSource
import odyseja.odysejapka.form.definition.OvertimeRule
import odyseja.odysejapka.form.definition.PenaltyEntry

class LegacySubmissionMigrationTest : FormTestBase() {

    @Autowired
    lateinit var dataSource: DataSource

    private fun storeLegacyResults(team: Team, json: String) {
        team.submit { }
        dataSource.connection.use { connection ->
            connection.prepareStatement("UPDATE team_results SET results = ?::jsonb WHERE performance_id = ?").use {
                it.setString(1, json)
                it.setInt(2, team.performanceId)
                it.executeUpdate()
            }
        }
    }

    private fun migrate(): Int = runChangeSet("024-team-results-submission-format") + migratePenalties()

    private fun migratePenalties(): Int =
        dataSource.runChangeSet("028-multiple-penalties.xml", "028-team-results-penalty-instances")

    private fun runChangeSet(id: String): Int = dataSource.runChangeSet("024-form-submission-format.xml", id)

    private fun runOvertimeEntryChangeSet(): Int =
        dataSource.runChangeSet("029-overtime-penalty-entry.xml", "029-overtime-penalty-entry")

    private fun storeFormJson(problem: Int, json: String) {
        getForm(problem)
        dataSource.connection.use { connection ->
            connection.prepareStatement("UPDATE problem_form SET form_data = ?::jsonb WHERE problem = ?").use {
                it.setString(1, json)
                it.setInt(2, problem)
                it.executeUpdate()
            }
        }
    }

    @Test
    fun `rewrites old flat judge results into the per entry format`() {
        val form = defineForm {
            subjective("Kreatywność", judges = JudgesType.A_PLUS_B)
            objective("Pomiar", noElement = true)
            style("Kostiumy")
            freeStyle("Wolny wybór")
            penalty("Spóźnienie")
            zeroBalsa("Zero balsy")
        }
        val city = city()
        judges(city, dtA = 2, dtB = 1, style = 2)
        val team = team(city)
        fun id(name: String) = form.idOf(name)
        storeLegacyResults(
            team, """
            {"results": [
              {"entryId": ${id("Kreatywność")}, "judgeType": "DT_A", "judge": 1, "result": 7},
              {"entryId": ${id("Kreatywność")}, "judgeType": "DT_A", "judge": 2, "result": 8},
              {"entryId": ${id("Kreatywność")}, "judgeType": "DT_B", "judge": 1, "result": 6},
              {"entryId": ${id("Pomiar")}, "judgeType": "DT_A", "judge": 1, "result": 0, "noElement": true, "comment": "Nie było"},
              {"entryId": ${id("Kostiumy")}, "judgeType": "STYLE", "judge": 1, "result": 3},
              {"entryId": ${id("Kostiumy")}, "judgeType": "STYLE", "judge": 2, "result": 4},
              {"entryId": ${id("Wolny wybór")}, "judgeType": "STYLE", "judge": 1, "result": 9, "styleName": "Taniec"},
              {"entryId": ${id("Spóźnienie")}, "judgeType": "STYLE", "judge": 1, "result": 2, "comment": "Po czasie"},
              {"entryId": ${id("Zero balsy")}, "judgeType": "STYLE", "judge": 1, "result": 0, "zeroBalsa": true},
              {"entryId": 999999, "judgeType": "DT_A", "judge": 1, "result": 5}
            ]}
            """
        )

        assertThat(migrate()).isGreaterThanOrEqualTo(1)

        val sheet = team.sheet()
        assertThat(sheet.dt("Kreatywność").a).containsExactly(entry(1, 7L), entry(2, 8L))
        assertThat(sheet.dt("Kreatywność").b).containsExactly(entry(1, 6L))
        assertThat(sheet.dt("Pomiar").noElement).isTrue()
        assertThat(sheet.dt("Pomiar").noElementComment).isEqualTo("Nie było")
        assertThat(sheet.style("Kostiumy").scores).containsExactly(entry(1, 3L), entry(2, 4L))
        assertThat(sheet.style("Wolny wybór").styleName).isEqualTo("Taniec")
        assertThat(sheet.penalty("Spóźnienie").points).isEqualTo(2L)
        assertThat(sheet.penalty("Spóźnienie").comment).isEqualTo("Po czasie")
        assertThat(sheet.penalty("Zero balsy").zeroBalsa).isTrue()
    }

    @Test
    fun `keeps weights held of problem 4`() {
        defineForm(problem = 4) { subjective("Konstrukcja") }
        val team = team(problem = 4)
        storeLegacyResults(team, """{"results": [], "weightHeldResults": {"-1": [2.5, 5.0]}}""")

        migrate()

        assertThat(team.sheet().weightHeld!!.weights).containsExactly(2.5, 5.0)
    }

    @Test
    fun `leaves already migrated results alone`() {
        defineForm { subjective("DT") }
        val team = team()
        team.submit { dtA("DT", 5) }
        val before = team.sheet()

        migrate()

        assertThat(team.sheet()).isEqualTo(before)
    }

    @Test
    fun `turns single penalties into lists of identified penalties and drops empty ones`() {
        val form = defineForm {
            penalty("Spóźnienie")
            penalty("Wylana soda")
            zeroBalsa("Zero balsy")
        }
        val team = team()
        fun id(name: String) = form.idOf(name)
        storeLegacyResults(
            team, """
            {"penalties": {
              "${id("Spóźnienie")}": {"points": 2, "zeroBalsa": false, "comment": "Po czasie"},
              "${id("Wylana soda")}": {"points": null, "zeroBalsa": false, "comment": null},
              "${id("Zero balsy")}": {"points": null, "zeroBalsa": true, "comment": null}
            }}
            """
        )

        assertThat(migratePenalties()).isEqualTo(1)

        val sheet = team.sheet()
        assertThat(sheet.penaltyEntries.map { it.entry.name }).containsExactlyInAnyOrder("Spóźnienie", "Zero balsy")
        assertThat(sheet.penalty("Spóźnienie").points).isEqualTo(2L)
        assertThat(sheet.penalty("Spóźnienie").comment).isEqualTo("Po czasie")
        assertThat(sheet.penalty("Zero balsy").zeroBalsa).isTrue()
        assertThat(team.sheet().penaltyEntries.map { it.id }).isEqualTo(sheet.penaltyEntries.map { it.id })
    }

    @Test
    fun `overtime penalty entry goes to the form-level rule and back to an entry`() {
        storeFormJson(
            5, """
            {"dtEntries": [], "styleEntries": [],
             "penaltyEntries": [
               {"id": 1, "name": "Spóźnienie", "type": "PENALTY", "penaltyType": "SINGLE", "penaltySingle": {"value": 5.0}, "sortIndex": 0},
               {"id": 2, "name": "Przekroczenie regulaminowego czasu", "type": "PENALTY", "penaltyType": "OVERTIME",
                "penaltyOvertime": {"points": 2, "seconds": 5.0}, "entries": [], "sortIndex": 1}
             ]}
            """
        )

        try {
            runChangeSet("024-problem-form-overtime-rule")

            // Other forms in the shared database may hold an overtime rule too.
            assertThat(runOvertimeEntryChangeSet()).isGreaterThanOrEqualTo(1)

            val form = getForm(5)
            assertThat(form.penaltyEntries.map { it.name })
                .containsExactly("Spóźnienie", PenaltyEntry.Overtime.DEFAULT_NAME)
            val overtime = form.penaltyEntries.filterIsInstance<PenaltyEntry.Overtime>().single()
            assertThat(overtime.penaltyOvertime).isEqualTo(OvertimeRule(points = 2, seconds = 5.0))
            assertThat(overtime.sortIndex).isEqualTo(1)
        } finally {
            // Other tests expect problem 5 to have no form.
            deleteForm(5)
        }
    }

    private fun deleteForm(problem: Int) {
        dataSource.connection.use { connection ->
            connection.prepareStatement("DELETE FROM problem_form WHERE problem = ?").use {
                it.setInt(1, problem)
                it.executeUpdate()
            }
        }
    }
}
