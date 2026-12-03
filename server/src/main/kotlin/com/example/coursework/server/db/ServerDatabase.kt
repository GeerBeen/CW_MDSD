package com.example.coursework.server.db

import java.sql.Connection
import java.sql.DriverManager

/**
 * Управління підключенням та ініціалізацією схеми серверної бази даних SQLite.
 */
class ServerDatabase(private val jdbcUrl: String = "jdbc:sqlite:energy_server.db") {

    init {
        initSchema()
    }

    fun getConnection(): Connection {
        val conn = DriverManager.getConnection(jdbcUrl)
        conn.createStatement().use { it.execute("PRAGMA foreign_keys = ON;") }
        return conn
    }

    private fun initSchema() {
        getConnection().use { conn ->
            conn.createStatement().use { stmt ->
                stmt.execute(
                    """
                    CREATE TABLE IF NOT EXISTS devices (
                        device_id TEXT PRIMARY KEY,
                        last_sync_at INTEGER NOT NULL
                    );
                    """.trimIndent()
                )
                stmt.execute(
                    """
                    CREATE TABLE IF NOT EXISTS appliances (
                        device_id TEXT NOT NULL,
                        id INTEGER NOT NULL,
                        name TEXT NOT NULL,
                        room TEXT NOT NULL,
                        power_watts INTEGER NOT NULL,
                        standby_watts INTEGER NOT NULL,
                        daily_schedule_hours REAL NOT NULL,
                        updated_at INTEGER NOT NULL,
                        PRIMARY KEY (device_id, id),
                        FOREIGN KEY (device_id) REFERENCES devices(device_id) ON DELETE CASCADE
                    );
                    """.trimIndent()
                )
                stmt.execute(
                    """
                    CREATE TABLE IF NOT EXISTS consumption_logs (
                        device_id TEXT NOT NULL,
                        id INTEGER NOT NULL,
                        appliance_id INTEGER NOT NULL,
                        appliance_name TEXT NOT NULL,
                        room TEXT NOT NULL,
                        date_timestamp INTEGER NOT NULL,
                        duration_hours REAL NOT NULL,
                        day_kwh REAL NOT NULL,
                        night_kwh REAL NOT NULL,
                        total_kwh REAL NOT NULL,
                        cost_uah REAL NOT NULL,
                        source_type TEXT NOT NULL,
                        PRIMARY KEY (device_id, id),
                        FOREIGN KEY (device_id) REFERENCES devices(device_id) ON DELETE CASCADE
                    );
                    """.trimIndent()
                )
                stmt.execute(
                    """
                    CREATE TABLE IF NOT EXISTS meter_readings (
                        device_id TEXT NOT NULL,
                        id INTEGER NOT NULL,
                        date_timestamp INTEGER NOT NULL,
                        day_value_kwh REAL NOT NULL,
                        night_value_kwh REAL NOT NULL,
                        note TEXT NOT NULL,
                        PRIMARY KEY (device_id, id),
                        FOREIGN KEY (device_id) REFERENCES devices(device_id) ON DELETE CASCADE
                    );
                    """.trimIndent()
                )
            }
        }
    }
}
