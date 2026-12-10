package com.example.util

import android.content.Context
import android.net.Uri
import com.example.ui.viewmodel.GuestInput
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.util.zip.ZipInputStream

data class SpreadsheetParseResult(
    val guests: List<GuestInput>,
    val totalRows: Int,
    val validCount: Int,
    val phoneOnlyCount: Int,
    val emailOnlyCount: Int,
    val bothCount: Int,
    val fileName: String
)

object SpreadsheetParser {

    /**
     * Parses an uploaded Excel (.xlsx) or CSV/TSV document from an Android Uri.
     */
    fun parseSpreadsheet(
        context: Context,
        uri: Uri,
        fileName: String = "Spreadsheet"
    ): SpreadsheetParseResult {
        return try {
            val contentResolver = context.contentResolver
            val mimeType = contentResolver.getType(uri) ?: ""
            val isXlsx = fileName.endsWith(".xlsx", ignoreCase = true) ||
                    mimeType.contains("spreadsheetml", ignoreCase = true)

            val rawRows: List<List<String>> = if (isXlsx) {
                contentResolver.openInputStream(uri)?.use { parseXlsxStream(it) } ?: emptyList()
            } else {
                contentResolver.openInputStream(uri)?.use { parseCsvStream(it) } ?: emptyList()
            }

            processExtractedRows(rawRows, fileName)
        } catch (e: Exception) {
            e.printStackTrace()
            SpreadsheetParseResult(
                guests = emptyList(),
                totalRows = 0,
                validCount = 0,
                phoneOnlyCount = 0,
                emailOnlyCount = 0,
                bothCount = 0,
                fileName = fileName
            )
        }
    }

    /**
     * Parses raw CSV or TSV text content (e.g. from Google Sheet published CSV or pasted response).
     */
    fun parseCsvText(csvContent: String, sourceName: String = "Google Form Responses"): SpreadsheetParseResult {
        val rawRows = mutableListOf<List<String>>()
        val lines = csvContent.lines()
        for (line in lines) {
            if (line.isBlank()) continue
            rawRows.add(parseCsvLine(line))
        }
        return processExtractedRows(rawRows, sourceName)
    }

