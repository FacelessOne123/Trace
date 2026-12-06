
package com.traceback.app

import android.os.Bundle
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.lifecycle.ViewModelProvider
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.traceback.app.data.database.DatabaseProvider
import com.traceback.app.data.entity.Item
import com.traceback.app.data.entity.ItemStatus
import com.traceback.app.data.entity.Category
import com.traceback.app.data.entity.ItemHistory
import com.traceback.app.data.entity.NotificationHistory
import com.traceback.app.data.repository.ItemRepository
import com.traceback.app.data.backup.ExportManager
import com.traceback.app.data.backup.ImportManager
import com.traceback.app.data.image.ImageStorage
import com.traceback.app.update.AppUpdater
import com.traceback.app.viewmodel.ItemViewModel
import com.traceback.app.viewmodel.ItemViewModelFactory
import com.traceback.app.ui.theme.TraceBackTheme
import com.traceback.app.ui.CategoryFilter
import com.traceback.app.ui.CategoryIcons
import com.traceback.app.ui.ItemQuery
import com.traceback.app.ui.ItemSort
import com.traceback.app.ui.ItemWithCategory
import com.traceback.app.ui.ImagePreview
import com.traceback.app.ui.ItemThumbnail
import com.traceback.app.ui.ItemStatusBadge
import com.traceback.app.ui.ItemViewerDialog
import com.traceback.app.ui.LostItemsOverview
import com.traceback.app.ui.PhotoViewerDialog
import com.traceback.app.ui.StatsDashboard
import com.traceback.app.ui.DashboardStats
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.traceback.app.data.entity.Reminder
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import java.util.Calendar
import java.util.TimeZone
import com.traceback.app.notifications.NotificationHelper
import com.traceback.app.notifications.NotificationSettings
import com.traceback.app.notifications.ReminderAlertType
import com.traceback.app.notifications.ReminderNotificationSettings
import com.traceback.app.notifications.ReminderScheduler
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import android.content.ActivityNotFoundException
import android.widget.Toast
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.width
import androidx.compose.material3.TextButton
import java.util.Locale

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val database = DatabaseProvider.getDatabase(applicationContext)
        val repository = ItemRepository(
        database.itemDao(),
        database.itemHistoryDao(),
        database.reminderDao(),
        database.notificationHistoryDao(),
        database.categoryDao()
)
        val factory = ItemViewModelFactory(repository, ImageStorage(applicationContext))

        val itemViewModel = ViewModelProvider(
            this,
            factory
        )[ItemViewModel::class.java]
        NotificationHelper.ensureChannel(this)
        setContent {
            TraceBackTheme {
                TraceBackApp(itemViewModel)
            }
        }
    }
}

