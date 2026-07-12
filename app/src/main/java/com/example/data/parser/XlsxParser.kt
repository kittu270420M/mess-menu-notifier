package com.example.data.parser

import android.content.Context
import android.net.Uri
import android.util.Xml
import com.example.data.model.MenuItem
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.zip.ZipInputStream

object XlsxParser {

    fun parse(context: Context, uri: Uri): List<MenuItem> {
        val inputStream = context.contentResolver.openInputStream(uri) ?: throw Exception("Failed to open file stream")
        return parse(inputStream)
    }

    fun parse(inputStream: InputStream): List<MenuItem> {
        val bytesMap = mutableMapOf<String, ByteArray>()
        val zipInputStream = ZipInputStream(inputStream)
        try {
            var entry = zipInputStream.nextEntry
            while (entry != null) {
                if (entry.name == "xl/sharedStrings.xml" || entry.name.startsWith("xl/worksheets/sheet")) {
                    bytesMap[entry.name] = zipInputStream.readBytes()
                }
                entry = zipInputStream.nextEntry
            }
        } finally {
            zipInputStream.close()
        }

        val sharedStringsBytes = bytesMap["xl/sharedStrings.xml"]
        val sharedStrings = if (sharedStringsBytes != null) {
            parseSharedStrings(ByteArrayInputStream(sharedStringsBytes))
        } else {
            emptyList()
        }

        val sheetKey = bytesMap.keys.firstOrNull { it.startsWith("xl/worksheets/sheet") }
            ?: throw Exception("No worksheet found in Excel file. Make sure it is a valid .xlsx file.")
        val sheetBytes = bytesMap[sheetKey] ?: throw Exception("Worksheet content is empty")

        val rows = parseSheetRows(ByteArrayInputStream(sheetBytes), sharedStrings)
        if (rows.isEmpty()) {
            throw Exception("The Excel sheet is empty or contains no readable rows.")
        }

        // Map column indices dynamically based on headers
        var headerRowIndex = -1
        var dateCol = -1
        var breakfastCol = -1
        var lunchCol = -1
        var snacksCol = -1
        var dinnerCol = -1

        for (i in rows.indices) {
            val row = rows[i]
            for ((colIdx, cellText) in row) {
                val text = cellText.lowercase().trim()
                if (text.contains("date") || text.contains("day")) {
                    headerRowIndex = i
                    for ((idx, headerText) in row) {
                        val h = headerText.lowercase().trim()
                        if (h.contains("date") || h.contains("day") || h.contains("dt")) dateCol = idx
                        else if (h.contains("breakfast") || h.contains("bf") || h.contains("morning")) breakfastCol = idx
                        else if (h.contains("lunch") || h.contains("noon") || h.contains("afternoon")) lunchCol = idx
                        else if (h.contains("snacks") || h.contains("tea") || h.contains("evening")) snacksCol = idx
                        else if (h.contains("dinner") || h.contains("night")) dinnerCol = idx
                    }
                    break
                }
            }
            if (headerRowIndex != -1) break
        }

        if (headerRowIndex == -1 || dateCol == -1) {
            throw Exception("Invalid Format: Could not identify a valid header row. Ensure your sheet has columns named 'Date', 'Breakfast', 'Lunch', and 'Dinner'.")
        }

        if (breakfastCol == -1 || lunchCol == -1 || dinnerCol == -1) {
            throw Exception("Missing Columns: Excel sheet must contain columns for Breakfast, Lunch, and Dinner.")
        }

        val menuItems = mutableListOf<MenuItem>()
        val parsedDates = mutableSetOf<String>()

        for (i in (headerRowIndex + 1) until rows.size) {
            val row = rows[i]
            val rawDate = row[dateCol] ?: continue
            val normalizedDate = normalizeDate(rawDate) ?: continue

            // Deduplicate dates in a single upload
            if (parsedDates.contains(normalizedDate)) continue
            parsedDates.add(normalizedDate)

            val breakfast = row[breakfastCol]?.trim() ?: ""
            val lunch = row[lunchCol]?.trim() ?: ""
            val snacks = if (snacksCol != -1) row[snacksCol]?.trim() ?: "" else ""
            val dinner = row[dinnerCol]?.trim() ?: ""

            // Skip entirely empty rows
            if (breakfast.isEmpty() && lunch.isEmpty() && snacks.isEmpty() && dinner.isEmpty()) {
                continue
            }

            val dayName = getDayOfWeekName(normalizedDate)

            menuItems.add(
                MenuItem(
                    date = normalizedDate,
                    breakfast = breakfast.ifEmpty { "N/A" },
                    lunch = lunch.ifEmpty { "N/A" },
                    snacks = snacks,
                    dinner = dinner.ifEmpty { "N/A" },
                    dayOfWeek = dayName
                )
            )
        }

        if (menuItems.isEmpty()) {
            throw Exception("Missing Dates: No valid dates or menu records could be parsed. Ensure dates are in YYYY-MM-DD or DD/MM/YYYY formats.")
        }

        return menuItems
    }

