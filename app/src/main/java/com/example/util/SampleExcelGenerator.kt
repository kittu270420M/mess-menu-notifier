package com.example.util

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object SampleExcelGenerator {

    fun generateSampleExcel(context: Context): String {
        // Generate a 7-day menu starting today
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val calendar = Calendar.getInstance()
        val dates = (0..6).map {
            val d = sdf.format(calendar.time)
            calendar.add(Calendar.DAY_OF_YEAR, 1)
            d
        }

        val rows = listOf(
            listOf("Date", "Breakfast", "Lunch", "Snacks", "Dinner"),
            listOf(dates[0], "Masala Dosa, Sambhar, Tea", "Paneer Butter Masala, Roti, Rice, Dal", "Samosa, Hot Tea", "Chicken Biryani (or Veg Biryani), Raita, Custard"),
            listOf(dates[1], "Aloo Paratha, Butter, Curd, Tea", "Rajma Chawal, Roti, Jeera Rice, Salad", "Bhel Puri, Coffee", "Egg Curry (or Paneer), Veg Pulao, Tandoori Roti"),
            listOf(dates[2], "Idli Vada, Coconut Chutney, Tea", "Veg Kadai, Butter Naan, Steamed Rice, Butter Milk", "Veg Pakora, Tea", "Kadhai Paneer, Laccha Paratha, Dal Makhani, Gulab Jamun"),
            listOf(dates[3], "Puri Sabji, Halwa, Coffee", "Chole Bhature, Sweet Lassi, Onion Rings", "Pav Bhaji, Hot Milk", "Butter Chicken (or Shahi Paneer), Rumali Roti, Rice"),
            listOf(dates[4], "Bread Butter, Omelette, Tea", "Kadhi Pakoda, Steamed Rice, Mix Veg, Salad", "Grilled Sandwich, Tea", "Matar Paneer, Phulka, Dal Fry, Jeera Rice, Ice Cream"),
            listOf(dates[5], "Poha, Mint Chutney, Jalebi, Tea", "Gobi Manchurian, Veg Fried Rice, Hakka Noodles", "French Fries, Coffee", "Dal Bati Churma, Gatte ki Sabji, Rice, Butter Milk"),
            listOf(dates[6], "Chole Bhature, Pickle, Tea", "Paneer Lababdar, Butter Roti, Peas Pulao, Curd", "Onion Bhajji, Hot Tea", "Mutton Rogan Josh (or Paneer), Rumali Roti, Rice, Kheer")
        )

        val xlsxBytes = buildXlsxBytes(rows)

        val fileName = "mess_menu_sample.xlsx"
        val mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

        val resolver = context.contentResolver
        var outputStream: OutputStream? = null
        var resultPath = ""

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
            if (uri != null) {
                outputStream = resolver.openOutputStream(uri)
                resultPath = "Downloads/$fileName"
            }
        } else {
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            if (!downloadsDir.exists()) downloadsDir.mkdirs()
            val file = java.io.File(downloadsDir, fileName)
            outputStream = java.io.FileOutputStream(file)
            resultPath = file.absolutePath
        }

        outputStream?.use {
            it.write(xlsxBytes)
            it.flush()
        } ?: throw Exception("Failed to save file to Downloads directory")

        return resultPath
    }

    private fun buildXlsxBytes(rows: List<List<String>>): ByteArray {
        val out = ByteArrayOutputStream()
        val zos = ZipOutputStream(out)

        // Write standard XLSX parts to satisfy reader parsers
        writeZipEntry(zos, "[Content_Types].xml", getContentTypesXml())
        writeZipEntry(zos, "_rels/.rels", getRelsXml())
        writeZipEntry(zos, "xl/workbook.xml", getWorkbookXml())
        writeZipEntry(zos, "xl/_rels/workbook.xml.rels", getWorkbookRelsXml())
        
        // Build shared strings list
        val sharedStrings = mutableListOf<String>()
        for (row in rows) {
            for (cell in row) {
                if (!sharedStrings.contains(cell)) {
                    sharedStrings.add(cell)
                }
            }
        }
        writeZipEntry(zos, "xl/sharedStrings.xml", getSharedStringsXml(sharedStrings))
        writeZipEntry(zos, "xl/worksheets/sheet1.xml", getSheet1Xml(rows, sharedStrings))

        zos.close()
        return out.toByteArray()
    }

    private fun writeZipEntry(zos: ZipOutputStream, name: String, content: String) {
        zos.putNextEntry(ZipEntry(name))
        zos.write(content.toByteArray(Charsets.UTF_8))
        zos.closeEntry()
    }

    private fun getContentTypesXml() = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/sharedStrings.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sharedStrings+xml"/>
</Types>"""

    private fun getRelsXml() = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private fun getWorkbookXml() = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Mess Menu" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>"""

    private fun getWorkbookRelsXml() = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/sharedStrings" Target="sharedStrings.xml"/>
</Relationships>"""

    private fun getSharedStringsXml(strings: List<String>): String {
        val sb = StringBuilder("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<sst xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" count="${strings.size}" uniqueCount="${strings.size}">""")
        for (str in strings) {
            // Escape XML entities
            val escaped = str.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&apos;")
            sb.append("<si><t>$escaped</t></si>")
        }
        sb.append("</sst>")
        return sb.toString()
    }

    private fun getSheet1Xml(rows: List<List<String>>, sharedStrings: List<String>): String {
        val sb = StringBuilder("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <sheetData>""")
        for (rIdx in rows.indices) {
            val row = rows[rIdx]
            sb.append("<row r=\"${rIdx + 1}\">")
            for (cIdx in row.indices) {
                val colLetter = ('A' + cIdx).toString()
                val cellValue = row[cIdx]
                val sIdx = sharedStrings.indexOf(cellValue)
                if (sIdx != -1) {
                    sb.append("<c r=\"$colLetter${rIdx + 1}\" t=\"s\"><v>$sIdx</v></c>")
                } else {
                    sb.append("<c r=\"$colLetter${rIdx + 1}\"><v>$cellValue</v></c>")
                }
            }
            sb.append("</row>")
        }
        sb.append("""  </sheetData>
</worksheet>""")
        return sb.toString()
    }
}
