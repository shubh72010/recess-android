package com.recess.app.ui.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.recess.app.data.db.FoodItemEntity
import com.recess.app.domain.formatPaise
import com.recess.app.ui.components.*
import com.recess.app.ui.viewmodels.MenuUi

@Composable
fun MenuScreen(
    title: String,
    subtitle: String?,
    menu: MenuUi,
    canOrder: Boolean,
    showAvailabilityControls: Boolean = false,
    cartCount: Int = 0,
    onCartClick: (() -> Unit)? = null,
    onItemClick: (String) -> Unit,
    onToggleAvailability: (String, Boolean) -> Unit = { _, _ -> },
    onQuickAdd: ((FoodItemEntity) -> Unit)? = null,
) {
    var selectedCategory by rememberSaveable { mutableStateOf<String?>(null) }
    val visible = remember(menu.items, selectedCategory) {
        menu.items.filter { selectedCategory == null || it.categoryId == selectedCategory }
    }

    Column(Modifier.fillMaxSize()) {
        RecessTopBar(
            title = title,
            subtitle = subtitle,
            actions = {
                if (onCartClick != null) CartAction(count = cartCount, onClick = onCartClick)
            },
        )
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                LazyRowOfChips(
                    categories = menu.categories.map { it.id to it.name },
                    selected = selectedCategory,
                    onSelect = { selectedCategory = it },
                )
            }
            if (menu.loading) {
                item { LoadingBlock() }
            } else if (visible.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Default.ShoppingCart,
                        title = "Nothing here yet",
                        message = "The cafeteria has not published items in this category.",
                    )
                }
            } else {
                items(visible, key = { it.id }) { item ->
                    FoodListItem(
                        item = item,
                        categoryName = menu.categoryNames[item.categoryId],
                        onClick = { onItemClick(item.id) },
                        trailing = {
                            when {
                                showAvailabilityControls -> Switch(
                                    checked = item.isAvailable,
                                    onCheckedChange = { onToggleAvailability(item.id, it) },
                                )
                                canOrder && onQuickAdd != null && item.isAvailable && item.sizes.isEmpty() -> FilledIconButton(
                                    onClick = {
                                        onQuickAdd(item)
                                    },
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Add ${item.name} to cart")
                                }
                                canOrder && !item.isAvailable -> Unit
                                else -> Unit
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun LazyRowOfChips(
    categories: List<Pair<String, String>>,
    selected: String?,
    onSelect: (String?) -> Unit,
) {
    androidx.compose.foundation.lazy.LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 6.dp),
    ) {
        item {
            FilterChip(
                selected = selected == null,
                onClick = { onSelect(null) },
                label = { Text("All") },
            )
        }
        items(categories, key = { it.first }) { (id, name) ->
            FilterChip(
                selected = selected == id,
                onClick = { onSelect(if (selected == id) null else id) },
                label = { Text(name) },
            )
        }
    }
}

@Composable
fun LoadingBlock(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
fun CartAction(count: Int, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        if (count > 0) {
            BadgedBox(badge = { Badge { Text(count.toString()) } }) {
                Icon(Icons.Default.ShoppingCart, contentDescription = "Cart, $count items")
            }
        } else {
            Icon(Icons.Default.ShoppingCart, contentDescription = "Cart")
        }
    }
}

@Composable
fun FoodDetailScreen(
    item: FoodItemEntity?,
    categoryName: String?,
    canOrder: Boolean,
    cartCount: Int,
    onBack: () -> Unit,
    onCartClick: () -> Unit,
    onAddToCart: (quantity: Int, size: String?) -> Unit,
) {
    var quantity by rememberSaveable(item?.id) { mutableIntStateOf(1) }
    var selectedSize by rememberSaveable(item?.id) { mutableStateOf<String?>(null) }
    var added by remember(item?.id) { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        RecessTopBar(
            title = "Menu",
            subtitle = categoryName,
            onBack = onBack,
            actions = { CartAction(count = cartCount, onClick = onCartClick) },
        )
        if (item == null) {
            LoadingBlock()
            return@Column
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(168.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                CategoryThumb(item.categoryId, modifier = Modifier.fillMaxSize(), corner = 20.dp, glyphSize = 64)
            }
            Spacer(Modifier.height(18.dp))
            Text(item.name, style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    formatPaise(item.pricePaise),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(10.dp))
                AvailabilityPill(item.isAvailable)
            }
            Spacer(Modifier.height(14.dp))
            Text(
                item.description,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (item.sizes.isNotEmpty()) {
                Spacer(Modifier.height(18.dp))
                Text("Size", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    item.sizes.chunked(6).forEach { rowSizes ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowSizes.forEach { size ->
                                FilterChip(
                                    selected = selectedSize == size,
                                    onClick = {
                                        selectedSize = size
                                        added = false
                                    },
                                    label = { Text(size) },
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(16.dp))
            Text("Availability", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            Text(
                if (item.sizes.isNotEmpty()) {
                    "Uniform orders can be collected from the school store once staff mark them ready."
                } else {
                    "Freshly prepared at the counter. Availability updates live as the kitchen runs out."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
        }

        if (!canOrder) {
            Surface(color = MaterialTheme.colorScheme.surfaceVariant) {
                Text(
                    "Students collect orders placed by their parents. Ask at the counter for a direct purchase.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(20.dp),
                )
            }
        } else if (!item.isAvailable) {
            Surface(color = MaterialTheme.colorScheme.surfaceVariant) {
                Text(
                    "Sold out right now. Staff update availability as soon as it is back.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(20.dp),
                )
            }
        } else {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
            ) {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                    if (added) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "Added to cart",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = onCartClick) { Text("View cart") }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        QuantityStepper(
                            quantity = quantity,
                            onDecrease = { quantity = (quantity - 1).coerceAtLeast(1) },
                            onIncrease = { quantity = (quantity + 1).coerceAtMost(20) },
                            decreaseEnabled = quantity > 1,
                            increaseEnabled = quantity < 20,
                        )
                        Spacer(Modifier.width(12.dp))
                        Button(
                            onClick = {
                                onAddToCart(quantity, selectedSize)
                                added = true
                            },
                            enabled = item.sizes.isEmpty() || selectedSize != null,
                            modifier = Modifier.weight(1f).height(52.dp),
                        ) {
                            Text(
                                if (item.sizes.isNotEmpty() && selectedSize == null) {
                                    "Choose a size"
                                } else {
                                    "Add · ${formatPaise(item.pricePaise * quantity)}"
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
