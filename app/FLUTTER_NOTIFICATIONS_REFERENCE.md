# Flutter Notification & Background Scheduling Reference

This reference documentation details the implementation of a background service utilizing the `flutter_local_notifications` package to schedule precise meal reminders daily by querying a local `sqflite` SQLite database. It also details the crucial clear-and-regenerate strategy to handle real-time database updates (e.g., from Excel sheets).

---

## 1. Flutter Dependencies Configuration

Add the following to your `pubspec.yaml` to support local notifications, background workers, and timezone handling (essential for exact alarms):

```yaml
dependencies:
  flutter:
    sdk: flutter
  sqflite: ^2.3.0
  path: ^1.8.3
  flutter_local_notifications: ^16.1.0
  workmanager: ^0.5.2         # For periodic background sync / daily updates
  timezone: ^0.9.2            # For timezone-aware scheduling
```

---

## 2. Notification Service Implementation (`notification_service.dart`)

This helper service initializes the `flutter_local_notifications` plugin, configures native Android settings (high priority, custom sound, channels), and implements the `rescheduleAllNotifications` method.

```dart
import 'dart:developer';
import 'package:flutter_local_notifications/flutter_local_notifications.dart';
import 'package:timezone/data/latest_all.dart' as tz;
import 'package:timezone/timezone.dart' as tz;
import 'database_helper.dart'; // Import previous sqflite DatabaseHelper

class NotificationService {
  static final NotificationService _instance = NotificationService._internal();
  factory NotificationService() => _instance;
  NotificationService._internal();

  final FlutterLocalNotificationsPlugin _notificationsPlugin = FlutterLocalNotificationsPlugin();

  /// Initialize local notifications and timezone database
  Future<void> init() async {
    tz.initializeTimeZones();

    const AndroidInitializationSettings initializationSettingsAndroid =
        AndroidInitializationSettings('@mipmap/ic_launcher'); // App launcher icon

    const InitializationSettings initializationSettings = InitializationSettings(
      android: initializationSettingsAndroid,
    );

    await _notificationsPlugin.initialize(
      initializationSettings,
      onDidReceiveNotificationResponse: (NotificationResponse response) {
        log("Notification clicked: ${response.payload}");
      },
    );

    // Create Notification Channel for Android 8.0+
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
  }

  /// Cancels all existing notifications and schedules future ones based on 
  /// active configurations pulled directly from the local sqflite SQLite database.
  Future<void> rescheduleAllNotifications() async {
    log("Rescheduling meal notifications: Clearing existing alarms first...");
    
    // Step 1: CLEAR ALL EXISTING NOTIFICATIONS
    await _notificationsPlugin.cancelAll();

    // Step 2: FETCH NEW MENU DATA FROM THE SQFLITE DATABASE
    final dbHelper = DatabaseHelper.instance;
    final todayStr = DateTime.now().toIso8601String().substring(0, 10); // YYYY-MM-DD
    
    // Retrieve upcoming meals (from today onwards, e.g., limit to next 14 days)
    final List<Map<String, dynamic>> menuItems = await dbHelper.getUpcomingMenus(todayStr);
    
    // Retrieve notification preferences & meal times from Shared Preferences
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

          log("Scheduled ${meal.name} notification for $date at ${meal.timeStr} (ID: $notificationId)");
        }
      }
    }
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

      final localTime = tz.TZDateTime(
        tz.local,
        year,
        month,
        day,
        hour,
        minute,
      ).subtract(Duration(minutes: offsetMinutes));

      return localTime;
    } catch (e) {
      log("Error computing notification trigger time: $e");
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

## 3. Background Service Configuration (`workmanager` Integration)

To ensure the database is queried **daily** and notifications are freshly pre-scheduled even if the user hasn't opened the app, configure a periodic background worker task.

Add this setup in your Flutter entry point (`main.dart`):

```dart
import 'package:flutter/material.dart';
import 'package:workmanager/workmanager.dart';
import 'notification_service.dart';

const String dailyRescheduleTask = "com.liquidglass.mealapp.daily_reschedule";

@pragma('vm:entry-point') // Mandatory annotation for background execution
void callbackDispatcher() {
  Workmanager().executeTask((taskName, inputData) async {
    log("Background Service Triggered: $taskName");
    if (taskName == dailyRescheduleTask) {
      try {
        final notificationService = NotificationService();
        await notificationService.init();
        await notificationService.rescheduleAllNotifications();
        return true;
      } catch (e) {
        log("Background Task Error: $e");
        return false;
      }
    }
    return true;
  });
}

void main() async {
  WidgetsFlutterBinding.ensureInitialized();

  // Initialize Local Notifications Service
  final notificationService = NotificationService();
  await notificationService.init();

  // Initialize and Register the Daily Background Service
  await Workmanager().initialize(
    callbackDispatcher,
    isInDebugMode: false, // Set to true to debug background tasks in emulator
  );

  // Register standard 24-hour periodic task to execute daily
  await Workmanager().registerPeriodicTask(
    "1", // Unique task identifier
    dailyRescheduleTask,
    frequency: const Duration(hours: 24),
    existingWorkPolicy: ExistingWorkPolicy.keep,
    constraints: Constraints(
      networkType: NetworkType.not_required,
      requiresBatteryNotLow: true,
    ),
  );

  runApp(const MyApp());
}
```

---

## 4. Immediate Wiping and Regeneration on Excel Import/Updates

Whenever a new spreadsheet parsing succeeds or settings change, invoke the immediate wiping and rescheduling to synchronize notification queues:

```dart
// Inside your Excel / CSV Parsing UI or Database Import function:
Future<void> handleExcelImportSuccess(List<Map<String, dynamic>> newMenus) async {
  // Step 1: Write all new menus to sqflite (this updates the local offline SQLite database)
  await DatabaseHelper.instance.insertAllMenus(newMenus);

  // Step 2: Clear and regenerate ALL notification schedules instantly
  await NotificationService().rescheduleAllNotifications();

  log("Excel sheet parsed and imported! All notifications successfully cleared and regenerated offline.");
}
```

---

## 5. Equivalent Jetpack Compose & Native Android Architecture

Our native Android Kotlin codebase implements this exact design spec using native frameworks:
1. **`DatabaseHelper.kt` / `Room` (Offline-first SQLite Database)**: Stores parsed menu plans and customized user edits fully locally.
2. **`MealNotificationScheduler.kt`**:
   - `rescheduleAll(context)` wipes out previous alarms using `cancelAll(context)` by sweeping pending broadcast requests.
   - Queries the local database using the SQLite standard (`Room` `allMenuItems`) to pull live menu data.
   - Schedulers register exact, wakeup alarms (`AlarmManager.RTC_WAKEUP`) configured with exact user times minus the custom offset.
3. **Automatic Regeneration**:
   - Triggered instantly inside `MenuViewModel.kt` during `importExcelMenu` or any custom edits via `updateMenuItem(context, updated)`.
