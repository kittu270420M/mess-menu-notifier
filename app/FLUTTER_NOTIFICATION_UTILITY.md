# Liquid Glass - Flutter Notification Utility Reference (`flutter_local_notifications`)

This reference document defines the complete Flutter notification utility class to fulfill the scheduling of precise, offline-first daily meal reminders. It handles requesting system permissions automatically upon app launch (Android 13+ and iOS) and provides a highly-optimized, simple `scheduleMealNotification()` function to clear and regenerate scheduled alarms instantly after local database updates (e.g., Excel imports).

---

## 1. Notification Utility Implementation (`notification_utility.dart`)

```dart
import 'dart:developer';
import 'package:flutter_local_notifications/flutter_local_notifications.dart';
import 'package:timezone/data/latest_all.dart' as tz;
import 'package:timezone/timezone.dart' as tz;
import 'database_helper.dart'; // Import sqflite DatabaseHelper from FLUTTER_DATABASE_REFERENCE

class NotificationUtility {
  static final NotificationUtility _instance = NotificationUtility._internal();
  factory NotificationUtility() => _instance;
  NotificationUtility._internal();

  final FlutterLocalNotificationsPlugin _notificationsPlugin = FlutterLocalNotificationsPlugin();

  /// 1. Initialize and Trigger Permission Request Flow on App Launch
  /// This should be called from the main() entrypoint or inside the root Widget's initState().
  Future<void> initAndRequestPermissions() async {
    tz.initializeTimeZones();

    const AndroidInitializationSettings initializationSettingsAndroid =
        AndroidInitializationSettings('@mipmap/ic_launcher'); // App launcher icon

    const InitializationSettings initializationSettings = InitializationSettings(
      android: initializationSettingsAndroid,
    );

    await _notificationsPlugin.initialize(
      initializationSettings,
      onDidReceiveNotificationResponse: (NotificationResponse response) {
        log("User clicked notification: ${response.payload}");
      },
    );

    // Create high-importance Notification Channel for Android 8.0+ (Oreo)
    const AndroidNotificationChannel channel = AndroidNotificationChannel(
      'meal_reminders_channel',
      'Meal Reminders',
      description: 'Provides notifications for scheduled meal menus',
      importance: Importance.max,
      playSound: true,
      enableVibration: true,
    );

    await _notificationsPlugin
        .resolvePlatformSpecificImplementation<AndroidFlutterLocalNotificationsPlugin>()
        ?.createNotificationChannel(channel);

    // Request permissions dynamically upon launch
    await requestPermissions();
  }

  /// Request Notification Permissions Dynamically (Android 13+ / API 33 & iOS)
  Future<bool> requestPermissions() async {
    log("Prompting notification permission dialog to user...");
    
    // Android 13+ (POST_NOTIFICATIONS) permission request
    final AndroidFlutterLocalNotificationsPlugin? androidImplementation =
        _notificationsPlugin.resolvePlatformSpecificImplementation<
            AndroidFlutterLocalNotificationsPlugin>();
    bool? androidGranted = await androidImplementation?.requestNotificationsPermission();

    // iOS system permission request
    final IOSFlutterLocalNotificationsPlugin? iosImplementation =
        _notificationsPlugin.resolvePlatformSpecificImplementation<
            IOSFlutterLocalNotificationsPlugin>();
    bool? iosGranted = await iosImplementation?.requestPermissions(
      alert: true,
      badge: true,
      sound: true,
    );

    bool granted = (androidGranted ?? false) || (iosGranted ?? false);
    log("Notification permission grant result: $granted");
    return granted;
  }

  /// 2. Simple 'scheduleMealNotification' function called after database updates
  /// Instantly clears all existing alerts and regenerates scheduling slots from the SQLite database.
  Future<void> scheduleMealNotification() async {
    log("Database updated! Clearing active alerts and regenerating notifications queue...");
    
    // Step A: CLEAR ALL PREVIOUSLY REGISTERED ALARMS
    await _notificationsPlugin.cancelAll();

    // Step B: FETCH UPDATED MENU DATA FROM THE LOCAL SQLite DATABASE
    final dbHelper = DatabaseHelper.instance;
    final todayStr = DateTime.now().toIso8601String().substring(0, 10); // YYYY-MM-DD
    
    // Retrieve up to 14 days of scheduled meals
    final List<Map<String, dynamic>> menuItems = await dbHelper.getUpcomingMenus(todayStr);
    
    // Fetch notification preferences & meal times
    final Map<String, dynamic> preferences = await dbHelper.getSettingsPreferences();
    final int offsetMinutes = preferences['reminder_offset'] ?? 15;

    int notificationId = 0;

    for (var item in menuItems) {
      final String date = item['date']; // YYYY-MM-DD
      
      final List<MealConfig> meals = [
        MealConfig('Breakfast', item['breakfast'], preferences['time_breakfast'] ?? '08:00', preferences['notify_breakfast'] ?? true),
        MealConfig('Lunch', item['lunch'], preferences['time_lunch'] ?? '13:00', preferences['notify_lunch'] ?? true),
        MealConfig('Snacks', item['snacks'], preferences['time_snacks'] ?? '17:00', preferences['notify_snacks'] ?? true),
        MealConfig('Dinner', item['dinner'], preferences['time_dinner'] ?? '20:00', preferences['notify_dinner'] ?? true),
      ];

      for (var meal in meals) {
        // Skip disabled slots, empty entries, or placeholder texts
        if (!meal.enabled || meal.menuText == null || meal.menuText!.isEmpty || meal.menuText == 'N/A') {
          continue;
        }

        final tz.TZDateTime? triggerTime = _computeTriggerTime(date, meal.timeStr, offsetMinutes);
        if (triggerTime != null && triggerTime.isAfter(tz.TZDateTime.now(tz.local))) {
          
          const AndroidNotificationDetails androidDetails = AndroidNotificationDetails(
            'meal_reminders_channel',
            'Meal Reminders',
            channelDescription: 'Provides notifications for scheduled meal menus',
            importance: Importance.max,
            priority: Priority.high,
            showWhen: true,
          );

          const NotificationDetails platformDetails = NotificationDetails(android: androidDetails);

          await _notificationsPlugin.zonedSchedule(
            notificationId++,
            "Time for ${meal.name}!",
            meal.menuText,
            triggerTime,
            platformDetails,
            androidScheduleMode: AndroidScheduleMode.exactAllowWhileIdle,
            uiLocalNotificationDateInterpretation: UILocalNotificationDateInterpretation.absoluteTime,
            payload: '${meal.name}|${meal.menuText}',
          );

          log("Scheduled ${meal.name} alert for $date at ${meal.timeStr} (ID: $notificationId)");
        }
      }
    }
    log("All ${notificationId} notifications successfully cleared and regenerated!");
  }

  /// Utility to calculate correct timezone-aware trigger time with offset applied
  tz.TZDateTime? _computeTriggerTime(String dateStr, String timeStr, int offsetMinutes) {
    try {
      final dateParts = dateStr.split('-');
      final timeParts = timeStr.split(':');
      
      final year = int.parse(dateParts[0]);
      final month = int.parse(dateParts[1]);
      final day = int.parse(dateParts[2]);
      
      final hour = int.parse(timeParts[0]);
      final minute = int.parse(timeParts[1]);

      return tz.TZDateTime(
        tz.local,
        year,
        month,
        day,
        hour,
        minute,
      ).subtract(Duration(minutes: offsetMinutes));
    } catch (e) {
      log("Error computing trigger time for date $dateStr at $timeStr: $e");
      return null;
    }
  }
}

class MealConfig {
  final String name;
  final String? menuText;
  final String timeStr;
  final bool enabled;

  MealConfig(this.name, this.menuText, this.timeStr, this.enabled);
}
```

