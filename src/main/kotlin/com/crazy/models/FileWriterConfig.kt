package com.crazy.models

data class FileWriterConfig(
    var writeFullFileDump: Boolean = true,
    var fullFileDumpName: String = "FullDump",
    var writeBitCheerFile: Boolean = true,
    var bitCheerFileName: String = "dumpTest",
    var writeMessageFile: Boolean = true,
    var messageFileName: String = "MessageDump",
    var writeCsvFile: Boolean = false
)

enum class LogStorageMode {
    LOCAL_FILE,
    SQL,
    BOTH,
    OFF
}

data class SqlWriterConfig(
    val enabled: Boolean = false,
    val jdbcUrl: String = "jdbc:postgresql://localhost:5432/postgres",
    val usernameEnv: String = "TWIRK_DB_USER",
    val passwordEnv: String = "TWIRK_DB_PASSWORD",
    val schema: String = "Angelbot"
)

data class FileWriterConfigV2(
    val filesPrefix: String = "Dump_",
    val filesLocation: String = "Backup Dumps",
    val storageMode: LogStorageMode = LogStorageMode.LOCAL_FILE,
    val sqlConfig: SqlWriterConfig = SqlWriterConfig(),
    val fileDefinitions: MutableList<FileDefinition>,
    val extraLogs: Boolean = false,
)

data class FileDefinition (
    val id: String,
    val fileName: String,
    val fileExtension: String = "txt",
    val active: Boolean = true,
    val patterns: MutableList<FilePatterns> = mutableListOf(),
    val writeFileHeader: Boolean = true,
    val includeTimeStamp: Boolean = true,
    var fullFileName: String = ""
)

data class FilePatterns (
    val findPattern: String,
    val messagePattern: String,
)