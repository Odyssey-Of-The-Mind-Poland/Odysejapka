package odyseja.odysejapka.drive

import com.google.api.services.drive.model.File
import com.google.api.services.sheets.v4.model.Sheet
import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.stereotype.Component

/**
 * Stand-ins used when `google.enabled=false`. They never call Google and return empty data,
 * so features that read sheets or Drive simply see nothing.
 */
@Component
@ConditionalOnProperty(name = ["google.enabled"], havingValue = "false")
class NoOpDriveAdapter : DriveAdapter {
    private val log = LoggerFactory.getLogger(javaClass)

    override fun listFiles(folderId: String): List<File> {
        log.warn("Google API disabled: listFiles({}) skipped", folderId)
        return emptyList()
    }

    override fun copyFile(fileId: String, newName: String, destination: String): File {
        log.warn("Google API disabled: copyFile({}) skipped", fileId)
        return File().setId("disabled").setName(newName)
    }

    override fun createFolder(folderName: String, parentDir: String): String {
        log.warn("Google API disabled: createFolder({}) skipped", folderName)
        return "disabled"
    }
}

@Component
@ConditionalOnProperty(name = ["google.enabled"], havingValue = "false")
class NoOpSheetAdapter : SheetAdapter {
    private val log = LoggerFactory.getLogger(javaClass)

    override fun getSheet(sheetsId: String): MutableList<Sheet>? {
        log.warn("Google API disabled: getSheet({}) skipped", sheetsId)
        return mutableListOf()
    }

    override fun getValue(sheetId: String, sheetName: String, range: String): MutableList<MutableList<String>> {
        log.warn("Google API disabled: getValue({}) skipped", sheetId)
        return mutableListOf()
    }

    override fun writeValue(sheetId: String, sheetName: String, range: String, value: String, inputType: String) {
        log.warn("Google API disabled: writeValue({}) skipped", sheetId)
    }

    override fun writeValues(
        sheetId: String,
        sheetName: String,
        range: String,
        writeValues: List<String>,
        inputType: String
    ) {
        log.warn("Google API disabled: writeValues({}) skipped", sheetId)
    }
}
