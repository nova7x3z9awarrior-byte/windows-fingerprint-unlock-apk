package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Laptop
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.NetworkPing
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SignalWifiOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.PairedPc
import com.example.model.ReachabilityStatus
import com.example.ui.theme.AppBackground
import com.example.ui.theme.AppCardBlack
import com.example.ui.theme.AppCardOffWhite
import com.example.ui.theme.AppNeonGreen
import com.example.ui.theme.AppSolidRed
import com.example.ui.theme.AppSurface
import com.example.ui.theme.AppSurfaceElevated
import com.example.ui.theme.AppTextMuted
import com.example.ui.theme.AppTextMutedDark
import com.example.ui.theme.AppTextWhite
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun HomeScreen(
    pairedPcs: List<PairedPc>,
    reachabilityMap: Map<String, ReachabilityStatus>,
    unlockingDeviceIds: Set<String>,
    toast: InAppToast?,
    onUnlockClick: (PairedPc) -> Unit,
    onTestConnectionClick: (PairedPc) -> Unit,
    onUpdateEndpoint: (deviceId: String, host: String, port: Int) -> Boolean,
    onUnpairConfirmed: (PairedPc) -> Unit,
    onRefreshAllClick: () -> Unit,
    onPairNewPcClick: () -> Unit,
    onDismissToast: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var pcPendingUnpair by remember { mutableStateOf<PairedPc?>(null) }
    var pcPendingEdit by remember { mutableStateOf<PairedPc?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter),
        ) {
            // In-App Toast Banner (Docked, Non-Floating)
            AnimatedVisibility(
                visible = toast != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                if (toast != null) {
                    ToastBanner(
                        toast = toast,
                        onDismiss = onDismissToast,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                }
            }

            // Top Header
            HomeTopHeader(
                pcCount = pairedPcs.size,
                onRefreshClick = onRefreshAllClick,
                onPairClick = onPairNewPcClick,
            )

            if (pairedPcs.isEmpty()) {
                DisconnectedEmptySection(
                    onPairClick = onPairNewPcClick,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(pairedPcs, key = { it.deviceId }) { pc ->
                        val reachability = reachabilityMap[pc.deviceId] ?: ReachabilityStatus.Unknown
                        val isUnlocking = unlockingDeviceIds.contains(pc.deviceId)

                        ConnectedDesktopCard(
                            pc = pc,
                            reachability = reachability,
                            isUnlocking = isUnlocking,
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
            containerColor = AppSurface,
            shape = RoundedCornerShape(22.dp),
            icon = {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = null,
                    tint = AppSolidRed,
                )
            },
            title = {
                Text(
                    text = "Unpair ${targetPc.pcName}?",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 19.sp,
                    color = AppTextWhite,
                )
            },
            text = {
                Text(
                    text = "This removes the saved shared secret from encrypted storage on your phone. You will need to re-pair via QR or JSON to unlock this PC again.",
                    fontFamily = InterFontFamily,
                    fontSize = 13.sp,
                    color = AppTextMuted,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUnpairConfirmed(targetPc)
                        pcPendingUnpair = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppSolidRed,
                        contentColor = AppTextWhite,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("confirm_unpair_button"),
                ) {
                    Text(
                        text = stringResource(R.string.unpair_pc),
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pcPendingUnpair = null },
                    modifier = Modifier.testTag("cancel_unpair_button"),
                ) {
                    Text(
                        text = "Cancel",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = AppTextWhite,
                    )
                }
            },
        )
    }
}

@Composable
private fun ToastBanner(
    toast: InAppToast,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = if (toast.isSuccess) AppNeonGreen else AppSolidRed
    val fg = if (toast.isSuccess) AppCardBlack else AppTextWhite

    Surface(
        color = bg,
        contentColor = fg,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("in_app_toast"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = toast.message,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = "Close",
                tint = fg,
                modifier = Modifier
                    .size(16.dp)
                    .clickable { onDismiss() }
                    .testTag("toast_close_button"),
            )
        }
    }
}

@Composable
private fun HomeTopHeader(
    pcCount: Int,
    onRefreshClick: () -> Unit,
    onPairClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = if (pcCount == 1) "1 paired PC" else "$pcCount paired PCs",
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            color = AppTextMuted,
            modifier = Modifier.testTag("paired_subtitle"),
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Circular refresh button
            Surface(
                shape = CircleShape,
                color = AppSurface,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable { onRefreshClick() }
                    .testTag("btn_refresh"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "Refresh status",
                        tint = AppTextWhite,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            // Pair PC pill button
            Surface(
                shape = CircleShape,
                color = AppCardOffWhite,
                modifier = Modifier
                    .height(40.dp)
                    .clip(CircleShape)
                    .clickable { onPairClick() }
                    .testTag("btn_open_pair"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = AppCardBlack,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Pair PC",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = AppCardBlack,
                    )
                }
            }
        }
    }
}

