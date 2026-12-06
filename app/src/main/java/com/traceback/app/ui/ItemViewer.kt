package com.traceback.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.traceback.app.data.entity.Category
import com.traceback.app.data.entity.Item
import com.traceback.app.data.entity.ItemHistory
import com.traceback.app.data.entity.Reminder
import com.traceback.app.data.image.ImageStorage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val PanelBackground = Color(0xFF1B1B1B)
private val PanelSecondaryText = Color(0xFFBDBDBD)
private val PanelMutedText = Color(0xFF8A8A8A)
private val TimelineLine = Color(0xFF3A3A3A)
private val DangerColor = Color(0xFFFF8A80)

/**
 * Full-screen item view: a zoomable photo with details, last-updated info,
 * the complete location timeline, and the Edit/Delete actions.
 */
@Composable
fun ItemViewerDialog(
    item: Item,
    category: Category?,
    imageStorage: ImageStorage,
    history: List<ItemHistory>,
    reminders: List<Reminder>,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val bitmap = remember(item.imagePath) {
        item.imagePath
            ?.let { imageStorage.file(it) }
            ?.let { ImagePreview.loadFile(it, maxSize = 2048) }
    }

    val timeline = remember(item, history) {
        ItemTimeline.events(item, history)
    }

    val relatedReminders = remember(reminders) {
        reminders.sortedWith(
            compareBy<Reminder> { it.isCompleted }
                .thenBy { it.reminderTime }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        // The viewer is black, so force light status/navigation bar icons while open.
        val view = LocalView.current
        DisposableEffect(view) {
            val window = (view.parent as? DialogWindowProvider)?.window
            val controller = window?.let { WindowCompat.getInsetsController(it, view) }
            val previousStatus = controller?.isAppearanceLightStatusBars
            val previousNavigation = controller?.isAppearanceLightNavigationBars
            controller?.isAppearanceLightStatusBars = false
            controller?.isAppearanceLightNavigationBars = false
            onDispose {
                if (previousStatus != null) {
                    controller?.isAppearanceLightStatusBars = previousStatus
                }
                if (previousNavigation != null) {
                    controller?.isAppearanceLightNavigationBars = previousNavigation
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close item",
                        tint = Color.White
                    )
                }
                Text(
                    text = item.name,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                if (bitmap != null) {
                    ZoomableImage(
                        bitmap = bitmap,
                        contentDescription = item.name,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = "No photo for this item",
                        color = Color.White
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PanelBackground)
                    .navigationBarsPadding()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = CategoryIcons.icon(category?.icon ?: "label"),
                            contentDescription = null,
                            tint = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = category?.name ?: "Uncategorized",
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.weight(1f)
                        )
                        ItemStatusBadgeOnDark(status = item.status)
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = item.location,
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Notes",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.description.ifBlank { "No notes added." },
                        color = PanelSecondaryText,
                        style = MaterialTheme.typography.bodySmall
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Last updated ${formatTimestamp(item.updatedAt)}",
                        color = PanelMutedText,
                        style = MaterialTheme.typography.labelSmall
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    HorizontalDivider(color = TimelineLine)

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Related reminders",
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    if (relatedReminders.isEmpty()) {
                        Text(
                            text = "No reminders linked to this item.",
                            color = PanelMutedText,
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        relatedReminders.forEach { reminder ->
                            RelatedReminderRow(reminder)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    HorizontalDivider(color = TimelineLine)

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Location history",
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    timeline.forEachIndexed { index, event ->
                        TimelineEventRow(
                            event = event,
                            isLast = index == timeline.lastIndex
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onEdit,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color.Black
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Edit")
                    }
                    OutlinedButton(
                        onClick = onDelete,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = DangerColor
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete")
                    }
                }
            }
        }
    }
}

@Composable
private fun RelatedReminderRow(reminder: Reminder) {
    val isOverdue = !reminder.isCompleted && reminder.reminderTime < System.currentTimeMillis()
    val status = when {
        reminder.isCompleted -> "Completed"
        isOverdue -> "Overdue"
        else -> "Pending"
    }
    val statusColor = when {
        reminder.isCompleted -> Color(0xFFB9F6CA)
        isOverdue -> DangerColor
        else -> PanelSecondaryText
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = reminder.title,
                color = Color.White,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = formatTimestamp(reminder.reminderTime),
                color = PanelMutedText,
                style = MaterialTheme.typography.labelSmall
            )
        }
        Text(
            text = status,
            color = statusColor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun TimelineEventRow(event: LocationEvent, isLast: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        Column(
            modifier = Modifier
                .width(14.dp)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .size(8.dp)
                    .background(
                        color = when (event.kind) {
                            LocationEvent.Kind.CURRENT -> Color.White
                            LocationEvent.Kind.MOVE -> PanelSecondaryText
                            LocationEvent.Kind.ADDED -> PanelMutedText
                        },
                        shape = CircleShape
                    )
            )
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .background(TimelineLine)
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.padding(bottom = 14.dp)) {
            Text(
                text = when (event.kind) {
                    LocationEvent.Kind.MOVE ->
                        "${event.previousLocation} → ${event.location}"
                    else -> event.location
                },
                color = Color.White,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = when (event.kind) {
                    LocationEvent.Kind.CURRENT -> "Current location"
                    LocationEvent.Kind.MOVE -> "Moved"
                    LocationEvent.Kind.ADDED -> "Added"
                },
                color = PanelMutedText,
                style = MaterialTheme.typography.labelSmall
            )
            Text(
                text = formatTimestamp(event.timestamp),
                color = PanelMutedText,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

private fun formatTimestamp(millis: Long): String {
    if (millis <= 0L) return "Unknown date"
    return SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.getDefault())
        .format(Date(millis))
}
