package odyseja.odysejapka.fixer

import odyseja.odysejapka.drive.DriveAdapter
import odyseja.odysejapka.drive.SheetAdapter

class FixerConfiguration(
    private val driveAdapter: DriveAdapter,
    private val sheetsAdapter: SheetAdapter,
    private val folderId: String,
    private val pattern: String,
    private val cells: List<FixSheetsCommand.ReplacementCell>
) {

    fun fixerRunner(): FixerRunner {
        return FixerRunner(driveAdapter, sheetsAdapter, folderId, pattern, cells)
    }
}