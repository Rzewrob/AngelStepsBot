package com.crazy.models

import java.time.LocalDateTime

data class ParsedLogEvent(
    val fileId: String,
    val findPattern: String,
    val rawMessage: String,
    val formattedMessage: String,
    val username: String?,
    val bits: Int?,
    val subPlan: String?,
    val userMessage: String?,
    val createdOn: LocalDateTime = LocalDateTime.now()
)