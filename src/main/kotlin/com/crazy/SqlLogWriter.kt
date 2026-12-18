package com.crazy

import com.crazy.models.ParsedLogEvent
import com.crazy.models.SqlWriterConfig
import com.crazy.SecretsReader
import com.crazy.web.SubathonWebServer
import java.sql.Connection
import java.sql.DriverManager
import java.sql.Timestamp
import java.util.UUID

class SqlLogWriter(
    private val config: SqlWriterConfig
) {
    private var connection: Connection? = null

    fun init() {
        if (!config.enabled) {
            return
        }

        val username = SecretsReader.getSecret("dbuser", config.usernameEnv)
        val password = SecretsReader.getSecret("dbpassword", config.passwordEnv)

        if (username.isNullOrBlank()) {
            println("** [WARNING]: SQL username secret 'dbuser' (or env var '${config.usernameEnv}') is missing. SQL logging will be disabled.")
            return
        }

        if (password.isNullOrBlank()) {
            println("** [WARNING]: SQL password secret 'dbpassword' (or env var '${config.passwordEnv}') is missing. SQL logging will be disabled.")
            return
        }

        try {
            connection = DriverManager.getConnection(config.jdbcUrl, username, password)
            println("** [INFO]: SQL log writer connected to ${config.jdbcUrl}")
            
            // Set the search path and verify the schema
            connection?.createStatement()?.use { stmt ->
                stmt.execute("SET search_path TO \"${config.schema}\", public")
            }
            
            // Log available tables in the schema for debugging
            connection?.metaData?.getTables(null, config.schema, null, arrayOf("TABLE"))?.use { rs ->
                val tables = mutableListOf<String>()
                while (rs.next()) {
                    tables.add(rs.getString("TABLE_NAME"))
                }
                println("** [DEBUG]: Tables found in schema '${config.schema}': $tables")
                
                if (tables.isEmpty()) {
                    println("** [WARNING]: No tables found! You are likely connected to the wrong database.")
                    println("** [DEBUG]: Listing all databases available on this server:")
                    connection?.metaData?.catalogs?.use { catRs ->
                        while (catRs.next()) {
                            println("   -> Database: ${catRs.getString("TABLE_CAT")}")
                        }
                    }
                } else {
                    // RUN MIGRATION
                    runMigrations(connection!!)
                    
                    // START WEB SERVER
                    try {
                        SubathonWebServer(connection!!).start()
                    } catch (e: Exception) {
                        println("** [ERROR]: Failed to start web server: $e")
                    }
                }
            }
        } catch (e: Exception) {
            println("** [ERROR]: Failed to connect to SQL database: $e")
        }
    }

    private fun runMigrations(connection: Connection) {
        try {
            val migrationSql = this::class.java.classLoader.getResource("db_migration_v1.sql")?.readText()
            if (migrationSql != null) {
                connection.createStatement().use { stmt ->
                    stmt.execute(migrationSql)
                    println("** [INFO]: Database migrations applied successfully")
                }
            }
        } catch (e: Exception) {
            println("** [ERROR]: Failed to run database migrations: $e")
        }
    }

    fun write(event: ParsedLogEvent) {
        val activeConnection = connection ?: return

        try {
            when (event.fileId) {
                "Full" -> insertFullMessage(activeConnection, event)
                "Message" -> insertChatMessage(activeConnection, event)
                "Dono" -> insertDono(activeConnection, event)
                "Raffle" -> insertRaffle(activeConnection, event)
                "Bits" -> insertBitsLog(activeConnection, event)
                "Sub" -> insertSub(activeConnection, event)
            }
        } catch (e: Exception) {
            println("** [ERROR]: Failed to write SQL log for ${event.fileId} due to: $e")
        }
    }

    private fun insertFullMessage(connection: Connection, event: ParsedLogEvent) {
        val sql = """
            INSERT INTO "${config.schema}"."Message"
            ("MessageID", "ChatterName", "TextMessage", "RawMessage", "ChatterID", "CreateOn")
            VALUES (?, ?, ?, ?, ?, ?)
        """.trimIndent()

        connection.prepareStatement(sql).use {
            it.setString(1, UUID.randomUUID().toString())
            it.setString(2, event.username ?: "system")
            it.setString(3, (event.userMessage ?: event.formattedMessage).take(1000))
            it.setString(4, event.rawMessage.take(2000))
            it.setInt(5, 1) // Default ChatterID
            it.setDate(6, java.sql.Date.valueOf(event.createdOn.toLocalDate()))
            it.executeUpdate()
        }
    }

    private fun insertChatMessage(connection: Connection, event: ParsedLogEvent) {
        val sql = """
            INSERT INTO "${config.schema}"."Message"
            ("MessageID", "ChatterName", "TextMessage", "RawMessage", "ChatterID", "CreateOn")
            VALUES (?, ?, ?, ?, ?, ?)
        """.trimIndent()

        connection.prepareStatement(sql).use {
            it.setString(1, UUID.randomUUID().toString())
            it.setString(2, event.username ?: "unknown")
            it.setString(3, (event.userMessage ?: event.formattedMessage).take(1000))
            it.setString(4, event.rawMessage.take(2000))
            it.setInt(5, 1) // Default ChatterID
            it.setDate(6, java.sql.Date.valueOf(event.createdOn.toLocalDate()))
            it.executeUpdate()
        }
    }

    private fun insertDono(connection: Connection, event: ParsedLogEvent) {
        val sql = """
            INSERT INTO "${config.schema}"."DonoLogs"
            ("ChatterName", "Amount", "TwitchMessage", "CreatedOn", "UpdatedOn", "Currency", "ChatterID", "MessageID")
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
        """.trimIndent()

        // Extract amount from message if possible (e.g. "User tipped $5.00")
        val amountRegex = """\$(\d+\.?\d*)""".toRegex()
        val userMsg = event.userMessage ?: ""
        val amountMatch = amountRegex.find(userMsg)
        val amount = amountMatch?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0

        // If from StreamElements, extract the actual donor name from the message
        val donorName = if (event.username?.lowercase() == "streamelements") {
            // "Pkrock just tipped $1.00 angelstepsGamba"
            userMsg.split(" just ").firstOrNull() ?: event.username
        } else {
            event.username ?: "unknown"
        }

        connection.prepareStatement(sql).use {
            it.setString(1, donorName)
            it.setDouble(2, amount)
            it.setString(3, event.rawMessage.take(2000))
            it.setDate(4, java.sql.Date.valueOf(event.createdOn.toLocalDate()))
            it.setDate(5, java.sql.Date.valueOf(event.createdOn.toLocalDate()))
            it.setInt(6, 1) // Default currency 1
            it.setInt(7, 1) // Default ChatterID
            it.setString(8, "System-Generated")
            it.executeUpdate()
        }
    }

    private fun insertSub(connection: Connection, event: ParsedLogEvent) {
        val sql = """
            INSERT INTO "${config.schema}"."SubLogs"
            ("SubAmount", "ChatterName", "Gifted", "TierCategory", "CreatedOn", "UpdatedOn", "ChatterID")
            VALUES (?, ?, ?, ?, ?, ?, ?)
        """.trimIndent()

        val subPlan = event.subPlan ?: "1000"
        val tier = when {
            subPlan.contains("3000") -> 3
            subPlan.contains("2000") -> 2
            subPlan.contains("Prime") -> 0
            else -> 1
        }

        // Try to extract donor name for gifted subs if needed, 
        // but typically event.username is the gifter for subgift msg-id
        val chatterName = event.username ?: "unknown"

        connection.prepareStatement(sql).use {
            it.setLong(1, 1) // Default sub amount
            it.setString(2, chatterName)
            it.setBoolean(3, event.rawMessage.contains("msg-id=subgift") || event.rawMessage.contains("msg-id=submysterygift"))
            it.setInt(4, tier)
            it.setDate(5, java.sql.Date.valueOf(event.createdOn.toLocalDate()))
            it.setDate(6, java.sql.Date.valueOf(event.createdOn.toLocalDate()))
            it.setInt(7, 1) // Default ChatterID
            it.executeUpdate()
        }
    }

    private fun insertBitsLog(connection: Connection, event: ParsedLogEvent) {
        val sql = """
            INSERT INTO "${config.schema}"."BitsLog"
            ("ChatterName", "BitAmount", "TwitchMessage", "CreatedOn", "UpdatedOn", "ChatterID")
            VALUES (?, ?, ?, ?, ?, ?)
        """.trimIndent()

        connection.prepareStatement(sql).use {
            it.setString(1, event.username ?: "unknown")
            it.setDouble(2, event.bits?.toDouble() ?: 0.0)
            it.setString(3, event.rawMessage.take(2000))
            it.setDate(4, java.sql.Date.valueOf(event.createdOn.toLocalDate()))
            it.setDate(5, java.sql.Date.valueOf(event.createdOn.toLocalDate()))
            it.setInt(6, 1) // Default ChatterID
            it.executeUpdate()
        }
    }

    private fun insertRaffle(connection: Connection, event: ParsedLogEvent) {
        val sql = """
            INSERT INTO "${config.schema}"."RaffleWinners"
            ("ChatterName", "RafflePage", "CreatedOn", "UpdatedOn", "Active", "ChatterID")
            VALUES (?, ?, ?, ?, ?, ?)
        """.trimIndent()

        connection.prepareStatement(sql).use {
            it.setString(1, event.username ?: "unknown")
            it.setString(2, (event.userMessage ?: event.formattedMessage).take(1000))
            it.setDate(3, java.sql.Date.valueOf(event.createdOn.toLocalDate()))
            it.setDate(4, java.sql.Date.valueOf(event.createdOn.toLocalDate()))
            it.setBoolean(5, true)
            it.setInt(6, 1) // Default ChatterID
            it.executeUpdate()
        }
    }

    fun close() {
        connection?.close()
        connection = null
    }
}