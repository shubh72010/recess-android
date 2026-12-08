package com.recess.app.ui.student

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.recess.app.domain.Account
import com.recess.app.domain.OrderStatus
import com.recess.app.domain.formatPaise
import com.recess.app.ui.components.*
import com.recess.app.ui.menu.LoadingBlock
import com.recess.app.ui.viewmodels.MenuUi
import com.recess.app.ui.viewmodels.OrderRow
import java.text.SimpleDateFormat
import java.util.Date

@Composable
fun StudentHomeScreen(
    account: Account,
    menu: MenuUi,
    orders: List<OrderRow>,
    onBrowseMenu: () -> Unit,
    onItemClick: (String) -> Unit,
    onOrderClick: (String) -> Unit,
    onAllOrders: () -> Unit,
) {
    val openOrders = orders.filter { it.status.isOpen }
    val readyOrder = orders.firstOrNull { it.status == OrderStatus.READY }
    val availableItems = menu.items.filter { it.isAvailable }.take(6)
    val locale = LocalConfiguration.current.locales[0]
    val dateText = remember(locale) { SimpleDateFormat("EEEE, d MMMM", locale).format(Date()) }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(dateText.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Text("Hello, ${account.name.substringBefore(' ')}", style = MaterialTheme.typography.displaySmall)
            Text(
                "Lunch is served from 12:00 to 2:00 pm.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (readyOrder != null) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth().clickable { onOrderClick(readyOrder.id) },
                ) {
                    Column(Modifier.padding(18.dp)) {
                        Text("Ready for pickup", style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            readyOrder.collectionToken,
                            style = MaterialTheme.typography.headlineMedium,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            letterSpacing = androidx.compose.ui.unit.TextUnit(3f, androidx.compose.ui.unit.TextUnitType.Sp),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${readyOrder.itemCount} items · ${formatPaise(readyOrder.totalPaise)} · show this code at the counter",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(
                    label = "Open orders",
                    value = openOrders.size.toString(),
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    label = "Available now",
                    value = menu.availableCount.toString(),
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            SectionHeader(
                title = "Today at the counter",
                action = {
                    TextButton(onClick = onBrowseMenu) {
                        Text("Full menu")
                        Icon(Icons.Default.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                },
            )
        }

        if (menu.loading) {
            item { LoadingBlock() }
        } else {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(availableItems, key = { it.id }) { item ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .width(150.dp)
                                .clickable { onItemClick(item.id) },
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                CategoryThumb(item.categoryId, modifier = Modifier.fillMaxWidth().height(64.dp), glyphSize = 28)
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    item.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    formatPaise(item.pricePaise),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Your orders",
                action = if (orders.isNotEmpty()) {
                    { TextButton(onClick = onAllOrders) { Text("See all") } }
                } else null,
            )
        }

        if (orders.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Default.Receipt,
                    title = "No orders yet",
                    message = "When a parent places an order for you, it appears here with a collection code.",
                )
            }
        } else {
            items(orders.take(3), key = { it.id }) { order ->
                OrderSummaryCard(order = order, showStudent = false, onClick = { onOrderClick(order.id) })
            }
        }
    }
}

@Composable
fun StatTile(label: String, value: String, modifier: Modifier = Modifier, hint: String? = null) {
    Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.medium, modifier = modifier) {
        Column(Modifier.padding(14.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (hint != null) {
                Spacer(Modifier.height(4.dp))
                Text(hint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun OrderSummaryCard(
    order: OrderRow,
    showStudent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Text("${order.itemCount}", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (showStudent) order.studentName else order.summary,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${formatDateTime(order.createdAt)} · ${formatPaise(order.totalPaise)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(8.dp))
            StatusPill(order.status)
        }
    }
}
