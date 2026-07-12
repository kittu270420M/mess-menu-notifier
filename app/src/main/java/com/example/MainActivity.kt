package com.example

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.example.ui.components.GlassmorphicCard
import com.example.ui.components.UploadModal
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatisticsScreen
import com.example.ui.theme.*
import com.example.ui.viewmodel.MenuViewModel

enum class MainScreen {
    HOME,
    CALENDAR,
    STATISTICS,
    SEARCH,
    SETTINGS
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val sharedPrefs = remember { context.getSharedPreferences("mess_menu_prefs", Context.MODE_PRIVATE) }
            
            // Interactive theme state observer
            var themeMode by remember { mutableStateOf(sharedPrefs.getString("app_theme", "system") ?: "system") }
            val systemDark = isSystemInDarkTheme()
            val useDarkTheme = when (themeMode) {
                "light" -> false
                "dark" -> true
                else -> systemDark
            }

            MyApplicationTheme(
                darkTheme = useDarkTheme,
                dynamicColor = false // Force custom brand warm-white & green scheme
            ) {
                AppMainShell(
                    onThemeRefresh = {
                        themeMode = sharedPrefs.getString("app_theme", "system") ?: "system"
                    }
                )
            }
        }
    }
}

@Composable
fun AppMainShell(
    onThemeRefresh: () -> Unit,
    viewModel: MenuViewModel = viewModel()
) {
    val context = LocalContext.current
    var currentScreen by remember { mutableStateOf(MainScreen.HOME) }
    var showUploadModal by remember { mutableStateOf(false) }
    var showPermissionPrompt by remember { mutableStateOf(false) }

    // Dynamic standard notification permissions request flow for API 33+ (Android 13+)
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.rescheduleNotifications(context)
        }
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val permissionCheck = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            )
            if (permissionCheck != PackageManager.PERMISSION_GRANTED) {
                showPermissionPrompt = true
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        floatingActionButton = {
            // Floating Upload Button styled with Material 3 and 20dp rounded corners
            FloatingActionButton(
                onClick = { showUploadModal = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                shape = RoundedCornerShape(20.dp),
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 8.dp),
                modifier = Modifier
                    .padding(bottom = 80.dp) // Offset above the bottom navigation card
                    .size(56.dp)
                    .testTag("floating_upload_fab")
            ) {
                Icon(
                    imageVector = Icons.Default.CloudUpload,
                    contentDescription = "Upload Excel Menu",
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    ) { innerPadding ->
        val isDark = MaterialTheme.colorScheme.background == AlmostBlack
        val mainBgBrush = if (isDark) {
            Brush.verticalGradient(listOf(AlmostBlack, Color(0xFF151B22)))
        } else {
            Brush.verticalGradient(listOf(WarmWhite, Color(0xFFEFF1F5)))
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(mainBgBrush)
                .drawBehind {
                    // Draw large, soft, translucent background glowing blobs
                    // Top-right blob (Soft Green / Emerald)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                SoftGreenLight.copy(alpha = if (isDark) 0.12f else 0.08f),
                                Color.Transparent
                            ),
                            center = androidx.compose.ui.geometry.Offset(size.width * 0.85f, size.height * 0.15f),
                            radius = size.minDimension * 0.65f
                        )
                    )
                    // Center-left blob (Orange / Amber)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                HighlightOrangeLight.copy(alpha = if (isDark) 0.10f else 0.06f),
                                Color.Transparent
                            ),
                            center = androidx.compose.ui.geometry.Offset(size.width * 0.15f, size.height * 0.55f),
                            radius = size.minDimension * 0.7f
                        )
                    )
                    // Bottom-right blob (Indigo / Purple)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                MealDinner.copy(alpha = if (isDark) 0.08f else 0.05f),
                                Color.Transparent
                            ),
                            center = androidx.compose.ui.geometry.Offset(size.width * 0.9f, size.height * 0.9f),
                            radius = size.minDimension * 0.5f
                        )
                    )
                }
                .padding(innerPadding)
        ) {
            // Main Screen content with clean transitions
            AnimatedContent(
                targetState = currentScreen,
                transitionSpec = {
                    fadeIn(animationSpec = tween(150)) togetherWith fadeOut(animationSpec = tween(150))
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 76.dp), // Height budget for the bottom nav
                label = "ScreenNavigation"
            ) { screen ->
                when (screen) {
                    MainScreen.HOME -> HomeScreen(
                        viewModel = viewModel,
                        onUploadClick = { showUploadModal = true },
                        onNavigateToCalendar = { currentScreen = MainScreen.CALENDAR }
                    )
                    MainScreen.CALENDAR -> CalendarScreen(
                        viewModel = viewModel,
                        onUploadClick = { showUploadModal = true }
                    )
                    MainScreen.STATISTICS -> StatisticsScreen(
                        viewModel = viewModel
                    )
                    MainScreen.SEARCH -> SearchScreen(
                        viewModel = viewModel,
                        onDateSelect = { date ->
                            viewModel.selectDate(date)
                            currentScreen = MainScreen.CALENDAR
                        }
                    )
                    MainScreen.SETTINGS -> SettingsScreen(
                        viewModel = viewModel,
                        onUploadClick = { showUploadModal = true },
                        onThemeChanged = onThemeRefresh
                    )
                }
            }

            // Custom Floating Liquid Glass Navigation Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .navigationBarsPadding()
            ) {
                val navGlassBg = if (isDark) Color(0xD9222222) else Color(0xD9FFFFFF)
                val navBorderColor = if (isDark) Color(0x1AFFFFFF) else Color(0x33000000)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(32.dp))
                        .background(navGlassBg)
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                        .testTag("floating_bottom_navigation"),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NavigationItem(
                        icon = Icons.Default.Home,
                        label = "Home",
                        selected = currentScreen == MainScreen.HOME,
                        onClick = { currentScreen = MainScreen.HOME },
                        modifier = Modifier.testTag("nav_home_tab")
                    )

                    NavigationItem(
                        icon = Icons.Default.CalendarMonth,
                        label = "Calendar",
                        selected = currentScreen == MainScreen.CALENDAR,
                        onClick = { currentScreen = MainScreen.CALENDAR },
                        modifier = Modifier.testTag("nav_calendar_tab")
                    )

                    NavigationItem(
                        icon = Icons.Default.Assessment,
                        label = "Stats",
                        selected = currentScreen == MainScreen.STATISTICS,
                        onClick = { currentScreen = MainScreen.STATISTICS },
                        modifier = Modifier.testTag("nav_stats_tab")
                    )

                    Spacer(modifier = Modifier.width(36.dp)) // Clearance for floating upload fab

                    NavigationItem(
                        icon = Icons.Default.Search,
                        label = "Search",
                        selected = currentScreen == MainScreen.SEARCH,
                        onClick = { currentScreen = MainScreen.SEARCH },
                        modifier = Modifier.testTag("nav_search_tab")
                    )

                    NavigationItem(
                        icon = Icons.Default.Settings,
                        label = "Settings",
                        selected = currentScreen == MainScreen.SETTINGS,
                        onClick = { currentScreen = MainScreen.SETTINGS },
                        modifier = Modifier.testTag("nav_settings_tab")
                    )
                }
            }

            // Trigger upload modal flow
            if (showUploadModal) {
                UploadModal(
                    viewModel = viewModel,
                    onDismiss = { showUploadModal = false }
                )
            }

            // Premium Notification Permission Prompt Dialog
            if (showPermissionPrompt) {
                Dialog(onDismissRequest = { showPermissionPrompt = false }) {
                    val dialogBg = if (isDark) Color(0xFF222222) else Color(0xFFFAF9F6)
                    Box(
                        modifier = Modifier
                            .width(320.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .background(dialogBg)
                            .padding(24.dp)
                            .testTag("permission_prompt_dialog")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(56.dp)
                            )

                            Text(
                                text = "Enable Meal Notifications?",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = "Mess Menu Notifier works 100% offline. Grant notification permission to receive timely reminders before each mess meal starts.",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                                textAlign = TextAlign.Center,
                                lineHeight = 18.sp
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Button(
                                    onClick = { showPermissionPrompt = false },
                                    colors = ButtonDefaults.filledTonalButtonColors(),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Later")
                                }

                                Button(
                                    onClick = {
                                        showPermissionPrompt = false
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Enable", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NavigationItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f)
    val color = if (selected) activeColor else inactiveColor

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 4.dp, horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = color,
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = color
        )
    }
}
