package com.traceback.app.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.Work
import androidx.compose.ui.graphics.vector.ImageVector

/** Built-in category icon keys and their Material icons. */
object CategoryIcons {

    val options: List<Pair<String, ImageVector>> = listOf(
        "folder" to Icons.Filled.Folder,
        "document" to Icons.Filled.Description,
        "devices" to Icons.Filled.Devices,
        "key" to Icons.Filled.VpnKey,
        "label" to Icons.AutoMirrored.Filled.Label,
        "home" to Icons.Filled.Home,
        "book" to Icons.Filled.Book,
        "bag" to Icons.Filled.ShoppingBag,
        "star" to Icons.Filled.Star,
        "pets" to Icons.Filled.Pets,
        "work" to Icons.Filled.Work,
        "school" to Icons.Filled.School,
        "game" to Icons.Filled.SportsEsports,
        "food" to Icons.Filled.Restaurant,
        "health" to Icons.Filled.LocalHospital,
        "car" to Icons.Filled.DirectionsCar,
        "flight" to Icons.Filled.Flight,
        "clothing" to Icons.Filled.Checkroom,
        "tools" to Icons.Filled.Build,
        "money" to Icons.Filled.AttachMoney
    )

    private val byKey = options.toMap()

    fun icon(key: String): ImageVector = byKey[key] ?: Icons.AutoMirrored.Filled.Label
}
