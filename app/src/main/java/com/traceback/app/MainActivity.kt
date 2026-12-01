
package com.traceback.app

import android.os.Bundle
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
import androidx.compose.ui.unit.dp
import com.traceback.app.data.database.DatabaseProvider
import com.traceback.app.data.entity.Item
import com.traceback.app.data.repository.ItemRepository
import com.traceback.app.update.AppUpdater
import com.traceback.app.viewmodel.ItemViewModel
import com.traceback.app.viewmodel.ItemViewModelFactory
import com.traceback.app.ui.theme.TraceBackTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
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
import com.traceback.app.notifications.ReminderScheduler
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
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
        database.reminderDao()
)
        val factory = ItemViewModelFactory(repository)

        val itemViewModel = ViewModelProvider(
            this,
            factory
        )[ItemViewModel::class.java]
        NotificationHelper.createNotificationChannel(this)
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

    var selectedReminder by remember {
        mutableStateOf<Reminder?>(null)
    }

    var selectedItem by remember {
        mutableStateOf<Item?>(null)
    }

    BackHandler(
        enabled = showAddScreen || selectedItem != null || selectedReminder != null
    ) {
        when {
            selectedReminder != null -> {
                selectedReminder = null
            }
            selectedItem != null -> {
                selectedItem = null
            }
            else -> {
                showAddScreen = false
            }
        }
    }

    val belongings by itemViewModel.allItems.collectAsState(
        initial = emptyList()
    )

    val history by itemViewModel.allHistory.collectAsState(
    initial = emptyList()
)

    val reminders by itemViewModel.allReminders.collectAsState(
    initial = emptyList()
)

    Scaffold(
        bottomBar = {
            if (!showAddScreen && selectedItem == null && selectedReminder == null) {
                NavigationBar {
                    listOf("Home", "History", "Reminders", "Settings").forEach { tab ->
                        NavigationBarItem(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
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
                    onBack = {
                        selectedReminder = null
                    }
                )
            } else if (selectedItem != null) {
    AddItemScreen(
        itemToEdit = selectedItem,
        onBack = {
            selectedItem = null
        },
        onSave = { item ->
            itemViewModel.updateItem(item)
            selectedItem = null
        }
    )
} else if (showAddScreen) {
    AddItemScreen(
        onBack = {
            showAddScreen = false
        },
        onSave = { item ->
            itemViewModel.insertItem(item)
            showAddScreen = false
            selectedTab = "Home"
        }
    )
} else {
    when (selectedTab) {
        "Home" -> HomeScreen(
            belongings = belongings,
            onEdit = { item ->
                selectedItem = item
            },
            onDelete = { item ->
                itemViewModel.deleteItem(item)
            }
        )
        "History" -> HistoryScreen(history)
        
        "Reminders" -> ReminderScreen(
            reminders = reminders,
            belongings = belongings,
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
        "Settings" -> SettingsScreen("Settings")
}

    }
    }
}
}

@Composable
fun HomeScreen(
    belongings: List<Item>,
    onEdit: (Item) -> Unit,
    onDelete: (Item) -> Unit
) {

    var searchQuery by rememberSaveable {
        mutableStateOf("")
    }

    var itemToDelete by remember {
    mutableStateOf<Item?>(null)
}

    val filteredItems = belongings.filter {
        it.name.contains(searchQuery, ignoreCase = true) ||
                it.location.contains(searchQuery, ignoreCase = true)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {

        Text(
            text = "TraceBack",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Never forget where you put your things.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(24.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text("Search your belongings...")
            },
            singleLine = true
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "My Belongings (${belongings.size})",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (filteredItems.isEmpty()) {
            Text(
                text = "No belongings found.",
                modifier = Modifier.padding(vertical = 24.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredItems) { item ->
                ItemCard(
                item = item,
                onEdit = { onEdit(item) },
                onDelete = { itemToDelete = item }
)
            }
        }
    }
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
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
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
                text = item.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text("📍 ${item.location}")
            Text(
                text = item.description,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = onEdit) {
                    Text("Edit")
                }

                OutlinedButton(onClick = onDelete) {
                    Text("Delete")
                }
            }
        }
    }
}


@Composable
fun AddItemScreen(
    itemToEdit: Item? = null,
    onBack: () -> Unit,
    onSave: (Item) -> Unit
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

    Column(
        modifier = Modifier
            .fillMaxSize()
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
            label = { Text("Additional Details") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                onSave(
                    Item(
            id = itemToEdit?.id ?: 0,
            name = name.trim(),
            location = location.trim(),
            description = description.trim(),
            createdAt = itemToEdit?.createdAt ?: System.currentTimeMillis()
)
                )
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = name.isNotBlank() && location.isNotBlank()
        ) {
            Text("Save Belonging")
        }
    }
}


@Composable
fun HistoryScreen(history: List<com.traceback.app.data.entity.ItemHistory>) {
    val locale = LocalConfiguration.current.locales[0]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {

        Text(
            text = "Item History",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Track where your belongings were previously kept.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(24.dp))

        if (history.isEmpty()) {

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text("No location changes recorded yet.")
            }

        } else {

            LazyColumn(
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
    }
}


@Composable
fun SettingsScreen(title: String) {

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentVersion = remember { AppUpdater.installedVersionName(context) }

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
    }
}


@Composable
fun SummaryCard(
    label: String,
    count: Int,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier) {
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

    val overdueReminders = reminders.count {
    !it.isCompleted && it.reminderTime < currentTime
}

    val totalReminders = reminders.size
    val pendingReminders = reminders.count { !it.isCompleted }
    val completedReminders = reminders.count { it.isCompleted }

    var showDayReminders by remember { mutableStateOf(false) }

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

    var reminderToDelete by remember {
    mutableStateOf<Reminder?>(null)
}

    var reminderSearchQuery by rememberSaveable { mutableStateOf("") }
    var reminderFilter by rememberSaveable { mutableStateOf("All") }
    var reminderSort by rememberSaveable { mutableStateOf("Nearest date") }
    var showSortMenu by remember { mutableStateOf(false) }
    val sortOptions = listOf("Nearest date", "Latest date", "Title A-Z")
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

    val visibleReminders = remember(reminders, reminderSearchQuery, reminderFilter, reminderSort) {
        reminders
            .filter { reminder ->
                val matchesSearch = reminder.title.contains(reminderSearchQuery, ignoreCase = true)
                val matchesFilter = when (reminderFilter) {
                    "Pending" -> !reminder.isCompleted
                    "Completed" -> reminder.isCompleted
                    else -> true
                }
                matchesSearch && matchesFilter
            }
            .let { list ->
                when (reminderSort) {
                    "Latest date" -> list.sortedByDescending { it.reminderTime }
                    "Title A-Z" -> list.sortedBy { it.title.lowercase() }
                    else -> list.sortedBy { it.reminderTime }
                }
            }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text(
                text = "Your Reminders",
                style = MaterialTheme.typography.headlineMedium
            )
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
                        modifier = Modifier.width(110.dp)
                    )
                }

                item {
                    SummaryCard(
                        label = "Pending",
                        count = pendingReminders,
                        modifier = Modifier.width(110.dp)
                    )
                }

                item {
                    SummaryCard(
                        label = "Completed",
                        count = completedReminders,
                        modifier = Modifier.width(110.dp)
                    )
                }

                item {
                    SummaryCard(
                        label = "Overdue",
                        count = overdueReminders,
                        modifier = Modifier.width(110.dp)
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
                                                if (dayReminders.isNotEmpty()) {
                                                    showDayReminders = true
                                                }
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
                    text = "Reminders on ${
                        SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                            .format(Date(selectedCalendarDate))
                    }",
                    style = MaterialTheme.typography.titleMedium
                )

                if (selectedDayReminders.isEmpty()) {
                    Text(
                        text = "No reminders scheduled for this day.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    selectedDayReminders.forEach { reminder ->
                        val linkedItem = belongings.firstOrNull {
                            it.id == reminder.itemId
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Text(
                                text = SimpleDateFormat(
                                    "hh:mm a",
                                    Locale.getDefault()
                                ).format(Date(reminder.reminderTime)) +
                                    "  " + reminder.title
                            )

                            linkedItem?.let {
                                Text(
                                    text = "📍 ${it.location}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Reminder title") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = { showItemPicker = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                val selectedItem = belongings.firstOrNull {
                    it.id == selectedItemId
                }

                Text(
                    selectedItem?.name ?: "Link to a belonging (Optional)"
                )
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

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = {
                    val calendar = Calendar.getInstance().apply {
                        timeInMillis = selectedDate
                        set(Calendar.HOUR_OF_DAY, selectedHour)
                        set(Calendar.MINUTE, selectedMinute)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }

                    if (title.isNotBlank()) {
                        val existingReminder = editingReminder

                        if (existingReminder != null) {
                            onUpdateReminder(
                                existingReminder.copy(
                                    title = title.trim(),
                                    itemId = selectedItemId,
                                    reminderTime = calendar.timeInMillis
                                )
                            )
                        } else {
                            onAddReminder(
                                Reminder(
                                    title = title.trim(),
                                    itemId = selectedItemId,
                                    reminderTime = calendar.timeInMillis
                                )
                            )
                        }

                        title = ""
                        selectedItemId = null
                        editingReminder = null
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = title.isNotBlank()
            ) {
                Text(
                    if (editingReminder != null) "Update Reminder"
                    else "Save Reminder"
                )
            }

            if (editingReminder != null) {
                TextButton(
                    onClick = {
                        title = ""
                        selectedItemId = null
                        editingReminder = null
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Cancel Editing")
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Saved Reminders",
                style = MaterialTheme.typography.titleLarge
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = reminderSearchQuery,
                onValueChange = { reminderSearchQuery = it },
                label = { Text("Search reminders") },
                placeholder = { Text("Search by title...") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("All", "Pending", "Completed").forEach { option ->
                    FilterChip(
                        selected = reminderFilter == option,
                        onClick = { reminderFilter = option },
                        label = { Text(option) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { showSortMenu = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Sort: $reminderSort")
                }
                DropdownMenu(
                    expanded = showSortMenu,
                    onDismissRequest = { showSortMenu = false }
                ) {
                    sortOptions.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option) },
                            onClick = {
                                reminderSort = option
                                showSortMenu = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (visibleReminders.isEmpty()) {
                Text(
                    text = "No reminders found.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(visibleReminders, key = { it.id }) { reminder ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .clickable { onViewReminder(reminder) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = reminder.isCompleted,
                        onCheckedChange = {
                            onToggleComplete(reminder)
                        }
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Text(reminder.title)

                        Text(
                            text = SimpleDateFormat(
                                "MMM dd, yyyy • hh:mm a",
                                locale
                            ).format(Date(reminder.reminderTime))
                        )

                        Text(
                            if (reminder.isCompleted) "Completed" else "Pending"
                        )

                        if (!reminder.isCompleted &&
                            reminder.reminderTime < System.currentTimeMillis()
                        ) {
                            Text(
                                text = "OVERDUE",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }

                        reminder.itemId?.let { itemId ->
                            val linkedItem = belongings.firstOrNull {
                                it.id == itemId
                            }

                            Text(
                                text = "Belonging: ${linkedItem?.name ?: "Unavailable"}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    TextButton(
                        onClick = {
                            editingReminder = reminder
                            title = reminder.title
                            selectedItemId = reminder.itemId

                            val calendar = Calendar.getInstance().apply {
                                timeInMillis = reminder.reminderTime
                            }

                            selectedDate = reminder.reminderTime
                            selectedHour = calendar.get(Calendar.HOUR_OF_DAY)
                            selectedMinute = calendar.get(Calendar.MINUTE)

                            dateState.selectedDateMillis = reminder.reminderTime
                            timeState.hour = selectedHour
                            timeState.minute = selectedMinute
                        }
                    ) {
                        Text("Edit")
                    }

                    IconButton(onClick = { reminderToDelete = reminder }) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete reminder"
                        )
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

    if (showDayReminders) {
        AlertDialog(
            onDismissRequest = { showDayReminders = false },
            title = {
                Text(
                    SimpleDateFormat("EEE, MMM dd, yyyy", Locale.getDefault())
                        .format(Date(selectedCalendarDate))
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    if (selectedDayReminders.isEmpty()) {
                        Text("No reminders on this date.")
                    } else {
                        selectedDayReminders.forEach { reminder ->
                            val linkedItem = belongings.firstOrNull {
                                it.id == reminder.itemId
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                            ) {
                                Text(
                                    text = SimpleDateFormat(
                                        "hh:mm a",
                                        Locale.getDefault()
                                    ).format(Date(reminder.reminderTime)),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = reminder.title,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Location: ${linkedItem?.location ?: "—"}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = "Description: ${linkedItem?.description ?: "—"}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val calendar = Calendar.getInstance().apply {
                            timeInMillis = selectedCalendarDate
                        }
                        selectedDate = selectedCalendarDate
                        selectedHour = calendar.get(Calendar.HOUR_OF_DAY)
                        selectedMinute = calendar.get(Calendar.MINUTE)
                        dateState.selectedDateMillis = selectedDate
                        showDayReminders = false
                    }
                ) {
                    Text("Use this date")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDayReminders = false }) {
                    Text("Close")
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
                    TextButton(
                        onClick = {
                            selectedItemId = item.id
                            showItemPicker = false
                        }
                    ) {
                        Text(item.name)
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
}


@Composable
fun ReminderDetailScreen(
    reminder: Reminder,
    belongings: List<Item>,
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
            Text("Name: ${linkedItem.name}")
            Text("Location: ${linkedItem.location}")
            Text("Description: ${linkedItem.description}")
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
