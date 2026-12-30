package com.myride.vehicletracker

import androidx.sqlite.db.SupportSQLiteDatabase
import com.myride.vehicletracker.data.local.MyRideDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy
import java.sql.Connection
import java.sql.DriverManager

class DatabaseMigrationTest {

    private fun jdbcBackedSupportDb(connection: Connection): SupportSQLiteDatabase {
        return Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java)
        ) { _, method, args ->
            when (method.name) {
                "execSQL" -> {
                    val sql = args[0] as String
                    connection.createStatement().use { stmt ->
                        stmt.execute(sql)
                    }
                    null
                }
                "isOpen" -> !connection.isClosed
                "isReadOnly" -> false
                "toString" -> "JdbcSupportSQLiteDatabaseProxy"
                else -> throw UnsupportedOperationException("Unsupported method in migration proxy: ${method.name}")
            }
        } as SupportSQLiteDatabase
    }

    private fun columnsOf(connection: Connection, table: String): Map<String, String> {
        val cols = mutableMapOf<String, String>()
        connection.createStatement().use { stmt ->
            stmt.executeQuery("PRAGMA table_info($table)").use { rs ->
                while (rs.next()) {
                    cols[rs.getString("name")] = rs.getString("type")
                }
            }
        }
        return cols
    }

    @Test
    fun migrate1To4_upgradesSchemaAndMigratesOnlyReferencedLegacyVehicles() {
        DriverManager.getConnection("jdbc:sqlite::memory:").use { conn ->
            val db = jdbcBackedSupportDb(conn)

            // Create v1 vehicle_records table matching original schema
            conn.createStatement().use { stmt ->
                stmt.execute(
                    """
                    CREATE TABLE vehicle_records (
                        id TEXT NOT NULL PRIMARY KEY,
                        vehicleId TEXT NOT NULL,
                        kind TEXT NOT NULL,
                        date TEXT NOT NULL,
                        odometerKm REAL NOT NULL,
                        quantity REAL NOT NULL,
                        unitPrice REAL NOT NULL,
                        amount REAL NOT NULL,
                        notes TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                // Insert one legacy record for 'gixxer' only (no records for 'vida')
                stmt.execute(
                    """
                    INSERT INTO vehicle_records (
                        id, vehicleId, kind, date, odometerKm, quantity, unitPrice, amount, notes, updatedAt
                    ) VALUES (
                        'legacy-1', 'gixxer', 'Fuel', '2025-06-01', 12345.0, 5.0, 102.0, 510.0, 'First fill', 1700000000000
                    )
                    """.trimIndent()
                )
            }

            // Run REAL Room migrations 1 -> 2 -> 3 -> 4
            MyRideDatabase.MIGRATION_1_2.migrate(db)
            MyRideDatabase.MIGRATION_2_3.migrate(db)
            MyRideDatabase.MIGRATION_3_4.migrate(db)

            val recordCols = columnsOf(conn, "vehicle_records")
            assertTrue(recordCols.containsKey("title"))
            assertTrue(recordCols.containsKey("place"))
            assertTrue(recordCols.containsKey("paymentMethod"))
            assertTrue(recordCols.containsKey("isFullTank"))
            assertTrue(recordCols.containsKey("missedPrevious"))
            assertTrue(recordCols.containsKey("isDeleted"))
            assertTrue(recordCols.containsKey("syncPending"))
            assertTrue(recordCols.containsKey("invoicePath"))
            assertTrue(recordCols.containsKey("invoiceName"))

            val vehicleCols = columnsOf(conn, "vehicles")
            assertTrue(vehicleCols.containsKey("vehicleType"))
            assertTrue(vehicleCols.containsKey("imagePath"))

            val reminderCols = columnsOf(conn, "reminders")
            assertTrue(reminderCols.containsKey("dueOdometerKm"))
            assertTrue(reminderCols.containsKey("intervalMonths"))
            assertTrue(reminderCols.containsKey("isCompleted"))

            // Verify defaults on migrated record
            conn.createStatement().use { stmt ->
                stmt.executeQuery(
                    "SELECT vehicleId, paymentMethod, isFullTank, missedPrevious, isDeleted, syncPending, invoicePath, invoiceName FROM vehicle_records WHERE id = 'legacy-1'"
                ).use { rs ->
                    assertTrue(rs.next())
                    assertEquals("gixxer", rs.getString("vehicleId"))
                    assertEquals("UPI", rs.getString("paymentMethod"))
                    assertEquals(1, rs.getInt("isFullTank"))
                    assertEquals(0, rs.getInt("missedPrevious"))
                    assertEquals(0, rs.getInt("isDeleted"))
                    assertEquals(1, rs.getInt("syncPending"))
                    assertEquals("", rs.getString("invoicePath"))
                    assertEquals("", rs.getString("invoiceName"))
                }
            }

            // Verify only 'gixxer' was auto-created, NOT 'vida'
            val vehicleIds = mutableListOf<String>()
            conn.createStatement().use { stmt ->
                stmt.executeQuery("SELECT id FROM vehicles").use { rs ->
                    while (rs.next()) {
                        vehicleIds.add(rs.getString("id"))
                    }
                }
            }
            assertTrue(vehicleIds.contains("gixxer"))
            assertFalse(vehicleIds.contains("vida"))
            assertEquals(1, vehicleIds.size)
        }
    }

    @Test
    fun migrate1To4_emptyDatabaseSeedsNoDefaultVehicles() {
        DriverManager.getConnection("jdbc:sqlite::memory:").use { conn ->
            val db = jdbcBackedSupportDb(conn)
            conn.createStatement().use { stmt ->
                stmt.execute(
                    """
                    CREATE TABLE vehicle_records (
                        id TEXT NOT NULL PRIMARY KEY,
                        vehicleId TEXT NOT NULL,
                        kind TEXT NOT NULL,
                        date TEXT NOT NULL,
                        odometerKm REAL NOT NULL,
                        quantity REAL NOT NULL,
                        unitPrice REAL NOT NULL,
                        amount REAL NOT NULL,
                        notes TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }

            MyRideDatabase.MIGRATION_1_2.migrate(db)
            MyRideDatabase.MIGRATION_2_3.migrate(db)
            MyRideDatabase.MIGRATION_3_4.migrate(db)

            conn.createStatement().use { stmt ->
                stmt.executeQuery("SELECT COUNT(*) FROM vehicles").use { rs ->
                    assertTrue(rs.next())
                    assertEquals(0, rs.getInt(1))
                }
            }
        }
    }
}