    private fun processExtractedRows(
        rawRows: List<List<String>>,
        sourceName: String
    ): SpreadsheetParseResult {
        if (rawRows.isEmpty()) {
            return SpreadsheetParseResult(emptyList(), 0, 0, 0, 0, 0, sourceName)
        }

        // Determine column indices
        var nameCol = -1
        var phoneCol = -1
        var emailCol = -1
        var startIndex = 0

        // Check if first row is a header row
        val headerRow = rawRows.first()
        var hasHeader = false
        headerRow.forEachIndexed { index, rawCol ->
            val col = rawCol.trim().lowercase()
            if (col.contains("name") || col.contains("attendee") || col.contains("guest") || col.contains("participant") || col.contains("user")) {
                if (nameCol == -1) nameCol = index
                hasHeader = true
            } else if (col.contains("phone") || col.contains("mobile") || col.contains("contact") || col.contains("cell") || col.contains("whatsapp") || col.contains("tel") || col.contains("number")) {
                if (phoneCol == -1) phoneCol = index
                hasHeader = true
            } else if (col.contains("email") || col.contains("mail")) {
                if (emailCol == -1) emailCol = index
                hasHeader = true
            }
        }

        if (hasHeader) {
            startIndex = 1
        }

        // Fallback default column order if headers weren't found or only partial
        if (nameCol == -1) nameCol = 0
        if (phoneCol == -1) phoneCol = if (rawRows.firstOrNull()?.size ?: 0 > 1) 1 else -1
        if (emailCol == -1) emailCol = if (rawRows.firstOrNull()?.size ?: 0 > 2) 2 else -1

        val guests = mutableListOf<GuestInput>()
        var phoneOnly = 0
        var emailOnly = 0
        var both = 0

        for (i in startIndex until rawRows.size) {
            val row = rawRows[i]
            if (row.all { it.isBlank() }) continue

            var rawName = if (nameCol in row.indices) row[nameCol].trim() else ""
            var rawPhone = if (phoneCol in row.indices) cleanPhoneNumber(row[phoneCol]) else ""
            var rawEmail = if (emailCol in row.indices) cleanEmail(row[emailCol]) else ""

            // Dynamic cell-level fallback: if phone or email is missing in the assigned column, inspect all other cells
            if (rawEmail.isBlank()) {
                for (cellIndex in row.indices) {
                    if (cellIndex == nameCol) continue
                    val potentialEmail = cleanEmail(row[cellIndex])
                    if (potentialEmail.isNotBlank()) {
                        rawEmail = potentialEmail
                        break
                    }
                }
            }

            if (rawPhone.isBlank()) {
                for (cellIndex in row.indices) {
                    if (cellIndex == nameCol) continue
                    val cell = row[cellIndex]
                    if (!cell.contains("@") && !cell.contains("http", ignoreCase = true)) {
                        val potentialPhone = cleanPhoneNumber(cell)
                        if (potentialPhone.isNotBlank()) {
                            rawPhone = potentialPhone
                            break
                        }
                    }
                }
            }

            // If name is blank but contact info exists, create a default name
            if (rawName.isBlank()) {
                if (rawEmail.isNotBlank()) {
                    rawName = rawEmail.substringBefore("@").replace(".", " ").capitalizeWords()
                } else if (rawPhone.isNotBlank()) {
                    rawName = "Guest (${rawPhone.takeLast(4)})"
                } else {
                    continue // completely empty or unusable row
                }
            }

            val hasPhone = rawPhone.isNotBlank()
            val hasEmail = rawEmail.isNotBlank()

            // Count contact metrics
            if (hasPhone && hasEmail) {
                both++
            } else if (hasPhone) {
                phoneOnly++
            } else if (hasEmail) {
                emailOnly++
            }

            guests.add(
                GuestInput(
                    name = rawName,
                    phone = rawPhone,
                    email = rawEmail
                )
            )
        }

        return SpreadsheetParseResult(
            guests = guests,
            totalRows = rawRows.size - startIndex,
            validCount = guests.size,
            phoneOnlyCount = phoneOnly,
            emailOnlyCount = emailOnly,
            bothCount = both,
            fileName = sourceName
        )
    }

    private fun cleanPhoneNumber(phone: String): String {
        var trimmed = phone.trim()
        if (trimmed.isBlank()) return ""

        // Handle leading single quote from spreadsheet cells
        if (trimmed.startsWith("'")) {
            trimmed = trimmed.substring(1).trim()
        }

        // Handle Excel float export ending with ".0"
        if (trimmed.endsWith(".0")) {
            trimmed = trimmed.substringBeforeLast(".0")
        }

        // Handle scientific notation (e.g. 9.87654E+09)
        if (trimmed.contains("E+", ignoreCase = true) || trimmed.contains("E", ignoreCase = true)) {
            try {
                val bd = java.math.BigDecimal(trimmed)
                trimmed = bd.toPlainString().substringBefore(".")
            } catch (_: Exception) {}
        }

        val hasPlus = trimmed.startsWith("+")
        val digitsOnly = trimmed.replace(Regex("[^0-9]"), "")
        if (digitsOnly.length !in 7..16) return ""
        return if (hasPlus) "+$digitsOnly" else digitsOnly
    }

    private fun cleanEmail(email: String): String {
        val trimmed = email.trim()
        return if (trimmed.contains("@") && trimmed.contains(".")) trimmed else ""
    }

    private fun String.capitalizeWords(): String {
        return split(" ").joinToString(" ") { word ->
            word.lowercase().replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }
    }

    /**
     * Parses standard CSV stream
     */
    private fun parseCsvStream(inputStream: InputStream): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        BufferedReader(InputStreamReader(inputStream)).use { reader ->
            var line: String? = reader.readLine()
            while (line != null) {
                if (line.isNotBlank()) {
                    rows.add(parseCsvLine(line))
                }
                line = reader.readLine()
            }
        }
        return rows
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false

