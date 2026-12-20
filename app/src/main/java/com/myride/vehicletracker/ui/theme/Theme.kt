package com.myride.vehicletracker.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.LocalCarWash
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.myride.vehicletracker.data.local.RecordCategories
import com.myride.vehicletracker.data.local.ThemeMode

object MyRideColors {
    val Emerald = Color(0xFF00C48C)
    val EmeraldDark = Color(0xFF059669)
    val TealAccent = Color(0xFF2DD4BF)
    val FuelAmber = Color(0xFFF59E0B)
    val EvCyan = Color(0xFF0EA5E9)
    val ServiceIndigo = Color(0xFF818CF8)
    val RepairRose = Color(0xFFFB7185)
    val InsurancePurple = Color(0xFFC084FC)
    val TaxSlate = Color(0xFF94A3B8)
    val TollOrange = Color(0xFFFB923C)
    val WashBlue = Color(0xFF38BDF8)
    val AccessoriesPink = Color(0xFFF472B6)
    val OtherTeal = Color(0xFF2DD4BF)
    val OverdueRed = Color(0xFFF87171)
    val DueSoonAmber = Color(0xFFFBBF24)
    val OnTrackGreen = Color(0xFF00C48C)
    val HeroNavy = Color(0xFF070F1C)
}

private val AmoledDarkColorScheme = darkColorScheme(
    primary = Color(0xFF2DD4BF),
    onPrimary = Color(0xFF002924),
    primaryContainer = Color(0xFF083B35),
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF002C3D),
    secondaryContainer = Color(0xFF0A3A54),
    onSecondaryContainer = Color(0xFFBAE6FD),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF3B2500),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF0B0F17),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF151C28),
    onSurfaceVariant = Color(0xFF94A3B8),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF080C12),
    surfaceContainer = Color(0xFF0B0F17),
    surfaceContainerHigh = Color(0xFF121824),
    surfaceContainerHighest = Color(0xFF1A2232),
    outline = Color(0xFF263143),
    outlineVariant = Color(0xFF1A2230),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF0D9488),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = Color(0xFF042F2E),
    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF082F49),
    tertiary = Color(0xFFD97706),
    onTertiary = Color.White,
    background = Color(0xFFF3F6FB),
    onBackground = Color(0xFF0F172A),
    surface = Color.White,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE8EEF6),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1),
    error = Color(0xFFDC2626)
)

@Composable
fun resolveDarkTheme(themeMode: ThemeMode): Boolean = when (themeMode) {
    ThemeMode.DARK -> true
    ThemeMode.LIGHT -> false
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
}

@Composable
fun MyRideTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val darkTheme = resolveDarkTheme(themeMode)
    MaterialTheme(
        colorScheme = if (darkTheme) AmoledDarkColorScheme else LightColorScheme,
        content = content
    )
}

fun categoryColor(category: String): Color = when (category) {
    RecordCategories.FUEL -> MyRideColors.FuelAmber
    RecordCategories.CHARGING -> MyRideColors.EvCyan
    RecordCategories.SERVICE -> MyRideColors.ServiceIndigo
    RecordCategories.REPAIR -> MyRideColors.RepairRose
    RecordCategories.INSURANCE -> MyRideColors.InsurancePurple
    RecordCategories.TAX -> MyRideColors.TaxSlate
    RecordCategories.TOLL_PARKING -> MyRideColors.TollOrange
    RecordCategories.WASH -> MyRideColors.WashBlue
    RecordCategories.ACCESSORIES -> MyRideColors.AccessoriesPink
    else -> MyRideColors.OtherTeal
}

fun categoryIcon(category: String): ImageVector = when (category) {
    RecordCategories.FUEL -> Icons.Rounded.LocalGasStation
    RecordCategories.CHARGING -> Icons.Rounded.ElectricBolt
    RecordCategories.SERVICE -> Icons.Rounded.Build
    RecordCategories.REPAIR -> Icons.Rounded.Handyman
    RecordCategories.INSURANCE -> Icons.Rounded.Security
    RecordCategories.TAX -> Icons.Rounded.VerifiedUser
    RecordCategories.TOLL_PARKING -> Icons.Rounded.LocalParking
    RecordCategories.WASH -> Icons.Rounded.LocalCarWash
    RecordCategories.ACCESSORIES -> Icons.Rounded.ShoppingBag
    else -> Icons.AutoMirrored.Rounded.ReceiptLong
}
