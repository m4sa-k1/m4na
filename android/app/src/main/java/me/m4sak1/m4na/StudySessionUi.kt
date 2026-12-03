package me.m4sak1.m4na

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun StudyModeSelectorOverlay(
    subject: Subject,
    backgroundPreset: BackgroundPreset,
    pomodoroConfig: PomodoroConfig,
    onSelectMode: (StudyMode) -> Unit,
    onDismiss: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedAbstractBackground(preset = backgroundPreset)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.22f))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(subject.color)
                    )
                    Text(
                        text = subject.name,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "閉じる", tint = Color.White)
                }
            }

            // Open, minimal 2-column mode selector floating directly over the abstract background
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MinimalModeOption(
                    iconRes = R.drawable.ic_clock_loader_20,
                    title = "ポモドーロ",
                    subtitle = "${formatDurationJa(pomodoroConfig.focusSec.toLong())} · ${formatDurationJa(pomodoroConfig.shortBreakSec.toLong())}",
                    onClick = { onSelectMode(StudyMode.Pomodoro) },
                    modifier = Modifier.weight(1f)
                )

                MinimalModeOption(
                    iconRes = R.drawable.ic_timer_3_alt_1,
                    title = "ストップウォッチ",
                    subtitle = "フリー計測",
                    onClick = { onSelectMode(StudyMode.Stopwatch) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun MinimalModeOption(
    iconRes: Int,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(28.dp))
            .background(Color.White.copy(alpha = 0.14f))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = title,
            tint = Color.White,
            modifier = Modifier.size(34.dp)
        )
        Text(
            text = title,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center
        )
        Text(
            text = subtitle,
            fontSize = 11.sp,
            color = Color.White.copy(alpha = 0.72f),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun ActiveStudyScreen(
    timer: TimerSnapshot,
    backgroundPreset: BackgroundPreset,
    onTogglePause: () -> Unit,
    onFinish: () -> Unit
) {
    var showFinishConfirm by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedAbstractBackground(preset = backgroundPreset)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.20f))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Subject & Phase
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(Color(timer.subjectColorArgb))
                    )
                    Text(
                        text = timer.subjectName,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                val phaseLabel = if (timer.mode == StudyMode.Pomodoro) {
                    "${timer.phase.label} · ${timer.completedSets + 1}/${timer.totalSetsTarget}"
                } else {
                    "ストップウォッチ"
                }
                Text(
                    text = if (timer.isPaused) "$phaseLabel · 一時停止" else phaseLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.75f)
                )
            }

            // Center Fixed-Width Tabular Timer (never jitters horizontally)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                FixedWidthTimerText(text = formatDurationHms(timer.displaySec))

                if (timer.mode == StudyMode.Pomodoro && timer.phaseTotalSec > 0L) {
                    val progress = (timer.displaySec.toFloat() / timer.phaseTotalSec.toFloat()).coerceIn(0f, 1f)
                    Canvas(
                        modifier = Modifier
                            .width(200.dp)
                            .height(22.dp)
                    ) {
                        val barH = 4.dp.toPx()
                        val cy = size.height / 2f
                        val radius = CornerRadius(barH / 2f, barH / 2f)

                        // Track
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.22f),
                            topLeft = Offset(0f, cy - barH / 2f),
                            size = Size(size.width, barH),
                            cornerRadius = radius
                        )

                        val fillW = (size.width * progress).coerceAtLeast(0f)
                        if (fillW > 1f) {
                            // Gradient bar brighter toward the shrinking tip
                            drawRoundRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.60f),
                                        Color.White.copy(alpha = 0.98f)
                                    ),
                                    startX = 0f,
                                    endX = fillW
                                ),
                                topLeft = Offset(0f, cy - barH / 2f),
                                size = Size(fillW, barH),
                                cornerRadius = radius
                            )

                            // Glowing tip halo
                            val glowRadius = 11.dp.toPx()
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.95f),
                                        Color.White.copy(alpha = 0.35f),
                                        Color.Transparent
                                    ),
                                    center = Offset(fillW, cy),
                                    radius = glowRadius
                                ),
                                radius = glowRadius,
                                center = Offset(fillW, cy)
                            )
                        }
                    }
                }
            }

            // Bottom Minimal Controls
            Row(
                horizontalArrangement = Arrangement.spacedBy(36.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 20.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onTogglePause
                    )
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (timer.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = if (timer.isPaused) "再開" else "一時停止",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Text(
                        text = if (timer.isPaused) "再開" else "一時停止",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { showFinishConfirm = true }
                    )
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = "終了",
                            tint = Color(0xFF111113),
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Text(
                        text = "終了",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
            }
        }
    }

    StudyConfirmDialog(
        visible = showFinishConfirm,
        title = "勉強を終了しますか？",
        message = "これまでの計測時間（${formatDurationJa(timer.accumulatedStudySec)}）を保存して終了します。",
        confirmLabel = "保存して終了",
        isDanger = false,
        onConfirm = {
            showFinishConfirm = false
            onFinish()
        },
        onDismiss = { showFinishConfirm = false }
    )
}

@Composable
private fun FixedWidthTimerText(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        text.forEach { ch ->
            val cellWidth = if (ch == ':') 18.dp else 40.dp
            Box(
                modifier = Modifier.width(cellWidth),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = ch.toString(),
                    style = TextStyle(
                        fontFamily = LineSeedJp,
                        fontSize = 64.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontFeatureSettings = "tnum"
                    ),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
