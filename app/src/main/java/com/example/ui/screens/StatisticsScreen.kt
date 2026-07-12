package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.GlassmorphicCard
import com.example.ui.theme.AlmostBlack
import com.example.ui.theme.GlassDark
import com.example.ui.theme.GlassWhite
import com.example.ui.theme.MealBreakfast
import com.example.ui.theme.MealDinner
import com.example.ui.theme.MealLunch
import com.example.ui.theme.MealSnacks
import com.example.ui.theme.Slate400
import com.example.ui.theme.SoftGreenLight
import com.example.ui.viewmodel.MenuViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun StatisticsScreen(
    viewModel: MenuViewModel,
    modifier: Modifier = Modifier
) {
    val menuItems by viewModel.allMenuItems.collectAsState()
    val attendances by viewModel.allAttendances.collectAsState()
    val favorites by viewModel.allFavorites.collectAsState()

    val isDark = MaterialTheme.colorScheme.background == AlmostBlack

    // Analytics Computations
    val totalMealsMarked = remember(attendances) { attendances.size }
    val mealsAte = remember(attendances) { attendances.count { it.status == "ATE" } }
    val mealsSkipped = remember(attendances) { attendances.count { it.status == "SKIPPED" } }

    val attendanceRate = remember(mealsAte, totalMealsMarked) {
        if (totalMealsMarked > 0) (mealsAte.toFloat() / totalMealsMarked) else 1f
    }

    // Most repeated dishes in the uploaded menu history
    val mostRepeatedDishes = remember(menuItems) {
        val dishCounts = mutableMapOf<String, Int>()
        menuItems.forEach { item ->
            listOf(item.breakfast, item.lunch, item.snacks, item.dinner).forEach { meal ->
                meal.split(",").forEach { part ->
                    val clean = part.replace(Regex("with|and|&|or|hot|fresh|spicy", RegexOption.IGNORE_CASE), "")
                        .trim()
                    if (clean.isNotEmpty() && clean != "N/A" && clean.length > 3) {
                        dishCounts[clean] = (dishCounts[clean] ?: 0) + 1
                    }
                }
            }
        }
        dishCounts.entries
            .sortedByDescending { it.value }
            .take(5)
            .map { Pair(it.key, it.value) }
    }

    // Favorite foods details
    val favoriteDishesList = remember(favorites) {
        favorites.map { it.dishName }
    }

    // Most eaten foods based on marked ATE attendances
    val mostEatenFoods = remember(attendances, menuItems) {
        val countMap = mutableMapOf<String, Int>()
        attendances.filter { it.status == "ATE" }.forEach { attendance ->
            val menu = menuItems.find { it.date == attendance.date }
            if (menu != null) {
                val mealText = when (attendance.mealType.lowercase()) {
                    "breakfast" -> menu.breakfast
                    "lunch" -> menu.lunch
                    "snacks" -> menu.snacks
                    "dinner" -> menu.dinner
                    else -> ""
                }
                mealText.split(",").forEach { part ->
                    val clean = part.replace(Regex("with|and|&|or|hot|fresh|spicy", RegexOption.IGNORE_CASE), "")
                        .trim()
                    if (clean.isNotEmpty() && clean != "N/A" && clean.length > 3) {
                        countMap[clean] = (countMap[clean] ?: 0) + 1
                    }
                }
            }
        }
        countMap.entries
            .sortedByDescending { it.value }
            .take(5)
            .map { Pair(it.key, it.value) }
    }

    // Day of week distribution for attendance
    val dayDistribution = remember(attendances) {
        val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        val dayCounts = days.associateWith { 0 }.toMutableMap()
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val outSdf = SimpleDateFormat("EEE", Locale.US)

        attendances.filter { it.status == "ATE" }.forEach { att ->
            try {
                val date = sdf.parse(att.date)
                if (date != null) {
                    val dayStr = outSdf.format(date)
                    dayCounts[dayStr] = (dayCounts[dayStr] ?: 0) + 1
                }
            } catch (e: Exception) {
                // Ignore parsing errors
            }
        }
        dayCounts
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
            .testTag("statistics_screen_content"),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // Welcome and Title
        Column {
            Text(
                text = "YOUR HABITS",
                fontSize = 11.sp,
                color = Slate400,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp
            )
            Text(
                text = "Mess Analytics",
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground,
                letterSpacing = (-0.5).sp
            )
        }

        // Attendance Progress Ring Card
        GlassmorphicCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                // Animated Progress Ring
                Box(
                    modifier = Modifier.size(110.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val animatedProgress by animateFloatAsState(
                        targetValue = attendanceRate,
                        animationSpec = tween(1200),
                        label = "ring_progress"
                    )

                    Canvas(modifier = Modifier.size(110.dp)) {
                        // Background circle
                        drawCircle(
                            color = if (isDark) Color(0x10FFFFFF) else Color(0x0A000000),
                            radius = size.minDimension / 2f,
                            style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                        )
                        // Foreground circle arc
                        drawArc(
                            color = SoftGreenLight,
                            startAngle = -90f,
                            sweepAngle = animatedProgress * 360f,
                            useCenter = false,
                            style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val animatedPercentText by animateIntAsState(
                            targetValue = (attendanceRate * 100).toInt(),
                            animationSpec = tween(1200),
                            label = "percentage_text"
                        )
                        Text(
                            text = "$animatedPercentText%",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Ate Rate",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = Slate400
                        )
                    }
                }

                // Details Column
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "MEAL HABITS",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Slate400,
                        letterSpacing = 0.5.sp
                    )

                    val animatedAteCount by animateIntAsState(targetValue = mealsAte, animationSpec = tween(1000))
                    val animatedSkippedCount by animateIntAsState(targetValue = mealsSkipped, animationSpec = tween(1000))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = SoftGreenLight,
                                modifier = Modifier.size(16.dp)
                            )
                            Text("Ate", fontSize = 13.sp, color = MaterialTheme.colorScheme.onBackground)
                        }
                        Text(
                            text = "$animatedAteCount",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Cancel,
                                contentDescription = null,
                                tint = Color(0xFFEF4444),
                                modifier = Modifier.size(16.dp)
                            )
                            Text("Skipped", fontSize = 13.sp, color = MaterialTheme.colorScheme.onBackground)
                        }
                        Text(
                            text = "$animatedSkippedCount",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    Divider(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.05f))

                    Text(
                        text = "Recorded $totalMealsMarked meals",
                        fontSize = 11.sp,
                        color = Slate400,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Attendance Weekly Distribution Bar Chart
        if (totalMealsMarked > 0) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "ATTENDANCE BY DAY OF WEEK",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Slate400,
                    letterSpacing = 1.2.sp
                )

                GlassmorphicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            val maxDayCount = dayDistribution.values.maxOrNull() ?: 1
                            dayDistribution.forEach { (day, count) ->
                                val barHeightRatio = if (maxDayCount > 0) count.toFloat() / maxDayCount else 0f
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    // Count display above bar
                                    Text(
                                        text = if (count > 0) "$count" else "",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )

                                    // Bar cylinder
                                    Box(
                                        modifier = Modifier
                                            .width(22.dp)
                                            .weight(1f, fill = false)
                                            .height(80.dp * barHeightRatio.coerceAtLeast(0.05f))
                                            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(
                                                        SoftGreenLight,
                                                        SoftGreenLight.copy(alpha = 0.5f)
                                                    )
                                                )
                                            )
                                    )

                                    // Day name label
                                    Text(
                                        text = day,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Slate400
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Most Eaten Foods vs Most Repeated Dishes Grid/Layout
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(
                text = "DISH ANALYTICS",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Slate400,
                letterSpacing = 1.2.sp
            )

            // Most Eaten Foods
            GlassmorphicCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.TrendingUp,
                            contentDescription = null,
                            tint = SoftGreenLight,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Most Eaten Dishes",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (mostEatenFoods.isEmpty()) {
                        Text(
                            text = "Mark meals as 'Ate' on the dashboard to build your stats!",
                            fontSize = 12.sp,
                            color = Slate400,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        mostEatenFoods.forEachIndexed { idx, (dishName, count) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "#${idx + 1}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Slate400
                                    )
                                    Text(
                                        text = dishName,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "$count times",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SoftGreenLight
                                )
                            }
                        }
                    }
                }
            }

            // Most Repeated Dishes in Menu
            GlassmorphicCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Assessment,
                            contentDescription = null,
                            tint = MealBreakfast,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Most Repeated in Menu",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (mostRepeatedDishes.isEmpty()) {
                        Text(
                            text = "No meals uploaded yet.",
                            fontSize = 12.sp,
                            color = Slate400,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        mostRepeatedDishes.forEachIndexed { idx, (dishName, count) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "#${idx + 1}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Slate400
                                    )
                                    Text(
                                        text = dishName,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "$count occurrences",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MealBreakfast
                                )
                            }
                        }
                    }
                }
            }
        }

        // Favorites List Card
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "FAVORITE DISHES",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Slate400,
                letterSpacing = 1.2.sp
            )

            GlassmorphicCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = Color(0xFFEF4444),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Your Bookmarked Foods",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (favoriteDishesList.isEmpty()) {
                        Text(
                            text = "Bookmark dishes in Today's Menu or Search to see them here!",
                            fontSize = 12.sp,
                            color = Slate400,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        favoriteDishesList.forEachIndexed { idx, dishName ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFEF4444).copy(alpha = 0.1f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Favorite,
                                            contentDescription = null,
                                            tint = Color(0xFFEF4444),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Text(
                                        text = dishName,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                }

                                Icon(
                                    imageVector = Icons.Default.Cancel,
                                    contentDescription = "Remove from Favorites",
                                    tint = Slate400.copy(alpha = 0.5f),
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clickable { viewModel.toggleFavorite(dishName) }
                                )
                            }
                            if (idx < favoriteDishesList.size - 1) {
                                Divider(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.05f))
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(40.dp))
    }
}
