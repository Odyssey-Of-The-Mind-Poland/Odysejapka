package odyseja.odysejapka.drive

import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.sheets.v4.Sheets
import com.google.api.services.sheets.v4.model.Sheet
import com.google.api.services.sheets.v4.model.ValueRange
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.stereotype.Component

/**
 * Real Google Sheets client. Active unless `google.enabled=false`.
 * The Sheets service is created lazily, so the app starts without credentials.
 */
@Component
@ConditionalOnProperty(name = ["google.enabled"], havingValue = "true", matchIfMissing = true)
class GoogleSheetAdapter : SheetAdapter {

    private val service: Sheets by lazy {
        Sheets.Builder(
            GoogleNetHttpTransport.newTrustedTransport(),
            GsonFactory.getDefaultInstance(),
            CredentialsProvider().getCredentials()
        )
            .setApplicationName("gad")
            .build()
    }

    override fun getSheet(sheetsId: String): MutableList<Sheet>? {
        return service.spreadsheets().get(sheetsId).execute().sheets
    }

    override fun getValue(sheetId: String, sheetName: String, range: String): MutableList<MutableList<String>> {
        val values = service.spreadsheets().values().get(sheetId, "$sheetName!$range").execute().getValues()
            ?: return mutableListOf()

        val stringValues = mutableListOf<MutableList<String>>()
        values.forEach { row -> stringValues.add(row.map { it.toString() }.toMutableList()) }
        return stringValues
    }

    override fun writeValue(
        sheetId: String,
        sheetName: String,
        range: String,
        value: String,
        inputType: String
    ) {
        writeValues(sheetId, sheetName, range, listOf(value), inputType)
    }

    override fun writeValues(
        sheetId: String,
        sheetName: String,
        range: String,
        writeValues: List<String>,
        inputType: String
    ) {
        val body = ValueRange().setValues(listOf(writeValues))
        service.spreadsheets().values().update(sheetId, "$sheetName!$range", body)
            .setValueInputOption(inputType)
            .execute()
    }
}