---

## 2. Dynamic Execution Flow (Launch and Database Update)

### A. Dynamic Initializer on App Launch (`main.dart`)
```dart
void main() async {
  WidgetsFlutterBinding.ensureInitialized();

  // Instantiate and run dynamic initializer with permissions requests
  final notificationUtil = NotificationUtility();
  await notificationUtil.initAndRequestPermissions();

  runApp(const MyApp());
}
```

### B. Trigger on SQLite Database Update (Excel / Manual Override)
```dart
// To be called inside your Excel Parser / Manual Editing actions:
Future<void> handleDatabaseUpdate() async {
  // 1. Commit records to database (SQLite)
  await DatabaseHelper.instance.insertAllMenus(parsedMenus);

  // 2. Invoke the simple scheduleMealNotification function
  await NotificationUtility().scheduleMealNotification();
}
```

---

## 3. Equivalent Native Android Jetpack Compose Architecture

Our production native Android application is already configured to execute this logic fully offline:
1. **Dynamic Permission Launch Flow**: Handled inside **`MainActivity.kt`** via `permissionLauncher` and `LaunchedEffect`, displaying a beautiful permission modal on launch if permissions are not granted.
2. **`scheduleMealNotification` Equivalent**: Handled via `MealNotificationScheduler.rescheduleAll(context)` inside **`MenuViewModel.kt`** which clears active alarm slots (`cancelAll()`) and updates future notifications queue from SQLite records.
