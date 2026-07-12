# Liquid Glass - Flutter Calendar Screen Reference (`table_calendar`)

This reference document details the implementation of an interactive Calendar Screen using the `table_calendar` package, customized with the **Liquid Glass** design language. It integrates with our local `sqflite` offline SQLite database to display customized breakfast, lunch, snacks, and dinner menus when any date is selected.

---

## 1. Flutter Dependencies Configuration

Add the `table_calendar` and `table_calendar` support dependencies to your `pubspec.yaml`:

```yaml
dependencies:
  flutter:
    sdk: flutter
  table_calendar: ^3.1.0      # High-performance customizable calendar library
  intl: ^0.19.0               # Required for locale formatting
  sqflite: ^2.3.0             # Local SQLite database
  path: ^1.8.3                # Path construction utilities
```

---

## 2. Calendar Screen Implementation (`calendar_screen.dart`)

This production-ready Composable/Widget provides:
- A customized **table_calendar** styled with the Liquid Glass color palette (`#F7F8FA` background, translucent card styles, custom fonts, and high-fidelity indicators).
- Live query retrieval to display selected meals (Breakfast, Lunch, Snacks, Dinner) in responsive glassmorphic cards.
- Custom indicators marking dates that have saved menu configurations.
- Direct inline user modifications of menus with immediate local persistence.

