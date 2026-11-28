package odyseja.odysejapka.gad

import odyseja.odysejapka.drive.DriveAdapter
import odyseja.odysejapka.drive.ZspSheetsAdapter
import odyseja.odysejapka.drive.SheetAdapter

internal class GadConfiguration(
    private val driveAdapter: DriveAdapter,
    private val sheetAdapter: SheetAdapter,
    val templatesFolderId: String,
    val destinationFolderId: String,
    val zspId: String,
    val problemPunctuationCells: Map<String, PunctationCells>
) {

    fun gadRunner(): GadRunner {
        val sheetsAdapter = ZspSheetsAdapter(sheetAdapter, zspId)
        return GadRunner(driveAdapter, sheetsAdapter, problemPunctuationCells, destinationFolderId, templatesFolderId)
    }
}