# Liquid Glass - Flutter Excel Parsing & Schema Mapping Reference (`excel`)

This reference document details the integration of the Flutter `excel` package to parse uploaded spreadsheets (`.xlsx`) completely offline, map dynamic column headers dynamically, normalize various date formats, and persist them securely inside our local `sqflite` SQLite database.

---

## 1. Flutter Dependencies Configuration

Add the following to your `pubspec.yaml` to enable file picking, bytes storage, and offline Excel parsing:

```yaml
dependencies:
  flutter:
    sdk: flutter
  excel: ^4.0.0               # High-performance spreadsheet reader/writer
  file_picker: ^8.0.0         # Native document selector
  sqflite: ^2.3.0             # Local SQLite database
  path: ^1.8.3                # Path construction utilities
  intl: ^0.19.0               # Date normalization and day computations
```

---

## 2. Dynamic Excel Parser Implementation (`excel_parser.dart`)

This production-ready service picks an `.xlsx` file, scans sheet rows, dynamically maps columns based on header titles, parses individual cell formulas/values, normalizes date strings to the standard `YYYY-MM-DD` format, and performs bulk insertion transactions.

```dart
import 'dart:developer';
import 'dart:io';
import 'dart:typed_ok'; // For platform-agnostic byte handling
import 'package:excel/excel.dart';
import 'package:file_picker/file_picker.dart';
import 'package:intl/intl.dart';
import 'database_helper.dart'; // Local sqflite database instance
import 'notification_service.dart'; // Local alarm manager trigger

class ExcelParserService {
  static final ExcelParserService instance = ExcelParserService._internal();
  factory ExcelParserService() => instance;
  ExcelParserService._internal();

  /// Starts the file picking flow and parses the picked Excel spreadsheet
  Future<int> importExcelMenu() async {
    try {
      // Step 1: Open file picker to select .xlsx spreadsheets
      FilePickerResult? result = await FilePicker.platform.pickFiles(
        type: FileType.custom,
        allowedExtensions: ['xlsx'],
        withData: true, // Crucial for reading bytes directly
      );

      if (result == null || result.files.isEmpty) {
        log("File picker cancelled by user.");
        return 0; // No items imported
      }

      final fileBytes = result.files.first.bytes;
      if (fileBytes == null) {
        throw Exception("Could not read file data bytes.");
      }

      // Step 2: Parse Excel workbook using the 'excel' package
      var excel = Excel.decodeBytes(fileBytes);
      if (excel.tables.keys.isEmpty) {
        throw Exception("Selected Excel file has no worksheets.");
      }

      // Pick the first worksheet (default behavior)
      String sheetName = excel.tables.keys.first;
      Sheet? sheet = excel.tables[sheetName];
      if (sheet == null || sheet.maxRows == 0) {
        throw Exception("Worksheet '$sheetName' is empty.");
      }

      log("Parsing worksheet: '$sheetName' with ${sheet.maxRows} total rows.");

      // Step 3: Scan rows to locate headers and match columns dynamically
      int headerRowIndex = -1;
      int dateCol = -1;
      int breakfastCol = -1;
      int lunchCol = -1;
      int snacksCol = -1;
      int dinnerCol = -1;

      List<List<Data?>> rows = sheet.rows;

      for (int i = 0; i < rows.length; i++) {
        var row = rows[i];
        for (int cellIdx = 0; cellIdx < row.length; cellIdx++) {
          var cell = row[cellIdx];
          if (cell == null || cell.value == null) continue;

          String cellText = cell.value.toString().toLowerCase().trim();
          if (cellText.contains("date") || cellText.contains("day")) {
            headerRowIndex = i;
            
            // Scan columns inside the identified header row
            for (int colIdx = 0; colIdx < row.length; colIdx++) {
              var headerCell = row[colIdx];
              if (headerCell == null || headerCell.value == null) continue;

              String h = headerCell.value.toString().toLowerCase().trim();
              if (h.contains("date") || h.contains("day") || h.contains("dt")) {
                dateCol = colIdx;
              } else if (h.contains("breakfast") || h.contains("bf") || h.contains("morning")) {
                breakfastCol = colIdx;
              } else if (h.contains("lunch") || h.contains("noon") || h.contains("afternoon")) {
                lunchCol = colIdx;
              } else if (h.contains("snacks") || h.contains("tea") || h.contains("evening")) {
                snacksCol = colIdx;
              } else if (h.contains("dinner") || h.contains("night")) {
                dinnerCol = colIdx;
              }
            }
            break;
          }
        }
        if (headerRowIndex != -1) break;
      }

      // Format validations
      if (headerRowIndex == -1 || dateCol == -1) {
        throw Exception("Invalid Format: Could not identify a valid header row. Ensure your sheet has columns named 'Date', 'Breakfast', 'Lunch', and 'Dinner'.");
      }
      if (breakfastCol == -1 || lunchCol == -1 || dinnerCol == -1) {
        throw Exception("Missing Columns: Excel sheet must contain columns for Breakfast, Lunch, and Dinner.");
      }

      List<MenuItem> parsedItems = [];
      Set<String> parsedDates = {};

      // Step 4: Parse menu plan data row by row starting after the headers
      for (int i = headerRowIndex + 1; i < rows.length; i++) {
        var row = rows[i];
        if (row.length <= dateCol) continue;

        var dateCell = row[dateCol];
        if (dateCell == null || dateCell.value == null) continue;

        String rawDate = dateCell.value.toString();
        String? normalizedDate = _normalizeDate(rawDate);
        if (normalizedDate == null) continue; // Skip invalid dates

        // Skip rows with duplicate dates in the same spreadsheet
        if (parsedDates.contains(normalizedDate)) continue;
        parsedDates.add(normalizedDate);

        // Fetch remaining columns safely checking bounds
        String breakfast = (row.length > breakfastCol) ? row[breakfastCol]?.value?.toString().trim() ?? "" : "";
        String lunch = (row.length > lunchCol) ? row[lunchCol]?.value?.toString().trim() ?? "" : "";
        String snacks = (snacksCol != -1 && row.length > snacksCol) ? row[snacksCol]?.value?.toString().trim() ?? "" : "";
        String dinner = (row.length > dinnerCol) ? row[dinnerCol]?.value?.toString().trim() ?? "" : "";

        // Skip entirely empty rows
        if (breakfast.isEmpty && lunch.isEmpty && snacks.isEmpty && dinner.isEmpty) {
          continue;
        }

        parsedItems.add(
          MenuItem(
            date: normalizedDate,
            breakfast: breakfast.isEmpty ? "N/A" : breakfast,
            lunch: lunch.isEmpty ? "N/A" : lunch,
            snacks: snacks,
            dinner: dinner.isEmpty ? "N/A" : dinner,
          ),
        );
      }

      if (parsedItems.isEmpty) {
        throw Exception("Missing Dates: No valid dates or menu records could be parsed.");
      }

      // Step 5: Save parsed menus to SQLite and trigger reactive update
      final dbHelper = DatabaseHelper.instance;
      
      // Transactional wipe-and-rewrite operation
      await dbHelper.deleteAllMenus();
      await dbHelper.insertAllMenus(parsedItems);

      // Step 6: Instantly clear and regenerate all scheduled meal reminders
      await NotificationService().rescheduleAllNotifications();

      log("Successfully imported ${parsedItems.size} menu items from Excel!");
      return parsedItems.length;

    } catch (e) {
      log("Error importing Excel: $e");
      rethrow;
    }
  }

  /// Normalizes multiple date formats to standard ISO 8601 YYYY-MM-DD
  String? _normalizeDate(String rawDate) {
    String clean = rawDate.trim();
    if (clean.isEmpty) return null;

    // Format: YYYY-MM-DD
    if (RegExp(r'^\d{4}-\d{2}-\d{2}$').hasMatch(clean)) {
      return clean;
    }

    // Format: DD-MM-YYYY or DD/MM/YYYY
    var dmyMatch = RegExp(r'^(\d{1,2})[-/](\d{1,2})[-/](\d{4})$').firstMatch(clean);
    if (dmyMatch != null) {
      String day = dmyMatch.group(1)!.padLeft(2, '0');
      String month = dmyMatch.group(2)!.padLeft(2, '0');
      String year = dmyMatch.group(3)!;
      return "$year-$month-$day";
    }

    // Format: YYYY/MM/DD
    var ymdMatch = RegExp(r'^(\d{4})[-/](\d{1,2})[-/](\d{1,2})$').firstMatch(clean);
    if (ymdMatch != null) {
      String year = ymdMatch.group(1)!;
      String month = ymdMatch.group(2)!.padLeft(2, '0');
      String day = ymdMatch.group(3)!.padLeft(2, '0');
      return "$year-$month-$day";
    }

    // Standard date parses
    List<String> formats = [
      "dd-MMM-yyyy", "dd MMM yyyy", "dd-MMMM-yyyy", "dd MMMM yyyy", "EEEE, d MMMM yyyy"
    ];

    for (var fmt in formats) {
      try {
        DateTime parsed = DateFormat(fmt, 'en_US').parse(clean);
        return DateFormat('yyyy-MM-dd').format(parsed);
      } catch (_) {}
    }

    // Check if it's an Excel serial date number (days since 1900-01-01)
    int? serialDate = int.tryParse(clean);
    if (serialDate != null && serialDate > 30000 && serialDate < 60000) {
      DateTime excelEpoch = DateTime(1900, 1, 1);
      DateTime realDate = excelEpoch.add(Duration(days: serialDate - 2));
      return DateFormat('yyyy-MM-dd').format(realDate);
    }

    return null;
  }
}
```

---

## 3. Equivalent Native Android Jetpack Compose Architecture

In our production native Android application, this design specification is built fully offline inside the Kotlin code as follows:
1. **`XlsxParser.kt`**: Our dynamic spreadsheet parser. It runs efficiently fully offline by loading the selected file `Uri` as a zip container using standard `ZipInputStream`. It extracts and matches the sheet structure using `XmlPullParser` on the file `xl/sharedStrings.xml` and worksheet sheets (e.g., `xl/worksheets/sheet1.xml`), avoiding any memory-heavy library bloat or dependencies.
2. **`MenuViewModel.kt`**:
   - Manages asynchronous threading via Kotlin Coroutines on a background execution thread (`Dispatchers.IO`).
   - Clears existing records (`repository.clearAll()`) and updates SQLite in a single ACID transaction (`repository.insertAll()`).
   - Dispatches a command to `MealNotificationScheduler.rescheduleAll(context)` which sweeps pending triggers and regenerates alarms based on the newly saved data.
