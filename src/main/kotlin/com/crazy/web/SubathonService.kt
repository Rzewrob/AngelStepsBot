package com.crazy.web

import com.crazy.SqlLogWriter
import com.crazy.models.ChatterStat
import com.crazy.models.SubathonStats
import java.sql.Connection
import java.time.Duration
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class SubathonService(private val connection: Connection) {

    fun getStats(): SubathonStats {
        val config = getSubathonConfig()
        val startTime = config.first
        val isActive = config.second

        val durationFormatted = if (startTime != null && isActive) {
            val duration = Duration.between(startTime, LocalDateTime.now())
            val hours = duration.toHours()
            val minutes = (duration.toMinutes() % 60).toInt()
            String.format("%d hours, %d minutes", hours, minutes)
        } else {
            "Not Running"
        }

        return SubathonStats(
            startTime = startTime?.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
            isActive = isActive,
            durationFormatted = durationFormatted,
            totalSubs = getTotalSubs(),
            totalBits = getTotalBits(),
            totalDonations = getTotalDonations(),
            top5Subs = getTop5("SubLogs", "ChatterName", "COUNT(*)"),
            top5Bits = getTop5("BitsLog", "ChatterName", "SUM(\"BitAmount\")"),
            top5Donations = getTop5("DonoLogs", "ChatterName", "SUM(\"Amount\")")
        )
    }

    private fun getSubathonConfig(): Pair<LocalDateTime?, Boolean> {
        val sql = "SELECT \"StartTime\", \"IsActive\" FROM \"Angelbot\".\"SubathonConfig\" LIMIT 1"
        connection.createStatement().use { stmt ->
            stmt.executeQuery(sql).use { rs ->
                if (rs.next()) {
                    val ts = rs.getTimestamp("StartTime")
                    return Pair(ts?.toLocalDateTime(), rs.getBoolean("IsActive"))
                }
            }
        }
        return Pair(null, false)
    }

    private fun getTotalSubs(): Int {
        val sql = "SELECT COUNT(*) FROM \"Angelbot\".\"SubLogs\""
        connection.createStatement().use { stmt ->
            stmt.executeQuery(sql).use { rs ->
                if (rs.next()) return rs.getInt(1)
            }
        }
        return 0
    }

    private fun getTotalBits(): Double {
        val sql = "SELECT SUM(\"BitAmount\") FROM \"Angelbot\".\"BitsLog\""
        connection.createStatement().use { stmt ->
            stmt.executeQuery(sql).use { rs ->
                if (rs.next()) return rs.getDouble(1)
            }
        }
        return 0.0
    }

    private fun getTotalDonations(): Double {
        val sql = "SELECT SUM(\"Amount\") FROM \"Angelbot\".\"DonoLogs\""
        connection.createStatement().use { stmt ->
            stmt.executeQuery(sql).use { rs ->
                if (rs.next()) return rs.getDouble(1)
            }
        }
        return 0.0
    }

    private fun getTop5(tableName: String, groupCol: String, aggFunc: String): List<ChatterStat> {
        val sql = """
            SELECT "$groupCol", $aggFunc as val 
            FROM "Angelbot"."$tableName" 
            GROUP BY "$groupCol" 
            ORDER BY val DESC 
            LIMIT 5
        """.trimIndent()
        
        val results = mutableListOf<ChatterStat>()
        connection.createStatement().use { stmt ->
            stmt.executeQuery(sql).use { rs ->
                while (rs.next()) {
                    results.add(ChatterStat(rs.getString(1) ?: "Unknown", rs.getDouble(2)))
                }
            }
        }
        return results
    }
}
