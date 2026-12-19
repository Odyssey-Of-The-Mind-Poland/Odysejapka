package odyseja.odysejapka.parity

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import odyseja.odysejapka.form.definition.ProblemForm
import org.springframework.core.io.support.PathMatchingResourcePatternResolver

/**
 * Dane wyciągnięte z legacy arkuszy Google przez `scripts/parity/extract_parity.py`:
 * szablon (formularz problemu), punkty wpisane przez sędziów i surowa punktacja policzona przez arkusz.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
data class ParityTemplate(
    val problem: Int,
    val title: String,
    val hasOvertimeRow: Boolean = false,
    val form: ProblemForm,
    val scoringRows: List<ScoringRow> = emptyList(),
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    data class ScoringRow(val row: Int, val name: String)
}

@JsonIgnoreProperties(ignoreUnknown = true)
data class ParitySheet(
    val source: Source,
    val team: Team,
    val template: String,
    val problem: Int,
    val judges: Judges,
    val performance: Performance,
    val input: Input,
    val legacy: Legacy,
    val zsp: Zsp = Zsp(),
) {
    /** Czytelny identyfikator do nazw testów i komunikatów. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    data class Source(val season: String, val level: String, val city: String? = null, val file: String)

    @JsonIgnoreProperties(ignoreUnknown = true)
    data class Team(val code: String? = null, val name: String? = null, val league: String? = null)

    data class Judges(val dtA: Int, val dtB: Int, val style: Int)

    data class Performance(val at: String = "", val time: Time? = null) {
        data class Time(val minutes: Int, val seconds: Int)
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    data class Input(
        val dt: List<Dt>,
        val style: List<Style>,
        val penalties: List<Penalty>,
        val weights: List<Double>? = null,
    )

    @JsonIgnoreProperties(ignoreUnknown = true)
    data class Dt(val row: Int, val name: String, val a: List<Double?>, val b: List<Double?>, val noElement: Boolean)

    @JsonIgnoreProperties(ignoreUnknown = true)
    data class Style(val row: Int, val name: String, val scores: List<Double?>, val notPresented: Boolean)

    @JsonIgnoreProperties(ignoreUnknown = true)
    data class Penalty(val row: Int, val name: String, val type: String, val checked: Boolean, val points: Double?)

    @JsonIgnoreProperties(ignoreUnknown = true)
    data class Legacy(
        val dt: List<Row> = emptyList(),
        val penalties: List<Row> = emptyList(),
        val style: List<Row> = emptyList(),
        val dtTotal: Double? = null,
        val penaltyTotal: Double? = null,
        val styleTotal: Double? = null,
        val weight: Double? = null,
    )

    @JsonIgnoreProperties(ignoreUnknown = true)
    data class Row(val row: Int, val label: String, val name: String, val value: Double)

    /** Wiersz ZSP – to z niego RAK (TM) brał punkty do wyniku końcowego. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    data class Zsp(
        val dt: Double? = null,
        val style: Double? = null,
        val penalty: Double? = null,
        val balsa: Double? = null,
        val spontan: Double? = null,
    )

    lateinit var path: String

    val id: String get() = "$path"
}

object ParityData {
    private val mapper = jacksonObjectMapper()
    private val resolver = PathMatchingResourcePatternResolver()
    private val only = System.getProperty("parity.only").orEmpty()

    fun template(key: String): ParityTemplate =
        mapper.readValue(resolver.getResource("classpath:parity/templates/$key.json").inputStream)

    fun sheets(): List<ParitySheet> =
        resolver.getResources("classpath*:parity/sheets/**/*.json")
            .map { it to it.url.toString().substringAfter("parity/sheets/") }
            .filter { (_, path) -> only.isEmpty() || path.contains(only) }
            .sortedBy { (_, path) -> path }
            .map { (resource, path) ->
                mapper.readValue<ParitySheet>(resource.inputStream).also { it.path = path.removeSuffix(".json") }
            }
            // arkusze z tym samym szablonem obok siebie – formularz problemu definiujemy raz na grupę
            .sortedWith(compareBy({ it.problem }, { it.template }, { it.path }))

    fun templates(): List<Pair<String, ParityTemplate>> =
        sheets().map { it.template }.distinct().map { it to template(it) }
}
