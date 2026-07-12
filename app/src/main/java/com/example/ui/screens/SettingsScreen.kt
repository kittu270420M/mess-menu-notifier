package com.example.ui.screens

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.QueryBuilder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.components.GlassmorphicCard
import com.example.ui.theme.AlmostBlack
import com.example.ui.viewmodel.MenuViewModel
import com.example.util.SampleExcelGenerator

@Composable
fun SettingsScreen(
    viewModel: MenuViewModel,
    onUploadClick: () -> Unit,
    onThemeChanged: () -> Unit, // Callback to trigger theme refresh in Activity
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val menuItems by viewModel.allMenuItems.collectAsState()

    var feedbackMsg by remember { mutableStateOf("") }

    // Database backup launchers
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream"),
        onResult = { uri ->
            if (uri != null) {
                viewModel.exportDatabase(
                    context = context,
                    uri = uri,
                    onSuccess = { feedbackMsg = "Database exported successfully!" },
                    onError = { err -> feedbackMsg = "Export failed: $err" }
                )
            }
        }
    )

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) {
                viewModel.importDatabase(
                    context = context,
                    uri = uri,
                    onSuccess = { feedbackMsg = "Database restored successfully! Reminders refreshed." },
                    onError = { err -> feedbackMsg = "Restore failed: $err" }
                )
            }
        }
    )

    // Shared Preferences states
    val sharedPrefs = remember { context.getSharedPreferences("mess_menu_prefs", Context.MODE_PRIVATE) }
    
    var bTime by remember { mutableStateOf(sharedPrefs.getString("time_breakfast", "08:00") ?: "08:00") }
    var lTime by remember { mutableStateOf(sharedPrefs.getString("time_lunch", "13:00") ?: "13:00") }
    var sTime by remember { mutableStateOf(sharedPrefs.getString("time_snacks", "17:00") ?: "17:00") }
    var dTime by remember { mutableStateOf(sharedPrefs.getString("time_dinner", "20:00") ?: "20:00") }

    var nBreakfast by remember { mutableStateOf(sharedPrefs.getBoolean("notify_breakfast", true)) }
    var nLunch by remember { mutableStateOf(sharedPrefs.getBoolean("notify_lunch", true)) }
    var nSnacks by remember { mutableStateOf(sharedPrefs.getBoolean("notify_snacks", true)) }
    var nDinner by remember { mutableStateOf(sharedPrefs.getBoolean("notify_dinner", true)) }

    var reminderOffset by remember { mutableStateOf(sharedPrefs.getInt("reminder_offset", 15)) }
    var appThemeMode by remember { mutableStateOf(sharedPrefs.getString("app_theme", "system") ?: "system") }
    var profileName by remember { mutableStateOf(sharedPrefs.getString("profile_name", "Rahul") ?: "Rahul") }

    var showTimeDialog by remember { mutableStateOf(false) }
    var showOffsetDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
            .testTag("settings_screen_content"),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // Screen Header
        Text(
            text = "Settings",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        // Section 0: User Profile
        SettingsSectionHeader(title = "USER PROFILE")

        GlassmorphicCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Profile Name",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                OutlinedTextField(
                    value = profileName,
                    onValueChange = {
                        profileName = it
                        sharedPrefs.edit().putString("profile_name", it).apply()
                    },
                    modifier = Modifier.fillMaxWidth().testTag("profile_name_input"),
                    placeholder = { Text("Rahul") },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.15f)
                    )
                )
            }
        }

        if (feedbackMsg.isNotEmpty()) {
            GlassmorphicCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = feedbackMsg,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { feedbackMsg = "" }) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = "Dismiss",
                            tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                        )
                    }
                }
            }
        }

        // Section 1: Meal Timings
        SettingsSectionHeader(title = "MEAL TIMINGS")

        GlassmorphicCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                TimingRow(title = "Breakfast Time", time = bTime, onClick = { showTimeDialog = true })
                TimingRow(title = "Lunch Time", time = lTime, onClick = { showTimeDialog = true })
                TimingRow(title = "Snacks Time", time = sTime, onClick = { showTimeDialog = true })
                TimingRow(title = "Dinner Time", time = dTime, onClick = { showTimeDialog = true })
            }
        }

        // Section 2: Notifications
        SettingsSectionHeader(title = "NOTIFICATION ALERTS")

        GlassmorphicCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                ToggleRow(
                    title = "Breakfast Reminders",
                    checked = nBreakfast,
                    onCheckedChange = {
                        nBreakfast = it
                        sharedPrefs.edit().putBoolean("notify_breakfast", it).apply()
                        viewModel.rescheduleNotifications(context)
                    }
                )
                ToggleRow(
                    title = "Lunch Reminders",
                    checked = nLunch,
                    onCheckedChange = {
                        nLunch = it
                        sharedPrefs.edit().putBoolean("notify_lunch", it).apply()
                        viewModel.rescheduleNotifications(context)
                    }
                )
                ToggleRow(
                    title = "Snacks Reminders",
                    checked = nSnacks,
                    onCheckedChange = {
                        nSnacks = it
                        sharedPrefs.edit().putBoolean("notify_snacks", it).apply()
                        viewModel.rescheduleNotifications(context)
                    }
                )
                ToggleRow(
                    title = "Dinner Reminders",
                    checked = nDinner,
                    onCheckedChange = {
                        nDinner = it
                        sharedPrefs.edit().putBoolean("notify_dinner", it).apply()
                        viewModel.rescheduleNotifications(context)
                    }
                )

                Divider(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.05f))

                // Reminder Offset Selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showOffsetDialog = true }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Reminder Advance Time",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Alert triggers before meal begins",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (reminderOffset == 0) "At serving time" else "$reminderOffset mins before",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Section 3: Interface Style
        SettingsSectionHeader(title = "APPEARANCE")

        GlassmorphicCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showThemeDialog = true }
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Brightness4,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = "App Theme Mode",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = appThemeMode.replaceFirstChar { it.uppercase() },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Section 4: Data Management
        SettingsSectionHeader(title = "DATA MANAGEMENT")

        GlassmorphicCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                ActionRow(
                    title = "Replace Menu",
                    desc = "Upload a new menu Excel spreadsheet",
                    icon = Icons.Default.CloudUpload,
                    colorAccent = MaterialTheme.colorScheme.primary,
                    onClick = onUploadClick
                )

                ActionRow(
                    title = "Download Sample Template",
                    desc = "Get a valid .xlsx template file",
                    icon = Icons.Default.Download,
                    colorAccent = MaterialTheme.colorScheme.primary,
                    onClick = {
                        try {
                            val savedPath = SampleExcelGenerator.generateSampleExcel(context)
                            feedbackMsg = "Saved Excel template successfully! Saved to: $savedPath"
                        } catch (e: Exception) {
                            feedbackMsg = "Failed to save template: ${e.message}"
                        }
                    }
                )

                ActionRow(
                    title = "Backup Database",
                    desc = "Export all menus, favorites & attendance to a local file",
                    icon = Icons.Default.Download,
                    colorAccent = MaterialTheme.colorScheme.primary,
                    onClick = {
                        try {
                            exportLauncher.launch("mess_menu_backup_${System.currentTimeMillis()}.db")
                        } catch (e: Exception) {
                            feedbackMsg = "Could not start backup: ${e.message}"
                        }
                    }
                )

                ActionRow(
                    title = "Restore Backup",
                    desc = "Restore menus, favorites & attendance from a backup file",
                    icon = Icons.Default.Refresh,
                    colorAccent = MaterialTheme.colorScheme.primary,
                    onClick = {
                        try {
                            importLauncher.launch(arrayOf("application/octet-stream", "*/*"))
                        } catch (e: Exception) {
                            feedbackMsg = "Could not start restore picker: ${e.message}"
                        }
                    }
                )

                ActionRow(
                    title = "Factory Reset App",
                    desc = "Wipe all database tables, preferences, and cancel alarms",
                    icon = Icons.Default.DeleteSweep,
                    colorAccent = Color.Red,
                    onClick = {
                        viewModel.resetApp(context) {
                            feedbackMsg = "App factory reset complete!"
                        }
                    }
                )

                if (menuItems.isNotEmpty()) {
                    ActionRow(
                        title = "Purge Local Menu",
                        desc = "Wipe out local menu and reminders",
                        icon = Icons.Default.DeleteSweep,
                        colorAccent = Color.Red,
                        onClick = {
                            viewModel.clearMenu(context)
                            feedbackMsg = "Successfully wiped out menu and notifications."
                        }
                    )
                }
            }
        }

        // Section 5: About
        SettingsSectionHeader(title = "ABOUT")

        GlassmorphicCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(4.dp)
            ) {
                Text(
                    text = "Mess Menu Notifier",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Version 1.0 (Liquid Glass Edition)\n100% offline-first privacy. No backend. No logins. Everything resides purely on your Android device.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                    lineHeight = 18.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }

    // Modal Timing Dialog
    if (showTimeDialog) {
        Dialog(onDismissRequest = { showTimeDialog = false }) {
            var bInput by remember { mutableStateOf(bTime) }
            var lInput by remember { mutableStateOf(lTime) }
            var sInput by remember { mutableStateOf(sTime) }
            var dInput by remember { mutableStateOf(dTime) }
            var validationError by remember { mutableStateOf("") }

            val isDark = MaterialTheme.colorScheme.background == AlmostBlack
            val dialogBg = if (isDark) Color(0xFF151B22) else Color(0xFFF7F8FA)

            Box(
                modifier = Modifier
                    .width(320.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(dialogBg)
                    .padding(24.dp)
                    .testTag("timing_dialog")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Edit Meal Timings",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    TimingInputField(label = "Breakfast Time (HH:MM)", value = bInput, onValueChange = { bInput = it })
                    TimingInputField(label = "Lunch Time (HH:MM)", value = lInput, onValueChange = { lInput = it })
                    TimingInputField(label = "Snacks Time (HH:MM)", value = sInput, onValueChange = { sInput = it })
                    TimingInputField(label = "Dinner Time (HH:MM)", value = dInput, onValueChange = { dInput = it })

                    if (validationError.isNotEmpty()) {
                        Text(
                            text = validationError,
                            color = Color.Red,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { showTimeDialog = false },
                            colors = ButtonDefaults.textButtonColors(),
                            modifier = Modifier.testTag("cancel_timings_button")
                        ) {
                            Text("Cancel")
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Button(
                            onClick = {
                                val regex = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")
                                if (bInput.matches(regex) && lInput.matches(regex) && sInput.matches(regex) && dInput.matches(regex)) {
                                    bTime = bInput
                                    lTime = lInput
                                    sTime = sInput
                                    dTime = dInput

                                    sharedPrefs.edit()
                                        .putString("time_breakfast", bInput)
                                        .putString("time_lunch", lInput)
                                        .putString("time_snacks", sInput)
                                        .putString("time_dinner", dInput)
                                        .apply()

                                    viewModel.rescheduleNotifications(context)
                                    showTimeDialog = false
                                    validationError = ""
                                } else {
                                    validationError = "Invalid Format: Ensure all values are in 24-hour format HH:MM."
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag("save_timings_button")
                        ) {
                            Text("Save", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    // Modal Offset Advance Dialog
    if (showOffsetDialog) {
        Dialog(onDismissRequest = { showOffsetDialog = false }) {
            val isDark = MaterialTheme.colorScheme.background == AlmostBlack
            val dialogBg = if (isDark) Color(0xFF151B22) else Color(0xFFF7F8FA)
            val offsets = listOf(0, 5, 10, 15, 30)

            Box(
                modifier = Modifier
                    .width(300.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(dialogBg)
                    .padding(24.dp)
                    .testTag("offset_dialog")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Reminder Advance",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Column {
                        for (off in offsets) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        reminderOffset = off
                                        sharedPrefs.edit().putInt("reminder_offset", off).apply()
                                        viewModel.rescheduleNotifications(context)
                                        showOffsetDialog = false
                                    }
                                    .padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = reminderOffset == off,
                                    onClick = {
                                        reminderOffset = off
                                        sharedPrefs.edit().putInt("reminder_offset", off).apply()
                                        viewModel.rescheduleNotifications(context)
                                        showOffsetDialog = false
                                    },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = if (off == 0) "At serving time" else "$off minutes before",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal Theme Choice Dialog
    if (showThemeDialog) {
        Dialog(onDismissRequest = { showThemeDialog = false }) {
            val isDark = MaterialTheme.colorScheme.background == AlmostBlack
            val dialogBg = if (isDark) Color(0xFF151B22) else Color(0xFFF7F8FA)
            val modes = listOf("system", "light", "dark")

            Box(
                modifier = Modifier
                    .width(300.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(dialogBg)
                    .padding(24.dp)
                    .testTag("theme_dialog")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "App Theme Mode",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Column {
                        for (mode in modes) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        appThemeMode = mode
                                        sharedPrefs.edit().putString("app_theme", mode).apply()
                                        onThemeChanged()
                                        showThemeDialog = false
                                    }
                                    .padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = appThemeMode == mode,
                                    onClick = {
                                        appThemeMode = mode
                                        sharedPrefs.edit().putString("app_theme", mode).apply()
                                        onThemeChanged()
                                        showThemeDialog = false
                                    },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = mode.replaceFirstChar { it.uppercase() },
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f),
        letterSpacing = 1.sp
    )
}

@Composable
private fun TimingRow(
    title: String,
    time: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.QueryBuilder,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Text(
            text = time,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Notifications,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}

@Composable
private fun ActionRow(
    title: String,
    desc: String,
    icon: ImageVector,
    colorAccent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(colorAccent.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colorAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = desc,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                )
            }
        }
    }
}

@Composable
private fun TimingInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 11.sp) },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.15f),
            cursorColor = MaterialTheme.colorScheme.primary
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    )
}
