package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BreakfastDining
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DinnerDining
import androidx.compose.material.icons.filled.LocalPizza
import androidx.compose.material.icons.filled.LunchDining
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MenuItem
import com.example.ui.components.GlassmorphicCard
import com.example.ui.theme.MealBreakfast
import com.example.ui.theme.MealLunch
import com.example.ui.theme.MealSnacks
import com.example.ui.theme.MealDinner
import com.example.ui.viewmodel.MenuViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CalendarScreen(
    viewModel: MenuViewModel,
    onUploadClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val menuItems by viewModel.allMenuItems.collectAsState()
    val selectedDate by viewModel.selectedDate.collectAsState()
    val selectedMenu by viewModel.selectedDateMenu.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
            .testTag("calendar_screen_content"),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // Screen Header
        Text(
            text = "Menu Calendar",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        AnimatedVisibility(
            visible = menuItems.isEmpty(),
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            // Empty State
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
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.3f),
                        modifier = Modifier.size(64.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Calendar is Empty",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Please upload your mess menu spreadsheet to unlock the weekly and monthly view calendars.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = onUploadClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.testTag("calendar_upload_button")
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

        if (menuItems.isNotEmpty()) {
            // Day Horizontal Scrolling Picker
            Text(
                text = "SELECT DATE",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f),
                letterSpacing = 1.sp
            )

            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("date_picker_row"),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(menuItems) { item ->
                    val isSelected = item.date == selectedDate
                    val dayNum = remember(item.date) {
                        try {
                            val parts = item.date.split("-")
                            parts[2]
                        } catch (e: Exception) {
                            "01"
                        }
                    }
                    val dayAbbr = remember(item.dayOfWeek) {
                        if (item.dayOfWeek.length >= 3) item.dayOfWeek.substring(0, 3) else item.dayOfWeek
                    }

                    val activeBg = MaterialTheme.colorScheme.primary
                    val inactiveBg = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.04f)

                    Box(
                        modifier = Modifier
                            .width(60.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (isSelected) activeBg else inactiveBg)
                            .clickable { viewModel.selectDate(item.date) }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = dayAbbr,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = dayNum,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }

            // Display Meal Glass Cards for the Selected Day
            selectedMenu?.let { menu ->
                val displayDate = remember(menu.date) {
                    try {
                        val inSdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                        val outSdf = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.US)
                        val date = inSdf.parse(menu.date)
                        if (date != null) outSdf.format(date) else menu.date
                    } catch (e: Exception) {
                        menu.date
                    }
                }

                var showEditDialog by remember { mutableStateOf(false) }

                if (showEditDialog) {
                    val context = LocalContext.current
                    var breakfastVal by remember { mutableStateOf(menu.breakfast) }
                    var lunchVal by remember { mutableStateOf(menu.lunch) }
                    var snacksVal by remember { mutableStateOf(menu.snacks) }
                    var dinnerVal by remember { mutableStateOf(menu.dinner) }

                    Dialog(
                        onDismissRequest = { showEditDialog = false }
                    ) {
                        GlassmorphicCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Text(
                                    text = "Edit Menu - ${menu.dayOfWeek}",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )

                                Text(
                                    text = "Modify meals for $displayDate",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                                )

                                // Breakfast Field
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Breakfast", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    OutlinedTextField(
                                        value = breakfastVal,
                                        onValueChange = { breakfastVal = it },
                                        modifier = Modifier.fillMaxWidth().testTag("edit_breakfast_input"),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                }

                                // Lunch Field
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Lunch", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                                    OutlinedTextField(
                                        value = lunchVal,
                                        onValueChange = { lunchVal = it },
                                        modifier = Modifier.fillMaxWidth().testTag("edit_lunch_input"),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                }

                                // Snacks Field
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Snacks (Optional)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f))
                                    OutlinedTextField(
                                        value = snacksVal,
                                        onValueChange = { snacksVal = it },
                                        modifier = Modifier.fillMaxWidth().testTag("edit_snacks_input"),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                }

                                // Dinner Field
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Dinner", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    OutlinedTextField(
                                        value = dinnerVal,
                                        onValueChange = { dinnerVal = it },
                                        modifier = Modifier.fillMaxWidth().testTag("edit_dinner_input"),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                }

                                // Actions Row
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(
                                        onClick = { showEditDialog = false }
                                    ) {
                                        Text("Cancel", fontWeight = FontWeight.Bold)
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    Button(
                                        onClick = {
                                            val updated = menu.copy(
                                                breakfast = breakfastVal,
                                                lunch = lunchVal,
                                                snacks = snacksVal,
                                                dinner = dinnerVal
                                            )
                                            viewModel.updateMenuItem(context, updated)
                                            showEditDialog = false
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.testTag("save_menu_changes_button")
                                    ) {
                                        Text("Save", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "MEALS FOR $displayDate",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f),
                        letterSpacing = 1.sp,
                        modifier = Modifier.weight(1f)
                    )

                    // Edit Button next to header
                    Text(
                        text = "EDIT MENU",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = 0.5.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                            .clickable { showEditDialog = true }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("edit_menu_button")
                    )
                }

                // Breakfast Card
                MealDisplayCard(
                    title = "Breakfast",
                    content = menu.breakfast,
                    icon = Icons.Default.BreakfastDining,
                    colorAccent = MealBreakfast
                )

                // Lunch Card
                MealDisplayCard(
                    title = "Lunch",
                    content = menu.lunch,
                    icon = Icons.Default.LunchDining,
                    colorAccent = MealLunch
                )

                // Snacks Card (only if present)
                if (menu.snacks.isNotEmpty()) {
                    MealDisplayCard(
                        title = "Snacks",
                        content = menu.snacks,
                        icon = Icons.Default.LocalPizza,
                        colorAccent = MealSnacks
                    )
                }

                // Dinner Card
                MealDisplayCard(
                    title = "Dinner",
                    content = menu.dinner,
                    icon = Icons.Default.DinnerDining,
                    colorAccent = MealDinner
                )
            } ?: run {
                // Fallback if selected date isn't in menu items
                GlassmorphicCard(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No menu records found for this date.",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(16.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun MealDisplayCard(
    title: String,
    content: String,
    icon: ImageVector,
    colorAccent: Color
) {
    GlassmorphicCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(colorAccent.copy(alpha = 0.08f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = colorAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = colorAccent
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = content.ifEmpty { "N/A" },
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onBackground,
                lineHeight = 22.sp
            )
        }
    }
}
