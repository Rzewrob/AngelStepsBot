package com.crazy

import com.crazy.models.FileWriterConfigV2
import com.crazy.models.LogStorageMode
import com.crazy.models.ParsedLogEvent
import com.crazy.models.SqlWriterConfig
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import java.io.File
import java.time.LocalDateTime
import java.util.regex.Matcher
import java.util.regex.Pattern


class FileWriterV2 { // This is just intended to play around, so don't mind the mess

    private val now = LocalDateTime.now().toString().replace(":", "")
    private lateinit var config: FileWriterConfigV2
    private var sqlLogWriter: SqlLogWriter? = null

    private var patterns = mutableListOf<String>()

    private var parser = ParserV2()

    fun initFiles(configOverride: FileWriterConfigV2? = null) {
        config = configOverride ?: getConfigFileOrDefaults()

        println("***************************************************")
        println("** [INIT]: FileWriterV2 Initializing")
        println("** [INIT]: Storage Mode: ${config.storageMode}")
        println("** [INIT]: SQL Enabled in Config: ${config.sqlConfig.enabled}")
        println("***************************************************")

        if (config.storageMode == LogStorageMode.SQL || config.storageMode == LogStorageMode.BOTH) {
            println("** [INIT]: Attempting to initialize SQL writer...")
            sqlLogWriter = SqlLogWriter(config.sqlConfig)
            sqlLogWriter?.init()
        }

        config.fileDefinitions.removeIf { !it.active }

        if (config.storageMode == LogStorageMode.LOCAL_FILE || config.storageMode == LogStorageMode.BOTH) {
            config.fileDefinitions.forEach {
                if (it.active) {
                    val newFileName = createFile(it.fileName, it.fileExtension, it.writeFileHeader)
                    it.fullFileName = newFileName
                }
            }
        }

        buildPatterns()
    }

    private fun setFileName(name: String, extension: String = "txt"): String {
        return "Dump_${name}_$now.$extension"
    }

    private fun getConfigFileOrDefaults(): FileWriterConfigV2 {

        return try {
            val fileContents = File("FileWriterConfigV2.json").readText().trim()
            val config = ObjectMapper().registerKotlinModule().readValue(fileContents, FileWriterConfigV2::class.java)
            writeLog("** [INFO]: Successfully read the FileWriterConfig file")
            config
        } catch (e: Exception) {
            writeLog("** [ERROR]: Failed to read config for $e")
            FileWriterConfigV2("Failed_", "", LogStorageMode.OFF, SqlWriterConfig(), mutableListOf())
        }
    }
    
    private fun createFile(fileName: String, fileExtension: String, addFileHeader: Boolean): String {
        val newFileName = setFileName(fileName, fileExtension)
        val newFileNameWithPath = getFileWithPath(newFileName, config.filesLocation)
        try {
            writeLog("Creating File $newFileName")
            if (!File(newFileNameWithPath).exists()) {
                var text = ""
                if (addFileHeader) {
                    text = "File $newFileName Started at $now"
                }
                File(newFileNameWithPath).writeText(text)
                writeLog("Created File $newFileName")
            } else {
                writeLog("File $newFileName already exists, will write to it instead")
            }
        } catch (e: Exception) {
            writeLog("** [ERROR]: Failed to create file $newFileName - due to: $e")
        }
        return newFileName
    }

    private fun getFileWithPath(fileName: String, path: String): String {
        val pathToUse = if (path.isNotEmpty()) "$path/" else ""
        return "$pathToUse$fileName"
    }

    private fun buildPatterns() {
        patterns = this.config.fileDefinitions.flatMap { it.patterns }.map { it.findPattern }.distinct().toMutableList()
    }

    fun listen(message: String) {
        try {
            listenGuts(message)
        } catch (e: Exception) {
            println("** ERROR - Failed to FileWrite message - $message - for - $e")
        }
    }