        // Support commas, semicolons, tabs
        val delimiter = if (line.contains("\t") && !line.contains(",")) '\t' else if (line.contains(";") && !line.contains(",")) ';' else ','

        for (i in line.indices) {
            val c = line[i]
            if (c == '\"') {
                inQuotes = !inQuotes
            } else if (c == delimiter && !inQuotes) {
                result.add(sb.toString().trim())
                sb.setLength(0)
            } else {
                sb.append(c)
            }
        }
        result.add(sb.toString().trim())
        return result
    }

    /**
     * Pure Kotlin/Android streaming XLSX parser (reading zip entries without heavy libraries)
     */
    private fun parseXlsxStream(inputStream: InputStream): List<List<String>> {
        val sharedStrings = mutableListOf<String>()
        var sheetXmlBytes: ByteArray? = null

        ZipInputStream(inputStream).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (entry.name == "xl/sharedStrings.xml") {
                    sharedStrings.addAll(parseSharedStrings(zip))
                } else if (entry.name.startsWith("xl/worksheets/sheet") && entry.name.endsWith(".xml")) {
                    if (sheetXmlBytes == null) {
                        sheetXmlBytes = zip.readBytes()
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        if (sheetXmlBytes == null) return emptyList()

        return parseSheetXml(sheetXmlBytes!!.inputStream(), sharedStrings)
    }

    private fun parseSharedStrings(stream: InputStream): List<String> {
        val strings = mutableListOf<String>()
        val factory = XmlPullParserFactory.newInstance()
        val parser = factory.newPullParser()
        parser.setInput(stream, "UTF-8")

        var eventType = parser.eventType
        var currentText = StringBuilder()
        var inT = false

        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    if (parser.name == "t") {
                        inT = true
                        currentText.setLength(0)
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inT) {
                        currentText.append(parser.text)
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "t") {
                        inT = false
                        strings.add(currentText.toString())
                    }
                }
            }
            eventType = parser.next()
        }
        return strings
    }

    private fun parseSheetXml(stream: InputStream, sharedStrings: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val factory = XmlPullParserFactory.newInstance()
        val parser = factory.newPullParser()
        parser.setInput(stream, "UTF-8")

        var eventType = parser.eventType
        var currentRow = mutableMapOf<Int, String>()
        var currentCellRef = ""
        var currentCellType = ""
        var cellValue = StringBuilder()
        var inV = false

        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "row" -> {
                            currentRow = mutableMapOf()
                        }
                        "c" -> {
                            currentCellRef = parser.getAttributeValue(null, "r") ?: ""
                            currentCellType = parser.getAttributeValue(null, "t") ?: ""
                            cellValue.setLength(0)
                        }
                        "v" -> {
                            inV = true
                        }
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inV) {
                        cellValue.append(parser.text)
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "v" -> {
                            inV = false
                        }
                        "c" -> {
                            val colIndex = extractColumnIndex(currentCellRef)
                            val rawVal = cellValue.toString().trim()
                            val parsedVal = if (currentCellType == "s") {
                                val sIndex = rawVal.toIntOrNull()
                                if (sIndex != null && sIndex in sharedStrings.indices) {
                                    sharedStrings[sIndex]
                                } else rawVal
                            } else {
                                rawVal
                            }
                            if (colIndex >= 0) {
                                currentRow[colIndex] = parsedVal
                            }
                        }
                        "row" -> {
                            if (currentRow.isNotEmpty()) {
                                val maxCol = currentRow.keys.maxOrNull() ?: 0
                                val rowList = (0..maxCol).map { col -> currentRow[col] ?: "" }
                                rows.add(rowList)
                            }
                        }
                    }
                }
            }
            eventType = parser.next()
        }
        return rows
    }

    private fun extractColumnIndex(cellRef: String): Int {
        if (cellRef.isBlank()) return -1
        var col = 0
        for (c in cellRef) {
            if (c in 'A'..'Z') {
                col = col * 26 + (c - 'A' + 1)
            } else {
                break
            }
        }
        return col - 1
    }
}
