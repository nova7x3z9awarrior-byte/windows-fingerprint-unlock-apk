package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LaptopWindows
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.PairedPc
import com.example.model.ReachabilityStatus
import com.example.model.UnlockStatusBanner
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun HomeScreen(
    pairedPcs: List<PairedPc>,
    reachabilityMap: Map<String, ReachabilityStatus>,
    unlockingDeviceIds: Set<String>,
    unlockBanner: UnlockStatusBanner?,
    onUnlockClick: (PairedPc) -> Unit,
    onTestConnectionClick: (PairedPc) -> Unit,
    onUpdateEndpoint: (deviceId: String, host: String, port: Int) -> Boolean,
    onUnpairConfirmed: (PairedPc) -> Unit,
    onRefreshAllClick: () -> Unit,
    onPairNewPcClick: () -> Unit,
    onDismissBanner: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var pcPendingUnpair by remember { mutableStateOf<PairedPc?>(null) }
    var pcPendingEdit by remember { mutableStateOf<PairedPc?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter),
        ) {
            HomeHeader(
                pcCount = pairedPcs.size,
                onRefreshAllClick = onRefreshAllClick,
                onPairNewPcClick = onPairNewPcClick,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            AnimatedVisibility(
                visible = unlockBanner != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                if (unlockBanner != null) {
                    UnlockStatusBannerCard(
                        banner = unlockBanner,
                        onDismiss = onDismissBanner,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp),
                    )
                }
            }

            if (pairedPcs.isEmpty()) {
                EmptyPairedPcsState(
                    onPairNewPcClick = onPairNewPcClick,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(pairedPcs, key = { it.deviceId }) { pc ->
                        val reachability = reachabilityMap[pc.deviceId] ?: ReachabilityStatus.Unknown
                        val isUnlockingThisPc = unlockingDeviceIds.contains(pc.deviceId)

                        PairedPcCard(
                            pc = pc,
                            reachability = reachability,
                            isUnlocking = isUnlockingThisPc,
                            onUnlockClick = { onUnlockClick(pc) },
                            onTestConnectionClick = { onTestConnectionClick(pc) },
                            onEditEndpointClick = { pcPendingEdit = pc },
                            onUnpairClick = { pcPendingUnpair = pc },
                        )
                    }
                }
            }
        }
    }

    pcPendingEdit?.let { targetPc ->
        EditEndpointDialog(
            pc = targetPc,
            onDismiss = { pcPendingEdit = null },
            onSave = { host, port ->
                val ok = onUpdateEndpoint(targetPc.deviceId, host, port)
                if (ok) {
                    pcPendingEdit = null
                }
                ok
            },
        )
    }

    pcPendingUnpair?.let { targetPc ->
        AlertDialog(
            onDismissRequest = { pcPendingUnpair = null },
            containerColor = MaterialTheme.colorScheme.surface,
            icon = {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                )
            },
            title = {
                Text(
                    text = "Unpair ${targetPc.pcName}?",
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Text(
                    text = "This removes the saved shared secret from encrypted storage on your phone. You will need to re-pair via QR or JSON to unlock this PC again.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUnpairConfirmed(targetPc)
                        pcPendingUnpair = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.testTag("confirm_unpair_button"),
                ) {
                    Text(stringResource(R.string.unpair_pc))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pcPendingUnpair = null },
                    modifier = Modifier.testTag("cancel_unpair_button"),
                ) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun HomeHeader(
    pcCount: Int,
    onRefreshAllClick: () -> Unit,
    onPairNewPcClick: () -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surface) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 16.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.LockOpen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (pcCount == 0) {
                        "Local Wi-Fi Windows Unlock"
                    } else {
                        "$pcCount paired ${if (pcCount == 1) "PC" else "PCs"}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (pcCount > 0) {
                IconButton(
                    onClick = onRefreshAllClick,
                    modifier = Modifier.testTag("refresh_all_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "Refresh reachability",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            Button(
                onClick = onPairNewPcClick,
                shape = MaterialTheme.shapes.small,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier.testTag("pair_pc_header_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = stringResource(R.string.pair_pc_action))
            }
        }
    }
}

@Composable
private fun UnlockStatusBannerCard(
    banner: UnlockStatusBanner,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val containerColor = when (banner) {
        is UnlockStatusBanner.Unlocking -> MaterialTheme.colorScheme.primaryContainer
        is UnlockStatusBanner.Success -> MaterialTheme.colorScheme.secondaryContainer
        is UnlockStatusBanner.Error -> MaterialTheme.colorScheme.errorContainer
    }
    val contentColor = when (banner) {
        is UnlockStatusBanner.Unlocking -> MaterialTheme.colorScheme.onPrimaryContainer
        is UnlockStatusBanner.Success -> MaterialTheme.colorScheme.onSecondaryContainer
        is UnlockStatusBanner.Error -> MaterialTheme.colorScheme.onErrorContainer
    }
    val borderColor = when (banner) {
        is UnlockStatusBanner.Unlocking -> MaterialTheme.colorScheme.primary
        is UnlockStatusBanner.Success -> MaterialTheme.colorScheme.secondary
        is UnlockStatusBanner.Error -> MaterialTheme.colorScheme.error
    }

    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .testTag("unlock_status_banner"),
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when (banner) {
                is UnlockStatusBanner.Unlocking -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.5.dp,
                        color = contentColor,
                    )
                }

                is UnlockStatusBanner.Success -> {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                }

                is UnlockStatusBanner.Error -> {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when (banner) {
                        is UnlockStatusBanner.Unlocking -> "Unlocking ${banner.pcName}…"
                        is UnlockStatusBanner.Success -> "${banner.message} — ${banner.pcName}"
                        is UnlockStatusBanner.Error -> "${banner.pcName} • Unlock Failed"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                if (banner is UnlockStatusBanner.Error) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = banner.message,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }

            if (banner !is UnlockStatusBanner.Unlocking) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("dismiss_banner_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss message",
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun PairedPcCard(
    pc: PairedPc,
    reachability: ReachabilityStatus,
    isUnlocking: Boolean,
    onUnlockClick: () -> Unit,
    onTestConnectionClick: () -> Unit,
    onEditEndpointClick: () -> Unit,
    onUnpairClick: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (reachability is ReachabilityStatus.Online) {
                MaterialTheme.colorScheme.secondary
            } else {
                MaterialTheme.colorScheme.outline
            },
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pc_card_${pc.deviceId}"),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.LaptopWindows,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pc.pcName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    ReachabilityBadge(reachability = reachability)
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.testTag("pc_menu_button_${pc.deviceId}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = "PC options",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit IP / Port") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = null,
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onEditEndpointClick()
                            },
                            modifier = Modifier.testTag("edit_endpoint_${pc.deviceId}"),
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(R.string.unpair_pc),
                                    color = MaterialTheme.colorScheme.error,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onUnpairClick()
                            },
                            modifier = Modifier.testTag("unpair_button_${pc.deviceId}"),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "HOST & PORT",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${pc.host}:${pc.port}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "DEVICE ID",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = pc.deviceId,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (reachability is ReachabilityStatus.Offline) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = reachability.reason,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = onUnlockClick,
                enabled = !isUnlocking,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("unlock_button_${pc.deviceId}"),
            ) {
                if (isUnlocking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.5.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Unlocking…",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Fingerprint,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.unlock_with_fingerprint),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = onTestConnectionClick,
                enabled = reachability !is ReachabilityStatus.Checking,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("test_connection_button_${pc.deviceId}"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.NetworkCheck,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.test_connection))
            }
        }
    }
}

