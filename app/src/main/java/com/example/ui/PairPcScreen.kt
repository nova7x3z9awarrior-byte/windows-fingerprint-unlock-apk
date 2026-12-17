package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.text.TextStyle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.model.PairingPayload
import com.example.model.ReachabilityStatus
import com.example.ui.theme.AppBackground
import com.example.ui.theme.AppCardBlack
import com.example.ui.theme.AppCardOffWhite
import com.example.ui.theme.AppNeonGreen
import com.example.ui.theme.AppSolidRed
import com.example.ui.theme.AppSurface
import com.example.ui.theme.AppTextMuted
import com.example.ui.theme.AppTextWhite
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily

private enum class PairTab {
    SCAN_QR,
    PASTE_JSON,
}

@Composable
fun PairPcScreen(
    pairingState: PairingUiState,
    onJsonInputChanged: (String) -> Unit,
    onQrCodeScanned: (String) -> Boolean,
    onPingPreview: () -> Unit,
    onTestAndSave: () -> Unit,
    onSaveWithoutPing: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    var selectedTab by remember { mutableStateOf(PairTab.SCAN_QR) }
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
    }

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
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = AppSurface,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable { onBack() }
                        .testTag("btn-back-pair"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = AppTextWhite,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Text(
                    text = "Pair Windows PC",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    color = AppTextWhite,
                )
            }

            // Segmented Pill Toggle (Solid, Zero Border)
            Surface(
                shape = CircleShape,
                color = AppSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Row(
                    modifier = Modifier.padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    // Scan QR Pill
                    Surface(
                        shape = CircleShape,
                        color = if (selectedTab == PairTab.SCAN_QR) AppCardOffWhite else Color.Transparent,
                        contentColor = if (selectedTab == PairTab.SCAN_QR) AppCardBlack else AppTextMuted,
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(CircleShape)
                            .clickable { selectedTab = PairTab.SCAN_QR }
                            .testTag("tab-scan-qr"),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.QrCodeScanner,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Scan QR",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                            )
                        }
                    }

                    // Paste JSON Pill
                    Surface(
                        shape = CircleShape,
                        color = if (selectedTab == PairTab.PASTE_JSON) AppCardOffWhite else Color.Transparent,
                        contentColor = if (selectedTab == PairTab.PASTE_JSON) AppCardBlack else AppTextMuted,
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(CircleShape)
                            .clickable { selectedTab = PairTab.PASTE_JSON }
                            .testTag("tab-paste-json"),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Code,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Paste JSON",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                            )
                        }
                    }
                }
            }

            // Scrollable Content Panel
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (selectedTab == PairTab.SCAN_QR) {
                    // SCAN QR PANEL
                    if (!hasCameraPermission) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = AppSurface,
                            contentColor = AppTextWhite,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CameraAlt,
                                    contentDescription = null,
                                    tint = AppNeonGreen,
                                    modifier = Modifier.size(40.dp),
                                )
                                Text(
                                    text = "Camera Access Needed",
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp,
                                    color = AppTextWhite,
                                )
                                Text(
                                    text = "Allow camera access to scan the pairing QR code displayed by FingerUnlockAgent on your PC.",
                                    fontFamily = InterFontFamily,
                                    fontSize = 13.sp,
                                    color = AppTextMuted,
                                    lineHeight = 18.sp,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Button(
                                    onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AppNeonGreen,
                                        contentColor = AppCardBlack,
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                ) {
                                    Text(
                                        text = "Enable Camera",
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                    )
                                }
                            }
                        }
                    } else if (pairingState.parsedPayload == null) {
                        // Live Viewfinder (Solid, Rounded-28dp)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1.15f)
                                .clip(RoundedCornerShape(28.dp))
                                .background(Color.Black),
                        ) {
                            QrScannerView(
                                isScanningActive = pairingState.parsedPayload == null,
                                onQrDetected = { raw -> onQrCodeScanned(raw) },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    } else {
                        // Rescan Button
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = AppSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onJsonInputChanged("") },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.QrCodeScanner,
                                    contentDescription = null,
                                    tint = AppTextWhite,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Scan Different QR Code",
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = AppTextWhite,
                                )
                            }
                        }
                    }

                    // Helper Strip: "Point camera at the FingerUnlockAgent QR code"
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = AppSurface,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Point camera at the FingerUnlockAgent QR code",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = AppTextWhite,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        )
                    }

                    // 3-Step Solid Strip (01, 02, 03)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // 01
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = AppSurface,
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = AppCardOffWhite,
                                    modifier = Modifier.size(24.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "01",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            color = AppCardBlack,
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Open Agent",
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                    color = AppTextWhite,
                                )
                            }
                        }

                        // 02
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = AppSurface,
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = AppNeonGreen,
                                    modifier = Modifier.size(24.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "02",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            color = AppCardBlack,
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Scan QR",
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                    color = AppTextWhite,
                                )
                            }
                        }

                        // 03
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = AppSurface,
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = AppCardBlack,
                                    modifier = Modifier.size(24.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "03",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            color = AppTextMuted,
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Done",
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                    color = AppTextMuted,
                                )
                            }
                        }
                    }
                } else {
                    // PASTE JSON PANEL
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = AppSurface,
                        contentColor = AppTextWhite,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "PAIRING PAYLOAD (JSON)",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = AppTextMuted,
                                )
                                Text(
                                    text = "Fill Sample",
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = AppNeonGreen,
                                    modifier = Modifier
                                        .clickable {
                                            onJsonInputChanged(
                                                """{
  "pcName": "DESKTOP-9B27JA5",
  "host": "192.168.100.5",
  "port": 59421,
  "deviceId": "phone-fa1bb77f",
  "secret": "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"
}""",
                                            )
                                        }
                                        .testTag("btn-fill-sample-json"),
                                )
                            }

                            OutlinedTextField(
                                value = pairingState.rawJson,
                                onValueChange = onJsonInputChanged,
                                placeholder = {
                                    Text(
                                        text = """{"pcName": "DESKTOP-9B27JA5", "host": "192.168.100.5", "port": 59421, "deviceId": "phone-fa1bb77f"}""",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 12.sp,
                                        color = AppTextMuted,
                                    )
                                },
                                textStyle = TextStyle(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 12.sp,
                                    color = AppTextWhite,
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = AppCardBlack,
                                    unfocusedContainerColor = AppCardBlack,
                                    focusedBorderColor = Color.Transparent,
                                    unfocusedBorderColor = Color.Transparent,
                                ),
                                shape = RoundedCornerShape(16.dp),
                                minLines = 7,
                                maxLines = 10,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("json-input"),
                            )
                        }
                    }
                }

                // Validation Error Banner
                AnimatedVisibility(visible = pairingState.validationError != null) {
                    pairingState.validationError?.let { err ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = AppSolidRed,
                            contentColor = AppTextWhite,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = AppTextWhite,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = err,
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.sp,
                                    color = AppTextWhite,
                                )
                            }
                        }
                    }
                }

                // Parsed Payload Card + Connect Button
                pairingState.parsedPayload?.let { payload ->
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = AppSurface,
                        contentColor = AppTextWhite,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = AppNeonGreen,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "Valid Pairing Payload",
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = AppNeonGreen,
                                    )
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = AppCardBlack,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { onPingPreview() },
                                ) {
                                    Text(
                                        text = "Ping",
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = AppTextWhite,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("PC Name", fontFamily = InterFontFamily, fontSize = 12.sp, color = AppTextMuted)
                                Text(payload.pcName, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = AppTextWhite)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Endpoint", fontFamily = InterFontFamily, fontSize = 12.sp, color = AppTextMuted)
                                Text("${payload.host}:${payload.port}", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = AppTextWhite)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Device ID", fontFamily = InterFontFamily, fontSize = 12.sp, color = AppTextMuted)
                                Text(payload.deviceId, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = AppTextWhite)
                            }

                            if (pairingState.pingStatus is ReachabilityStatus.Online) {
                                Text(
                                    text = "PC is reachable on Wi-Fi (${(pairingState.pingStatus as ReachabilityStatus.Online).latencyMs}ms)",
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.sp,
                                    color = AppNeonGreen,
                                )
                            } else if (pairingState.pingStatus is ReachabilityStatus.Offline) {
                                Text(
                                    text = (pairingState.pingStatus as ReachabilityStatus.Offline).reason,
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.sp,
                                    color = AppSolidRed,
                                )
                            }
                        }
                    }

                    // Test & Connect PC Button (Green)
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = AppNeonGreen,
                        contentColor = AppCardBlack,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(enabled = !pairingState.isSaving) { onTestAndSave() }
                            .testTag("btn-submit-json"),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            if (pairingState.isSaving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = AppCardBlack,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Connecting PC...",
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Link,
                                    contentDescription = null,
                                    tint = AppCardBlack,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Connect PC",
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                )
                            }
                        }
                    }

                    // Secondary: Save Directly without ping
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = AppSurface,
                        contentColor = AppTextWhite,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(enabled = !pairingState.isSaving) { onSaveWithoutPing() }
                            .testTag("btn-save-without-ping"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            Text(
                                text = "Save Without Ping",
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
    }
}
