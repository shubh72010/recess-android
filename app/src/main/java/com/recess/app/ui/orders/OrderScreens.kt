package com.recess.app.ui.orders

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.recess.app.domain.OrderStatus
import com.recess.app.domain.OrderWorkflow
import com.recess.app.domain.PaymentStatus
import com.recess.app.domain.Role
import com.recess.app.domain.formatPaise
import com.recess.app.ui.components.*
import com.recess.app.ui.menu.LoadingBlock
import com.recess.app.ui.student.OrderSummaryCard
import com.recess.app.ui.viewmodels.OrderDetailUi
import com.recess.app.ui.viewmodels.OrderListUi

@Composable
fun OrderListScreen(
    role: Role,
    ui: OrderListUi,
    parentId: String?,
    staffId: String?,
    onOrderClick: (String) -> Unit,
    onAdvance: (String, OrderStatus) -> Unit,
    onCancel: (String) -> Unit,
    onCollect: (String) -> Unit,
    onDismissFeedback: () -> Unit,
    onBrowseMenu: () -> Unit,
) {
    var tokenInput by rememberSaveable { mutableStateOf("") }
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current

    Column(Modifier.fillMaxSize()) {
        RecessTopBar(
            title = when (role) {
                Role.STAFF -> "Kitchen board"
                Role.STUDENT -> "Your orders"
                Role.PARENT -> "Orders"
            },
            subtitle = when (role) {
                Role.STAFF -> "Verify a collection code to hand over an order"
                Role.STUDENT -> "Show your code at the counter"
                Role.PARENT -> "Orders placed for your children"
            },
        )
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (ui.error != null) {
                item { ErrorCard(ui.error, onDismiss = onDismissFeedback) }
            }
            if (ui.notice != null) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(ui.notice, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
                    }
                }
            }
            if (role == Role.STAFF) {
                item {
                    Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.medium) {
                        Column(Modifier.padding(14.dp)) {
                            Text("Verify collection code", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = tokenInput,
                                    onValueChange = { tokenInput = it.uppercase().take(10) },
                                    placeholder = { Text("RC-XXXXX") },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Characters,
                                        imeAction = ImeAction.Done,
                                    ),
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(Modifier.width(10.dp))
                                Button(
                                    onClick = {
                                        keyboard?.hide()
                                        onCollect(tokenInput)
                                        tokenInput = ""
                                    },
                                    enabled = tokenInput.isNotBlank() && !ui.busy && staffId != null,
                                    modifier = Modifier.height(54.dp),
                                ) {
                                    Text("Hand over")
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Codes are single use and only work once the order is ready.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                item { SectionHeader("In the kitchen") }
            }

            if (ui.loading) {
                item { LoadingBlock() }
            } else if (ui.rows.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Default.Receipt,
                        title = if (role == Role.STAFF) "Kitchen is clear" else "No orders yet",
                        message = if (role == Role.STAFF) {
                            "New parent orders arrive here as soon as they are paid."
                        } else {
                            "Orders placed for this account will show up here."
                        },
                        actionLabel = if (role == Role.STAFF) null else "Browse menu",
                        onAction = if (role == Role.STAFF) null else onBrowseMenu,
                    )
                }
            } else if (role == Role.STAFF) {
                items(ui.rows, key = { it.id }) { row ->
                    OrderSummaryCard(order = row, showStudent = true, onClick = { onOrderClick(row.id) }, modifier = Modifier)
                }
            } else {
                val active = ui.rows.filter { it.status.isOpen }
                val past = ui.rows.filterNot { it.status.isOpen }
                if (active.isNotEmpty()) {
                    item { SectionHeader("Active") }
                    items(active, key = { it.id }) { row ->
                        OrderSummaryCard(order = row, showStudent = false, onClick = { onOrderClick(row.id) })
                    }
                }
                if (past.isNotEmpty()) {
                    item { SectionHeader("Past orders") }
                    items(past, key = { it.id }) { row ->
                        OrderSummaryCard(order = row, showStudent = false, onClick = { onOrderClick(row.id) })
                    }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
fun OrderDetailScreen(
    ui: OrderDetailUi,
    role: Role,
    parentId: String?,
    onBack: () -> Unit,
    onAdvance: (String, OrderStatus) -> Unit,
    onCancel: (String) -> Unit,
    onDismissFeedback: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        RecessTopBar(
            title = "Order",
            subtitle = ui.order?.let { "Placed ${formatDateTime(it.order.createdAt)}" },
            onBack = onBack,
        )
        if (ui.loading) {
            LoadingBlock()
            return@Column
        }
        val wrapped = ui.order
        if (wrapped == null) {
            EmptyState(
                icon = Icons.Default.Receipt,
                title = "Order not found",
                message = "It may have been removed. Go back and refresh the list.",
            )
            return@Column
        }
        val order = wrapped.order
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            if (ui.error != null) {
                ErrorCard(ui.error, onDismiss = onDismissFeedback)
                Spacer(Modifier.height(10.dp))
            }
            if (ui.notice != null) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(ui.notice, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
                }
                Spacer(Modifier.height(10.dp))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                StatusPill(order.orderStatus)
                Text(
                    order.paymentStatus.label() + " · " + if (order.paymentMethod == "MOCK_SIMULATED") "simulated" else "gateway",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(12.dp))
            Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.medium) {
                Column(Modifier.padding(14.dp)) {
                    MetaRow("Student", ui.studentName)
                    MetaRow("Ordered by", ui.parentName)
                    if (order.note != null) MetaRow("Kitchen note", order.note)
                }
            }
            Spacer(Modifier.height(14.dp))

            if (order.orderStatus == OrderStatus.READY || order.orderStatus == OrderStatus.COLLECTED) {
                TokenCard(
                    token = order.collectionToken,
                    caption = if (order.orderStatus == OrderStatus.COLLECTED) {
                        "Code used · order collected"
                    } else {
                        "Show this code at the counter"
                    },
                )
                Spacer(Modifier.height(14.dp))
            }

            Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.medium) {
                Column(Modifier.padding(14.dp)) {
                    OrderItems(ui)
                    HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total", style = MaterialTheme.typography.titleMedium)
                        Text(formatPaise(order.totalPaise), style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Item names and prices are stored with the order, so later menu edits never rewrite history.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                paymentNote(order.paymentMethod),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(20.dp))
        }

        val actions = OrderWorkflow.allowedTransitions(order.orderStatus, role)
        if (actions.isNotEmpty()) {
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                    actions.forEach { target ->
                        val isDestructive = target == OrderStatus.CANCELLED
                        val label = actionLabel(target)
                        if (isDestructive) {
                            OutlinedButton(
                                onClick = {
                                    if (role == Role.PARENT && parentId != null) onCancel(order.id)
                                    else onAdvance(order.id, target)
                                },
                                enabled = !ui.busy,
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            ) { Text(label) }
                        } else {
                            Button(
                                onClick = { onAdvance(order.id, target) },
                                enabled = !ui.busy,
                                modifier = Modifier.fillMaxWidth().height(52.dp),
                            ) { Text(label, fontSize = 16.sp) }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    if (role == Role.STAFF && order.orderStatus == OrderStatus.READY) {
                        Text(
                            "Hand over with the code on the kitchen board — that marks it collected.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

private fun OrderStatus.actionLabelForTarget(): String = when (this) {
    OrderStatus.ACCEPTED -> "Accept order"
    OrderStatus.PREPARING -> "Start preparing"
    OrderStatus.READY -> "Mark ready for pickup"
    OrderStatus.COLLECTED -> "Mark collected"
    OrderStatus.CANCELLED -> "Cancel order"
    else -> this.label
}

private fun actionLabel(target: OrderStatus): String = target.actionLabelForTarget()

private fun PaymentStatus.label(): String = when (this) {
    PaymentStatus.PAID -> "Paid"
    PaymentStatus.UNPAID -> "Unpaid"
    PaymentStatus.REFUNDED -> "Refunded"
    PaymentStatus.FAILED -> "Payment failed"
}

private fun paymentNote(method: String): String =
    if (method == "MOCK_SIMULATED") {
        "Simulated payment for development. No real money was charged."
    } else {
        "Paid through the cafeteria payment gateway."
    }

@Composable
private fun ColumnScope.OrderItems(ui: OrderDetailUi) {
    ui.order?.items?.forEach { line ->
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Text("${line.quantity}×", style = MaterialTheme.typography.titleSmall, modifier = Modifier.width(30.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    listOfNotNull(line.itemNameSnapshot, line.size?.let { "Size $it" }).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    "${formatPaise(line.unitPricePaise)} each",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(formatPaise(line.subtotalPaise), style = MaterialTheme.typography.bodyMedium)
        }
    }
}
