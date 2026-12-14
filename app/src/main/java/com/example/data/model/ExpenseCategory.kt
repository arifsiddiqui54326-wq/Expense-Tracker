package com.example.data.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

enum class ExpenseCategory(
    val label: String,
    val icon: ImageVector,
    val accentColorLight: Color,
    val accentColorDark: Color,
    val containerColorLight: Color,
    val containerColorDark: Color,
    val quickNotes: List<String>
) {
    FOOD(
        label = "Food",
        icon = Icons.Rounded.Restaurant,
        accentColorLight = Color(0xFFD95D39),
        accentColorDark = Color(0xFFFF9A7B),
        containerColorLight = Color(0xFFFFEAE3),
        containerColorDark = Color(0xFF472116),
        quickNotes = listOf("Groceries", "Lunch", "Coffee", "Dinner")
    ),
    TRAVEL(
        label = "Travel",
        icon = Icons.Rounded.DirectionsCar,
        accentColorLight = Color(0xFF2563EB),
        accentColorDark = Color(0xFF8BB4FF),
        containerColorLight = Color(0xFFE3EEFF),
        containerColorDark = Color(0xFF172B4D),
        quickNotes = listOf("Fuel", "Transit Pass", "Taxi / Ride", "Parking")
    ),
    SHOPPING(
        label = "Shopping",
        icon = Icons.Rounded.ShoppingBag,
        accentColorLight = Color(0xFF8E3B8E),
        accentColorDark = Color(0xFFE49CE4),
        containerColorLight = Color(0xFFF6E6F6),
        containerColorDark = Color(0xFF401B40),
        quickNotes = listOf("Clothing", "Home Goods", "Electronics", "Gifts")
    ),
    BILLS(
        label = "Bills",
        icon = Icons.Rounded.ReceiptLong,
        accentColorLight = Color(0xFFB7791F),
        accentColorDark = Color(0xFFF6C667),
        containerColorLight = Color(0xFFFFF3D6),
        containerColorDark = Color(0xFF433010),
        quickNotes = listOf("Electricity", "Internet", "Phone Bill", "Rent")
    ),
    OTHER(
        label = "Other",
        icon = Icons.Rounded.MoreHoriz,
        accentColorLight = Color(0xFF4A6B69),
        accentColorDark = Color(0xFF9AC2BF),
        containerColorLight = Color(0xFFE4EFEE),
        containerColorDark = Color(0xFF1F3332),
        quickNotes = listOf("Health", "Personal Care", "Subscriptions", "Misc")
    );

    fun accentColor(isDark: Boolean): Color = if (isDark) accentColorDark else accentColorLight
    fun containerColor(isDark: Boolean): Color = if (isDark) containerColorDark else containerColorLight

    companion object {
        fun fromName(name: String): ExpenseCategory =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: OTHER
    }
}
