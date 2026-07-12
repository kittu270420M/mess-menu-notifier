package com.example.ui.screens

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.BreakfastDining
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DinnerDining
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalPizza
import androidx.compose.material.icons.filled.LunchDining
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.border
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.RepeatMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.GlassmorphicCard
import com.example.ui.theme.*
import com.example.ui.viewmodel.MenuViewModel
import com.example.util.SampleExcelGenerator
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    viewModel: MenuViewModel,
    onUploadClick: () -> Unit,
    onNavigateToCalendar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val menuItems by viewModel.allMenuItems.collectAsState()
    val todayMenu by viewModel.selectedDateMenu.collectAsState()

    // Preferences and timing states
    val sharedPrefs = remember { context.getSharedPreferences("mess_menu_prefs", Context.MODE_PRIVATE) }
    val bTime = sharedPrefs.getString("time_breakfast", "08:00") ?: "08:00"
    val lTime = sharedPrefs.getString("time_lunch", "13:00") ?: "13:00"
    val sTime = sharedPrefs.getString("time_snacks", "17:00") ?: "17:00"
    val dTime = sharedPrefs.getString("time_dinner", "20:00") ?: "20:00"
    val offset = sharedPrefs.getInt("reminder_offset", 15)

    var currentMealName by remember { mutableStateOf("") }
    var currentMealMenu by remember { mutableStateOf("") }
    var mealRemainingTimeStr by remember { mutableStateOf("") }
    var mealTimelineStatus by remember { mutableStateOf(mapOf<String, TimelineState>()) }

    // Update time states
    LaunchedEffect(todayMenu, menuItems) {
        val sdfDate = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        viewModel.selectDate(sdfDate.format(Date()))

        // Calculate meal intervals
        val calendar = Calendar.getInstance()
        val currentHour = calendar.get(Calendar.HOUR_OF_DAY)
        val currentMin = calendar.get(Calendar.MINUTE)
        val currentTotalMins = currentHour * 60 + currentMin

        fun toMins(timeStr: String): Int {
            val parts = timeStr.split(":")
            if (parts.size != 2) return 0
            return (parts[0].toIntOrNull() ?: 0) * 60 + (parts[1].toIntOrNull() ?: 0)
        }

        val bMins = toMins(bTime)
        val lMins = toMins(lTime)
        val sMins = toMins(sTime)
        val dMins = toMins(dTime)

        var mealName = ""
        var mealMenu = ""
        var remainingMins = 0

        val menu = todayMenu
        if (menu != null) {
            when {
                currentTotalMins < bMins -> {
                    mealName = "Breakfast"
                    mealMenu = menu.breakfast
                    remainingMins = bMins - currentTotalMins
                }
                currentTotalMins < lMins -> {
                    mealName = "Lunch"
                    mealMenu = menu.lunch
                    remainingMins = lMins - currentTotalMins
                }
                currentTotalMins < sMins -> {
                    mealName = if (menu.snacks.isNotEmpty()) "Snacks" else "Dinner"
                    mealMenu = if (menu.snacks.isNotEmpty()) menu.snacks else menu.dinner
                    remainingMins = (if (menu.snacks.isNotEmpty()) sMins else dMins) - currentTotalMins
                }
                currentTotalMins < dMins -> {
                    mealName = "Dinner"
                    mealMenu = menu.dinner
                    remainingMins = dMins - currentTotalMins
                }
                else -> {
                    mealName = "Breakfast (Tomorrow)"
                    // Try to load tomorrow's breakfast
                    val tomCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }
                    val tomorrowStr = sdfDate.format(tomCal.time)
                    val tomorrowMenu = menuItems.find { it.date == tomorrowStr }
                    mealMenu = tomorrowMenu?.breakfast ?: "No Menu Uploaded"
                    remainingMins = (1440 - currentTotalMins) + bMins
                }
            }
        }

        currentMealName = mealName
        currentMealMenu = mealMenu

        mealRemainingTimeStr = when {
            remainingMins <= 0 -> "Serving now!"
            remainingMins < 60 -> "Starts in $remainingMins minutes"
            else -> {
                val hrs = remainingMins / 60
                val mins = remainingMins % 60
                if (mins == 0) "Starts in $hrs ${if (hrs == 1) "hour" else "hours"}"
                else "Starts in $hrs ${if (hrs == 1) "hour" else "hours"}, $mins ${if (mins == 1) "minute" else "minutes"}"
            }
        }

        // Timeline status mapping
        mealTimelineStatus = mapOf(
            "Breakfast" to when {
                currentTotalMins >= bMins -> TimelineState.COMPLETED
                currentMealName == "Breakfast" -> TimelineState.ACTIVE
                else -> TimelineState.PENDING
            },
            "Lunch" to when {
                currentTotalMins >= lMins -> TimelineState.COMPLETED
                currentMealName == "Lunch" -> TimelineState.ACTIVE
                else -> TimelineState.PENDING
            },
            "Snacks" to when {
                currentTotalMins >= sMins -> TimelineState.COMPLETED
                currentMealName == "Snacks" -> TimelineState.ACTIVE
                else -> TimelineState.PENDING
            },
            "Dinner" to when {
                currentTotalMins >= dMins -> TimelineState.COMPLETED
                currentMealName == "Dinner" -> TimelineState.ACTIVE
                else -> TimelineState.PENDING
            }
        )
    }

    val profileName = remember { sharedPrefs.getString("profile_name", "Rahul") ?: "Rahul" }
    val isDark = MaterialTheme.colorScheme.background == AlmostBlack

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
            .testTag("home_screen_content"),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // Top Welcome Row with user avatar gradient
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                val dateFormatted = remember {
                    val sdf = SimpleDateFormat("EEEE, MMM d", Locale.US)
                    sdf.format(Date())
                }
                Text(
                    text = dateFormatted.uppercase(),
                    fontSize = 11.sp,
                    color = Slate400,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
                Text(
                    text = "Hello, $profileName",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    letterSpacing = (-0.5).sp
                )
            }

            // User Profile Avatar with custom emerald gradient matching mock HTML
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (isDark) GlassDark else Color.White)
                    .border(1.dp, if (isDark) DarkBorder else LightBorder, CircleShape)
                    .clickable { onNavigateToCalendar() },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF34D399), Color(0xFF10B981))
                            )
                        )
                )
            }
        }

        // Hero Section Header
        Text(
            text = "WHAT AM I EATING TODAY?",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Slate400,
            letterSpacing = 1.2.sp
        )

        AnimatedVisibility(
            visible = menuItems.isEmpty(),
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            // Empty State Hero Card
            GlassmorphicCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.RestaurantMenu,
                        contentDescription = null,
                        tint = Slate400.copy(alpha = 0.5f),
                        modifier = Modifier.size(64.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "No Menu Uploaded Yet",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Upload your mess Excel file to view meals, look up menus, and get timed reminders offline.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = onUploadClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SoftGreenLight
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.testTag("empty_upload_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudUpload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Upload Excel", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Pulse Animation for the countdown timer
        val infiniteTransition = rememberInfiniteTransition(label = "pulse")
        val pulseAlpha by infiniteTransition.animateFloat(
            initialValue = 0.4f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(1000),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulseAlpha"
        )

        AnimatedVisibility(
            visible = menuItems.isNotEmpty(),
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            // Success State Hero Card
            GlassmorphicCard(
                modifier = Modifier.fillMaxWidth(),
                isHighlighted = true
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Current Meal Badge
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (isDark) MealBreakfast.copy(alpha = 0.15f) else Orange100)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "CURRENT MEAL",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isDark) MealBreakfast else HighlightOrangeLight,
                                letterSpacing = 1.sp
                            )
                        }

                        // Pulsating Green Dot + Starts in X Timer
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .graphicsLayer(alpha = pulseAlpha)
                                    .clip(CircleShape)
                                    .background(SoftGreenLight)
                            )
                            Text(
                                text = mealRemainingTimeStr,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Today's $currentMealName",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = Slate400,
                        letterSpacing = 0.5.sp
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Split primary meal name and supporting description (after comma/with/&/and)
                    val menuParts = remember(currentMealMenu) {
                        val text = currentMealMenu.trim()
                        if (text.isEmpty()) {
                            Pair("Menu not updated for this meal.", "")
                        } else {
                            val separators = listOf(" with ", " and ", " & ", ", ")
                            var splitIdx = -1
                            var foundSep = ""
                            for (sep in separators) {
                                val idx = text.indexOf(sep, ignoreCase = true)
                                if (idx != -1 && (splitIdx == -1 || idx < splitIdx)) {
                                    splitIdx = idx
                                    foundSep = sep
                                }
                            }
                            if (splitIdx != -1) {
                                val primary = text.substring(0, splitIdx).trim()
                                val secondary = text.substring(splitIdx).trim()
                                Pair(primary, secondary)
                            } else {
                                Pair(text, "")
                            }
                        }
                    }

                    Text(
                        text = menuParts.first,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground,
                        lineHeight = 34.sp,
                        letterSpacing = (-0.5).sp
                    )

                    if (menuParts.second.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = menuParts.second,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                            lineHeight = 22.sp
                        )
                    }

                    Divider(
                        modifier = Modifier.padding(vertical = 16.dp),
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.05f)
                    )

                    // Footer notification count / avatars matching design mockup
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy((-8).dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(if (isDark) GlassDark else Color(0xFFE2E8F0))
                                    .border(1.5.dp, if (isDark) DarkBorder else Color.White, CircleShape)
                            )
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(if (isDark) GlassDark.copy(alpha = 0.2f) else Color(0xFFCBD5E1))
                                    .border(1.5.dp, if (isDark) DarkBorder else Color.White, CircleShape)
                            )
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(if (isDark) GlassDark.copy(alpha = 0.3f) else Color(0xFF94A3B8))
                                    .border(1.5.dp, if (isDark) DarkBorder else Color.White, CircleShape)
                            )
                        }
                        Text(
                            text = "128 people notified",
                            fontSize = 11.sp,
                            color = Slate400,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Timeline Section
        if (menuItems.isNotEmpty()) {
            Text(
                text = "TODAY'S TIMELINE",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Slate400,
                letterSpacing = 1.2.sp
            )

            todayMenu?.let { menu ->
                GlassmorphicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        val items = listOf(
                            TimelineItemData("Breakfast", menu.breakfast, bTime, mealTimelineStatus["Breakfast"] ?: TimelineState.PENDING),
                            TimelineItemData("Lunch", menu.lunch, lTime, mealTimelineStatus["Lunch"] ?: TimelineState.PENDING),
                            TimelineItemData("Snacks", menu.snacks, sTime, mealTimelineStatus["Snacks"] ?: TimelineState.PENDING),
                            TimelineItemData("Dinner", menu.dinner, dTime, mealTimelineStatus["Dinner"] ?: TimelineState.PENDING)
                        ).filter { it.name != "Snacks" || it.menuText.isNotEmpty() } // Hide snacks if empty

                        val attendances by viewModel.allAttendances.collectAsState()
                        val todayDateStr = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }

                        for ((idx, item) in items.withIndex()) {
                            val status = attendances.find { it.date == todayDateStr && it.mealType.lowercase() == item.name.lowercase() }?.status
                            TimelineRow(
                                item = item,
                                isLast = idx == items.size - 1,
                                status = status,
                                onStatusToggle = { newStatus ->
                                    viewModel.toggleAttendance(todayDateStr, item.name, newStatus)
                                },
                                viewModel = viewModel
                            )
                        }
                    }
                }
            }

            // Upcoming Notification Preview Card from design HTML
            GlassmorphicCard(
                modifier = Modifier.fillMaxWidth()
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
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isDark) MealBreakfast.copy(alpha = 0.15f) else Orange100),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = if (isDark) MealBreakfast else HighlightOrangeLight,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "NEXT REMINDER",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Slate400,
                                letterSpacing = 0.5.sp
                            )
                            Text(
                                text = "$offset mins before $currentMealName",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }

                    // Toggled emerald custom Switch mockup matching HTML style
                    Box(
                        modifier = Modifier
                            .width(40.dp)
                            .height(24.dp)
                            .clip(CircleShape)
                            .background(SoftGreenLight.copy(alpha = 0.2f))
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(SoftGreenLight)
                        )
                    }
                }
            }
        }

        // Quick Actions
        Text(
            text = "QUICK ACTIONS",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Slate400,
            letterSpacing = 1.2.sp
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Quick action 1: Download Sample
            GlassmorphicCard(
                modifier = Modifier
                    .weight(1f)
                    .clickable {
                        try {
                            SampleExcelGenerator.generateSampleExcel(context)
                        } catch (e: Exception) {
                            // Handled silently or showing feedback
                        }
                    }
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Sample Template",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Quick action 2: Upload new menu
            GlassmorphicCard(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onUploadClick() }
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudUpload,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Replace Menu",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

enum class TimelineState {
    PENDING,
    ACTIVE,
    COMPLETED
}

private data class TimelineItemData(
    val name: String,
    val menuText: String,
    val time: String,
    val state: TimelineState
)

@Composable
private fun TimelineRow(
    item: TimelineItemData,
    isLast: Boolean,
    status: String?,
    onStatusToggle: (String) -> Unit,
    viewModel: MenuViewModel
) {
    val mealColor = when (item.name) {
        "Breakfast" -> MealBreakfast
        "Lunch" -> MealLunch
        "Snacks" -> MealSnacks
        "Dinner" -> MealDinner
        else -> MaterialTheme.colorScheme.primary
    }

    val isDark = MaterialTheme.colorScheme.background == AlmostBlack

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        // Icon Column with progress line
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(32.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(
                        when (item.state) {
                            TimelineState.COMPLETED -> mealColor.copy(alpha = 0.15f)
                            TimelineState.ACTIVE -> mealColor.copy(alpha = 0.2f)
                            TimelineState.PENDING -> MaterialTheme.colorScheme.onBackground.copy(alpha = 0.05f)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                when (item.state) {
                    TimelineState.COMPLETED -> {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Completed",
                            tint = mealColor,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    TimelineState.ACTIVE -> {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(mealColor)
                        )
                    }
                    TimelineState.PENDING -> {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.2f))
                        )
                    }
                }
            }

            if (!isLast) {
                Spacer(
                    modifier = Modifier
                        .width(2.dp)
                        .height(110.dp) // Extended height to clear attendance buttons & tags
                        .background(
                            if (item.state == TimelineState.COMPLETED) mealColor.copy(alpha = 0.3f)
                            else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.1f)
                        )
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        // Text details column
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.name,
                    fontSize = 15.sp,
                    fontWeight = if (item.state == TimelineState.ACTIVE) FontWeight.Bold else FontWeight.Medium,
                    color = when (item.state) {
                        TimelineState.ACTIVE -> mealColor
                        else -> MaterialTheme.colorScheme.onBackground
                    }
                )

                Text(
                    text = item.time,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = item.menuText.ifEmpty { "N/A" },
                fontSize = 13.sp,
                color = if (item.state == TimelineState.PENDING) MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f) else MaterialTheme.colorScheme.onBackground,
                lineHeight = 18.sp
            )

            // Render scrollable individual dishes with dynamic favorite buttons!
            val dishes = remember(item.menuText) {
                item.menuText.split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() && it != "N/A" && !it.contains("menu not updated", ignoreCase = true) }
            }
            if (dishes.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                androidx.compose.foundation.lazy.LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(dishes) { dish ->
                        val favoriteMap by viewModel.favoriteStatusMap.collectAsState()
                        val isFav = favoriteMap[dish.lowercase().trim()] == true
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isFav) Color(0xFFEF4444).copy(alpha = 0.1f) else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.04f))
                                .border(
                                    width = 1.dp,
                                    color = if (isFav) Color(0xFFEF4444).copy(alpha = 0.3f) else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { viewModel.toggleFavorite(dish) }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Favorite",
                                tint = if (isFav) Color(0xFFEF4444) else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f),
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = dish,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Premium ATE and SKIPPED chips
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Ate Button
                val isAte = status == "ATE"
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isAte) SoftGreenLight else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.03f))
                        .border(1.dp, if (isAte) SoftGreenLight else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                        .clickable { onStatusToggle("ATE") }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "✓ Ate",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isAte) Color.White else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                    )
                }

                // Skipped Button
                val isSkipped = status == "SKIPPED"
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSkipped) Color(0xFFEF4444) else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.03f))
                        .border(1.dp, if (isSkipped) Color(0xFFEF4444) else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                        .clickable { onStatusToggle("SKIPPED") }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "✗ Skipped",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSkipped) Color.White else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                    )
                }
            }
        }
    }
}
