# Liquid Glass - Flutter SQLite Database Reference (`sqflite`)

This reference document defines the complete Flutter `sqflite` implementation for the **offline-first local database layer**. This provides the exact equivalent of our native Android Room `DatabaseHelper`, managing both the `menus` (menu items) and `user_edits` tables with full transactional safety, thread-safe access, and Reactive Stream-like notification listeners.

---

## 1. Database Schema Specifications

The local SQLite database defines two main tables:
1. **`menus`**: Stores the static menu plan pulled or parsed from Excel sheets.
2. **`user_edits`**: Stores user-customized modifications over specific meal slots on specific dates.

### Table: `menus`
| Column Name | SQLite Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `date` | `TEXT` | `PRIMARY KEY` | Format: `YYYY-MM-DD` |
| `breakfast` | `TEXT` | | Breakfast menu description |
| `lunch` | `TEXT` | | Lunch menu description |
| `snacks` | `TEXT` | | Snacks menu description |
| `dinner` | `TEXT` | | Dinner menu description |

### Table: `user_edits`
| Column Name | SQLite Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | `INTEGER` | `PRIMARY KEY AUTOINCREMENT` | Auto-generated ID |
| `date` | `TEXT` | `NOT NULL` | Format: `YYYY-MM-DD` |
| `mealType` | `TEXT` | `NOT NULL` | One of: `Breakfast`, `Lunch`, `Snacks`, `Dinner` |
| `originalContent` | `TEXT` | `NOT NULL` | Original menu text prior to modification |
| `editedContent` | `TEXT` | `NOT NULL` | Customized menu text entered by the user |
| `timestamp` | `INTEGER` | `NOT NULL` | Milliseconds since Unix epoch |

---

## 2. Complete `DatabaseHelper.dart` Implementation

Here is the complete production-ready code for `database_helper.dart` using the `sqflite` and `path` packages. It includes single-instance thread-safe singleton initialization, database creation, migration paths, and full robust CRUD implementations.

