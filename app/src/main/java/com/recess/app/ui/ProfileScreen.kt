package com.recess.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.recess.app.domain.Account
import com.recess.app.domain.Role
import com.recess.app.ui.components.InfoNote
import com.recess.app.ui.components.MetaRow
import com.recess.app.ui.components.RecessTopBar
import com.recess.app.ui.components.SectionHeader

@Composable
fun ProfileScreen(account: Account, onSignOut: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        RecessTopBar(title = "Profile")
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        account.name.take(1).uppercase(),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontSize = 26.sp,
                    )
                }
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(account.name, style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(4.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        shape = MaterialTheme.shapes.extraSmall,
                    ) {
                        Text(
                            when (account.role) {
                                Role.STUDENT -> "Student"
                                Role.PARENT -> "Parent"
                                Role.STAFF -> "Cafeteria staff"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.medium) {
                Column(Modifier.padding(14.dp)) {
                    MetaRow("Account", account.subtitle)
                    if (account.email != null) MetaRow("Email", account.email)
                    MetaRow("Access", accessLine(account.role))
                }
            }
            Spacer(Modifier.height(20.dp))
            SectionHeader("About this prototype")
            InfoNote(
                "School Canteen runs entirely on this device. The menu, accounts, orders and payments are local demo data, " +
                    "kept in an on-device database so changes survive app restarts. Nothing is uploaded anywhere.",
            )
            Spacer(Modifier.height(16.dp))
            Text(
                "Payments are simulated — no money moves and no gateway is contacted. Replace the mock payment " +
                    "provider with an authorised school gateway before real use.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
        }
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .height(50.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                Icon(Icons.Default.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Sign out")
            }
        }
    }
}

private fun accessLine(role: Role): String = when (role) {
    Role.STUDENT -> "View menu and own orders"
    Role.PARENT -> "Order and pay for linked children"
    Role.STAFF -> "Manage menu and fulfil orders"
}