@Composable
private fun EditEndpointDialog(
    pc: PairedPc,
    onDismiss: () -> Unit,
    onSave: (host: String, port: Int) -> Boolean,
) {
    var hostInput by remember(pc.deviceId) { mutableStateOf(pc.host) }
    var portInput by remember(pc.deviceId) { mutableStateOf(pc.port.toString()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Edit ${pc.pcName} Endpoint",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Update the Windows PC IP address or port if your Wi-Fi router assigned a new IP.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                OutlinedTextField(
                    value = hostInput,
                    onValueChange = {
                        hostInput = it
                        errorText = null
                    },
                    label = { Text("Host IP or Hostname") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_host_input"),
                )

                OutlinedTextField(
                    value = portInput,
                    onValueChange = { input ->
                        portInput = input.filter { it.isDigit() }
                        errorText = null
                    },
                    label = { Text("Port") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_port_input"),
                )

                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedPort = portInput.toIntOrNull()
                    if (parsedPort == null || parsedPort !in 1..65535) {
                        errorText = "Port must be between 1 and 65535."
                        return@Button
                    }
                    if (!onSave(hostInput, parsedPort)) {
                        errorText = "Enter a valid IP address or hostname."
                    }
                },
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.testTag("save_endpoint_button"),
            ) {
                Text("Save & Ping")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
private fun ReachabilityBadge(reachability: ReachabilityStatus) {
    val (bgColor, fgColor, label) = when (reachability) {
        is ReachabilityStatus.Online -> Triple(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            "${stringResource(R.string.status_reachable)} • ${reachability.latencyMs}ms",
        )

        is ReachabilityStatus.Offline -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            stringResource(R.string.status_unreachable),
        )

        ReachabilityStatus.Checking -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            stringResource(R.string.status_checking),
        )

        ReachabilityStatus.Unknown -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            stringResource(R.string.status_unknown),
        )
    }

    Surface(
        color = bgColor,
        contentColor = fgColor,
        shape = RoundedCornerShape(6.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (reachability is ReachabilityStatus.Checking) {
                CircularProgressIndicator(
                    modifier = Modifier.size(10.dp),
                    strokeWidth = 1.8.dp,
                    color = fgColor,
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(fgColor),
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

@Composable
private fun EmptyPairedPcsState(
    onPairNewPcClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(84.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Fingerprint,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(44.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = stringResource(R.string.empty_pcs_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.empty_pcs_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp),
        )

        Spacer(modifier = Modifier.height(20.dp))

        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                QuickStepRow(
                    icon = Icons.Rounded.Wifi,
                    text = "Connect your phone and Windows PC to the same Wi-Fi network.",
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                QuickStepRow(
                    icon = Icons.Outlined.QrCodeScanner,
                    text = "Start FingerUnlockAgent.exe on Windows and scan its pairing QR code.",
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                QuickStepRow(
                    icon = Icons.Rounded.Fingerprint,
                    text = "Press Win + L on Windows, then tap Unlock with Fingerprint.",
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = onPairNewPcClick,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("empty_pair_pc_button"),
        ) {
            Icon(
                imageVector = Icons.Outlined.QrCodeScanner,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Pair Windows PC",
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

@Composable
private fun QuickStepRow(
    icon: ImageVector,
    text: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