```dart
import 'dart:developer';
import 'package:flutter/material.dart';
import 'package:intl/intl.dart';
import 'package:table_calendar/table_calendar.dart';
import 'database_helper.dart';       // SQLite database manager
import 'notification_service.dart'; // Notification rescheduling manager

class CalendarScreen extends StatefulWidget {
  const CalendarScreen({Key? key}) : super(key: key);

  @override
  _CalendarScreenState createState() => _CalendarScreenState();
}

class _CalendarScreenState extends State<CalendarScreen> {
  CalendarFormat _calendarFormat = CalendarFormat.week; // Compact week view default
  DateTime _focusedDay = DateTime.now();
  DateTime? _selectedDay;
  
  MenuItem? _selectedDayMenu;
  Map<String, MenuItem> _allCachedMenus = {}; // Memory cache for fast calendar marker lookups

  @override
  void initState() {
    super.initState();
    _selectedDay = _focusedDay;
    _loadAllMenus();
    _loadMenuForSelectedDay();
  }

  /// Pulls all local menus from sqflite to display event dots/indicators on the calendar
  Future<void> _loadAllMenus() async {
    try {
      final menus = await DatabaseHelper.instance.getAllMenus();
      final Map<String, MenuItem> cache = {};
      for (var m in menus) {
        cache[m.date] = m;
      }
      setState(() {
        _allCachedMenus = cache;
      });
    } catch (e) {
      log("Error loading all menus for calendar markers: $e");
    }
  }

  /// Loads the specific breakfast, lunch, snacks, and dinner data for selected date
  Future<void> _loadMenuForSelectedDay() async {
    if (_selectedDay == null) return;
    String formattedDate = DateFormat('yyyy-MM-dd').format(_selectedDay!);
    
    try {
      final menu = await DatabaseHelper.instance.getMenuByDate(formattedDate);
      setState(() {
        _selectedDayMenu = menu;
      });
    } catch (e) {
      log("Error loading selected date menu: $e");
    }
  }

  /// Clear-and-regenerate helper for immediate calendar syncs
  Future<void> _updateMenu(MenuItem updated) async {
    await DatabaseHelper.instance.insertMenu(updated);
    await NotificationService().rescheduleAllNotifications(); // Regenerate alerts automatically
    _loadAllMenus();
    _loadMenuForSelectedDay();
  }

  @override
  Widget build(BuildContext context) {
    // Liquid Glass Color Palette definitions
    const Color glassWhite = Color(0x1EFFFFFF);
    const Color glassBorderWhite = Color(0x2EFFFFFF);
    const Color textDark = Color(0xFF1F2937);
    const Color accentGreen = Color(0xFF22C55E);

    return Scaffold(
      backgroundColor: const Color(0xFFF7F8FA), // #F7F8FA Scaffold Background
      appBar: AppBar(
        title: const Text(
          "Menu Calendar",
          style: TextStyle(color: textDark, fontWeight: FontWeight.bold, fontSize: 24),
        ),
        backgroundColor: Colors.transparent,
        elevation: 0,
        centerTitle: false,
      ),
      body: SafeArea(
        child: SingleChildScrollView(
          padding: const EdgeInsets.symmetric(horizontal: 20.0, vertical: 8.0),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              
              // 1. LIQUID GLASS CALENDAR CONTAINER
              ClipRRect(
                borderRadius: BorderRadius.circular(24.0),
                child: Container(
                  decoration: BoxDecoration(
                    color: Colors.white.withOpacity(0.85), // Ambient high contrast
                    borderRadius: BorderRadius.circular(24.0),
                    border: Border.all(color: glassBorderWhite, width: 1),
                    boxShadow: [
                      BoxShadow(
                        color: Colors.black.withOpacity(0.03),
                        blurRadius: 15,
                        offset: const Offset(0, 5),
                      )
                    ],
                  ),
                  child: TableCalendar(
                    firstDay: DateTime.now().subtract(const Duration(days: 365)),
                    lastDay: DateTime.now().add(const Duration(days: 365)),
                    focusedDay: _focusedDay,
                    calendarFormat: _calendarFormat,
                    selectedDayPredicate: (day) => isSameDay(_selectedDay, day),
                    onDaySelected: (selectedDay, focusedDay) {
                      setState(() {
                        _selectedDay = selectedDay;
                        _focusedDay = focusedDay;
                      });
                      _loadMenuForSelectedDay();
                    },
                    onFormatChanged: (format) {
                      setState(() {
                        _calendarFormat = format;
                      });
                    },
                    
                    // Display Dot/Event Indicators for Days with Saved Menus
                    eventLoader: (day) {
                      String dateStr = DateFormat('yyyy-MM-dd').format(day);
                      if (_allCachedMenus.containsKey(dateStr)) {
                        return [_allCachedMenus[dateStr]!];
                      }
                      return [];
                    },

                    // Calendar Decorative Styles (Liquid Glass Aesthetic)
                    calendarStyle: CalendarStyle(
                      todayDecoration: const BoxDecoration(
                        color: Color(0xFFE2E8F0),
                        shape: BoxShape.circle,
                      ),
                      selectedDecoration: const BoxDecoration(
                        color: accentGreen, // Emerald Brand Identity
                        shape: BoxShape.circle,
                      ),
                      todayTextStyle: const TextStyle(color: textDark, fontWeight: FontWeight.w640),
                      selectedTextStyle: const TextStyle(color: Colors.white, fontWeight: FontWeight.bold),
                      markerDecoration: const BoxDecoration(
                        color: accentGreen,
                        shape: BoxShape.circle,
                      ),
                      markersMaxCount: 1,
                      outsideDaysVisible: false,
                    ),
                    headerStyle: const HeaderStyle(
                      formatButtonVisible: true,
                      titleCentered: true,
                      formatButtonDecoration: BoxDecoration(
                        color: glassWhite,
                        borderRadius: BorderRadius.all(Radius.circular(12.0)),
                      ),
                      titleTextStyle: TextStyle(
                        color: textDark,
                        fontWeight: FontWeight.bold,
                        fontSize: 16,
                      ),
                    ),
                  ),
                ),
              ),
              
              const SizedBox(height: 24),

              // 2. DAILY MENU HEADER
              Row(
                mainAxisAlignment: MainAxisAlignment.spaceBetween,
                children: [
                  Text(
                    _selectedDay == null
                        ? "Selected Day"
                        : DateFormat('EEEE, d MMMM').format(_selectedDay!),
                    style: const TextStyle(
                      fontSize: 18,
                      fontWeight: FontWeight.bold,
                      color: textDark,
                    ),
                  ),
                  if (_selectedDayMenu != null)
                    IconButton(
                      icon: const Icon(Icons.edit, color: accentGreen),
                      onPressed: () => _showEditMenuDialog(context),
                    ),
                ],
              ),
              
              const SizedBox(height: 12),

              // 3. MEALS LIST CARDS
              if (_selectedDayMenu == null)
                _buildEmptyState()
              else
                Column(
                  children: [
                    _buildMealCard(
                      mealName: "Breakfast",
                      menuText: _selectedDayMenu!.breakfast,
                      icon: Icons.breakfast_dining,
                      iconColor: const Color(0xFFF59E0B), // Amber
                    ),
                    const SizedBox(height: 12),
                    _buildMealCard(
                      mealName: "Lunch",
                      menuText: _selectedDayMenu!.lunch,
                      icon: Icons.lunch_dining,
                      iconColor: const Color(0xFFEF4444), // Coral Red
                    ),
                    const SizedBox(height: 12),
                    if (_selectedDayMenu!.snacks.isNotEmpty && _selectedDayMenu!.snacks != "N/A") ...[
                      _buildMealCard(
                        mealName: "Snacks",
                        menuText: _selectedDayMenu!.snacks,
                        icon: Icons.local_pizza,
                        iconColor: const Color(0xFF3B82F6), // Blue
                      ),
                      const SizedBox(height: 12),
                    ],
                    _buildMealCard(
                      mealName: "Dinner",
                      menuText: _selectedDayMenu!.dinner,
                      icon: Icons.dinner_dining,
                      iconColor: const Color(0xFF8B5CF6), // Purple
                    ),
                  ],
                ),
            ],
          ),
        ),
      ),
    );
  }

  /// Displays when there are no parsed schedules for the selected date
  Widget _buildEmptyState() {
    return Card(
      elevation: 0,
      color: Colors.white,
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(20.0)),
      child: Padding(
        padding: const EdgeInsets.symmetric(vertical: 40.0, horizontal: 20.0),
        child: Column(
          children: [
            const Icon(Icons.restaurant_menu, size: 48, color: Colors.grey),
            const SizedBox(height: 16),
            const Text(
              "No Menu Scheduled",
              style: TextStyle(fontWeight: FontWeight.bold, color: Colors.grey),
            ),
            const SizedBox(height: 8),
            const Text(
              "Import an Excel spreadsheet or add custom meals for this date.",
              textAlign: TextAlign.center,
              style: TextStyle(fontSize: 12, color: Colors.grey),
            ),
            const SizedBox(height: 16),
            ElevatedButton(
              style: ElevatedButton.styleFrom(
                backgroundColor: const Color(0xFF22C55E),
                shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(12.0)),
              ),
              onPressed: () {
                // Instantly create a blank editable menu item
                String formattedDate = DateFormat('yyyy-MM-dd').format(_selectedDay!);
                _updateMenu(MenuItem(
                  date: formattedDate,
                  breakfast: "N/A",
                  lunch: "N/A",
                  snacks: "",
                  dinner: "N/A",
                ));
              },
              child: const Text("Initialize Menu Card"),
            )
          ],
        ),
      ),
    );
  }

  /// Generates visual cards for the meals matching Liquid Glass specs
  Widget _buildMealCard({
    required String mealName,
    required String menuText,
    required IconData icon,
    required Color iconColor,
  }) {
    return Container(
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(20.0),
        border: Border.all(color: Colors.black.withOpacity(0.05), width: 1),
      ),
      padding: const EdgeInsets.all(16.0),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Container(
            padding: const EdgeInsets.all(12),
            decoration: BoxDecoration(
              color: iconColor.withOpacity(0.12),
              shape: BoxShape.circle,
            ),
            child: Icon(icon, color: iconColor, size: 24),
          ),
          const SizedBox(width: 16),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  mealName,
                  style: const TextStyle(
                    fontSize: 14,
                    fontWeight: FontWeight.bold,
                    color: Colors.grey,
                  ),
                ),
                const SizedBox(height: 4),
                Text(
                  menuText.isEmpty ? "N/A" : menuText,
                  style: const TextStyle(
                    fontSize: 16,
                    fontWeight: FontWeight.w600,
                    color: Color(0xFF1F2937),
                  ),
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }

  /// Full popup editor matching the native Compose dialog modal
  void _showEditMenuDialog(BuildContext context) {
    if (_selectedDayMenu == null) return;

    final breakfastController = TextEditingController(text: _selectedDayMenu!.breakfast);
    final lunchController = TextEditingController(text: _selectedDayMenu!.lunch);
    final snacksController = TextEditingController(text: _selectedDayMenu!.snacks);
    final dinnerController = TextEditingController(text: _selectedDayMenu!.dinner);

    showDialog(
      context: context,
      builder: (context) {
        return AlertDialog(
          shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(24.0)),
          title: Text("Edit Menu - ${DateFormat('d MMM').format(_selectedDay!)}"),
          content: SingleChildScrollView(
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                TextField(
                  controller: breakfastController,
                  decoration: const InputDecoration(labelText: "Breakfast"),
                ),
                const SizedBox(height: 8),
                TextField(
                  controller: lunchController,
                  decoration: const InputDecoration(labelText: "Lunch"),
                ),
                const SizedBox(height: 8),
                TextField(
                  controller: snacksController,
                  decoration: const InputDecoration(labelText: "Snacks"),
                ),
                const SizedBox(height: 8),
                TextField(
                  controller: dinnerController,
                  decoration: const InputDecoration(labelText: "Dinner"),
                ),
              ],
            ),
          ),
          actions: [
            TextButton(
              onPressed: () => Navigator.pop(context),
              child: const Text("Cancel"),
            ),
            ElevatedButton(
              style: ElevatedButton.styleFrom(backgroundColor: const Color(0xFF22C55E)),
              onPressed: () {
                final updated = MenuItem(
                  date: _selectedDayMenu!.date,
                  breakfast: breakfastController.text,
                  lunch: lunchController.text,
                  snacks: snacksController.text,
                  dinner: dinnerController.text,
                );
                _updateMenu(updated);
                Navigator.pop(context);
              },
              child: const Text("Save Menu"),
            ),
          ],
        );
      },
    );
  }
}
```

---

## 3. Equivalent Native Android Jetpack Compose Screen

Our production-ready Android Kotlin application replicates this user experience fully offline:
1. **`CalendarScreen.kt`**:
   - Renders a responsive horizontal day/week selector (`LazyRow` items of date models) and provides a full visual detail card pane.
   - Leverages `AnimatedVisibility` for elegant fade-in/fade-out state transitions when no menu plans exist.
   - Displays breakfast, lunch, snacks, and dinner using **`GlassmorphicCard`** containing custom indicators, color labels, and icon pairings.
   - Provides an elegant editing modal triggering `viewModel.updateMenuItem(context, updated)` which securely commits overrides directly to SQLite.
