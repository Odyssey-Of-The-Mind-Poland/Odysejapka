package odyseja.odysejapka.form.pdf

import com.samskivert.mustache.Mustache
import odyseja.odysejapka.form.sheet.TeamSheet
import odyseja.odysejapka.rak.TexapiClient
import org.springframework.core.io.ClassPathResource
import org.springframework.stereotype.Service
import java.util.Locale

@Service
class TeamSheetPdfService(
    private val texapiClient: TexapiClient
) {

    fun generatePdf(sheet: TeamSheet, english: Boolean = false): ByteArray {
        val context = mustacheContext(sheet, english)
        val templateName = if (english) "team-form-en.tex" else "team-form.tex"
        val latex = renderTemplate(context, templateName)
        val fontFiles = loadFontFiles()
        require(fontFiles.any { it.first == "Ubuntu-Regular.ttf" }) {
            "Ubuntu fonts required for LaTeX PDF. Add static/fonts/Ubuntu-Regular.ttf to resources."
        }
        return texapiClient.compileFilesToPdf(latex, fontFiles)
    }

    private fun renderTemplate(context: Map<String, Any>, templateName: String): String {
        val templateSource = ClassPathResource("templates/latex/$templateName").inputStream.reader().readText()
        return Mustache.compiler()
            .withDelims("<% %>")
            .escapeHTML(false)
            .compile(templateSource)
            .execute(context)
    }

    private fun formatScore(value: Double?): String {
        if (value == null) return "---"
        return "%.2f".format(Locale.ENGLISH, value)
    }

    private fun mustacheContext(sheet: TeamSheet, english: Boolean): Map<String, Any> {
        val rows = TeamSheetPdfRows.of(sheet, english)
        val scores = sheet.scores
        fun rowsContext(rows: List<TeamSheetPdfRows.Row>) = rows.map { row ->
            mapOf(
                "name" to escapeLatex(row.name),
                "score" to if (row.isSectionHeader) "---" else formatScore(row.score),
                "noElement" to row.noElement,
                "isSectionHeader" to row.isSectionHeader
            )
        }
        return mapOf(
            "teamName" to escapeLatex(sheet.performance.teamName),
            "cityName" to escapeLatex(sheet.performance.cityName),
            "problem" to sheet.performance.problem.toString(),
            "age" to sheet.performance.age.toString(),
            "performanceAt" to sheet.performanceAt,
            "performanceTime" to sheet.performanceTime.takeUnless { it.isZero() }?.toString().orEmpty(),
            "dtEntries" to rowsContext(rows.dt),
            "dtSum" to formatScore(scores.dt),
            "styleEntries" to rowsContext(rows.style),
            "styleSum" to formatScore(scores.style),
            "penaltyEntries" to rowsContext(rows.penalties),
            "penaltySum" to formatScore(scores.penalty),
            "totalSum" to formatScore(scores.total)
        )
    }

    private fun escapeLatex(s: String): String {
        return s
            .replace("\\", "\\\\")
            .replace("{", "\\{")
            .replace("}", "\\}")
            .replace("&", "\\&")
            .replace("#", "\\#")
            .replace("$", "\\$")
            .replace("%", "\\%")
            .replace("_", "\\_")
            .replace("~", "\\textasciitilde{}")
    }

    private fun loadFontFiles(): List<Pair<String, ByteArray>> {
        val fontNames = listOf("Ubuntu-Regular.ttf", "Ubuntu-Bold.ttf", "Ubuntu-Italic.ttf", "Ubuntu-BoldItalic.ttf", "UbuntuCondensed-Regular.ttf")
        return fontNames.mapNotNull { name ->
            val resource = ClassPathResource("static/fonts/$name")
            if (!resource.exists()) return@mapNotNull null
            resource.inputStream.use { it.readBytes() }.takeIf { it.isNotEmpty() }?.let { name to it }
        }
    }
}