@Composable
private fun ConnectedDesktopCard(
    pc: PairedPc,
    reachability: ReachabilityStatus,
    isUnlocking: Boolean,
    onUnlockClick: () -> Unit,
    onTestConnectionClick: () -> Unit,
    onEditEndpointClick: () -> Unit,
    onUnpairClick: () -> Unit,
) {
    val isOnline = reachability is ReachabilityStatus.Online
    val isChecking = reachability is ReachabilityStatus.Checking

    val cardBg = if (isOnline) AppNeonGreen else AppSurface
    val cardFg = if (isOnline) AppCardBlack else AppTextWhite
    val monitorIconColor = if (isOnline) AppNeonGreen else AppSolidRed
    val statusDotColor = if (isOnline) AppNeonGreen else AppSolidRed
    val statusLabel = when (reachability) {
        is ReachabilityStatus.Online -> "Online"
        is ReachabilityStatus.Offline -> "Offline"
        ReachabilityStatus.Checking -> "Checking"
        ReachabilityStatus.Unknown -> "Unknown"
    }

    var menuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Hero PC Card
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = cardBg,
            contentColor = cardFg,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pc_hero_card"),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Monitor Icon Box
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = AppCardBlack,
                            modifier = Modifier.size(44.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Laptop,
                                    contentDescription = null,
                                    tint = monitorIconColor,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }

                        Column {
                            Text(
                                text = pc.pcName,
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 19.sp,
                                color = cardFg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            // Status Pill
                            Surface(
                                shape = CircleShape,
                                color = AppCardBlack,
                                modifier = Modifier.clip(CircleShape),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(statusDotColor),
                                    )
                                    Text(
                                        text = statusLabel,
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = AppTextWhite,
                                    )
                                }
                            }
                        }
                    }

                    // PC Menu Button
                    Box {
                        Surface(
                            shape = CircleShape,
                            color = AppCardBlack,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable { menuExpanded = true }
                                .testTag("btn_pc_menu"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.MoreVert,
                                    contentDescription = "Options",
                                    tint = AppTextWhite,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            containerColor = AppSurface,
                            modifier = Modifier.clip(RoundedCornerShape(18.dp)),
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Edit IP / Port",
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        color = AppTextWhite,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = null,
                                        tint = AppTextWhite,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onEditEndpointClick()
                                },
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Unpair PC",
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        color = AppSolidRed,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = null,
                                        tint = AppSolidRed,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onUnpairClick()
                                },
                            )
                        }
                    }
                }

                // Offline Warning Banner (visible only when offline)
                if (reachability is ReachabilityStatus.Offline) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = AppSolidRed,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Cannot reach PC on Wi-Fi. Check that phone and PC are on the same Wi-Fi and port ${pc.port} is open.",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = AppTextWhite,
                            lineHeight = 16.sp,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Primary CTA: Unlock with Fingerprint
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = AppCardBlack,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(enabled = !isUnlocking) { onUnlockClick() }
                        .testTag("btn_unlock_fp"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        if (isUnlocking) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = AppNeonGreen,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Verifying Fingerprint...",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = AppTextWhite,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Fingerprint,
                                contentDescription = null,
                                tint = AppNeonGreen,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Unlock with Fingerprint",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = AppTextWhite,
                            )
                        }
                    }
                }
            }
        }

        // Bento Info Grid (2 Columns, Zero Strokes, Pure Solid Contrast)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Card 1: HOST & PORT (White)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = AppCardOffWhite,
                contentColor = AppCardBlack,
                modifier = Modifier.weight(1f),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "HOST & PORT",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = AppTextMutedDark,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${pc.host}:${pc.port}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        color = AppCardBlack,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Card 2: DEVICE ID (Charcoal)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = AppSurface,
                contentColor = AppTextWhite,
                modifier = Modifier.weight(1f),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "DEVICE ID",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = AppTextMuted,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = pc.deviceId,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = AppTextWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Secondary Action: Test Connection
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = AppSurface,
            contentColor = AppTextWhite,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(20.dp))
                .clickable(enabled = !isChecking) { onTestConnectionClick() }
                .testTag("btn_test_conn"),
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                if (isChecking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = AppNeonGreen,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Pinging PC...",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = AppTextWhite,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.NetworkPing,
                        contentDescription = null,
                        tint = AppNeonGreen,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Test Connection",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = AppTextWhite,
                    )
                }
            }
        }
    }
}

