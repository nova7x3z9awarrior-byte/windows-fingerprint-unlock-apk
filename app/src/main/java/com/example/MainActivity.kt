package com.example

import android.os.Build
import android.os.Bundle
import android.view.HapticFeedbackConstants
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Laptop
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.biometric.BiometricAuthenticator
import com.example.model.PairedPc
import com.example.ui.FingerUnlockViewModel
import com.example.ui.HistoryScreen
import com.example.ui.HomeScreen
import com.example.ui.PairPcScreen
import com.example.ui.theme.AppBackground
import com.example.ui.theme.AppBottomNav
import com.example.ui.theme.AppNeonGreen
import com.example.ui.theme.AppTextMuted
import com.example.ui.theme.FingerUnlockTheme
import com.example.ui.theme.InterFontFamily

private enum class AppDestination {
    PAIRED_PCS,
    ACTIVITY,
    PAIR_PC,
}

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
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
    val toast by viewModel.toast.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val pairingState by viewModel.pairingState.collectAsStateWithLifecycle()
    val activityFilter by viewModel.activityFilter.collectAsStateWithLifecycle()

    var currentDestination by remember { mutableStateOf(AppDestination.PAIRED_PCS) }
    var hasAutoTriggeredPrompt by remember { mutableStateOf(false) }

    val hapticFeedback = LocalHapticFeedback.current
    val view = LocalView.current

    // Haptic feedback listener on successful unlock
    LaunchedEffect(Unit) {
        viewModel.hapticSuccessEvents.collect {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            } else {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }

    // AUTO-PROMPT FEATURE: When app opens, if a PC is paired, automatically trigger the fingerprint prompt!
    LaunchedEffect(pairedPcs) {
        val primaryPc = pairedPcs.firstOrNull()
        if (primaryPc != null && !hasAutoTriggeredPrompt) {
            hasAutoTriggeredPrompt = true
            triggerFingerprintUnlock(
                activity = activity,
                pc = primaryPc,
                viewModel = viewModel,
            )
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = AppBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            if (currentDestination != AppDestination.PAIR_PC) {
                DockedBottomNavBar(
                    currentDestination = currentDestination,
                    onDestinationSelected = { currentDestination = it },
                )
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
                AppDestination.PAIRED_PCS -> {
                    HomeScreen(
                        pairedPcs = pairedPcs,
                        reachabilityMap = reachabilityMap,
                        unlockingDeviceIds = unlockingDeviceIds,
                        toast = toast,
                        onUnlockClick = { pc ->
                            triggerFingerprintUnlock(
                                activity = activity,
                                pc = pc,
                                viewModel = viewModel,
                            )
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
                        onDismissToast = { viewModel.dismissToast() },
                    )
                }

                AppDestination.ACTIVITY -> {
                    HistoryScreen(
                        history = history,
                        filter = activityFilter,
                        onFilterChanged = { viewModel.setActivityFilter(it) },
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
                                onSaved = { currentDestination = AppDestination.PAIRED_PCS },
                            )
                        },
                        onSaveWithoutPing = {
                            viewModel.savePairedPcWithoutPing(
                                onSaved = { currentDestination = AppDestination.PAIRED_PCS },
                            )
                        },
                        onBack = {
                            viewModel.resetPairingState()
                            currentDestination = AppDestination.PAIRED_PCS
                        },
                    )
                }
            }
        }
    }
}

/**
 * Triggers AndroidX BiometricPrompt bottom popup for unlocking the specified PC.
 */
private fun triggerFingerprintUnlock(
    activity: FragmentActivity,
    pc: PairedPc,
    viewModel: FingerUnlockViewModel,
) {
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

/**
 * Docked flat bottom navigation bar matching HTML prototype:
 * Pure solid #141418, non-floating, zero-border, grid 2 columns.
 */
@Composable
private fun DockedBottomNavBar(
    currentDestination: AppDestination,
    onDestinationSelected: (AppDestination) -> Unit,
) {
    Surface(
        color = AppBottomNav,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
        ) {
            // Tab 1: Paired PCs
            val isPairedSelected = currentDestination == AppDestination.PAIRED_PCS
            val pairedColor = if (isPairedSelected) AppNeonGreen else AppTextMuted

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .clickable { onDestinationSelected(AppDestination.PAIRED_PCS) }
                    .testTag("nav-paired"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Laptop,
                    contentDescription = "Paired PCs",
                    tint = pairedColor,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Paired PCs",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = pairedColor,
                )
            }

            // Tab 2: Activity
            val isActivitySelected = currentDestination == AppDestination.ACTIVITY
            val activityColor = if (isActivitySelected) AppNeonGreen else AppTextMuted

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .clickable { onDestinationSelected(AppDestination.ACTIVITY) }
                    .testTag("nav-activity"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.History,
                    contentDescription = "Activity",
                    tint = activityColor,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Activity",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = activityColor,
                )
            }
        }
    }
}
