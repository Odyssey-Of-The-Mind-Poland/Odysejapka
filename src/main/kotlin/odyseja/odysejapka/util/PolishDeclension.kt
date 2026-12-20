package odyseja.odysejapka.util

/** Odmienia słowo w zależności od jego liczby. Nie musi to być mianownik.
 * @receiver Słowo w liczbie pojedynczej (np. "punkt")
 * @param[plural] Forma, jaką przybierze słowo, gdy jest go 2 (np. "punkty")
 * @param[pluralGenitive] Forma, jaką przybierze słowo, gdy jest go 5 (np. "punktów")
 * @param[n] Liczba, która modyfikuje nasze słowo
 */
fun String?.declineInPolish(plural: String, pluralGenitive: String, n: Int?): String? {
    if (this == "" || this == null || n == null) return null
    if (n == 1) return this
    if (n % 10 in 2..4 && n !in 12..14) return plural
    return pluralGenitive
}

/** Odmienia słowo w zależności od jego liczby. Musi to być mianownik.
 * @receiver Słowo do odmienienia. Musi być zapisane w [PolishDeclension]
 * @param[n] Liczba, która modyfikuje nasze słowo
 * @param[case] Przypadek, przez który chcemy odmienić.
 */
fun String.declineInPolish(n: Int?, case: PolishCase): String? {
    val word = PolishDeclension.entries.find { it.singularNominative == this } ?: return null
    val pluralGenitive = word.pluralGenitive
    return when (case) {
        PolishCase.NOMINATIVE -> this.declineInPolish(word.pluralNominative, pluralGenitive, n)
        PolishCase.GENITIVE -> word.singularGenitive.declineInPolish(word.pluralGenitive, pluralGenitive, n)
        PolishCase.DATIVE -> word.singularDative.declineInPolish(word.pluralDative ?: this, pluralGenitive, n)
        PolishCase.ACCUSATIVE -> word.singularAccusative.declineInPolish(word.pluralAccusative ?: this, pluralGenitive, n)
        PolishCase.INSTRUMENTAL -> word.singularInstrumental.declineInPolish(word.pluralInstrumental ?: this, pluralGenitive, n)
        PolishCase.LOCATIVE -> word.singularLocative.declineInPolish(word.pluralLocative ?: this, pluralGenitive, n)
        PolishCase.VOCATIVE -> word.singularVocative.declineInPolish(word.pluralVocative ?: this, pluralGenitive, n)
    } ?: pluralGenitive
}

/** Klasa do zapisania często używanych słów */
enum class PolishDeclension(
    /** Mianownik liczby pojedynczej. Zdanie pomocnicze: "*To jest **punkt**.*"*/
    val singularNominative: String,
    /** Dopełniacz liczby pojedynczej. Zdanie pomocnicze: "*Nie mam **punktu**.*"*/
    val singularGenitive: String? = null,
    /** Celownik liczby pojedynczej. Zdanie pomocnicze: "*Przyjrzę się **punktowi**.*"*/
    val singularDative: String? = null,
    /** Biernik liczby pojedynczej. Zdanie pomocnicze: "*Widzę **punkt**.*"*/
    val singularAccusative: String? = null,
    /** Narzędnik liczby pojedynczej. Zdanie pomocnicze: "*Jestem **punktem**.*"*/
    val singularInstrumental: String? = null,
    /** Miejscownik liczby pojedynczej. Zdanie pomocnicze: "*Myślę o **punkcie**.*"*/
    val singularLocative: String? = null,
    /** Wołacz liczby pojedynczej. Zdanie pomocnicze: "*Drogi **punkcie**, mam pytanie.*"*/
    val singularVocative: String? = null,
    /** Mianownik liczby mnogiej. Zdanie pomocnicze: "*To są **punkty**.*"*/
    val pluralNominative: String,
    /** Dopełniacz liczby mnogiej. Zdanie pomocnicze: "*Mam 5 **punktów**.*"*/
    val pluralGenitive: String,
    /** Celownik liczby mnogiej. Zdanie pomocnicze: "*Przyjrzę się tym **punktom**.*"*/
    val pluralDative: String? = null,
    /** Biernik liczby mnogiej. Zdanie pomocnicze: "*Widzę te **punkty**.*"*/
    val pluralAccusative: String? = null,
    /** Narzędnik liczby mnogiej. Zdanie pomocnicze: "*Jesteśmy **punktami**.*"*/
    val pluralInstrumental: String? = null,
    /** Miejscownik liczby mnogiej. Zdanie pomocnicze: "*Myślę o tych **punktach**.*"*/
    val pluralLocative: String? = null,
    /** Wołacz liczby mnogiej. Zdanie pomocnicze: "***Punkty**, chodźcie!*"*/
    val pluralVocative: String? = null,
) {
    PUNKT(
        singularNominative = "punkt",
        singularGenitive = "punktu",
        singularDative = "punktowi",
        singularAccusative = "punkt",
        singularInstrumental = "punktem",
        singularLocative = "punkcie",
        singularVocative = "punkcie",
        pluralNominative = "punkty",
        pluralGenitive = "punktów",
        pluralDative = "punktom",
        pluralAccusative = "punkty",
        pluralInstrumental = "punktami",
        pluralLocative = "punktach",
        pluralVocative = "punkty"
    ),

    SEKUNDA(
        singularNominative = "sekunda",
        singularGenitive = "sekundy",
        singularDative = "sekundzie",
        singularAccusative = "sekundę",
        singularInstrumental = "sekundą",
        singularLocative = "sekundzie",
        singularVocative = "sekundo",
        pluralNominative = "sekundy",
        pluralGenitive = "sekund",
        pluralDative = "sekundom",
        pluralAccusative = "sekundy",
        pluralInstrumental = "sekundami",
        pluralLocative = "sekundach",
        pluralVocative = "sekundy"
    )
}

enum class PolishCase {
    NOMINATIVE,
    GENITIVE,
    DATIVE,
    ACCUSATIVE,
    INSTRUMENTAL,
    LOCATIVE,
    VOCATIVE
}