package com.maliyar.app.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.ui.graphics.vector.ImageVector

/** Category icon key -> vector icon. Unknown keys fall back to a generic icon. */
val CategoryIcons: Map<String, ImageVector> = linkedMapOf(
    "restaurant" to Icons.Rounded.Restaurant,
    "cart" to Icons.Rounded.ShoppingCart,
    "car" to Icons.Rounded.DirectionsCar,
    "home" to Icons.Rounded.Home,
    "health" to Icons.Rounded.LocalHospital,
    "fun" to Icons.Rounded.SportsEsports,
    "education" to Icons.Rounded.School,
    "bills" to Icons.AutoMirrored.Rounded.ReceiptLong,
    "clothes" to Icons.Rounded.Checkroom,
    "travel" to Icons.Rounded.Flight,
    "coffee" to Icons.Rounded.LocalCafe,
    "salary" to Icons.Rounded.Payments,
    "store" to Icons.Rounded.Storefront,
    "gift" to Icons.Rounded.CardGiftcard,
    "investment" to Icons.AutoMirrored.Rounded.TrendingUp,
    "wallet" to Icons.Rounded.AccountBalanceWallet,
    "phone" to Icons.Rounded.Smartphone,
    "gym" to Icons.Rounded.FitnessCenter,
    "pet" to Icons.Rounded.Pets,
    "transfer" to Icons.Rounded.SwapHoriz,
    "other" to Icons.Rounded.Category,
)

/** Keys offered in the category editor (the transfer icon is reserved for transfers). */
val CategoryIconKeys: List<String> = CategoryIcons.keys.filter { it != "transfer" }

fun categoryIcon(key: String): ImageVector = CategoryIcons[key] ?: Icons.Rounded.Category
