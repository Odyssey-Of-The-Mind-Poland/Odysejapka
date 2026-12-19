package odyseja.odysejapka.form

import org.w3c.dom.Element
import javax.sql.DataSource
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Runs the SQL of a changeset again (Liquibase already ran it on the empty test database).
 * Uses a prepared statement like Liquibase does, so a bare `?` (e.g. the jsonb `?` operator) fails here too.
 */
fun DataSource.runChangeSet(file: String, id: String): Int = connection.use { connection ->
    val xml = Thread.currentThread().contextClassLoader.getResourceAsStream("db/changelog/$file")!!
    val changeSets = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(xml).getElementsByTagName("changeSet")
    val sql = (0 until changeSets.length).map { changeSets.item(it) as Element }
        .single { it.getAttribute("id") == id }
        .getElementsByTagName("sql").item(0).textContent
    connection.prepareStatement(sql).use { it.executeUpdate() }
}
