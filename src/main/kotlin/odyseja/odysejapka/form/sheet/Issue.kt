package odyseja.odysejapka.form.sheet

/**
 * Something wrong (ERROR – blocks approval) or worth a second look (ANOMALY) on a team sheet.
 * [field] says where: a form entry ([entryId] set) or one of the fields outside the entries.
 * [rule] is the name of the [odyseja.odysejapka.form.sheet.rules.SheetRule] that found it.
 */
data class Issue(
    val field: Field,
    val entryId: Long? = null,
    val rule: String,
    val message: String,
    val severity: Severity,
) {
    enum class Field { ENTRY, PERFORMANCE_AT, PERFORMANCE_TIME, WEIGHT_HELD }
    enum class Severity { ERROR, ANOMALY }
}
