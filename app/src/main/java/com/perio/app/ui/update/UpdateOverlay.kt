package com.perio.app.ui.update

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.perio.app.data.update.UpdateManager
import com.perio.app.ui.components.DashedPill
import com.perio.app.ui.components.RoundCancelButton
import com.perio.app.ui.components.dashedPillBorder
import com.perio.app.ui.theme.InstrumentSerifFontFamily
import com.perio.app.ui.theme.InterFontFamily
import com.perio.app.ui.theme.PerioThemeTokens
import com.perio.app.ui.theme.serifHeadline
import com.perio.domain.update.UpdateInfo
import kotlin.math.roundToInt

sealed interface UpdateUiState {
    data object Hidden : UpdateUiState
    data class Available(val info: UpdateInfo) : UpdateUiState
    data class NeedsPermission(
        val info: UpdateInfo,
        val permissionDeniedPreviously: Boolean = false,
    ) : UpdateUiState
    data class Downloading(
        val info: UpdateInfo,
        val progress: Float,
    ) : UpdateUiState
    data class Error(
        val info: UpdateInfo,
        val message: String,
    ) : UpdateUiState
}

@Composable
fun UpdateOverlay(
    state: UpdateUiState,
    updateManager: UpdateManager,
    onConfirmUpdate: (UpdateInfo) -> Unit,
    onPermissionResultReturned: (UpdateInfo) -> Unit,
    onDismiss: () -> Unit,
) {
    if (state is UpdateUiState.Hidden) return

    val colors = PerioThemeTokens.colors
    val gradientScrim = remember(colors.gradientTop, colors.gradientMid, colors.gradientBottom) {
        Brush.verticalGradient(
            0.0f to colors.gradientTop.copy(alpha = 0.90f),
            0.55f to colors.gradientMid.copy(alpha = 0.88f),
            1.0f to colors.gradientBottom.copy(alpha = 0.90f),
        )
    }

    val currentInfo: UpdateInfo = when (state) {
        is UpdateUiState.Available -> state.info
        is UpdateUiState.NeedsPermission -> state.info
        is UpdateUiState.Downloading -> state.info
        is UpdateUiState.Error -> state.info
        UpdateUiState.Hidden -> return
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        onPermissionResultReturned(currentInfo)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.28f))
            .background(gradientScrim)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Dashed version chip
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f))
                    .dashedPillBorder(Color.White.copy(alpha = 0.55f), selected = false)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Text(
                    text = "Version ${currentInfo.versionName}",
                    color = Color.White,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            when (state) {
                is UpdateUiState.Available -> {
                    Text(
                        text = serifHeadline(prefix = "A new ", italicAccent = "update", suffix = " is ready"),
                        color = Color.White,
                        fontFamily = InstrumentSerifFontFamily,
                        fontSize = 36.sp,
                        lineHeight = 40.sp,
                        textAlign = TextAlign.Center,
                    )

                    if (state.info.releaseNotes.isNotBlank()) {
                        Spacer(modifier = Modifier.height(18.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                        ) {
                            Text(
                                text = state.info.releaseNotes,
                                color = Color.White.copy(alpha = 0.92f),
                                fontFamily = InterFontFamily,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(28.dp))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        DashedPill(
                            text = "Update",
                            selected = true,
                            onGradient = true,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onConfirmUpdate(state.info) },
                        )
                        DashedPill(
                            text = "Later",
                            selected = false,
                            onGradient = true,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = onDismiss,
                        )
                    }
                }

                is UpdateUiState.NeedsPermission -> {
                    Text(
                        text = serifHeadline(prefix = "Allow ", italicAccent = "app installs"),
                        color = Color.White,
                        fontFamily = InstrumentSerifFontFamily,
                        fontSize = 36.sp,
                        lineHeight = 40.sp,
                        textAlign = TextAlign.Center,
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = if (state.permissionDeniedPreviously) {
                            "Install permission is still off. Enable \"Allow from this source\" for Perio in Settings to install updates directly."
                        } else {
                            "Because Perio updates directly from GitHub with no app store, Android asks you to allow installs from this app once."
                        },
                        color = Color.White.copy(alpha = 0.84f),
                        fontFamily = InterFontFamily,
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        textAlign = TextAlign.Center,
                    )

                    Spacer(modifier = Modifier.height(28.dp))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        DashedPill(
                            text = "Open Settings",
                            selected = true,
                            onGradient = true,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                permissionLauncher.launch(updateManager.buildInstallPermissionIntent())
                            },
                        )
                        DashedPill(
                            text = "Later",
                            selected = false,
                            onGradient = true,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = onDismiss,
                        )
                    }
                }

                is UpdateUiState.Downloading -> {
                    Text(
                        text = serifHeadline(prefix = "Downloading ", italicAccent = "update"),
                        color = Color.White,
                        fontFamily = InstrumentSerifFontFamily,
                        fontSize = 34.sp,
                        lineHeight = 38.sp,
                        textAlign = TextAlign.Center,
                    )

                    Spacer(modifier = Modifier.height(28.dp))

                    Box(
                        modifier = Modifier.size(132.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokePx = 4.dp.toPx()
                            val inset = strokePx / 2f
                            val arcSize = Size(size.width - strokePx, size.height - strokePx)
                            drawArc(
                                color = Color.White.copy(alpha = 0.24f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokePx),
                            )
                            drawArc(
                                color = Color.White,
                                startAngle = -90f,
                                sweepAngle = 360f * state.progress.coerceIn(0.03f, 1f),
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round),
                            )
                        }
                        Text(
                            text = "${(state.progress * 100f).roundToInt()}%",
                            color = Color.White,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 24.sp,
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Verifying SHA-256 checksum automatically…",
                        color = Color.White.copy(alpha = 0.76f),
                        fontFamily = InterFontFamily,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                    )
                }

                is UpdateUiState.Error -> {
                    Text(
                        text = serifHeadline(prefix = "Update ", italicAccent = "paused"),
                        color = Color.White,
                        fontFamily = InstrumentSerifFontFamily,
                        fontSize = 36.sp,
                        lineHeight = 40.sp,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = state.message,
                        color = Color.White.copy(alpha = 0.85f),
                        fontFamily = InterFontFamily,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(26.dp))
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        DashedPill(
                            text = "Try again",
                            selected = true,
                            onGradient = true,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onConfirmUpdate(state.info) },
                        )
                        DashedPill(
                            text = "Later",
                            selected = false,
                            onGradient = true,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = onDismiss,
                        )
                    }
                }

                UpdateUiState.Hidden -> Unit
            }
        }

        if (state !is UpdateUiState.Downloading) {
            RoundCancelButton(
                onClick = onDismiss,
                contentDescription = "Dismiss update",
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 26.dp),
            )
        }
    }
}
