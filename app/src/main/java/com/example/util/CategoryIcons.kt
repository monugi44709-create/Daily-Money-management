package com.example.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Chair
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.Laptop
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Store
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.ui.graphics.vector.ImageVector

object CategoryIcons {
    val allSelectableKeys = listOf(
        "shopping_basket",
        "eco",
        "water_drop",
        "bolt",
        "local_fire_department",
        "wifi",
        "smartphone",
        "home",
        "handyman",
        "local_hospital",
        "medication",
        "school",
        "menu_book",
        "directions_bus",
        "local_gas_station",
        "shopping_bag",
        "checkroom",
        "kitchen",
        "chair",
        "movie",
        "celebration",
        "flight",
        "payments",
        "savings",
        "receipt_long",
        "category"
    )

    fun resolve(key: String): ImageVector = when (key) {
        "shopping_basket" -> Icons.Rounded.ShoppingBasket
        "eco" -> Icons.Rounded.Eco
        "water_drop" -> Icons.Rounded.WaterDrop
        "bolt" -> Icons.Rounded.Bolt
        "opacity" -> Icons.Rounded.Opacity
        "local_fire_department" -> Icons.Rounded.LocalFireDepartment
        "wifi" -> Icons.Rounded.Wifi
        "smartphone" -> Icons.Rounded.Smartphone
        "home" -> Icons.Rounded.Home
        "handyman" -> Icons.Rounded.Handyman
        "local_hospital" -> Icons.Rounded.LocalHospital
        "medication" -> Icons.Rounded.Medication
        "school" -> Icons.Rounded.School
        "menu_book" -> Icons.Rounded.MenuBook
        "directions_bus" -> Icons.Rounded.DirectionsBus
        "local_gas_station" -> Icons.Rounded.LocalGasStation
        "shopping_bag" -> Icons.Rounded.ShoppingBag
        "checkroom" -> Icons.Rounded.Checkroom
        "kitchen" -> Icons.Rounded.Kitchen
        "chair" -> Icons.Rounded.Chair
        "movie" -> Icons.Rounded.Movie
        "celebration" -> Icons.Rounded.Celebration
        "flight" -> Icons.Rounded.Flight
        "payments" -> Icons.Rounded.Payments
        "store" -> Icons.Rounded.Store
        "laptop" -> Icons.Rounded.Laptop
        "apartment" -> Icons.Rounded.Apartment
        "savings" -> Icons.Rounded.Savings
        "receipt_long" -> Icons.Rounded.ReceiptLong
        "wallet" -> Icons.Rounded.AccountBalanceWallet
        else -> Icons.Rounded.Category
    }
}
