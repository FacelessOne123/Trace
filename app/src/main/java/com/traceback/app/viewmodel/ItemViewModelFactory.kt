package com.traceback.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.traceback.app.data.image.ImageStorage
import com.traceback.app.data.repository.ItemRepository

class ItemViewModelFactory(
    private val repository: ItemRepository,
    private val imageStorage: ImageStorage
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(
        modelClass: Class<T>
    ): T {
        if (modelClass.isAssignableFrom(ItemViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ItemViewModel(repository, imageStorage) as T
        }

        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