```dart
import 'dart:async';
import 'dart:developer';
import 'package:path/path.dart';
import 'package:sqflite/sqflite.dart';

/// Models representing database entities
class MenuItem {
  final String date;
  final String breakfast;
  final String lunch;
  final String snacks;
  final String dinner;

  MenuItem({
    required this.date,
    required this.breakfast,
    required this.lunch,
    required this.snacks,
    required this.dinner,
  });

  Map<String, dynamic> toMap() {
    return {
      'date': date,
      'breakfast': breakfast,
      'lunch': lunch,
      'snacks': snacks,
      'dinner': dinner,
    };
  }

  factory MenuItem.fromMap(Map<String, dynamic> map) {
    return MenuItem(
      date: map['date'] ?? '',
      breakfast: map['breakfast'] ?? '',
      lunch: map['lunch'] ?? '',
      snacks: map['snacks'] ?? '',
      dinner: map['dinner'] ?? '',
    );
  }
}

class UserEdit {
  final int? id;
  final String date;
  final String mealType;
  final String originalContent;
  final String editedContent;
  final int timestamp;

  UserEdit({
    this.id,
    required this.date,
    required this.mealType,
    required this.originalContent,
    required this.editedContent,
    required this.timestamp,
  });

  Map<String, dynamic> toMap() {
    return {
      'id': id,
      'date': date,
      'mealType': mealType,
      'originalContent': originalContent,
      'editedContent': editedContent,
      'timestamp': timestamp,
    };
  }

  factory UserEdit.fromMap(Map<String, dynamic> map) {
    return UserEdit(
      id: map['id'],
      date: map['date'] ?? '',
      mealType: map['mealType'] ?? '',
      originalContent: map['originalContent'] ?? '',
      editedContent: map['editedContent'] ?? '',
      timestamp: map['timestamp'] ?? DateTime.now().millisecondsSinceEpoch,
    );
  }
}

/// A DatabaseHelper class providing offline SQLite persistence layer
class DatabaseHelper {
  static const _databaseName = "mess_menu_database.db";
  static const _databaseVersion = 2;

  // Singleton instance
  static final DatabaseHelper instance = DatabaseHelper._internal();
  factory DatabaseHelper() => instance;
  DatabaseHelper._internal();

  static Database? _database;

  // Streams to notify UI controllers of changes (Reactive UI alignment)
  final _menuUpdateController = StreamController<void>.broadcast();
  Stream<void> get onMenuUpdated => _menuUpdateController.stream;

  final _userEditsUpdateController = StreamController<void>.broadcast();
  Stream<void> get onUserEditsUpdated => _userEditsUpdateController.stream;

  Future<Database> get database async {
    if (_database != null) return _database!;
    _database = await _initDatabase();
    return _database!;
  }

  Future<Database> _initDatabase() async {
    final dbPath = await getDatabasesPath();
    final path = join(dbPath, _databaseName);

    return await openDatabase(
      path,
      version: _databaseVersion,
      onCreate: _onCreate,
      onUpgrade: _onUpgrade,
    );
  }

  /// Create fresh tables on initial launch
  Future<void> _onCreate(Database db, int version) async {
    log("Creating SQLite tables for offline state persistence...");
    
    // Create 'menus' table (representing original menu items)
    await db.execute('''
      CREATE TABLE menus (
        date TEXT PRIMARY KEY,
        breakfast TEXT,
        lunch TEXT,
        snacks TEXT,
        dinner TEXT
      )
    ''');

    // Create 'user_edits' table (representing user customized meal overrides)
    await db.execute('''
      CREATE TABLE user_edits (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        date TEXT NOT NULL,
        mealType TEXT NOT NULL,
        originalContent TEXT NOT NULL,
        editedContent TEXT NOT NULL,
        timestamp INTEGER NOT NULL
      )
    ''');
  }

  /// Handles clean dynamic migrations
  Future<void> _onUpgrade(Database db, int oldVersion, int newVersion) async {
    log("Upgrading database from version $oldVersion to $newVersion");
    if (oldVersion < 2) {
      // Re-create user_edits table if missing or do a destructive migration
      await db.execute('DROP TABLE IF EXISTS user_edits');
      await db.execute('''
        CREATE TABLE user_edits (
          id INTEGER PRIMARY KEY AUTOINCREMENT,
          date TEXT NOT NULL,
          mealType TEXT NOT NULL,
          originalContent TEXT NOT NULL,
          editedContent TEXT NOT NULL,
          timestamp INTEGER NOT NULL
        )
      ''');
    }
  }

  // ==========================================================
  // MENUS TABLE CRUD METHODS (Offline Excel Menu Plan Cache)
  // ==========================================================

  /// CREATE/UPDATE: Bulk insert newly parsed menu plans (from Excel/CSV import)
  Future<void> insertAllMenus(List<MenuItem> items) async {
    final db = await database;
    await db.transaction((txn) async {
      for (var item in items) {
        await txn.insert(
          'menus',
          item.toMap(),
          conflictAlgorithm: ConflictAlgorithm.replace,
        );
      }
    });
    _menuUpdateController.add(null); // Emit update signal
  }

  /// CREATE/UPDATE: Insert or update a single menu item
  Future<void> insertMenu(MenuItem item) async {
    final db = await database;
    await db.insert(
      'menus',
      item.toMap(),
      conflictAlgorithm: ConflictAlgorithm.replace,
    );
    _menuUpdateController.add(null);
  }

  /// READ: Retrieve all available menu entries
  Future<List<MenuItem>> getAllMenus() async {
    final db = await database;
    final List<Map<String, dynamic>> maps = await db.query('menus', orderBy: 'date ASC');
    return List.generate(maps.length, (i) => MenuItem.fromMap(maps[i]));
  }

  /// READ: Retrieve future menu dates (for notifications scheduling)
  Future<List<Map<String, dynamic>>> getUpcomingMenus(String startDate) async {
    final db = await database;
    return await db.query(
      'menus',
      where: 'date >= ?',
      whereArgs: [startDate],
      orderBy: 'date ASC',
    );
  }

  /// READ: Retrieve a single menu card by its primary key date
  Future<MenuItem?> getMenuByDate(String date) async {
    final db = await database;
    final List<Map<String, dynamic>> maps = await db.query(
      'menus',
      where: 'date = ?',
      whereArgs: [date],
      limit: 1,
    );
    if (maps.isNotEmpty) {
      return MenuItem.fromMap(maps.first);
    }
    return null;
  }

  /// READ: Search menus containing specific dishes
  Future<List<MenuItem>> searchMenus(String query) async {
    final db = await database;
    final List<Map<String, dynamic>> maps = await db.query(
      'menus',
      where: 'breakfast LIKE ? OR lunch LIKE ? OR snacks LIKE ? OR dinner LIKE ?',
      whereArgs: ['%$query%', '%$query%', '%$query%', '%$query%'],
    );
    return List.generate(maps.length, (i) => MenuItem.fromMap(maps[i]));
  }

  /// READ: Total menu record count
  Future<int> getMenuCount() async {
    final db = await database;
    final count = Sqflite.firstIntValue(
      await db.rawQuery('SELECT COUNT(*) FROM menus'),
    );
    return count ?? 0;
  }

  /// DELETE: Wipes the entire menus table
  Future<void> deleteAllMenus() async {
    final db = await database;
    await db.delete('menus');
    _menuUpdateController.add(null);
  }


  // ==========================================================
  // USER_EDITS TABLE CRUD METHODS (Offline User Customizations)
  // ==========================================================

  /// CREATE: Save a new user custom modification
  Future<int> insertUserEdit(UserEdit edit) async {
    final db = await database;
    final id = await db.insert(
      'user_edits',
      edit.toMap(),
      conflictAlgorithm: ConflictAlgorithm.replace,
    );
    _userEditsUpdateController.add(null);
    return id;
  }

  /// READ: Get all user modifications ordered by newest first
  Future<List<UserEdit>> getAllUserEdits() async {
    final db = await database;
    final List<Map<String, dynamic>> maps = await db.query(
      'user_edits',
      orderBy: 'timestamp DESC',
    );
    return List.generate(maps.length, (i) => UserEdit.fromMap(maps[i]));
  }

  /// READ: Get custom overrides on a specific date
  Future<List<UserEdit>> getUserEditsByDate(String date) async {
    final db = await database;
    final List<Map<String, dynamic>> maps = await db.query(
      'user_edits',
      where: 'date = ?',
      whereArgs: [date],
    );
    return List.generate(maps.length, (i) => UserEdit.fromMap(maps[i]));
  }

  /// READ: Fetch specific custom override for a meal slot
  Future<UserEdit?> getUserEdit(String date, String mealType) async {
    final db = await database;
    final List<Map<String, dynamic>> maps = await db.query(
      'user_edits',
      where: 'date = ? AND mealType = ?',
      whereArgs: [date, mealType],
      limit: 1,
    );
    if (maps.isNotEmpty) {
      return UserEdit.fromMap(maps.first);
    }
    return null;
  }

  /// UPDATE: Update an existing customization entry
  Future<int> updateUserEdit(UserEdit edit) async {
    final db = await database;
    final count = await db.update(
      'user_edits',
      edit.toMap(),
      where: 'id = ?',
      whereArgs: [edit.id],
    );
    _userEditsUpdateController.add(null);
    return count;
  }

  /// DELETE: Remove a customization entry
  Future<int> deleteUserEdit(UserEdit edit) async {
    final db = await database;
    final count = await db.delete(
      'user_edits',
      where: 'id = ?',
      whereArgs: [edit.id],
    );
    _userEditsUpdateController.add(null);
    return count;
  }

  /// DELETE: Delete a customization entry by ID
  Future<int> deleteUserEditById(int id) async {
    final db = await database;
    final count = await db.delete(
      'user_edits',
      where: 'id = ?',
      whereArgs: [id],
    );
    _userEditsUpdateController.add(null);
    return count;
  }

  /// DELETE: Clear all custom user modifications
  Future<void> deleteAllUserEdits() async {
    final db = await database;
    await db.delete('user_edits');
    _userEditsUpdateController.add(null);
  }

  // ==========================================================
  // SHARED PREFERENCES SIMULATION (Mock/Settings fallback Helper)
  // ==========================================================
  
  /// Helper to return fallback preferences in case SharedPreferences is empty
  Future<Map<String, dynamic>> getSettingsPreferences() async {
    return {
      'reminder_offset': 15,          // 15 minutes alert lead
      'time_breakfast': '08:00',
      'time_lunch': '13:00',
      'time_snacks': '17:00',
      'time_dinner': '20:00',
      'notify_breakfast': true,
      'notify_lunch': true,
      'notify_snacks': true,
      'notify_dinner': true,
    };
  }

  /// Close DB when app exits
  Future<void> dispose() async {
    _menuUpdateController.close();
    _userEditsUpdateController.close();
    final db = _database;
    if (db != null) {
      await db.close();
    }
  }
}
```

---

## 3. Equivalent Native Android Jetpack Compose Architecture

Our production native Android Jetpack Compose application corresponds to this structure using Android's modern standard framework tools:
1. **`AppDatabase.kt`**: Extends Android's `RoomDatabase`, registers `@Database(entities = [MenuItem::class, UserEdit::class], version = 2)` and activates thread-safe SQLite operations.
2. **`DatabaseHelper.kt`**: Provides the exact wrapper APIs, implementing a thread-safe singleton pattern using standard Kotlin `synchronized(this)` locks and exposing local reactive streams via coroutines `Flow<List<MenuItem>>` and `Flow<List<UserEdit>>`.
3. **`UserEditDao.kt` / `MenuItemDao.kt`**: Native Room interface definitions implementing optimized queries like `@Query("SELECT * FROM user_edits WHERE date = :date AND mealType = :mealType LIMIT 1")`.
