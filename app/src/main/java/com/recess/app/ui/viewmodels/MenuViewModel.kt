package com.recess.app.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.recess.app.data.db.CategoryEntity
import com.recess.app.data.db.FoodItemEntity
import com.recess.app.data.repo.MenuRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class MenuUi(
    val loading: Boolean,
    val categories: List<CategoryEntity>,
    val items: List<FoodItemEntity>,
) {
    val categoryNames: Map<String, String> = categories.associate { it.id to it.name }
    val availableCount: Int = items.count { it.isAvailable }
}

class MenuViewModel(private val repository: MenuRepository) : ViewModel() {

    val ui: StateFlow<MenuUi> = combine(
        repository.observeCategories(),
        repository.observeItems(),
    ) { categories, items -> MenuUi(false, categories, items) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MenuUi(true, emptyList(), emptyList()))

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _saved = MutableStateFlow(false)
    val saved: StateFlow<Boolean> = _saved.asStateFlow()

    fun dismissMessage() {
        _message.value = null
    }

    fun consumeSaved() {
        _saved.value = false
    }

    fun setAvailability(itemId: String, available: Boolean) {
        viewModelScope.launch { repository.setAvailability(itemId, available, System.currentTimeMillis()) }
    }

    fun saveItem(
        itemId: String?,
        name: String,
        description: String,
        priceRupees: String,
        categoryId: String,
        available: Boolean,
        createdAt: Long?,
        sizes: List<String> = emptyList(),
    ) {
        val trimmedName = name.trim()
        val paise = priceRupees.trim().toDoubleOrNull()?.times(100)?.roundToInt()
        val error = when {
            trimmedName.isEmpty() -> "Give the item a name."
            description.isBlank() -> "Add a short description for students and parents."
            paise == null -> "Enter a price in rupees, for example 40."
            paise < 100 -> "Price must be at least ₹1."
            paise > 100_000 -> "Price looks too high. Check the amount."
            categoryId.isEmpty() -> "Choose a category."
            else -> null
        }
        if (error != null) {
            _message.value = error
            return
        }
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            repository.saveItem(
                FoodItemEntity(
                    id = itemId ?: "item-" + now,
                    name = trimmedName,
                    description = description.trim(),
                    categoryId = categoryId,
                    pricePaise = paise!!,
                    imageUrl = null,
                    isAvailable = available,
                    sizes = sizes,
                    createdAt = createdAt ?: now,
                    updatedAt = now,
                ),
            )
            _saved.value = true
        }
    }
}
