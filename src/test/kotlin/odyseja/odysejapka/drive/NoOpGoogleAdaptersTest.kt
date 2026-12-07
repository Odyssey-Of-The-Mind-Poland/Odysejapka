package odyseja.odysejapka.drive

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NoOpGoogleAdaptersTest {

    @Test
    fun `disabled google api yields no teams and does not throw`() {
        val zspSheets = ZspSheetsAdapter(NoOpSheetAdapter(), "any-sheet-id")

        assertTrue(zspSheets.getAllTeams().isEmpty())
    }

    @Test
    fun `disabled drive adapter does nothing`() {
        val drive = NoOpDriveAdapter()

        assertTrue(drive.listFiles("folder").isEmpty())
        assertEquals("disabled", drive.createFolder("name", "parent"))
        assertEquals("copy", drive.copyFile("file", "copy", "dest").name)
    }
}
