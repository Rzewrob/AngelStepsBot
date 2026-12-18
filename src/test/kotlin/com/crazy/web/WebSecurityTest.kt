package com.crazy.web

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WebSecurityTest {

    @Test
    fun testPasswordHashingAndVerification() {
        val password = "mySecretPassword123"
        val hash = WebSecurity.hashPassword(password)
        
        assertTrue("Password should match its hash", WebSecurity.checkPassword(password, hash))
        assertFalse("Wrong password should not match hash", WebSecurity.checkPassword("wrongPassword", hash))
    }

    @Test
    fun testEmptyPassword() {
        val password = ""
        val hash = WebSecurity.hashPassword(password)
        assertTrue(WebSecurity.checkPassword(password, hash))
    }
}
