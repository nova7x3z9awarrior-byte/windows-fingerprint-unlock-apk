package com.example

import android.os.Build
import android.os.Bundle
import android.view.HapticFeedbackConstants
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LaptopWindows
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LaptopWindows
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.biometric.BiometricAuthenticator
import com.example.ui.FingerUnlockViewModel
import com.example.ui.HistoryScreen
import com.example.ui.HomeScreen
import com.example.ui.PairPcScreen
import com.example.ui.theme.FingerUnlockTheme

private enum class AppDestination {
    HOME,
    HISTORY,
    PAIR_PC,
}

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FingerUnlockTheme {
                FingerUnlockApp(activity = this)
            }
        }
    }
}

@Composable
private fun FingerUnlockApp(
    activity: FragmentActivity,
    viewModel: FingerUnlockViewModel = viewModel(),
) {
    val pairedPcs by viewModel.pairedPcs.collectAsStateWithLifecycle()
    val reachabilityMap by viewModel.reachabilityMap.collectAsStateWithLifecycle()
    val unlockingDeviceIds by viewModel.unlockingDeviceIds.collectAsStateWithLifecycle()
    val unlockBanner by viewModel.unlockBanner.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val pairingState by viewModel.pairingState.collectAsStateWithLifecycle()

    var currentDestination by remember { mutableStateOf(AppDestination.HOME) }
    val hapticFeedback = LocalHapticFeedback.current
    val view = LocalView.current

    LaunchedEffect(Unit) {
        viewModel.hapticSuccessEvents.collect {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            } else {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            if (currentDestination != AppDestination.PAIR_PC) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp,
                    ) {
                        NavigationBarItem(
                            selected = currentDestination == AppDestination.HOME,
                            onClick = { currentDestination = AppDestination.HOME },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            icon = {
                                Icon(
                                    imageVector = if (currentDestination == AppDestination.HOME) {
                                        Icons.Rounded.LaptopWindows
                                    } else {
                                        Icons.Outlined.LaptopWindows
                                    },
                                    contentDescription = stringResource(R.string.nav_pcs),
                                )
                            },
                            label = { Text(stringResource(R.string.nav_pcs)) },
                            modifier = Modifier.testTag("nav_pcs_tab"),
                        )

                        NavigationBarItem(
                            selected = currentDestination == AppDestination.HISTORY,
                            onClick = { currentDestination = AppDestination.HISTORY },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            icon = {
                                Icon(
                                    imageVector = if (currentDestination == AppDestination.HISTORY) {
                                        Icons.Rounded.History
                                    } else {
                                        Icons.Outlined.History
                                    },
                                    contentDescription = stringResource(R.string.nav_history),
                                )
                            },
                            label = { Text(stringResource(R.string.nav_history)) },
                            modifier = Modifier.testTag("nav_history_tab"),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Crossfade(
            targetState = currentDestination,
            label = "main_navigation",
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) { destination ->
            when (destination) {
                AppDestination.HOME -> {
                    HomeScreen(
                        pairedPcs = pairedPcs,
                        reachabilityMap = reachabilityMap,
                        unlockingDeviceIds = unlockingDeviceIds,
                        unlockBanner = unlockBanner,
                        onUnlockClick = { pc ->
                            if (!unlockingDeviceIds.contains(pc.deviceId)) {
                                BiometricAuthenticator.authenticateForUnlock(
                                    activity = activity,
                                    pcName = pc.pcName,
                                    onSucceeded = {
                                        viewModel.executeUnlockAfterBiometric(pc)
                                    },
                                    onCancelledOrError = { message, isCancel ->
                                        viewModel.onBiometricError(pc, message, isCancel)
                                    },
                                )
                            }
                        },
                        onTestConnectionClick = { pc -> viewModel.testConnection(pc) },
                        onUpdateEndpoint = { deviceId, host, port ->
                            viewModel.updatePcEndpoint(deviceId, host, port)
                        },
                        onUnpairConfirmed = { pc -> viewModel.unpairPc(pc) },
                        onRefreshAllClick = { viewModel.refreshAllReachability() },
                        onPairNewPcClick = {
                            viewModel.resetPairingState()
                            currentDestination = AppDestination.PAIR_PC
                        },
                        onDismissBanner = { viewModel.dismissBanner() },
                    )
                }

                AppDestination.HISTORY -> {
                    HistoryScreen(
                        history = history,
                        onClearHistory = { viewModel.clearHistory() },
                    )
                }

                AppDestination.PAIR_PC -> {
                    PairPcScreen(
                        pairingState = pairingState,
                        onJsonInputChanged = viewModel::updatePairingJsonInput,
                        onQrCodeScanned = viewModel::onQrCodeScanned,
                        onPingPreview = viewModel::pingPairingTarget,
                        onTestAndSave = {
                            viewModel.testAndSavePairedPc(
                                onSaved = { currentDestination = AppDestination.HOME },
                            )
                        },
                        onSaveWithoutPing = {
                            viewModel.savePairedPcWithoutPing(
                                onSaved = { currentDestination = AppDestination.HOME },
                            )
                        },
                        onBack = {
                            viewModel.resetPairingState()
                            currentDestination = AppDestination.HOME
                        },
                    )
                }
            }
        }
    }
}
