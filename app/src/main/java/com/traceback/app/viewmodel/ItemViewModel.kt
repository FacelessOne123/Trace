
package com.traceback.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.net.Uri
import com.traceback.app.data.image.ImageStorage
import com.traceback.app.data.entity.Item
import com.traceback.app.data.entity.Category
import com.traceback.app.data.entity.ItemHistory
import com.traceback.app.data.entity.NotificationHistory
import com.traceback.app.data.entity.Reminder
import com.traceback.app.data.repository.ItemRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class ItemViewModel(
    private val repository: ItemRepository,
    private val imageStorage: ImageStorage
) : ViewModel() {

    val allItems: Flow<List<Item>> = repository.allItems

    val allHistory: Flow<List<ItemHistory>> =
        repository.allHistory

    val allReminders: Flow<List<Reminder>> =
        repository.allReminders

    val allNotificationHistory: Flow<List<NotificationHistory>> =
        repository.allNotificationHistory

    val allCategories: Flow<List<Category>> = repository.allCategories

    fun insertItem(item: Item) {
        viewModelScope.launch {
            repository.insertItem(item)
        }
    }

    fun updateItem(item: Item) {
        viewModelScope.launch {
            repository.updateItem(item)
        }
    }

    fun deleteItem(item: Item) {
        viewModelScope.launch {
            imageStorage.delete(item.imagePath)
            repository.deleteItem(item)
        }
    }

    fun saveItem(
        item: Item,
        pendingImage: Uri?,
        removeImage: Boolean,
        isNew: Boolean,
        tempFile: java.io.File? = null,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            try {
                val oldPath = item.imagePath
                val newPath = when {
                    pendingImage != null -> runCatching {
                        imageStorage.save(pendingImage)
                    }.getOrElse { oldPath }
                    removeImage -> null
                    else -> oldPath
                }

                val finalItem = item.copy(imagePath = newPath)
                if (isNew) {
                    repository.insertItem(finalItem)
                } else {
                    repository.updateItem(finalItem)
                }

                if (oldPath != null && oldPath != newPath) {
                    imageStorage.delete(oldPath)
                }
                onSaved()
            } finally {
                tempFile?.delete()
            }
        }
    }

    fun insertCategory(category: Category) {
        viewModelScope.launch {
            runCatching { repository.insertCategory(category) }
        }
    }

    fun updateCategory(category: Category) {
        viewModelScope.launch {
            runCatching { repository.updateCategory(category) }
        }
    }

    fun deleteCategory(category: Category) {
        viewModelScope.launch {
            repository.deleteCategory(category)
        }
    }

    fun insertReminder(
    reminder: Reminder,
    onSaved: (Reminder) -> Unit
)   {
    viewModelScope.launch {
        val newId = repository.insertReminder(reminder)

        onSaved(reminder.copy(id = newId.toInt()))
    }
}

    fun updateReminder(reminder: Reminder) {
        viewModelScope.launch {
            repository.updateReminder(reminder)
        }
    }

    fun deleteReminder(reminder: Reminder) {
        viewModelScope.launch {
            repository.deleteReminder(reminder)
        }
    }

    fun clearNotificationHistory() {
        viewModelScope.launch {
            repository.clearNotificationHistory()
        }
    }
}
