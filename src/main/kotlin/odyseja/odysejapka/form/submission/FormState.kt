package odyseja.odysejapka.form.submission

enum class FormState(val label: String) {
    NOT_SCORED("Nieocenione"),
    ERROR("Błędy w formularzu"),
    IN_PROGRESS("W trakcie"),
    ANOMALY("Anomalia"),
    APPROVED("Zatwierdzone"),
    SCORED("Ocenione");
}
