package com.crazy

import com.crazy.models.Secrets
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import java.io.File

object SecretsReader {
    private val mapper = ObjectMapper().registerKotlinModule()
    private const val SECRETS_FILE = "secrets.json"
    
    private val secrets: Secrets by lazy {
        val file = File(SECRETS_FILE)
        if (file.exists()) {
            try {
                mapper.readValue(file, Secrets::class.java)
            } catch (e: Exception) {
                println("** [ERROR]: Failed to read $SECRETS_FILE: ${e.message}")
                Secrets()
            }
        } else {
            Secrets()
        }
    }

    @JvmStatic
    fun getSecret(key: String, envVar: String): String? {
        val secretValue = when (key.lowercase()) {
            "nick" -> secrets.nick
            "password" -> secrets.password
            "ytnick" -> secrets.ytNick
            "ytpassword" -> secrets.ytPassword
            "dbuser" -> secrets.dbUser
            "dbpassword" -> secrets.dbPassword
            else -> null
        }
        
        val finalValue = secretValue ?: System.getenv(envVar)
        
        if (finalValue != null && (key.lowercase() == "password" || key.lowercase() == "ytpassword")) {
            val prefix = if (finalValue.startsWith("oauth:")) "Correct prefix (oauth:)" else "MISSING 'oauth:' prefix!"
            val info = if (finalValue.length > 6) "Length: ${finalValue.length}, starts with: ${finalValue.take(10)}..." else "Length: ${finalValue.length} - too short!"
            println("** [DEBUG]: Loading $key - ${prefix}. $info")
            if (finalValue.contains(" ")) {
                println("** [WARNING]: Secret $key contains spaces! This will cause auth failure.")
            }
        }
        
        return finalValue?.trim()
    }
}