    private fun listenGuts(message: String) {
        if (config.storageMode == LogStorageMode.OFF) {
            return
        }

        val matchList = patterns.filter { it in message }
        val matchFound = matchList.isNotEmpty()

        if (matchFound) {
            config.fileDefinitions.forEach { file ->
                file.patterns.forEach {
                    val timeStamp = if (file.includeTimeStamp) "${LocalDateTime.now()} " else ""

                    if (matchList.contains(it.findPattern)) {
                        val fileMessage = getMessage(message, it.messagePattern)
                        val event = buildParsedLogEvent(
                            fileId = file.id,
                            findPattern = it.findPattern,
                            rawMessage = message,
                            formattedMessage = fileMessage
                        )

                        if (config.storageMode == LogStorageMode.LOCAL_FILE || config.storageMode == LogStorageMode.BOTH) {
                            File(getFileWithPath(file.fullFileName, config.filesLocation)).appendText("\n$timeStamp$fileMessage")
                        }

                        if (config.storageMode == LogStorageMode.SQL || config.storageMode == LogStorageMode.BOTH) {
                            when (file.id) {
                                "Bits" -> sqlLogWriter?.write(event.copy(fileId = "Bits"))
                                "Sub" -> sqlLogWriter?.write(event.copy(fileId = "Sub"))
                                "Dono" -> sqlLogWriter?.write(event.copy(fileId = "Dono"))
                                else -> sqlLogWriter?.write(event)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun buildParsedLogEvent(
        fileId: String,
        findPattern: String,
        rawMessage: String,
        formattedMessage: String
    ): ParsedLogEvent {
        val parsedMessage = parser.parseMessage(rawMessage)
        val username = parser.getValue(parsedMessage, parserMap["USERNAME"]!!)
        val bits = parser.getValue(parsedMessage, parserMap["BITS"]!!).toIntOrNull()
        val subPlan = parser.getValue(parsedMessage, parserMap["SUBS"]!!)
        val userMessage = parser.getValue(parsedMessage, parserMap["USER_MESSAGE"]!!)

        return ParsedLogEvent(
            fileId = fileId,
            findPattern = findPattern,
            rawMessage = rawMessage,
            formattedMessage = formattedMessage,
            username = username.takeUnless { it == "[CNF]" },
            bits = bits,
            subPlan = subPlan.takeUnless { it == "[CNF]" },
            userMessage = userMessage.takeUnless { it == "[CNF]" }
        )
    }

    private fun getMessage(message: String, findPattern: String): String {

        val matchList: MutableList<String> = ArrayList()
        val regex: Pattern = Pattern.compile("~(.*?)~")
        val regexMatcher: Matcher = regex.matcher(findPattern)

        while (regexMatcher.find()) { //Finds Matching Pattern in String
            matchList.add(regexMatcher.group(1)) //Fetching Group from String
        }

        var newMessage = findPattern

        for (str in matchList) {
            val parserMap = parserMap[str] ?: throw Exception() // TODO Fix
            val map = parser.parseMessage(message)
            val stuff = parser.getValue(map, parserMap)
            newMessage = newMessage.replace("~$str~", stuff)
//            println(str)
        }

//        println(newMessage)
        return newMessage
    }


    private fun writeLog(textToWrite: String) {
        println(textToWrite)
    }

    fun writeLineToFile(fileId: String, textToWrite: String) {
        try {
            if (config.storageMode == LogStorageMode.OFF) {
                return
            }

            val file = config.fileDefinitions.find { it.id == fileId } ?: throw Exception("File Id $fileId does not exist")

            if (config.storageMode == LogStorageMode.LOCAL_FILE || config.storageMode == LogStorageMode.BOTH) {
                File(getFileWithPath(file.fullFileName, config.filesLocation)).appendText("\n$textToWrite")
            }

            if (config.storageMode == LogStorageMode.SQL || config.storageMode == LogStorageMode.BOTH) {
                sqlLogWriter?.write(
                    ParsedLogEvent(
                        fileId = fileId,
                        findPattern = "manual",
                        rawMessage = textToWrite,
                        formattedMessage = textToWrite,
                        username = null,
                        bits = null,
                        subPlan = null,
                        userMessage = textToWrite
                    )
                )
            }
        } catch (e: Exception) {
            println("***** ERROR: Failed to write due to: $e")
        }
    }

}