@Composable
fun TraceBackApp(itemViewModel: ItemViewModel) {

    val context = LocalContext.current

    val imageStorage = remember { ImageStorage(context) }

    val notificationPermissionLauncher =
    rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        // Permission result is handled here.
    }
    var selectedTab by rememberSaveable {
        mutableStateOf("Home")
    }

    var showAddScreen by rememberSaveable {
        mutableStateOf(false)
    }

    var showCategories by rememberSaveable {
        mutableStateOf(false)
    }

    var selectedReminder by remember {
        mutableStateOf<Reminder?>(null)
    }

    var selectedItem by remember {
        mutableStateOf<Item?>(null)
    }

    BackHandler(
        enabled = showAddScreen || showCategories || selectedItem != null || selectedReminder != null
    ) {
        when {
            selectedReminder != null -> {
                selectedReminder = null
            }
            selectedItem != null -> {
                selectedItem = null
            }
            showCategories -> {
                showCategories = false
            }
            else -> {
                showAddScreen = false
            }
        }
    }

    val belongings by itemViewModel.allItems.collectAsState(
        initial = emptyList()
    )

    val categories by itemViewModel.allCategories.collectAsState(
        initial = emptyList()
    )

    val history by itemViewModel.allHistory.collectAsState(
    initial = emptyList()
)

    val notificationHistory by itemViewModel.allNotificationHistory.collectAsState(
    initial = emptyList()
)

    val reminders by itemViewModel.allReminders.collectAsState(
    initial = emptyList()
)

    LaunchedEffect(reminders) {
        reminders.forEach { reminder ->
            ReminderScheduler.schedule(context, reminder)
        }
    }

    Scaffold(
        bottomBar = {
            if (!showAddScreen && !showCategories && selectedItem == null && selectedReminder == null) {
                NavigationBar {
                    listOf("Home", "History", "Reminders", "Settings").forEach { tab ->
                        NavigationBarItem(
                            selected = selectedTab == tab,
                            onClick = {
                                selectedTab = tab
                                if (
                                    tab == "Reminders" &&
                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) != PackageManager.PERMISSION_GRANTED
                                ) {
                                    notificationPermissionLauncher.launch(
                                        Manifest.permission.POST_NOTIFICATIONS
                                    )
                                }
                            },
                            icon = {
                                Text(
                                    when (tab) {
                                        "Home" -> "⌂"
                                        "History" -> "↶"
                                        "Reminders" -> "◷"
                                        else -> "*"
                                    }
                                )
                            },
                            label = { Text(tab) }
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (
                !showAddScreen &&
                !showCategories &&
                selectedItem == null &&
                selectedReminder == null &&
                selectedTab == "Home"
            ) {
                FloatingActionButton(
                    onClick = { showAddScreen = true }
                ) {
                    Text("+")
                }
            }
        }
    ) { innerPadding ->

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val reminderToShow = selectedReminder
            if (reminderToShow != null) {
                ReminderDetailScreen(
                    reminder = reminderToShow,
                    belongings = belongings,
                    imageStorage = imageStorage,
                    onBack = {
                        selectedReminder = null
                    }
                )
            } else if (selectedItem != null) {
    AddItemScreen(
        itemToEdit = selectedItem,
        categories = categories,
        imageStorage = imageStorage,
        onCreateCategory = { name, icon ->
            itemViewModel.insertCategory(Category(name = name, icon = icon))
        },
        onBack = {
            selectedItem = null
        },
        onSave = { item, pendingImage, removeImage, tempFile ->
            itemViewModel.saveItem(
                item = item,
                pendingImage = pendingImage,
                removeImage = removeImage,
                isNew = false,
                tempFile = tempFile
            ) {
                selectedItem = null
            }
        }
    )
} else if (showCategories) {
    CategoryScreen(
        categories = categories,
        onBack = { showCategories = false },
        onAdd = { name, icon ->
            itemViewModel.insertCategory(Category(name = name, icon = icon))
        },
        onUpdate = { category ->
            itemViewModel.updateCategory(category)
        },
        onDelete = { category ->
            itemViewModel.deleteCategory(category)
        }
    )
} else if (showAddScreen) {
    AddItemScreen(
        categories = categories,
        imageStorage = imageStorage,
        onCreateCategory = { name, icon ->
            itemViewModel.insertCategory(Category(name = name, icon = icon))
        },
        onBack = {
            showAddScreen = false
        },
        onSave = { item, pendingImage, removeImage, tempFile ->
            itemViewModel.saveItem(
                item = item,
                pendingImage = pendingImage,
                removeImage = removeImage,
                isNew = true,
                tempFile = tempFile
            ) {
                showAddScreen = false
                selectedTab = "Home"
            }
        }
    )
} else {
    when (selectedTab) {
        "Home" -> HomeScreen(
            belongings = belongings,
            categories = categories,
            history = history,
            reminders = reminders,
            imageStorage = imageStorage,
            onEdit = { item ->
                selectedItem = item
            },
            onDelete = { item ->
                itemViewModel.deleteItem(item)
            }
        )
        "History" -> HistoryScreen(
            history = history,
            notificationHistory = notificationHistory,
            onClearNotificationHistory = {
                itemViewModel.clearNotificationHistory()
            }
        )
        
        "Reminders" -> ReminderScreen(
            reminders = reminders,
            belongings = belongings,
            imageStorage = imageStorage,
            onAddReminder = { reminder ->
                if (
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    notificationPermissionLauncher.launch(
                        Manifest.permission.POST_NOTIFICATIONS
                    )
                }

                itemViewModel.insertReminder(reminder) { savedReminder ->
                    ReminderScheduler.schedule(context, savedReminder)
                }
            },

            onUpdateReminder = { reminder ->
            itemViewModel.updateReminder(reminder)

            ReminderScheduler.cancel(context, reminder.id)
            ReminderScheduler.schedule(context, reminder)
},
            onToggleComplete = { reminder ->
                val updatedReminder = reminder.copy(
                    isCompleted = !reminder.isCompleted
                )

                itemViewModel.updateReminder(updatedReminder)

                if (updatedReminder.isCompleted) {
                    ReminderScheduler.cancel(context, reminder.id)
                } else {
                    ReminderScheduler.schedule(context, updatedReminder)
                }
            },
            onDelete = { reminder ->
                itemViewModel.deleteReminder(reminder)
                ReminderScheduler.cancel(context, reminder.id)
            },
            onViewReminder = { reminder ->
                selectedReminder = reminder
            }
        )
        "Settings" -> SettingsScreen(
            title = "Settings",
            onManageCategories = { showCategories = true }
        )
}

    }
    }
}
}

@Composable
fun HomeScreen(
    belongings: List<Item>,
    categories: List<Category>,
    history: List<ItemHistory>,
    reminders: List<Reminder>,
    imageStorage: ImageStorage,
    onEdit: (Item) -> Unit,
    onDelete: (Item) -> Unit
) {

    var searchQuery by rememberSaveable {
        mutableStateOf("")
    }

    var sort by remember { mutableStateOf(ItemSort.ADDED_NEWEST) }
    var filter by remember { mutableStateOf<CategoryFilter>(CategoryFilter.All) }
    var sortMenuExpanded by remember { mutableStateOf(false) }

    var itemToDelete by remember {
        mutableStateOf<Item?>(null)
    }

    var viewedItem by remember {
        mutableStateOf<Item?>(null)
    }

    val results = ItemQuery.filterAndSort(
        items = belongings,
        categories = categories,
        search = searchQuery,
        filter = filter,
        sort = sort
    )
    val groups = ItemQuery.group(results)
    val lostItems = belongings.filter { it.status == ItemStatus.LOST }
    val dashboardStats = DashboardStats.from(belongings, reminders)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "home-header") {
            Column {
                Text(
                    text = "TraceBack",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Never forget where you put your things.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item(key = "dashboard") {
            StatsDashboard(stats = dashboardStats)
        }

        if (lostItems.isNotEmpty()) {
            item(key = "lost-overview") {
                LostItemsOverview(
                    lostItems = lostItems,
                    imageStorage = imageStorage,
                    onClick = { viewedItem = it }
                )
            }
        }

        item(key = "search") {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text("Search name, location, details, or category")
                },
                singleLine = true
            )
        }

        item(key = "filters") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = filter == CategoryFilter.All,
                        onClick = { filter = CategoryFilter.All },
                        label = { Text("All") }
                    )
                }
                items(categories, key = { it.id }) { category ->
                    FilterChip(
                        selected = filter == CategoryFilter.Category(category.id),
                        onClick = { filter = CategoryFilter.Category(category.id) },
                        label = { Text(category.name) }
                    )
                }
                item {
                    FilterChip(
                        selected = filter == CategoryFilter.Uncategorized,
                        onClick = { filter = CategoryFilter.Uncategorized },
                        label = { Text("Uncategorized") }
                    )
                }
            }
        }

        item(key = "belongings-header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "My Belongings (${results.size})",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )

                Box {
                    TextButton(onClick = { sortMenuExpanded = true }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Sort,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Sort: ${sort.shortLabel}",
                            maxLines = 1
                        )
                    }
                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false }
                    ) {
                        ItemSort.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label) },
                                onClick = {
                                    sort = option
                                    sortMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        }

        if (results.isEmpty()) {
            item(key = "empty") {
                Text(
                    text = "No belongings found.",
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            }
        } else {
            groups.forEach { group ->
                item(key = "header-${group.category?.id ?: "none"}") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = CategoryIcons.icon(
                                group.category?.icon ?: "label"
                            ),
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = group.category?.name ?: "Uncategorized",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "(${group.items.size})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                items(group.items, key = { it.item.id }) { entry ->
                    ItemCard(
                        item = entry.item,
                        category = entry.category,
                        imageStorage = imageStorage,
                        onClick = { viewedItem = entry.item }
                    )
                }
            }

            item(key = "bottom-spacer") {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    viewedItem?.let { item ->
        ItemViewerDialog(
            item = item,
            category = categories.firstOrNull { it.id == item.categoryId },
            imageStorage = imageStorage,
            history = history.filter { it.itemId == item.id },
            reminders = reminders.filter { it.itemId == item.id },
            onDismiss = { viewedItem = null },
            onEdit = {
                viewedItem = null
                onEdit(item)
            },
            onDelete = {
                viewedItem = null
                itemToDelete = item
            }
        )
    }

    if (itemToDelete != null) {
        AlertDialog(
            onDismissRequest = {
                itemToDelete = null
            },
            title = {
                Text("Delete Belonging?")
            },
            text = {
                Text(
                    "Are you sure you want to delete ${itemToDelete?.name}? This action cannot be undone."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        itemToDelete?.let { item ->
                            onDelete(item)
                        }
                        itemToDelete = null
                    }
                ) {
                    Text(
                        "Delete",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        itemToDelete = null
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}


@Composable
fun ItemCard(
    item: Item,
    category: Category? = null,
    imageStorage: ImageStorage? = null,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            if (imageStorage != null && !item.imagePath.isNullOrBlank()) {
                ItemThumbnail(
                    imagePath = item.imagePath,
                    imageStorage = imageStorage,
                    size = 72.dp,
                    contentDescription = item.name
                )
                Spacer(modifier = Modifier.width(12.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = CategoryIcons.icon(category?.icon ?: "label"),
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = category?.name ?: "Uncategorized",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    ItemStatusBadge(status = item.status)
                }

                Text("📍 ${item.location}")
                Text(
                    text = item.description,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (item.updatedAt > 0L) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Last updated ${
                            SimpleDateFormat(
                                "MMM dd, yyyy",
                                Locale.getDefault()
                            ).format(Date(item.updatedAt))
                        }",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}


@Composable
fun AddItemScreen(
    itemToEdit: Item? = null,
    categories: List<Category> = emptyList(),
    imageStorage: ImageStorage,
    onCreateCategory: (String, String) -> Unit = { _, _ -> },
    onBack: () -> Unit,
    onSave: (Item, Uri?, Boolean, File?) -> Unit
){ 

    var name by rememberSaveable(itemToEdit?.id) {
    mutableStateOf(itemToEdit?.name ?: "")
}

var location by rememberSaveable(itemToEdit?.id) {
    mutableStateOf(itemToEdit?.location ?: "")
}

var description by rememberSaveable(itemToEdit?.id) {
    mutableStateOf(itemToEdit?.description ?: "")
}

var selectedCategoryId by rememberSaveable(itemToEdit?.id) {
    mutableStateOf(itemToEdit?.categoryId)
}

var selectedStatus by rememberSaveable(itemToEdit?.id) {
    mutableStateOf(itemToEdit?.status ?: ItemStatus.STORED)
}

var showCategoryPicker by remember { mutableStateOf(false) }
var showNewCategory by remember { mutableStateOf(false) }
var statusMenuExpanded by remember { mutableStateOf(false) }

val context = LocalContext.current
var pendingImageUri by remember { mutableStateOf<Uri?>(null) }
var removeImage by remember { mutableStateOf(false) }
var pendingCaptureFile by remember { mutableStateOf<File?>(null) }
var captureTargetFile by remember { mutableStateOf<File?>(null) }
var showFullPhoto by remember { mutableStateOf(false) }
val existingImagePath = itemToEdit?.imagePath

val imagePicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
) { uri ->
    if (uri != null) {
        pendingCaptureFile?.delete()
        pendingCaptureFile = null
        pendingImageUri = uri
        removeImage = false
    }
}

val cameraLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.TakePicture()
) { success ->
    val target = captureTargetFile
    if (success && target != null) {
        pendingImageUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            target
        )
        pendingCaptureFile = target
        removeImage = false
    } else {
        target?.delete()
    }
    captureTargetFile = null
}

val previewBitmap = remember(pendingImageUri, existingImagePath, removeImage) {
    when {
        pendingImageUri != null ->
            ImagePreview.loadUri(context, pendingImageUri!!)
        !removeImage && existingImagePath != null ->
            imageStorage.file(existingImagePath)?.let { ImagePreview.loadFile(it) }
        else -> null
    }
}

val selectedCategory = categories.firstOrNull { it.id == selectedCategoryId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {

        TextButton(onClick = onBack) {
            Text("← Back")
        }

        Text(
            text = if (itemToEdit == null) "Add Belonging" else "Edit Belonging",
        )

        Spacer(modifier = Modifier.height(24.dp))

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Item Name") },
            placeholder = { Text("Example: House Keys") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = location,
            onValueChange = { location = it },
            label = { Text("Location") },
            placeholder = { Text("Example: Bedroom") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Notes") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Photo",
            style = MaterialTheme.typography.titleSmall
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (previewBitmap != null) {
            Image(
                bitmap = previewBitmap,
                contentDescription = "Item photo preview",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showFullPhoto = true },
                contentScale = ContentScale.Crop
            )
            Text(
                text = "Tap photo to view full size",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    try {
                        val dir = File(context.cacheDir, "captures").apply { mkdirs() }
                        val file = File(
                            dir,
                            "capture_${System.currentTimeMillis()}.jpg"
                        )
                        val uri = FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            file
                        )
                        pendingCaptureFile?.delete()
                        pendingCaptureFile = null
                        pendingImageUri = null
                        captureTargetFile = file
                        cameraLauncher.launch(uri)
                    } catch (error: ActivityNotFoundException) {
                        captureTargetFile = null
                        Toast.makeText(
                            context,
                            "No camera app available.",
                            Toast.LENGTH_SHORT
                        ).show()
                    } catch (error: Exception) {
                        captureTargetFile = null
                        Toast.makeText(
                            context,
                            "Could not open the camera.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            ) {
                Text("📷 Camera")
            }

            OutlinedButton(
                onClick = {
                    pendingCaptureFile?.delete()
                    pendingCaptureFile = null
                    pendingImageUri = null
                    imagePicker.launch(
                        PickVisualMediaRequest(
                            ActivityResultContracts.PickVisualMedia.ImageOnly
                        )
                    )
                }
            ) {
                Text("Gallery")
            }

            if (previewBitmap != null) {
                TextButton(
                    onClick = {
                        pendingImageUri = null
                        pendingCaptureFile?.delete()
                        pendingCaptureFile = null
                        removeImage = existingImagePath != null
                    }
                ) {
                    Text("Remove")
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Category",
            style = MaterialTheme.typography.titleSmall
        )

        Spacer(modifier = Modifier.height(4.dp))

        OutlinedButton(
            onClick = { showCategoryPicker = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = CategoryIcons.icon(selectedCategory?.icon ?: "label"),
                contentDescription = null
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(selectedCategory?.name ?: "Uncategorized")
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Status",
            style = MaterialTheme.typography.titleSmall
        )

        Spacer(modifier = Modifier.height(4.dp))

        Box {
            OutlinedButton(
                onClick = { statusMenuExpanded = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                ItemStatusBadge(status = selectedStatus)
                Spacer(modifier = Modifier.width(8.dp))
                Text(selectedStatus.label)
            }
            DropdownMenu(
                expanded = statusMenuExpanded,
                onDismissRequest = { statusMenuExpanded = false }
            ) {
                ItemStatus.entries.forEach { status ->
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ItemStatusBadge(status = status)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(status.label)
                            }
                        },
                        onClick = {
                            selectedStatus = status
                            statusMenuExpanded = false
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                onSave(
                    Item(
            id = itemToEdit?.id ?: 0,
            name = name.trim(),
            location = location.trim(),
            description = description.trim(),
            categoryId = selectedCategoryId,
            createdAt = itemToEdit?.createdAt ?: System.currentTimeMillis(),
            updatedAt = itemToEdit?.updatedAt ?: 0L,
            imagePath = existingImagePath,
            status = selectedStatus
),
                    pendingImageUri,
                    removeImage,
                    pendingCaptureFile
                )
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = name.isNotBlank() && location.isNotBlank()
        ) {
            Text("Save Belonging")
        }
    }

    if (showCategoryPicker) {
        CategoryPickerDialog(
            categories = categories,
            selectedId = selectedCategoryId,
            onSelect = {
                selectedCategoryId = it
                showCategoryPicker = false
            },
            onCreate = {
                showCategoryPicker = false
                showNewCategory = true
            },
            onDismiss = { showCategoryPicker = false }
        )
    }

    if (showNewCategory) {
        CategoryEditorDialog(
            initial = null,
            onDismiss = { showNewCategory = false },
            onSave = { newName, icon ->
                onCreateCategory(newName.trim(), icon)
                showNewCategory = false
            }
        )
    }

    if (showFullPhoto && previewBitmap != null) {
        PhotoViewerDialog(
            bitmap = previewBitmap,
            title = name.ifBlank { "Item photo" },
            onDismiss = { showFullPhoto = false }
        )
    }
}


@Composable
fun CategoryScreen(
    categories: List<Category>,
    onBack: () -> Unit,
    onAdd: (String, String) -> Unit,
    onUpdate: (Category) -> Unit,
    onDelete: (Category) -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Category?>(null) }
    var deleting by remember { mutableStateOf<Category?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) {
                Text("← Back")
            }
            Spacer(modifier = Modifier.weight(1f))
            Button(onClick = { showAdd = true }) {
                Text("＋ New")
            }
        }

        Text(
            text = "Categories",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Group your belongings by category.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (categories.isEmpty()) {
            Text("No categories yet. Create one to start grouping.")
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categories, key = { it.id }) { category ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = CategoryIcons.icon(category.icon),
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = category.name,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { editing = category }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit")
                            }
                            IconButton(onClick = { deleting = category }) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = "Delete",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        CategoryEditorDialog(
            initial = null,
            onDismiss = { showAdd = false },
            onSave = { name, icon ->
                onAdd(name.trim(), icon)
                showAdd = false
            }
        )
    }

    editing?.let { category ->
        CategoryEditorDialog(
            initial = category,
            onDismiss = { editing = null },
            onSave = { name, icon ->
                onUpdate(category.copy(name = name.trim(), icon = icon))
                editing = null
            }
        )
    }

    deleting?.let { category ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete category?") },
            text = {
                Text(
                    "Items in \"${category.name}\" will become Uncategorized."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete(category)
                        deleting = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}


@Composable
private fun CategoryPickerDialog(
    categories: List<Category>,
    selectedId: Int?,
    onSelect: (Int?) -> Unit,
    onCreate: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose category") },
        text = {
            Column {
                LazyColumn(modifier = Modifier.heightIn(max = 280.dp)) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(null) }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = CategoryIcons.icon("label"),
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Uncategorized", modifier = Modifier.weight(1f))
                            if (selectedId == null) {
                                Text("✓")
                            }
                        }
                    }
                    items(categories, key = { it.id }) { category ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(category.id) }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = CategoryIcons.icon(category.icon),
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = category.name,
                                modifier = Modifier.weight(1f)
                            )
                            if (selectedId == category.id) {
                                Text("✓")
                            }
                        }
                    }
                }

                TextButton(onClick = onCreate) {
                    Text("＋ New category")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}


@Composable
private fun CategoryEditorDialog(
    initial: Category? = null,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var icon by remember {
        mutableStateOf(initial?.icon ?: CategoryIcons.options.first().first)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (initial == null) "New category" else "Edit category")
        },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Icon",
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(modifier = Modifier.height(4.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(CategoryIcons.options, key = { it.first }) { (key, vector) ->
                        IconButton(onClick = { icon = key }) {
                            Icon(
                                imageVector = vector,
                                contentDescription = key,
                                tint = if (icon == key) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(name, icon) },
                enabled = name.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}


@Composable
fun HistoryScreen(
    history: List<ItemHistory>,
    notificationHistory: List<NotificationHistory>,
    onClearNotificationHistory: () -> Unit
) {
    val locale = LocalConfiguration.current.locales[0]
    var activeHistoryTab by rememberSaveable { mutableStateOf("Items") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {

        Text(
            text = "History",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Location changes and reminder notification activity.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = activeHistoryTab == "Items",
                onClick = { activeHistoryTab = "Items" },
                label = { Text("Items") }
            )
            FilterChip(
                selected = activeHistoryTab == "Notifications",
                onClick = { activeHistoryTab = "Notifications" },
                label = { Text("Notifications") }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (activeHistoryTab == "Items") {
            if (history.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No location changes recorded yet.")
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(history) { record ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp)
                            ) {

                                Text(
                                    text = record.itemName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Text("Previous: ${record.oldLocation}")

                                Text("New location: ${record.newLocation}")

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = SimpleDateFormat(
                                        "MMM dd, yyyy • hh:mm a",
                                        locale
                                    ).format(Date(record.changedAt)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        } else {
            if (notificationHistory.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No reminder notifications triggered yet.")
                }
            } else {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onClearNotificationHistory) {
                            Text("Clear history")
                        }
                    }

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(notificationHistory) { entry ->
                            val type = ReminderAlertType.from(entry.type)
                            val isOverdue = type == ReminderAlertType.OVERDUE

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = type.displayLabel,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (isOverdue) {
                                                MaterialTheme.colorScheme.error
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            }
                                        )

                                        Text(
                                            text = SimpleDateFormat(
                                                "MMM dd, yyyy • hh:mm a",
                                                locale
                                            ).format(Date(entry.triggeredAt)),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Text(
                                        text = entry.reminderTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Text(
                                        text = "Scheduled: " + SimpleDateFormat(
                                            "MMM dd, yyyy • hh:mm a",
                                            locale
                                        ).format(Date(entry.scheduledFor)),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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


@Composable
fun SettingsScreen(
    title: String,
    onManageCategories: () -> Unit = {}
) {

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentVersion = remember { AppUpdater.installedVersionName(context) }

    val database = remember { DatabaseProvider.getDatabase(context) }

    val exportManager = remember {
        ExportManager(
            context,
            ItemRepository(
                database.itemDao(),
                database.itemHistoryDao(),
                database.reminderDao(),
                database.notificationHistoryDao(),
                database.categoryDao()
            )
        )
    }
    val importManager = remember { ImportManager(context, database) }

    var exportStatus by remember { mutableStateOf<String?>(null) }
    var exportBusy by remember { mutableStateOf(false) }
    var importBusy by remember { mutableStateOf(false) }
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }
    var importResult by remember { mutableStateOf<ImportManager.ImportResult?>(null) }
    var importError by remember { mutableStateOf<String?>(null) }

    var encryptBackup by remember { mutableStateOf(false) }
    var showExportPasswordDialog by remember { mutableStateOf(false) }
    var pendingExportPassword by remember { mutableStateOf<CharArray?>(null) }

    var encryptedImportUri by remember { mutableStateOf<Uri?>(null) }
    var pendingImportPassword by remember { mutableStateOf<CharArray?>(null) }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val password = pendingExportPassword
        if (uri != null) {
            scope.launch {
                exportBusy = true
                exportStatus = "Saving backup…"
                val outcome = runCatching {
                    withContext(Dispatchers.IO) { exportManager.exportTo(uri, password) }
                }
                password?.fill('\u0000')
                pendingExportPassword = null
                outcome.onSuccess {
                    exportStatus = if (password != null) {
                        "Encrypted backup saved."
                    } else {
                        "Backup saved."
                    }
                }.onFailure {
                    exportStatus = it.message ?: "Could not save the backup."
                }
                exportBusy = false
            }
        } else {
            password?.fill('\u0000')
            pendingExportPassword = null
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                importBusy = true
                val encrypted = withContext(Dispatchers.IO) {
                    runCatching { importManager.isEncrypted(uri) }.getOrDefault(false)
                }
                importBusy = false
                if (encrypted) {
                    pendingImportPassword?.fill('\u0000')
                    pendingImportPassword = null
                    encryptedImportUri = uri
                } else {
                    pendingImportUri = uri
                }
            }
        }
    }

    fun runImport(uri: Uri) {
        if (importBusy) return
        val password = pendingImportPassword
        scope.launch {
            importBusy = true
            importResult = null
            importError = null
            val outcome = runCatching {
                withContext(Dispatchers.IO) { importManager.importFrom(uri, password) }
            }
            password?.fill('\u0000')
            pendingImportPassword = null
            outcome.onSuccess { result ->
                importResult = result
                database.reminderDao()
                    .getActiveReminders()
                    .first()
                    .forEach { ReminderScheduler.schedule(context, it) }
            }.onFailure {
                importError = it.message ?: "Could not import the backup."
            }
            importBusy = false
        }
    }

    var notificationSettings by remember {
        mutableStateOf(NotificationSettings.load(context))
    }

    fun applyNotificationSettings(updated: ReminderNotificationSettings) {
        notificationSettings = updated
        NotificationSettings.save(context, updated)
        NotificationHelper.ensureChannel(context)

        scope.launch {
            val active = DatabaseProvider.getDatabase(context)
                .reminderDao()
                .getActiveReminders()
                .first()

            if (updated.enabled) {
                active.forEach { ReminderScheduler.schedule(context, it) }
            } else {
                active.forEach { ReminderScheduler.cancel(context, it.id) }
            }
        }
    }

    var status by remember {
        mutableStateOf("Check GitHub for the latest TraceBack release.")
    }
    var busy by remember {
        mutableStateOf(false)
    }
    var progress by remember {
        mutableStateOf<Int?>(null)
    }
    var pendingApk by remember {
        mutableStateOf<File?>(null)
    }

    fun installPending() {
        val apk = pendingApk ?: return
        if (!AppUpdater.canInstallPackages(context)) {
            status = "Allow \"Install unknown apps\" for TraceBack, then tap Install update again."
            AppUpdater.openInstallPermissionSettings(context)
            return
        }
        AppUpdater.installApk(context, apk)
        status = "Installer opened. Follow the on-screen steps to finish updating."
    }

    fun checkAndInstall() {
        if (busy) return
        scope.launch {
            busy = true
            progress = null
            pendingApk = null
            status = "Checking GitHub for updates…"

            val result = withContext(Dispatchers.IO) {
                runCatching { AppUpdater.checkForUpdate(context) }
                    .getOrElse {
                        AppUpdater.CheckResult.Failure(
                            it.message ?: "Could not check for updates."
                        )
                    }
            }

            when (result) {
                is AppUpdater.CheckResult.UpToDate -> {
                    status = "TraceBack is up to date (v${result.currentVersion})."
                }

                is AppUpdater.CheckResult.Failure -> {
                    status = result.message
                }

                is AppUpdater.CheckResult.Available -> {
                    val update = result.update
                    status = "Downloading v${update.versionName}…"
                    progress = 0

                    val download = withContext(Dispatchers.IO) {
                        runCatching {
                            AppUpdater.downloadApk(context, update) { percent ->
                                progress = percent
                            }
                        }
                    }

                    download.onSuccess { apk ->
                        pendingApk = apk
                        progress = null
                        installPending()
                    }.onFailure { error ->
                        progress = null
                        status = error.message ?: "Download failed."
                    }
                }
            }

            busy = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {

        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "App information and updates.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(24.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {

                Text(
                    text = "App Updates",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text("Installed version: v$currentVersion")

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = status,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val currentProgress = progress
                if (currentProgress != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { currentProgress / 100f },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        if (pendingApk != null && !busy) {
                            installPending()
                        } else {
                            checkAndInstall()
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        when {
                            busy && currentProgress != null -> "Downloading… $currentProgress%"
                            busy -> "Checking…"
                            pendingApk != null -> "Install update"
                            else -> "Check for updates"
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "Reminder Notifications",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Customize how reminders notify you.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Reminder notifications")
                        Text(
                            text = "Alert me when a reminder is due",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = notificationSettings.enabled,
                        onCheckedChange = { checked ->
                            applyNotificationSettings(
                                notificationSettings.copy(enabled = checked)
                            )
                        }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Notification sound")
                    Switch(
                        checked = notificationSettings.sound,
                        onCheckedChange = { checked ->
                            applyNotificationSettings(
                                notificationSettings.copy(sound = checked)
                            )
                        }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Vibration")
                    Switch(
                        checked = notificationSettings.vibration,
                        onCheckedChange = { checked ->
                            applyNotificationSettings(
                                notificationSettings.copy(vibration = checked)
                            )
                        }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Notification priority",
                    style = MaterialTheme.typography.titleSmall
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReminderNotificationSettings.PRIORITIES.forEach { option ->
                        FilterChip(
                            selected = notificationSettings.priority == option,
                            onClick = {
                                applyNotificationSettings(
                                    notificationSettings.copy(priority = option)
                                )
                            },
                            label = { Text(option) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Upcoming alerts")
                        Text(
                            text = "Notify before a reminder is due",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = notificationSettings.upcomingEnabled,
                        onCheckedChange = { checked ->
                            applyNotificationSettings(
                                notificationSettings.copy(upcomingEnabled = checked)
                            )
                        }
                    )
                }

                if (notificationSettings.upcomingEnabled) {
                    Spacer(modifier = Modifier.height(4.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReminderNotificationSettings.UPCOMING_LEAD_OPTIONS.forEach { option ->
                            FilterChip(
                                selected = notificationSettings.upcomingLeadMinutes == option,
                                onClick = {
                                    applyNotificationSettings(
                                        notificationSettings.copy(upcomingLeadMinutes = option)
                                    )
                                },
                                label = { Text("$option min") }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Overdue alerts")
                        Text(
                            text = "Notify when an incomplete reminder is overdue",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = notificationSettings.overdueEnabled,
                        onCheckedChange = { checked ->
                            applyNotificationSettings(
                                notificationSettings.copy(overdueEnabled = checked)
                            )
                        }
                    )
                }

                if (notificationSettings.overdueEnabled) {
                    Spacer(modifier = Modifier.height(4.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReminderNotificationSettings.OVERDUE_DELAY_OPTIONS.forEach { option ->
                            FilterChip(
                                selected = notificationSettings.overdueDelayMinutes == option,
                                onClick = {
                                    applyNotificationSettings(
                                        notificationSettings.copy(overdueDelayMinutes = option)
                                    )
                                },
                                label = { Text("$option min") }
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "Categories",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Create and manage the categories used to group belongings.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = onManageCategories,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Manage categories")
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "Backup",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Export all your data as a JSON file, or restore a previous backup.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Encrypt backup")
                        Text(
                            text = "Protect the file with a password (PBKDF2 + AES-256).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = encryptBackup,
                        onCheckedChange = { encryptBackup = it }
                    )
                }

                val message = exportStatus
                if (message != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = message,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        if (encryptBackup) {
                            showExportPasswordDialog = true
                        } else {
                            createBackupLauncher.launch(exportManager.suggestedFileName())
                        }
                    },
                    enabled = !exportBusy && !importBusy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (exportBusy) "Saving…" else "Export backup")
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = {
                        importBackupLauncher.launch(
                            arrayOf(
                                "application/json",
                                "text/plain",
                                "application/octet-stream"
                            )
                        )
                    },
                    enabled = !exportBusy && !importBusy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (importBusy) "Importing…" else "Import backup")
                }
            }
        }
    }

    val confirmationUri = pendingImportUri
    if (confirmationUri != null) {
        AlertDialog(
            onDismissRequest = {
                pendingImportUri = null
                pendingImportPassword?.fill('\u0000')
                pendingImportPassword = null
            },
            title = { Text("Restore backup?") },
            text = {
                Text(
                    "This replaces all current data with the selected backup. " +
                        "This action cannot be undone."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingImportUri = null
                        runImport(confirmationUri)
                    }
                ) {
                    Text("Restore")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pendingImportUri = null
                        pendingImportPassword?.fill('\u0000')
                        pendingImportPassword = null
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showExportPasswordDialog) {
        ExportPasswordDialog(
            onDismiss = { showExportPasswordDialog = false },
            onConfirm = { password ->
                showExportPasswordDialog = false
                pendingExportPassword = password
                createBackupLauncher.launch(exportManager.suggestedFileName())
            }
        )
    }

    val encryptedUri = encryptedImportUri
    if (encryptedUri != null) {
        ImportPasswordDialog(
            onDismiss = { encryptedImportUri = null },
            onConfirm = { password ->
                encryptedImportUri = null
                pendingImportPassword?.fill('\u0000')
                pendingImportPassword = password
                pendingImportUri = encryptedUri
            }
        )
    }

    val result = importResult
    if (result != null) {
        AlertDialog(
            onDismissRequest = { importResult = null },
            title = { Text("Import complete") },
            text = {
                Column {
                    Text("Belongings: ${result.items}")
                    Text("History entries: ${result.itemHistory}")
                    Text("Reminders: ${result.reminders}")
                    Text("Notifications: ${result.notifications}")
                    Text("Categories: ${result.categories}")

                    if (result.warnings.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Warnings:", fontWeight = FontWeight.Bold)
                        result.warnings.forEach { warning ->
                            Text("• $warning")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { importResult = null }) {
                    Text("OK")
                }
            }
        )
    }

    val error = importError
    if (error != null) {
        AlertDialog(
            onDismissRequest = { importError = null },
            title = { Text("Import failed") },
            text = { Text(error) },
            confirmButton = {
                TextButton(onClick = { importError = null }) {
                    Text("OK")
                }
            }
        )
    }
}


@Composable
private fun ExportPasswordDialog(
    onDismiss: () -> Unit,
    onConfirm: (CharArray) -> Unit
) {
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    val tooShort = password.isNotEmpty() && password.length < 8
    val mismatch = confirmation.isNotEmpty() && confirmation != password
    val canConfirm = password.length >= 8 && confirmation == password

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Encrypt backup") },
        text = {
            Column {
                Text("Choose a password. You will need it to restore this backup.")
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = confirmation,
                    onValueChange = { confirmation = it },
                    label = { Text("Confirm password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                when {
                    tooShort -> {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Use at least 8 characters.",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    mismatch -> {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Passwords do not match.",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(password.toCharArray()) },
                enabled = canConfirm
            ) {
                Text("Encrypt & save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}


@Composable
private fun ImportPasswordDialog(
    onDismiss: () -> Unit,
    onConfirm: (CharArray) -> Unit
) {
    var password by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Encrypted backup") },
        text = {
            Column {
                Text("Enter the password used to encrypt this backup.")
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(password.toCharArray()) },
                enabled = password.isNotEmpty()
            ) {
                Text("Unlock")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}


private fun utcMidnightOf(year: Int, month: Int, day: Int): Long =
    Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(year, month, day, 0, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

private fun localDateParts(utcMillis: Long): Triple<Int, Int, Int> =
    Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = utcMillis
    }.let {
        Triple(
            it.get(Calendar.YEAR),
            it.get(Calendar.MONTH),
            it.get(Calendar.DAY_OF_MONTH)
        )
    }

private fun utcMidnightOfLocalDate(localMillis: Long): Long {
    val local = Calendar.getInstance().apply { timeInMillis = localMillis }
    return utcMidnightOf(
        local.get(Calendar.YEAR),
        local.get(Calendar.MONTH),
        local.get(Calendar.DAY_OF_MONTH)
    )
}

private fun reminderTimeFrom(utcDateMillis: Long, hour: Int, minute: Int): Long {
    val (year, month, day) = localDateParts(utcDateMillis)
    return Calendar.getInstance().apply {
        clear()
        set(year, month, day, hour, minute, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

private fun Reminder.isOverdue(now: Long = System.currentTimeMillis()): Boolean =
    !isCompleted && reminderTime < now


@Composable
fun SummaryCard(
    label: String,
    count: Int,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: () -> Unit = {}
) {
    Card(
        modifier = modifier.clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderScreen(
    onUpdateReminder: (Reminder) -> Unit,
    reminders: List<Reminder>,
    belongings: List<Item>,
    imageStorage: ImageStorage,
    onAddReminder: (Reminder) -> Unit,
    onToggleComplete: (Reminder) -> Unit,
    onDelete: (Reminder) -> Unit,
    onViewReminder: (Reminder) -> Unit
) {
    val locale = LocalConfiguration.current.locales[0]
    var title by rememberSaveable { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var monthOffset by rememberSaveable {
    mutableIntStateOf(0)
}

    var selectedCalendarDate by rememberSaveable {
    mutableLongStateOf(System.currentTimeMillis())
}

    val initialSelectedDateMillis = remember {
        val today = Calendar.getInstance()
        Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                today.get(Calendar.YEAR),
                today.get(Calendar.MONTH),
                today.get(Calendar.DAY_OF_MONTH)
            )
        }.timeInMillis
    }

    val dateState = rememberDatePickerState(
        initialSelectedDateMillis = initialSelectedDateMillis
    )

    val now = remember { Calendar.getInstance() }
    val initialHour = remember { now.get(Calendar.HOUR_OF_DAY) }
    val initialMinute = remember { now.get(Calendar.MINUTE) }

    val currentTime = System.currentTimeMillis()

    val overdueReminders = reminders.count { it.isOverdue(currentTime) }

    val totalReminders = reminders.size
    val pendingReminders = reminders.count { !it.isCompleted }
    val completedReminders = reminders.count { it.isCompleted }

    var activeFilter by remember { mutableStateOf<String?>(null) }
    var showReminderForm by remember { mutableStateOf(false) }
    var selectedReminderForAction by remember { mutableStateOf<Reminder?>(null) }

    val selectedDayReminders = reminders.filter { reminder ->
        val reminderCalendar = Calendar.getInstance().apply {
            timeInMillis = reminder.reminderTime
        }

        val selectedCalendar = Calendar.getInstance().apply {
            timeInMillis = selectedCalendarDate
        }

        reminderCalendar.get(Calendar.YEAR) ==
            selectedCalendar.get(Calendar.YEAR) &&
        reminderCalendar.get(Calendar.MONTH) ==
            selectedCalendar.get(Calendar.MONTH) &&
        reminderCalendar.get(Calendar.DAY_OF_MONTH) ==
            selectedCalendar.get(Calendar.DAY_OF_MONTH)
    }

    val timeState = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute
    )

    var selectedDate by remember {
        mutableLongStateOf(initialSelectedDateMillis)
    }

    var selectedItemId by rememberSaveable {
    mutableStateOf<Int?>(null)
}

    var editingReminder by remember {
    mutableStateOf<Reminder?>(null)
}

    var showItemPicker by remember {
    mutableStateOf(false)
}

    var photoPreviewItem by remember {
        mutableStateOf<Item?>(null)
    }

    var reminderToDelete by remember {
    mutableStateOf<Reminder?>(null)
}

    var selectedHour by remember { mutableIntStateOf(initialHour) }
    var selectedMinute by remember { mutableIntStateOf(initialMinute) }
    val selectedDateText = remember(selectedDate, locale) {
        SimpleDateFormat("MMM dd, yyyy", locale).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date(selectedDate))
    }
    val selectedTimeText = remember(selectedHour, selectedMinute, locale) {
        val time = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, selectedHour)
            set(Calendar.MINUTE, selectedMinute)
        }.time
        SimpleDateFormat("hh:mm a", locale).format(time)
    }

    val activeReminders = when (activeFilter) {
        "Total" -> reminders
        "Pending" -> reminders.filter { !it.isCompleted }
        "Completed" -> reminders.filter { it.isCompleted }
        "Overdue" -> reminders.filter { it.isOverdue(currentTime) }
        else -> selectedDayReminders
    }

    val listHeader = when (activeFilter) {
        "Total" -> "Total reminders (${activeReminders.size})"
        "Pending" -> "Pending reminders (${activeReminders.size})"
        "Completed" -> "Completed reminders (${activeReminders.size})"
        "Overdue" -> "Overdue reminders (${activeReminders.size})"
        else -> "Reminders on ${
            SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                .format(Date(selectedCalendarDate))
        }"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Your Reminders",
                    style = MaterialTheme.typography.headlineMedium
                )
                Button(
                    onClick = {
                        editingReminder = null
                        title = ""
                        selectedItemId = null
                        selectedDate = utcMidnightOfLocalDate(selectedCalendarDate)
                        dateState.selectedDateMillis = selectedDate
                        val clock = Calendar.getInstance()
                        selectedHour = clock.get(Calendar.HOUR_OF_DAY)
                        selectedMinute = clock.get(Calendar.MINUTE)
                        timeState.hour = selectedHour
                        timeState.minute = selectedMinute
                        showReminderForm = true
                    }
                ) {
                    Text("＋ Add")
                }
            }
        }

        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    SummaryCard(
                        label = "Total",
                        count = totalReminders,
                        modifier = Modifier.width(110.dp),
                        selected = activeFilter == "Total",
                        onClick = {
                            activeFilter = if (activeFilter == "Total") null else "Total"
                        }
                    )
                }

                item {
                    SummaryCard(
                        label = "Pending",
                        count = pendingReminders,
                        modifier = Modifier.width(110.dp),
                        selected = activeFilter == "Pending",
                        onClick = {
                            activeFilter = if (activeFilter == "Pending") null else "Pending"
                        }
                    )
                }

                item {
                    SummaryCard(
                        label = "Completed",
                        count = completedReminders,
                        modifier = Modifier.width(110.dp),
                        selected = activeFilter == "Completed",
                        onClick = {
                            activeFilter = if (activeFilter == "Completed") null else "Completed"
                        }
                    )
                }

                item {
                    SummaryCard(
                        label = "Overdue",
                        count = overdueReminders,
                        modifier = Modifier.width(110.dp),
                        selected = activeFilter == "Overdue",
                        onClick = {
                            activeFilter = if (activeFilter == "Overdue") null else "Overdue"
                        }
                    )
                }
            }
        }

        item {
            val displayedMonth = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, monthOffset)
            }

            val monthLabel = SimpleDateFormat(
                "MMMM yyyy",
                Locale.getDefault()
            ).format(displayedMonth.time)

            val firstDayOffset =
                displayedMonth.get(Calendar.DAY_OF_WEEK) - 1

            val daysInMonth =
                displayedMonth.getActualMaximum(Calendar.DAY_OF_MONTH)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { monthOffset-- }) {
                        Text("Previous")
                    }

                    Text(
                        text = monthLabel,
                        style = MaterialTheme.typography.titleMedium
                    )

                    TextButton(onClick = { monthOffset++ }) {
                        Text("Next")
                    }
                }

                val weekdays = listOf(
                    "Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"
                )

                Row {
                    weekdays.forEach { day ->
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = day,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }

                val calendarDays = (0 until 42).map { index ->
                    val day = index - firstDayOffset + 1
                    if (day in 1..daysInMonth) day else 0
                }

                calendarDays.chunked(7).forEach { week ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        week.forEach { day ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .padding(2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (day == 0) {
                                    Text(" ")
                                } else {
                                    val dayCalendar =
                                        displayedMonth.clone() as Calendar

                                    dayCalendar.set(Calendar.DAY_OF_MONTH, day)

                                    val dayReminders = reminders.filter { reminder ->
                                        val reminderCalendar =
                                            Calendar.getInstance().apply {
                                                timeInMillis = reminder.reminderTime
                                            }

                                        reminderCalendar.get(Calendar.YEAR) ==
                                            dayCalendar.get(Calendar.YEAR) &&
                                        reminderCalendar.get(Calendar.MONTH) ==
                                            dayCalendar.get(Calendar.MONTH) &&
                                        reminderCalendar.get(Calendar.DAY_OF_MONTH) ==
                                            dayCalendar.get(Calendar.DAY_OF_MONTH)
                                    }

                                    val isSelected =
                                        Calendar.getInstance().let { selected ->
                                            selected.timeInMillis = selectedCalendarDate

                                            selected.get(Calendar.YEAR) ==
                                                dayCalendar.get(Calendar.YEAR) &&
                                            selected.get(Calendar.MONTH) ==
                                                dayCalendar.get(Calendar.MONTH) &&
                                            selected.get(Calendar.DAY_OF_MONTH) ==
                                                dayCalendar.get(Calendar.DAY_OF_MONTH)
                                        }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) {
                                                    MaterialTheme.colorScheme.primaryContainer
                                                } else {
                                                    Color.Transparent
                                                }
                                            )
                                            .clickable {
                                                selectedCalendarDate =
                                                    dayCalendar.timeInMillis
                                                activeFilter = null
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment =
                                                Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = day.toString(),
                                                color = if (isSelected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                }
                                            )

                                            if (dayReminders.isNotEmpty()) {
                                                Text(
                                                    text = "•",
                                                    color = MaterialTheme.colorScheme.primary,
                                                    style = MaterialTheme.typography.labelSmall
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

        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = listHeader,
                    style = MaterialTheme.typography.titleMedium
                )

                if (activeReminders.isEmpty()) {
                    Text(
                        text = "No reminders to show.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    activeReminders.forEach { reminder ->
                        val linkedItem = belongings.firstOrNull {
                            it.id == reminder.itemId
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable {
                                    selectedReminderForAction = reminder
                                }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = SimpleDateFormat(
                                            "hh:mm a",
                                            Locale.getDefault()
                                        ).format(Date(reminder.reminderTime)),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )

                                    Text(
                                        text = when {
                                            reminder.isCompleted -> "Completed"
                                            reminder.isOverdue() -> "Overdue"
                                            else -> "Pending"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (reminder.isOverdue()) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }

                                Text(
                                    text = reminder.title,
                                    style = MaterialTheme.typography.titleMedium
                                )

                                if (linkedItem != null) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.padding(top = 6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(
                                                horizontal = 8.dp,
                                                vertical = 4.dp
                                            ),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (!linkedItem.imagePath.isNullOrBlank()) {
                                                ItemThumbnail(
                                                    imagePath = linkedItem.imagePath,
                                                    imageStorage = imageStorage,
                                                    size = 28.dp,
                                                    cornerRadius = 6.dp,
                                                    contentDescription = linkedItem.name,
                                                    maxSizePx = 128
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                            }
                                            Text(
                                                text = "🔗 ${linkedItem.name}",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = " • ${linkedItem.location}",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                    }
                                } else {
                                    Text(
                                        text = "General reminder",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dateState.selectedDateMillis?.let {
                        selectedDate = it
                    }
                    showDatePicker = false
                }) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = dateState)
        }
    }

    if (showTimePicker) {
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Choose Time") },
            text = {
                TimePicker(state = timeState)
            },
            confirmButton = {
                TextButton(onClick = {
                    selectedHour = timeState.hour
                    selectedMinute = timeState.minute
                    showTimePicker = false
                }) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    val actionReminder = selectedReminderForAction
    if (actionReminder != null) {
        val linkedItem = belongings.firstOrNull {
            it.id == actionReminder.itemId
        }
        val statusText = when {
            actionReminder.isCompleted -> "Completed"
            actionReminder.isOverdue() -> "Overdue"
            else -> "Pending"
        }
        val statusColors = when {
            actionReminder.isCompleted ->
                MaterialTheme.colorScheme.primaryContainer to
                    MaterialTheme.colorScheme.onPrimaryContainer
            actionReminder.isOverdue() ->
                MaterialTheme.colorScheme.errorContainer to
                    MaterialTheme.colorScheme.onErrorContainer
            else ->
                MaterialTheme.colorScheme.secondaryContainer to
                    MaterialTheme.colorScheme.onSecondaryContainer
        }

        Dialog(
            onDismissRequest = { selectedReminderForAction = null }
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .heightIn(max = 600.dp),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Reminder details",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = actionReminder.title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButton(onClick = { selectedReminderForAction = null }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close reminder details"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = statusColors.first,
                            contentColor = statusColors.second,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = statusText,
                                modifier = Modifier.padding(
                                    horizontal = 10.dp,
                                    vertical = 4.dp
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = SimpleDateFormat(
                                "EEE, MMM dd, yyyy • hh:mm a",
                                Locale.getDefault()
                            ).format(Date(actionReminder.reminderTime)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = "Linked belonging",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        if (linkedItem != null) {
                            val hasPhoto = !linkedItem.imagePath.isNullOrBlank()
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (hasPhoto) {
                                                Modifier.clickable {
                                                    photoPreviewItem = linkedItem
                                                }
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    if (hasPhoto) {
                                        ItemThumbnail(
                                            imagePath = linkedItem.imagePath,
                                            imageStorage = imageStorage,
                                            size = 96.dp,
                                            contentDescription = linkedItem.name
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                    } else {
                                        Icon(
                                            imageVector = CategoryIcons.icon("label"),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = linkedItem.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = linkedItem.location,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (linkedItem.description.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = linkedItem.description,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                        if (hasPhoto) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "Tap photo to view",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = "Location",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = linkedItem.location,
                                style = MaterialTheme.typography.bodyMedium
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = "Notes",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = linkedItem.description.ifBlank { "No notes" },
                                style = MaterialTheme.typography.bodyMedium
                            )
                        } else {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "General reminder — no belonging linked.",
                                    modifier = Modifier.padding(12.dp),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (!actionReminder.isCompleted) {
                        Button(
                            onClick = {
                                onToggleComplete(actionReminder)
                                selectedReminderForAction = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Mark as done")
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                title = actionReminder.title
                                selectedItemId = actionReminder.itemId
                                selectedDate = utcMidnightOfLocalDate(actionReminder.reminderTime)
                                val calendar = Calendar.getInstance().apply {
                                    timeInMillis = actionReminder.reminderTime
                                }
                                selectedHour = calendar.get(Calendar.HOUR_OF_DAY)
                                selectedMinute = calendar.get(Calendar.MINUTE)
                                dateState.selectedDateMillis = selectedDate
                                timeState.hour = selectedHour
                                timeState.minute = selectedMinute
                                editingReminder = actionReminder
                                selectedReminderForAction = null
                                showReminderForm = true
                            },
                            modifier = Modifier.weight(1f)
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
                            onClick = {
                                reminderToDelete = actionReminder
                                selectedReminderForAction = null
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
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

    if (showReminderForm) {
        AlertDialog(
            onDismissRequest = { showReminderForm = false },
            title = {
                Text(if (editingReminder != null) "Edit Reminder" else "Add Reminder")
            },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Reminder title") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    val selectedItem = belongings.firstOrNull {
                        it.id == selectedItemId
                    }

                    OutlinedButton(
                        onClick = { showItemPicker = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            selectedItem?.name ?: "Link to a belonging (Optional)"
                        )
                    }

                    if (selectedItem != null) {
                        Spacer(modifier = Modifier.height(8.dp))

                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val hasPhoto = !selectedItem.imagePath.isNullOrBlank()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (hasPhoto) {
                                            Modifier.clickable {
                                                photoPreviewItem = selectedItem
                                            }
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (hasPhoto) {
                                    ItemThumbnail(
                                        imagePath = selectedItem.imagePath,
                                        imageStorage = imageStorage,
                                        size = 56.dp,
                                        cornerRadius = 10.dp,
                                        contentDescription = selectedItem.name,
                                        maxSizePx = 256
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = selectedItem.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = selectedItem.location,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (hasPhoto) {
                                        Text(
                                            text = "Tap photo to view",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedTextField(
                                value = selectedDateText,
                                onValueChange = {},
                                label = { Text("Date") },
                                modifier = Modifier.fillMaxWidth(),
                                readOnly = true,
                                singleLine = true
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .semantics {
                                        contentDescription = "Choose date: $selectedDateText"
                                    }
                                    .clickable(role = Role.Button) {
                                        dateState.selectedDateMillis = selectedDate
                                        showDatePicker = true
                                    }
                            )
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedTextField(
                                value = selectedTimeText,
                                onValueChange = {},
                                label = { Text("Time") },
                                modifier = Modifier.fillMaxWidth(),
                                readOnly = true,
                                singleLine = true
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .semantics {
                                        contentDescription = "Choose time: $selectedTimeText"
                                    }
                                    .clickable(role = Role.Button) {
                                        timeState.hour = selectedHour
                                        timeState.minute = selectedMinute
                                        showTimePicker = true
                                    }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = title.isNotBlank(),
                    onClick = {
                        val reminderTime = reminderTimeFrom(
                            selectedDate,
                            selectedHour,
                            selectedMinute
                        )

                        val existingReminder = editingReminder

                        if (existingReminder != null) {
                            onUpdateReminder(
                                existingReminder.copy(
                                    title = title.trim(),
                                    itemId = selectedItemId,
                                    reminderTime = reminderTime
                                )
                            )
                        } else {
                            onAddReminder(
                                Reminder(
                                    title = title.trim(),
                                    itemId = selectedItemId,
                                    reminderTime = reminderTime
                                )
                            )
                        }

                        title = ""
                        selectedItemId = null
                        editingReminder = null
                        showReminderForm = false
                    }
                ) {
                    Text(if (editingReminder != null) "Update" else "Save")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        title = ""
                        selectedItemId = null
                        editingReminder = null
                        showReminderForm = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showItemPicker) {
    AlertDialog(
        onDismissRequest = { showItemPicker = false },
        title = {
            Text("Choose a Belonging")
        },
        text = {
            LazyColumn {
                item {
                    TextButton(
                        onClick = {
                            selectedItemId = null
                            showItemPicker = false
                        }
                    ) {
                        Text("General Reminder")
                    }
                }

                items(belongings, key = { it.id }) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedItemId = item.id
                                showItemPicker = false
                            }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!item.imagePath.isNullOrBlank()) {
                            ItemThumbnail(
                                imagePath = item.imagePath,
                                imageStorage = imageStorage,
                                size = 40.dp,
                                cornerRadius = 8.dp,
                                contentDescription = item.name,
                                maxSizePx = 160
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = item.location,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { showItemPicker = false }
            ) {
                Text("Close")
            }
        }
    )
}

    if (reminderToDelete != null) {
        AlertDialog(
            onDismissRequest = { reminderToDelete = null },
            title = {
                Text("Delete Reminder?")
            },
            text = {
                Text(
                    "Are you sure you want to delete \"${reminderToDelete?.title}\"? This action cannot be undone."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        reminderToDelete?.let { reminder ->
                            onDelete(reminder)
                        }
                        reminderToDelete = null
                    }
                ) {
                    Text(
                        "Delete",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { reminderToDelete = null }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    photoPreviewItem?.let { item ->
        if (!item.imagePath.isNullOrBlank()) {
            PhotoViewerDialog(
                imagePath = item.imagePath,
                imageStorage = imageStorage,
                title = item.name,
                onDismiss = { photoPreviewItem = null }
            )
        }
    }
}


@Composable
fun ReminderDetailScreen(
    reminder: Reminder,
    belongings: List<Item>,
    imageStorage: ImageStorage,
    onBack: () -> Unit
) {
    val linkedItem = belongings.firstOrNull {
        it.id == reminder.itemId
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        TextButton(onClick = onBack) {
            Text("← Back")
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Reminder Details",
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = reminder.title,
            style = MaterialTheme.typography.titleLarge
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Scheduled: " +
                java.text.SimpleDateFormat(
                    "MMM dd, yyyy • hh:mm a",
                    java.util.Locale.getDefault()
                ).format(java.util.Date(reminder.reminderTime))
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = if (reminder.isCompleted) {
                "Status: Completed"
            } else {
                "Status: Pending"
            }
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Linked Belonging",
            style = MaterialTheme.typography.titleMedium
        )

        if (linkedItem != null) {
            Row(verticalAlignment = Alignment.Top) {
                if (!linkedItem.imagePath.isNullOrBlank()) {
                    ItemThumbnail(
                        imagePath = linkedItem.imagePath,
                        imageStorage = imageStorage,
                        size = 72.dp,
                        contentDescription = linkedItem.name
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text("Name: ${linkedItem.name}")
                    Text("Location: ${linkedItem.location}")
                    Text("Description: ${linkedItem.description}")
                }
            }
        } else {
            Text("No belonging linked to this reminder.")
        }
    }
}

@Composable
fun PlaceholderScreen(title: String) {

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "$title\nComing soon!",
            style = MaterialTheme.typography.headlineSmall
        )
    }
}
