package com.recess.app.ui.parent

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.recess.app.data.db.FoodItemEntity
import com.recess.app.data.db.OrderWithItems
import com.recess.app.domain.Cart
import com.recess.app.domain.formatPaise
import com.recess.app.ui.components.*
import com.recess.app.ui.menu.LoadingBlock
import com.recess.app.ui.viewmodels.CheckoutUi

@Composable
fun CartScreen(
    cart: Cart,
    liveItems: Map<String, FoodItemEntity>,
    onBack: () -> Unit,
    onQuantityChange: (com.recess.app.domain.CartLine, Int) -> Unit,
    onRemove: (com.recess.app.domain.CartLine) -> Unit,
    onCheckout: () -> Unit,
    onBrowseMenu: () -> Unit,
) {
    val livePrice = { line: com.recess.app.domain.CartLine ->
        liveItems[line.foodItemId]?.pricePaise ?: line.unitPricePaise
    }
    val total = cart.lines.sumOf { livePrice(it) * it.quantity }

    Column(Modifier.fillMaxSize()) {
        RecessTopBar(
            title = "Cart",
            subtitle = if (cart.isEmpty) "No items yet" else "${cart.itemCount} items",
            onBack = onBack,
        )
        if (cart.isEmpty) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                EmptyState(
                    icon = Icons.Default.Receipt,
                    title = "Cart is empty",
                    message = "Browse the menu and add something for your child.",
                    actionLabel = "Browse menu",
                    onAction = onBrowseMenu,
                )
            }
            return@Column
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(cart.lines, key = { "${it.foodItemId}|${it.size.orEmpty()}" }) { line ->
                val live = liveItems[line.foodItemId]
                Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.medium) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(line.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    listOfNotNull(line.size?.let { "Size $it" }, "${formatPaise(livePrice(line))} each").joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                formatPaise(livePrice(line) * line.quantity),
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            QuantityStepper(
                                quantity = line.quantity,
                                onDecrease = { onQuantityChange(line, line.quantity - 1) },
                                onIncrease = { onQuantityChange(line, line.quantity + 1) },
                                decreaseEnabled = true,
                                increaseEnabled = line.quantity < Cart.MAX_QUANTITY,
                            )
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = { onRemove(line) }) { Text("Remove") }
                        }
                        if (live != null && !live.isAvailable) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Sold out. Remove it before checkout.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total", style = MaterialTheme.typography.titleMedium)
                    Text(formatPaise(total), style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Prices are confirmed against the live menu at checkout.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                Button(onClick = onCheckout, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    Text("Continue to checkout")
                }
            }
        }
    }
}

@Composable
fun CheckoutScreen(
    ui: CheckoutUi,
    onBack: () -> Unit,
    onSelectChild: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onDismissError: () -> Unit,
    onBrowseMenu: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        RecessTopBar(title = "Checkout", onBack = onBack)
        if (ui.loading) {
            LoadingBlock()
            return@Column
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            if (ui.lines.isEmpty()) {
                EmptyState(
                    icon = Icons.Default.Receipt,
                    title = "Nothing to check out",
                    message = "Add food from the menu first.",
                    actionLabel = "Browse menu",
                    onAction = onBrowseMenu,
                )
                return@Column
            }
            SectionHeader("Ordering for")
            if (ui.children.isEmpty()) {
                InfoNote("This parent account has no linked children yet. Staff can link a student.")
            } else {
                ui.children.forEach { child ->
                    val selected = child.id == ui.selectedChildId
                    Surface(
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clickable { onSelectChild(child.id) },
                    ) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = selected, onClick = { onSelectChild(child.id) })
                            Spacer(Modifier.width(6.dp))
                            Column {
                                Text(child.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Class ${child.className}-${child.section} · ${child.admissionNumber}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            SectionHeader("Your order")
            Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.medium) {
                Column(Modifier.padding(14.dp)) {
                    ui.lines.forEach { line ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("${line.quantity}×", style = MaterialTheme.typography.titleSmall, modifier = Modifier.width(30.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    listOfNotNull(line.name, line.size?.let { "Size $it" }).joinToString(" · "),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                if (!line.available) {
                                    Text(
                                        "Sold out — remove from cart",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                            Text(formatPaise(line.subtotalPaise), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total", style = MaterialTheme.typography.titleMedium)
                        Text(formatPaise(ui.totalPaise), style = MaterialTheme.typography.titleMedium)
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            SectionHeader("Note for the kitchen")
            OutlinedTextField(
                value = ui.note,
                onValueChange = onNoteChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Optional, e.g. pack the drink separately") },
                maxLines = 3,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            )

            Spacer(Modifier.height(18.dp))
            SectionHeader("Payment")
            InfoNote(
                "Simulated payment. This prototype never contacts a payment gateway and no money moves. " +
                    "A real gateway can replace it without changing this screen.",
            )
            Spacer(Modifier.height(16.dp))
            if (ui.error != null) {
                ErrorCard(ui.error, onDismiss = onDismissError)
                Spacer(Modifier.height(12.dp))
            }
        }

        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                if (ui.blocked && ui.lines.isNotEmpty()) {
                    Text(
                        "Remove sold-out items to continue.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Spacer(Modifier.height(8.dp))
                }
                Button(
                    onClick = onSubmit,
                    enabled = !ui.blocked && !ui.submitting && ui.selectedChildId != null,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    if (ui.submitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("Processing simulated payment…")
                    } else {
                        Text("Pay ${formatPaise(ui.totalPaise)} (simulated)")
                    }
                }
            }
        }
    }
}

@Composable
fun ConfirmationScreen(
    order: OrderWithItems?,
    studentName: String,
    onBack: () -> Unit,
    onViewOrder: (String) -> Unit,
    onDone: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        RecessTopBar(title = "Order confirmed", onBack = onBack)
        if (order == null) {
            LoadingBlock()
            return@Column
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier.size(64.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Spacer(Modifier.height(14.dp))
            Text("Paid & placed", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Payment approved in simulation · ${formatPaise(order.order.totalPaise)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))
            TokenCard(
                token = order.order.collectionToken,
                caption = "Collection code for ${studentName.ifBlank { "your child" }}",
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "The student shows this code at the counter. It works once.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
            Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    order.items.forEach { line ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Text("${line.quantity}× ${line.itemNameSnapshot}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Text(formatPaise(line.subtotalPaise), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                Button(
                    onClick = { onViewOrder(order.order.id) },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    Text("View order", fontSize = 16.sp)
                }
                Spacer(Modifier.height(6.dp))
                TextButton(onClick = onDone, modifier = Modifier.fillMaxWidth()) { Text("Back to orders") }
            }
        }
    }
}
