package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.agent.AndroidSystemStatus
import com.example.agent.InstalledAppItem
import com.example.data.ActionType
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.IrisViolet
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianContainer
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.SolarAmber

private data class QuickControlItem(
    val title: String,
    val icon: ImageVector,
    val accent: Color,
    val type: ActionType,
    val target: String,
)

@Composable
fun AppsControlScreen(
    systemStatus: AndroidSystemStatus?,
    installedApps: List<InstalledAppItem>,
    torchOn: Boolean,
    onRefresh: () -> Unit,
    onToggleFlashlight: () -> Unit,
    onLaunchSystemAction: (ActionType, String, String) -> Unit,
    onLaunchApp: (InstalledAppItem) -> Unit,
) {
    var search by remember { mutableStateOf("") }
    val filteredApps = remember(installedApps, search) {
        if (search.isBlank()) installedApps
        else installedApps.filter { it.label.contains(search, ignoreCase = true) }
    }

    val controls = remember {
        listOf(
            QuickControlItem("Settings", Icons.Rounded.Settings, NeonCyan, ActionType.SYSTEM_CONTROL, "settings"),
            QuickControlItem("Wi-Fi", Icons.Rounded.Wifi, EmeraldPulse, ActionType.SYSTEM_CONTROL, "wifi"),
            QuickControlItem("Bluetooth", Icons.Rounded.Bluetooth, IrisViolet, ActionType.SYSTEM_CONTROL, "bluetooth"),
            QuickControlItem("Display", Icons.Rounded.DesktopWindows, NeonCyan, ActionType.SYSTEM_CONTROL, "display"),
            QuickControlItem("Camera", Icons.Rounded.CameraAlt, SolarAmber, ActionType.OPEN_APP, "camera"),
            QuickControlItem("Phone", Icons.Rounded.Phone, EmeraldPulse, ActionType.OPEN_APP, "phone"),
            QuickControlItem("Messages", Icons.Rounded.Message, NeonCyan, ActionType.OPEN_APP, "messages"),
            QuickControlItem("Browser", Icons.Rounded.Language, IrisViolet, ActionType.OPEN_APP, "browser"),
            QuickControlItem("Maps", Icons.Rounded.Map, SolarAmber, ActionType.OPEN_APP, "maps"),
            QuickControlItem("Alarms", Icons.Rounded.Alarm, NeonCyan, ActionType.OPEN_APP, "clock"),
            QuickControlItem("Files", Icons.Rounded.FolderOpen, EmeraldPulse, ActionType.OPEN_APP, "files"),
            QuickControlItem("Calculator", Icons.Rounded.Calculate, SolarAmber, ActionType.SYSTEM_CONTROL, "calculator"),
            QuickControlItem("Sound", Icons.Rounded.VolumeUp, IrisViolet, ActionType.SYSTEM_CONTROL, "sound"),
            QuickControlItem("Battery", Icons.Rounded.BatteryChargingFull, SolarAmber, ActionType.SYSTEM_CONTROL, "battery"),
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val controlCols = when {
            maxWidth >= 960.dp -> 7
            maxWidth >= 680.dp -> 4
            else -> 3
        }
        val appCols = if (maxWidth >= 820.dp) 2 else 1

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1160.dp),
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        Text("Apps & System", style = MaterialTheme.typography.displayMedium, color = MaterialTheme.colorScheme.onBackground)
                        val modeSuffix = when {
                            systemStatus?.hasHardwareKeyboard == true -> " · Keyboard Ready"
                            systemStatus?.isDesktopFormFactor == true -> " · Laptop Workspace"
                            else -> ""
                        }
                        Text(
                            text = if (systemStatus != null) {
                                "Android ${systemStatus.androidVersion} (API ${systemStatus.apiLevel}) · ${systemStatus.installedAppCount} apps$modeSuffix"
                            } else "Scanning installed Android apps...",
                            style = MaterialTheme.typography.bodySmall,
                            color = NeonCyan,
                        )
                    }
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier
                            .pointerHoverIcon(PointerIcon.Hand)
                            .testTag("refresh_apps_button"),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh apps", tint = NeonCyan)
                    }
                }
            }

            // Android OS Status Strip + Live Flashlight Switch
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ObsidianContainer,
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(14.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = systemStatus?.deviceModel ?: "Android Laptop Device",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            val bat = systemStatus?.batteryPercent?.takeIf { it >= 0 }?.let { "Battery $it%" } ?: "System Ready"
                            val formFactor = if (systemStatus?.isDesktopFormFactor == true) "Laptop / Desktop Form" else "Mobile Form"
                            Text(
                                text = "$bat · $formFactor · MyGen Integrated",
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldPulse,
                            )
                        }
                        Surface(
                            onClick = onToggleFlashlight,
                            shape = RoundedCornerShape(14.dp),
                            color = if (torchOn) SolarAmber.copy(alpha = 0.22f) else ObsidianElevated,
                            border = BorderStroke(1.dp, if (torchOn) SolarAmber else ObsidianOutline),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .pointerHoverIcon(PointerIcon.Hand)
                                .testTag("flashlight_toggle_button"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            ) {
                                Icon(
                                    imageVector = if (torchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                                    contentDescription = "Toggle flashlight",
                                    tint = if (torchOn) SolarAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (torchOn) "Light ON" else "Light OFF",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (torchOn) SolarAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // Adaptive Quick Android Controls
            item {
                Text("Quick Controls", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    controls.chunked(controlCols).forEach { rowItems ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            rowItems.forEach { item ->
                                Surface(
                                    onClick = { onLaunchSystemAction(item.type, "Open ${item.title}", item.target) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = ObsidianContainer,
                                    border = BorderStroke(1.dp, ObsidianOutline),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .pointerHoverIcon(PointerIcon.Hand)
                                        .testTag("control_${item.target}"),
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                                    ) {
                                        Icon(item.icon, contentDescription = item.title, tint = item.accent, modifier = Modifier.size(22.dp))
                                        Spacer(Modifier.height(6.dp))
                                        Text(item.title, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                            repeat(controlCols - rowItems.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Search installed apps
            item {
                Spacer(Modifier.height(4.dp))
                Text("Installed Device Apps", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search apps to launch...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = NeonCyan) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("apps_search_input"),
                )
            }

            if (filteredApps.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ObsidianContainer,
                        border = BorderStroke(1.dp, ObsidianOutline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(20.dp),
                        ) {
                            Icon(Icons.Rounded.Apps, contentDescription = null, tint = NeonCyan.copy(alpha = 0.6f), modifier = Modifier.size(36.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("No matching apps found", style = MaterialTheme.typography.titleSmall)
                            Text("Use Quick Controls above or ask MyGen to open web apps.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            } else {
                val appRows = filteredApps.chunked(appCols)
                items(appRows, key = { row -> row.joinToString("_") { it.packageName } }) { rowApps ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        rowApps.forEach { app ->
                            InstalledAppCard(
                                app = app,
                                onLaunchApp = onLaunchApp,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(appCols - rowApps.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InstalledAppCard(
    app: InstalledAppItem,
    onLaunchApp: (InstalledAppItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ObsidianContainer,
        border = BorderStroke(1.dp, ObsidianOutline),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable { onLaunchApp(app) }
            .testTag("app_item_${app.packageName}"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            if (app.icon != null) {
                Image(
                    bitmap = app.icon.asImageBitmap(),
                    contentDescription = app.label,
                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)),
                )
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(ObsidianElevated),
                ) {
                    Icon(Icons.Rounded.Apps, contentDescription = null, tint = NeonCyan)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(app.label, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text("Open", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
        }
    }
}