    private fun parseSharedStrings(inputStream: InputStream): List<String> {
        val strings = mutableListOf<String>()
        val factory = XmlPullParserFactory.newInstance()
        val parser = factory.newPullParser()
        parser.setInput(inputStream, "UTF-8")
        var eventType = parser.eventType
        var currentTag = ""
        val currentText = StringBuilder()
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    currentTag = parser.name
                    if (currentTag == "t") {
                        currentText.setLength(0)
                    }
                }
                XmlPullParser.TEXT -> {
                    if (currentTag == "t") {
                        currentText.append(parser.text)
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "t") {
                        strings.add(currentText.toString())
                        currentTag = ""
                    }
                }
            }
            eventType = parser.next()
        }
        return strings
    }

    private fun parseSheetRows(inputStream: InputStream, sharedStrings: List<String>): List<Map<Int, String>> {
        val rows = mutableListOf<Map<Int, String>>()
        val factory = XmlPullParserFactory.newInstance()
        val parser = factory.newPullParser()
        parser.setInput(inputStream, "UTF-8")

        var eventType = parser.eventType
        var currentRow = mutableMapOf<Int, String>()
        var currentCellRef = ""
        var currentCellType = ""
        val cellValue = StringBuilder()

        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    val tagName = parser.name
                    if (tagName == "row") {
                        currentRow = mutableMapOf()
                    } else if (tagName == "c") {
                        currentCellRef = parser.getAttributeValue(null, "r") ?: ""
                        currentCellType = parser.getAttributeValue(null, "t") ?: ""
                        cellValue.setLength(0)
                    }
                }
                XmlPullParser.TEXT -> {
                    cellValue.append(parser.text)
                }
                XmlPullParser.END_TAG -> {
                    val tagName = parser.name
                    if (tagName == "c") {
                        val colIndex = getColumnIndex(currentCellRef)
                        val rawVal = cellValue.toString().trim()
                        var finalVal = rawVal
                        if (currentCellType == "s") {
                            val stringIdx = rawVal.toIntOrNull()
                            if (stringIdx != null && stringIdx in sharedStrings.indices) {
                                finalVal = sharedStrings[stringIdx]
                            }
                        }
                        if (colIndex >= 0) {
                            currentRow[colIndex] = finalVal
                        }
                    } else if (tagName == "row") {
                        if (currentRow.isNotEmpty()) {
                            rows.add(currentRow)
                        }
                    }
                }
            }
            eventType = parser.next()
        }
        return rows
    }

    private fun getColumnIndex(ref: String): Int {
        var col = 0
        for (char in ref) {
            if (char.isLetter()) {
                col = col * 26 + (char.uppercaseChar() - 'A' + 1)
            } else {
                break
            }
        }
        return col - 1
    }

    fun normalizeDate(rawDate: String): String? {
        val clean = rawDate.trim()
        if (clean.isEmpty()) return null

        // Format: YYYY-MM-DD
        if (clean.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
            return clean
        }

        // Format: DD-MM-YYYY or DD/MM/YYYY
        val dmyRegex = Regex("(\\d{1,2})[-/](\\d{1,2})[-/](\\d{4})")
        val dmyMatch = dmyRegex.matchEntire(clean)
        if (dmyMatch != null) {
            val day = dmyMatch.groupValues[1].padStart(2, '0')
            val month = dmyMatch.groupValues[2].padStart(2, '0')
            val year = dmyMatch.groupValues[3]
            return "$year-$month-$day"
        }

        // Format: YYYY/MM/DD
        val ymdRegex = Regex("(\\d{4})[-/](\\d{1,2})[-/](\\d{1,2})")
        val ymdMatch = ymdRegex.matchEntire(clean)
        if (ymdMatch != null) {
            val year = ymdMatch.groupValues[1]
            val month = ymdMatch.groupValues[2].padStart(2, '0')
            val day = ymdMatch.groupValues[3].padStart(2, '0')
            return "$year-$month-$day"
        }

        // Excel serial date integer (e.g. 45678)
        val doubleVal = clean.toDoubleOrNull()
        if (doubleVal != null && doubleVal > 30000 && doubleVal < 60000) {
            val calendar = Calendar.getInstance()
            calendar.set(1900, 0, 1)
            calendar.add(Calendar.DAY_OF_YEAR, doubleVal.toInt() - 2)
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            return sdf.format(calendar.time)
        }

        val formats = listOf(
            "dd-MMM-yyyy", "dd MMM yyyy", "dd-MMMM-yyyy", "dd MMMM yyyy", "EEEE, d MMMM yyyy", "EEEE, d MMM yyyy"
        )
        for (fmt in formats) {
            try {
                val sdf = SimpleDateFormat(fmt, Locale.US)
                val date = sdf.parse(clean)
                if (date != null) {
                    val outSdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                    return outSdf.format(date)
                }
            } catch (e: Exception) {
                // Ignore and try next
            }
        }

        return null
    }

    private fun getDayOfWeekName(dateString: String): String {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val date = sdf.parse(dateString)
            if (date != null) {
                val outSdf = SimpleDateFormat("EEEE", Locale.US)
                outSdf.format(date)
            } else ""
        } catch (e: Exception) {
            ""
        }
    }
}