@Composable
private fun DisconnectedEmptySection(
    onPairClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = AppSurface,
            contentColor = AppTextWhite,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = AppCardBlack,
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.SignalWifiOff,
                            contentDescription = null,
                            tint = AppTextMuted,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }

                Column {
                    Surface(
                        shape = CircleShape,
                        color = AppCardBlack,
                    ) {
                        Text(
                            text = "NO DESKTOP CONNECTED",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = AppTextMuted,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Pair your Windows PC",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                        color = AppTextWhite,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Your desktop controls will appear here once connected. Scan the QR code from FingerUnlockAgent on your PC.",
                        fontFamily = InterFontFamily,
                        fontSize = 13.sp,
                        color = AppTextMuted,
                        lineHeight = 18.sp,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = AppNeonGreen,
                    contentColor = AppCardBlack,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onPairClick() }
                        .testTag("btn_empty_pair"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.QrCodeScanner,
                            contentDescription = null,
                            tint = AppCardBlack,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Pair Windows PC",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = AppCardBlack,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 2 Quick Step Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = AppSurface,
                modifier = Modifier.weight(1f),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "01",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = AppNeonGreen,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Open Agent",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = AppTextWhite,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Run on Windows",
                        fontFamily = InterFontFamily,
                        fontSize = 11.sp,
                        color = AppTextMuted,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = AppSurface,
                modifier = Modifier.weight(1f),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "02",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = AppNeonGreen,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Scan & Unlock",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = AppTextWhite,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Same Wi-Fi network",
                        fontFamily = InterFontFamily,
                        fontSize = 11.sp,
                        color = AppTextMuted,
                    )
                }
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
        containerColor = AppSurface,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = "Edit ${pc.pcName} Endpoint",
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 19.sp,
                color = AppTextWhite,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Update the Windows PC IP address or port if your Wi-Fi router assigned a new IP.",
                    fontFamily = InterFontFamily,
                    fontSize = 12.sp,
                    color = AppTextMuted,
                )

                OutlinedTextField(
                    value = hostInput,
                    onValueChange = {
                        hostInput = it
                        errorText = null
                    },
                    label = { Text("Host IP or Hostname", color = AppTextMuted) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        color = AppTextWhite,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = portInput,
                    onValueChange = { input ->
                        portInput = input.filter { it.isDigit() }
                        errorText = null
                    },
                    label = { Text("Port", color = AppTextMuted) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        color = AppTextWhite,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        fontFamily = InterFontFamily,
                        fontSize = 12.sp,
                        color = AppSolidRed,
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
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppNeonGreen,
                    contentColor = AppCardBlack,
                ),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text(
                    text = "Save & Ping",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Cancel",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = AppTextWhite,
                )
            }
        },
    )
}
