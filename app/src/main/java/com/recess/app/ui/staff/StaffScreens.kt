package com.recess.app.ui.staff

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.recess.app.data.db.CategoryEntity
import com.recess.app.data.db.FoodItemEntity
import com.recess.app.domain.OrderStatus
import com.recess.app.domain.formatPaise
import com.recess.app.ui.components.*
import com.recess.app.ui.menu.LoadingBlock
import com.recess.app.ui.student.OrderSummaryCard
import com.recess.app.ui.student.StatTile
import com.recess.app.ui.viewmodels.MenuUi
import com.recess.app.ui.viewmodels.OrderRow
import com.recess.app.ui.viewmodels.ReportsUi

@Composable
fun StaffDashboardScreen(
    accountName: String,
    reports: ReportsUi,
    readyOrders: List<OrderRow>,
    queueCount: Int,
    onOrderClick: (String) -> Unit,
    onGoOrders: () -> Unit,
    onGoMenu: () -> Unit,
    onGoAvailability: () -> Unit,
    onGoReports: () -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text("CAFETERIA DESK", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Text("Hello, ${accountName.substringBefore(' ')}", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Today's service at a glance.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("Orders today", reports.orderCount.toString(), Modifier.weight(1f), hint = "simulated revenue ${formatPaise(reports.revenuePaise)}")
                StatTile("In kitchen", queueCount.toString(), Modifier.weight(1f), hint = "${reports.readyCount} ready")
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("Collected", reports.collectedCount.toString(), Modifier.weight(1f))
                StatTile("Cancelled", reports.cancelledCount.toString(), Modifier.weight(1f))
            }
        }
        item {
            SectionHeader("Ready for pickup", action = { TextButton(onClick = onGoOrders) { Text("Kitchen board") } })
        }
        if (readyOrders.isEmpty()) {
            item {
                Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.medium) {
                    Text(
                        "Nothing waiting at the counter. Mark an order ready from the kitchen board.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        } else {
            items(readyOrders, key = { it.id }) { row ->
                OrderSummaryCard(order = row, showStudent = true, onClick = { onOrderClick(row.id) })
            }
        }
        item {
            SectionHeader("Manage")
        }
        item {
            Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.medium) {
                Column {
                    ManageRow("Menu", "Add, edit prices and descriptions", onGoMenu)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(start = 14.dp))
                    ManageRow("Availability", "Mark items sold out or back on", onGoAvailability)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(start = 14.dp))
                    ManageRow("Reports", "Today's orders and top sellers", onGoReports)
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun ManageRow(title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(
            Icons.Default.ArrowForward,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
fun MenuAdminScreen(
    menu: MenuUi,
    onBack: (() -> Unit)?,
    onAddItem: () -> Unit,
    onEditItem: (String) -> Unit,
    onToggleAvailability: (String, Boolean) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        RecessTopBar(
            title = "Menu management",
            subtitle = "${menu.items.size} items · ${menu.categories.size} categories",
            onBack = onBack,
            actions = {
                IconButton(onClick = onAddItem) {
                    Icon(Icons.Default.Add, contentDescription = "Add food item")
                }
            },
        )
        if (menu.loading) {
            LoadingBlock()
            return@Column
        }
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            menu.categories.forEach { category ->
                val categoryItems = menu.items.filter { it.categoryId == category.id }
                if (categoryItems.isNotEmpty()) {
                    item { SectionHeader(category.name) }
                    items(categoryItems, key = { it.id }) { item ->
                        Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.medium) {
                            Row(
                                Modifier.padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                CategoryThumb(item.categoryId, modifier = Modifier.size(44.dp), glyphSize = 20)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(item.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${formatPaise(item.pricePaise)} · ${if (item.isAvailable) "available" else "sold out"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = item.isAvailable,
                                    onCheckedChange = { onToggleAvailability(item.id, it) },
                                )
                                IconButton(onClick = { onEditItem(item.id) }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit ${item.name}")
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
fun AvailabilityScreen(
    menu: MenuUi,
    onBack: () -> Unit,
    onToggleAvailability: (String, Boolean) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        RecessTopBar(
            title = "Availability",
            subtitle = "${menu.availableCount} of ${menu.items.size} available now",
            onBack = onBack,
        )
        if (menu.loading) {
            LoadingBlock()
            return@Column
        }
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                InfoNote("Switching an item off hides it from ordering immediately. Existing orders keep their snapshot.")
                Spacer(Modifier.height(8.dp))
            }
            items(menu.items, key = { it.id }) { item ->
                Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.medium) {
                    Row(
                        Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(item.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                menu.categoryNames[item.categoryId] ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        AvailabilityPill(item.isAvailable)
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = item.isAvailable,
                            onCheckedChange = { onToggleAvailability(item.id, it) },
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
fun FoodEditScreen(
    categories: List<CategoryEntity>,
    existing: FoodItemEntity?,
    isNew: Boolean,
    error: String?,
    onBack: () -> Unit,
    onSave: (
        name: String,
        description: String,
        priceRupees: String,
        categoryId: String,
        available: Boolean,
    ) -> Unit,
) {
    var name by remember(existing?.id) { mutableStateOf(existing?.name ?: "") }
    var description by remember(existing?.id) { mutableStateOf(existing?.description ?: "") }
    var price by remember(existing?.id) {
        mutableStateOf(existing?.let { (it.pricePaise / 100).toString() } ?: "")
    }
    var categoryId by remember(existing?.id) { mutableStateOf(existing?.categoryId ?: categories.firstOrNull()?.id ?: "") }
    var available by remember(existing?.id) { mutableStateOf(existing?.isAvailable ?: true) }

    Column(Modifier.fillMaxSize()) {
        RecessTopBar(
            title = if (isNew) "New item" else "Edit item",
            subtitle = if (isNew) "Add something to the cafeteria menu" else existing?.name,
            onBack = onBack,
        )
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            if (error != null) {
                ErrorCard(error)
                Spacer(Modifier.height(10.dp))
            }
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(60) },
                label = { Text("Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = description,
                onValueChange = { description = it.take(160) },
                label = { Text("Description") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = price,
                onValueChange = { price = it.filter { c -> c.isDigit() || c == '.' }.take(7) },
                label = { Text("Price (₹)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(16.dp))
            Text("Category", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                categories.chunked(2).forEach { rowItems ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowItems.forEach { category ->
                            FilterChip(
                                selected = categoryId == category.id,
                                onClick = { categoryId = category.id },
                                label = { Text(category.name) },
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Available now", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Turn off when the kitchen runs out",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = available, onCheckedChange = { available = it })
            }
            Spacer(Modifier.height(24.dp))
        }
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Button(
                onClick = { onSave(name, description, price, categoryId, available) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .height(52.dp),
            ) {
                Text(if (isNew) "Add to menu" else "Save changes")
            }
        }
    }
}

@Composable
fun ReportsScreen(
    reports: ReportsUi,
    onBack: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        RecessTopBar(title = "Reports", subtitle = "Today · simulated data", onBack = onBack)
        if (reports.loading) {
            LoadingBlock()
            return@Column
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("Orders", reports.orderCount.toString(), Modifier.weight(1f))
                StatTile("Revenue", formatPaise(reports.revenuePaise), Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("Open", reports.openCount.toString(), Modifier.weight(1f))
                StatTile("Collected", reports.collectedCount.toString(), Modifier.weight(1f))
            }

            Spacer(Modifier.height(20.dp))
            SectionHeader("By status")
            if (reports.stats.isEmpty()) {
                EmptyState(
                    icon = Icons.Default.Receipt,
                    title = "No orders today",
                    message = "Orders placed by parents will appear in this report.",
                )
            } else {
                val max = reports.stats.maxOf { it.count }.coerceAtLeast(1)
                reports.stats.sortedByDescending { it.count }.forEach { stat ->
                    Column(Modifier.padding(vertical = 6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(stat.status.lowercase().replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.bodyMedium)
                            Text("${stat.count} · ${formatPaise(stat.revenuePaise)}", style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { stat.count.toFloat() / max },
                            modifier = Modifier.fillMaxWidth().height(6.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            SectionHeader("Top sellers")
            if (reports.topItems.isEmpty()) {
                Text(
                    "No items sold yet today.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                reports.topItems.forEachIndexed { index, item ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "${index + 1}",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.width(24.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Column(Modifier.weight(1f)) {
                            Text(item.name, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "${item.quantity} sold",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(formatPaise(item.revenuePaise), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            InfoNote("Revenue is calculated from simulated payments only. Replace the payment provider before going live.")
            Spacer(Modifier.height(24.dp))
        }
    }
}
