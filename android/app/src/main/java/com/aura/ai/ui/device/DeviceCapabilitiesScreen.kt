package com.aura.ai.ui.device

import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

@Composable
fun DeviceCapabilitiesScreen() {
    val context = LocalContext.current

    val hasCalendarRead = ContextCompat.checkSelfPermission(
        context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED
    val hasCalendarWrite = ContextCompat.checkSelfPermission(
        context, Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED
    val hasContacts = ContextCompat.checkSelfPermission(
        context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
    val hasLocationCoarse = ContextCompat.checkSelfPermission(
        context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val hasLocationFine = ContextCompat.checkSelfPermission(
        context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(text = "Device Capabilities", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "These capabilities allow AURA to assist with on-device actions.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(24.dp))

        // ---- ACTION CAPABILITIES ----
        SectionHeader("Action Capabilities")
        CapabilityRow("Calendar Read", if (hasCalendarRead) "✓ Available" else "⚠ Permission Required")
        CapabilityRow("Calendar Write", if (hasCalendarWrite) "✓ Available" else "⚠ Permission Required")
        CapabilityRow("Contacts", if (hasContacts) "✓ Available" else "⚠ Permission Required")
        CapabilityRow("Phone Dialer", "✓ Available")   // ACTION_DIAL needs no permission

        Spacer(modifier = Modifier.height(24.dp))

        // ---- DEVICE CONTEXT CAPABILITIES ----
        SectionHeader("Device Context (Milestone 19)")
        CapabilityRow("Battery", "✓ Available")
        CapabilityRow("Network", "✓ Available")
        CapabilityRow("Connectivity", "✓ Available")
        CapabilityRow("Power Mode", "✓ Available")
        CapabilityRow("Screen State", "✓ Available")

        val locationStatus = when {
            hasLocationFine -> "✓ Fine Location Available"
            hasLocationCoarse -> "✓ Coarse Location Available"
            else -> "⚠ Permission Required"
        }
        CapabilityRow("Location", locationStatus)

        if (!hasLocationCoarse && !hasLocationFine) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "ℹ Location access can be granted in Android Settings → App → Permissions. " +
                       "AURA will never request location silently.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}

@Composable
fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(bottom = 4.dp)
    )
    Divider()
    Spacer(modifier = Modifier.height(8.dp))
}

@Composable
fun CapabilityRow(name: String, status: String) {
    val isAvailable = status.startsWith("✓")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = name, style = MaterialTheme.typography.bodyLarge)
        Text(
            text = status,
            style = MaterialTheme.typography.bodyMedium,
            color = if (isAvailable) MaterialTheme.colorScheme.primary else Color(0xFFB45309)
        )
    }
}
