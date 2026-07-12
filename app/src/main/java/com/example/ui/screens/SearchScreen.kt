package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BreakfastDining
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DinnerDining
import androidx.compose.material.icons.filled.LocalPizza
import androidx.compose.material.icons.filled.LunchDining
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    viewModel: MenuViewModel,
    onDateSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp)
            .testTag("search_screen_content"),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Screen Header
        Text(
            text = "Search Menu",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        // Rounded Premium Search bar
        TextField(
            value = searchQuery,
            onValueChange = { viewModel.updateSearchQuery(it) },
            placeholder = {
                Text(
                    text = "Search for paneer, biryani, dosa...",
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f),
                    fontSize = 14.sp
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search Icon",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { viewModel.updateSearchQuery("") }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = "Clear Search",
                            tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(24.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.04f),
                unfocusedContainerColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.04f),
                disabledContainerColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.02f),
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                cursorColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("search_input_field")
        )

        // Results Section
        Text(
            text = if (searchQuery.isBlank()) "ALL CALENDAR ITEMS" else "MATCHING DISHES (${searchResults.sumOf { countMatches(it, searchQuery) }} found)",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f),
            letterSpacing = 1.sp
        )

        if (searchResults.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.2f),
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No Meals Match Your Search",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Try typing common keywords like 'biryani', 'dal', 'paneer' or 'dosa' to find what days they are served.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp
                    )
                }
            }
        } else {
            // LazyColumn to hold matching results
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("search_results_list"),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // We'll extract matching individual meals from our searchResult items to display them precisely
                val filteredList = mutableListOf<SearchRowData>()
                for (item in searchResults) {
                    val query = searchQuery.lowercase()
                    if (query.isBlank()) {
                        // If query is blank, show all meals as results
                        filteredList.add(SearchRowData(item, "Breakfast", item.breakfast))
                        filteredList.add(SearchRowData(item, "Lunch", item.lunch))
                        if (item.snacks.isNotEmpty()) {
                            filteredList.add(SearchRowData(item, "Snacks", item.snacks))
                        }
                        filteredList.add(SearchRowData(item, "Dinner", item.dinner))
                    } else {
                        if (item.breakfast.lowercase().contains(query)) {
                            filteredList.add(SearchRowData(item, "Breakfast", item.breakfast))
                        }
                        if (item.lunch.lowercase().contains(query)) {
                            filteredList.add(SearchRowData(item, "Lunch", item.lunch))
                        }
                        if (item.snacks.lowercase().contains(query)) {
                            filteredList.add(SearchRowData(item, "Snacks", item.snacks))
                        }
                        if (item.dinner.lowercase().contains(query)) {
                            filteredList.add(SearchRowData(item, "Dinner", item.dinner))
                        }
                    }
                }

                items(filteredList) { result ->
                    val colorAccent = when (result.mealType) {
                        "Breakfast" -> MealBreakfast
                        "Lunch" -> MealLunch
                        "Snacks" -> MealSnacks
                        "Dinner" -> MealDinner
                        else -> MaterialTheme.colorScheme.primary
                    }
                    val icon = when (result.mealType) {
                        "Breakfast" -> Icons.Default.BreakfastDining
                        "Lunch" -> Icons.Default.LunchDining
                        "Snacks" -> Icons.Default.LocalPizza
                        else -> Icons.Default.DinnerDining
                    }

                    val displayDate = try {
                        val inSdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                        val outSdf = SimpleDateFormat("EEE, d MMM", Locale.US)
                        val date = inSdf.parse(result.menuItem.date)
                        if (date != null) outSdf.format(date) else result.menuItem.date
                    } catch (e: Exception) {
                        result.menuItem.date
                    }

                    GlassmorphicCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onDateSelect(result.menuItem.date)
                            }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(colorAccent.copy(alpha = 0.08f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = colorAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(16.dp))

                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = result.mealType,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colorAccent,
                                        letterSpacing = 0.5.sp
                                    )

                                    Text(
                                        text = displayDate,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                                    )
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                Text(
                                    text = result.menuText,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )

                                // Render scrollable individual dishes with dynamic favorite buttons!
                                val dishes = remember(result.menuText) {
                                    result.menuText.split(",")
                                        .map { it.trim() }
                                        .filter { it.isNotEmpty() && it != "N/A" && !it.contains("menu not updated", ignoreCase = true) }
                                }
                                if (dishes.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(6.dp))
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
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class SearchRowData(
    val menuItem: MenuItem,
    val mealType: String,
    val menuText: String
)

private fun countMatches(item: MenuItem, query: String): Int {
    if (query.isBlank()) return 0
    var matches = 0
    val q = query.lowercase()
    if (item.breakfast.lowercase().contains(q)) matches++
    if (item.lunch.lowercase().contains(q)) matches++
    if (item.snacks.lowercase().contains(q)) matches++
    if (item.dinner.lowercase().contains(q)) matches++
    return matches
}
