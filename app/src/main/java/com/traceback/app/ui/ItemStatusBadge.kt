package com.traceback.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.traceback.app.data.entity.ItemStatus

/** Compact colored badge for an item's current status. */
@Composable
fun ItemStatusBadge(
    status: ItemStatus,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val (container, content) = when (status) {
        ItemStatus.AVAILABLE -> scheme.tertiaryContainer to scheme.onTertiaryContainer
        ItemStatus.BORROWED -> scheme.primaryContainer to scheme.onPrimaryContainer
        ItemStatus.LOST -> scheme.errorContainer to scheme.onErrorContainer
        ItemStatus.STORED -> scheme.surfaceVariant to scheme.onSurfaceVariant
    }

    Surface(
        modifier = modifier,
        color = container,
        contentColor = content,
        shape = RoundedCornerShape(50)
    ) {
        Text(
            text = status.label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/** Dark-sheet variant that stays readable on the item viewer's black panel. */
@Composable
fun ItemStatusBadgeOnDark(
    status: ItemStatus,
    modifier: Modifier = Modifier
) {
    val (container, content) = when (status) {
        ItemStatus.AVAILABLE -> Color(0xFF1B5E20) to Color(0xFFB9F6CA)
        ItemStatus.BORROWED -> Color(0xFF0D47A1) to Color(0xFFBBDEFB)
        ItemStatus.LOST -> Color(0xFFB71C1C) to Color(0xFFFFCDD2)
        ItemStatus.STORED -> Color(0xFF37474F) to Color(0xFFCFD8DC)
    }

    Surface(
        modifier = modifier,
        color = container,
        contentColor = content,
        shape = RoundedCornerShape(50)
    ) {
        Text(
            text = status.label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold
        )
    }
}
