package com.crazy.web

import com.crazy.models.ChatterStat
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.sql.Connection
import java.sql.DriverManager
import java.time.LocalDateTime

class SubathonServiceTest {

    private lateinit var connection: Connection
    private lateinit var service: SubathonService

    @Before
    fun setup() {
        // Use H2 in-memory database with PostgreSQL compatibility mode
        connection = DriverManager.getConnection("jdbc:h2:mem:testdb;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE")
        
        connection.createStatement().use { stmt ->
            stmt.execute("CREATE SCHEMA IF NOT EXISTS \"Angelbot\"")
            stmt.execute("""
                CREATE TABLE "Angelbot"."SubathonConfig" (
                    "ConfigID" INT PRIMARY KEY AUTO_INCREMENT,
                    "StartTime" TIMESTAMP,
                    "IsActive" BOOLEAN,
                    "SubathonName" VARCHAR(255)
                )
            """)
            stmt.execute("""
                CREATE TABLE "Angelbot"."SubLogs" (
                    "SubEventID" INT PRIMARY KEY AUTO_INCREMENT,
                    "ChatterName" VARCHAR(255)
                )
            """)
            stmt.execute("""
                CREATE TABLE "Angelbot"."BitsLog" (
                    "BitEventID" INT PRIMARY KEY AUTO_INCREMENT,
                    "BitAmount" DOUBLE,
                    "ChatterName" VARCHAR(255)
                )
            """)
            stmt.execute("""
                CREATE TABLE "Angelbot"."DonoLogs" (
                    "DonoEventID" INT PRIMARY KEY AUTO_INCREMENT,
                    "Amount" DOUBLE,
                    "ChatterName" VARCHAR(255)
                )
            """)
        }
        
        service = SubathonService(connection)
    }

    @After
    fun tearDown() {
        connection.close()
    }

    @Test
    fun testGetStatsEmpty() {
        val stats = service.getStats()
        assertEquals(0, stats.totalSubs)
        assertEquals(0.0, stats.totalBits, 0.001)
        assertEquals(0.0, stats.totalDonations, 0.001)
        assertEquals("Not Running", stats.durationFormatted)
    }

    @Test
    fun testGetStatsWithData() {
        val now = LocalDateTime.now().minusHours(2)
        connection.createStatement().use { stmt ->
            stmt.execute("INSERT INTO \"Angelbot\".\"SubathonConfig\" (\"StartTime\", \"IsActive\") VALUES ('$now', TRUE)")
            stmt.execute("INSERT INTO \"Angelbot\".\"SubLogs\" (\"ChatterName\") VALUES ('User1'), ('User2')")
            stmt.execute("INSERT INTO \"Angelbot\".\"BitsLog\" (\"BitAmount\", \"ChatterName\") VALUES (100.0, 'User1'), (50.0, 'User2'), (200.0, 'User1')")
            stmt.execute("INSERT INTO \"Angelbot\".\"DonoLogs\" (\"Amount\", \"ChatterName\") VALUES (10.0, 'User3')")
        }

        val stats = service.getStats()
        assertEquals(2, stats.totalSubs)
        assertEquals(350.0, stats.totalBits, 0.001)
        assertEquals(10.0, stats.totalDonations, 0.001)
        assertTrue(stats.durationFormatted.contains("2 hours"))

        // Check Top 5 Bits (User1: 300, User2: 50)
        assertEquals(2, stats.top5Bits.size)
        assertEquals("User1", stats.top5Bits[0].name)
        assertEquals(300.0, stats.top5Bits[0].value, 0.001)
    }
    
    private fun assertTrue(condition: Boolean) {
        org.junit.Assert.assertTrue(condition)
    }
}
