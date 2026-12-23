package odyseja.odysejapka.form.sheet

/**
 * Something not filled in yet (MISSING) or filled in wrong (ERROR) – both block approval –
 * or worth a second look (ANOMALY) on a team sheet.
 * [field] says where: a form entry ([entryId] set), a given penalty ([penaltyId] set, [entryId] is its type)
 * or one of the fields outside the entries.
 * [rule] is the name of the [odyseja.odysejapka.form.sheet.rules.SheetRule] that found it.
 */
data class Issue(
    val field: Field,
    val entryId: Long? = null,
    val rule: String,
    val message: String,
    val severity: Severity,
    val penaltyId: String? = null,
) {
    enum class Field { ENTRY, PENALTY, PERFORMANCE_AT, PERFORMANCE_TIME, WEIGHT_HELD }
    enum class Severity { MISSING, ERROR, ANOMALY }
}
