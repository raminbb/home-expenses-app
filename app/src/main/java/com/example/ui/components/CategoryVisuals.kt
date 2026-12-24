package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Egg
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SetMeal
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

data class IconOption(val key: String, val label: String, val icon: ImageVector)

object CategoryVisuals {

    val iconOptions: List<IconOption> = listOf(
        IconOption("meat", "گوشت", Icons.Rounded.SetMeal),
        IconOption("poultry", "مرغ", Icons.Rounded.Egg),
        IconOption("fruit", "میوه", Icons.Rounded.Eco),
        IconOption("supermarket", "خرید", Icons.Rounded.ShoppingBasket),
        IconOption("rent", "خانه", Icons.Rounded.Home),
        IconOption("bill", "قبض", Icons.Rounded.ReceiptLong),
        IconOption("internet", "اینترنت", Icons.Rounded.Wifi),
        IconOption("clothing", "لباس", Icons.Rounded.Checkroom),
        IconOption("medical", "پزشکی", Icons.Rounded.LocalHospital),
        IconOption("unexpected", "متفرقه", Icons.Rounded.MoreHoriz),
        IconOption("food", "غذا", Icons.Rounded.Fastfood),
        IconOption("cafe", "کافه", Icons.Rounded.LocalCafe),
        IconOption("car", "حمل‌ونقل", Icons.Rounded.DirectionsCar),
        IconOption("energy", "انرژی", Icons.Rounded.ElectricBolt),
        IconOption("school", "آموزش", Icons.Rounded.School),
        IconOption("kids", "کودک", Icons.Rounded.ChildCare),
        IconOption("pets", "حیوان خانگی", Icons.Rounded.Pets),
        IconOption("other", "ویژه", Icons.Rounded.AutoAwesome)
    )

    private val iconMap: Map<String, ImageVector> = iconOptions.associate { it.key to it.icon }

    val colorPalette: List<Long> = listOf(
        0xFFDC2626L, // Red
        0xFFEA580CL, // Orange
        0xFFD97706L, // Amber
        0xFFCA8A04L, // Yellow-Gold
        0xFF16A34AL, // Green
        0xFF0D9488L, // Teal
        0xFF0284C7L, // Sky Blue
        0xFF2563EBL, // Royal Blue
        0xFF7C3AEDL, // Violet
        0xFF9333EAL, // Purple
        0xFFDB2777L, // Pink
        0xFFE11D48L, // Rose
        0xFF475569L, // Slate
        0xFF78716CL  // Warm Stone
    )

    fun iconFor(key: String): ImageVector = iconMap[key] ?: Icons.Rounded.MoreHoriz

    fun colorFor(hex: Long): Color = Color(hex)
}
