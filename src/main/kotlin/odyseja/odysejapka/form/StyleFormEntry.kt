package odyseja.odysejapka.form

import com.fasterxml.jackson.annotation.JsonIgnoreProperties

@JsonIgnoreProperties(ignoreUnknown = true)
data class StyleFormEntry(
    val id: Long?,
    val name: String,
    val translation: String? = null,
    val styleType: StyleType = StyleType.PREDEFINED,
    val entries: List<StyleFormEntry> = emptyList(),
    val sortIndex: Int = 0
) {

    enum class EntryType {
        STYLE
    }

    enum class StyleType {
        PREDEFINED, FREE_TEAM_CHOICE
    }
}

