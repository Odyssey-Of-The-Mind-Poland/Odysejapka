package odyseja.odysejapka.pdf

import com.fasterxml.jackson.databind.ObjectMapper
import name.velikodniy.vitaliy.typst.TypstEngine
import org.springframework.beans.factory.DisposableBean
import org.springframework.core.io.ClassPathResource
import org.springframework.stereotype.Component

/**
 * Renders Typst templates from `templates/typst/` to PDF in-process (native Typst compiler through java-typst).
 * The data is handed to the template as `data.json`, read there with `json("data.json")`.
 */
@Component
class TypstRenderer(private val objectMapper: ObjectMapper) : DisposableBean {

    private val engine: TypstEngine = TypstEngine.builder().apply {
        FONTS.forEach { name ->
            ClassPathResource("static/fonts/$name").inputStream.use { addFont(it) }
        }
    }.build()

    fun render(template: String, data: Any): ByteArray {
        val source = ClassPathResource("templates/typst/$template").inputStream.use { it.reader().readText() }
        return engine.template(template, source)
            .dataJson(objectMapper.writeValueAsString(data))
            .renderPdf()
    }

    override fun destroy() = engine.close()

    private companion object {
        val FONTS = listOf(
            "Ubuntu-Light.ttf",
            "Ubuntu-Regular.ttf",
            "Ubuntu-Medium.ttf",
            "Ubuntu-Bold.ttf",
            "Ubuntu-Italic.ttf",
            "Ubuntu-BoldItalic.ttf",
        )
    }
}
