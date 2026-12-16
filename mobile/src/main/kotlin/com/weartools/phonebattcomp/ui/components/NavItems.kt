package com.weartools.phonebattcomp.ui.components

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.weartools.phonebattcomp.R

sealed class Screen(
    val route: String,
    @StringRes val titleRes: Int,
    val icon: ImageVector,
    val unselectedIcon: ImageVector
) {
    data object Home : Screen("Home", R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home)
    data object Settings : Screen("Settings", R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings)
    data object About : Screen("About", R.string.nav_about, Icons.Rounded.Info, Icons.Outlined.Info)
}
