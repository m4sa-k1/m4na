package me.m4sak1.m4na

import android.view.View
import android.view.WindowManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlin.math.abs

fun configureSolidDialogWindow(view: View, dimAmount: Float = 0.42f) {
    runCatching {
        var p: Any? = view.parent
        while (p != null && p !is DialogWindowProvider) {
            p = (p as? View)?.parent
        }
        val window = (p as? DialogWindowProvider)?.window ?: return
        window.setBackgroundDrawableResource(android.R.color.transparent)
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        window.setDimAmount(dimAmount)
    }
}

@Composable
fun SolidModalSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    shadowElevation: Dp = 18.dp,
    content: @Composable () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f
    Surface(
        modifier = modifier,
        shape = shape,
        color = if (isDark) cs.surfaceContainer else cs.background,
        tonalElevation = 0.dp,
        shadowElevation = shadowElevation,
        border = BorderStroke(
            width = 1.dp,
            color = cs.onSurface.copy(alpha = if (isDark) 0.12f else 0.08f)
        ),
        content = content
    )
}

@Composable
fun StudyConfirmDialog(
    visible: Boolean,
    title: String,
    message: String,
    confirmLabel: String = "削除",
    isDanger: Boolean = true,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    if (!visible) return
    val cs = MaterialTheme.colorScheme
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val view = LocalView.current
        SideEffect { configureSolidDialogWindow(view) }
        SolidModalSurface(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .widthIn(max = 380.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(title, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = cs.onSurface)
                Text(message, fontSize = 14.sp, color = cs.onSurfaceVariant, lineHeight = 20.sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("キャンセル", fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = onConfirm,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDanger) cs.error else cs.primary,
                            contentColor = if (isDanger) Color.White else cs.onPrimary
                        )
                    ) {
                        Text(confirmLabel, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun SubjectEditDialog(
    visible: Boolean,
    initialSubject: Subject?,
    onSave: (name: String, colorArgb: Long) -> Unit,
    onDismiss: () -> Unit
) {
    if (!visible) return
    val cs = MaterialTheme.colorScheme
    var name by remember(initialSubject) { mutableStateOf(initialSubject?.name ?: "") }
    var selectedColor by remember(initialSubject) {
        mutableLongStateOf(initialSubject?.colorArgb ?: SubjectColorPalette.first())
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val view = LocalView.current
        SideEffect { configureSolidDialogWindow(view) }
        SolidModalSurface(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .widthIn(max = 400.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = if (initialSubject == null) "教科を追加" else "教科を編集",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = cs.onSurface
                )

                // Custom Text Input (fixed height & identical lineHeight for placeholder and input)
                val inputTextStyle = TextStyle(
                    color = cs.onSurface,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = LineSeedJp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                    lineHeightStyle = LineHeightStyle(
                        alignment = LineHeightStyle.Alignment.Center,
                        trim = LineHeightStyle.Trim.None
                    )
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(cs.surfaceContainerHigh)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (name.isEmpty()) {
                        Text(
                            text = "例: 英語・数学・資格勉強",
                            style = inputTextStyle.copy(
                                color = cs.onSurfaceVariant.copy(alpha = 0.65f),
                                fontWeight = FontWeight.Normal
                            ),
                            maxLines = 1
                        )
                    }
                    BasicTextField(
                        value = name,
                        onValueChange = { if (it.length <= 24) name = it },
                        singleLine = true,
                        textStyle = inputTextStyle,
                        cursorBrush = SolidColor(cs.primary),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Text("グラフ・バッジの色", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant)

                SubjectColorPicker(
                    selectedColorArgb = selectedColor,
                    onSelect = { selectedColor = it }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("キャンセル", fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onSave(name, selectedColor) },
                        enabled = name.trim().isNotEmpty(),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cs.primary,
                            contentColor = cs.onPrimary
                        )
                    ) {
                        Text("保存", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun SubjectColorPicker(
    selectedColorArgb: Long,
    onSelect: (Long) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val columns = 6
    val rows = remember { SubjectColorPalette.chunked(columns) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (rowColors in rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                for (argb in rowColors) {
                    val selected = argb == selectedColorArgb
                    val color = Color(argb)
                    val checkTint = if (color.luminance() > 0.55f) Color.Black else Color.White
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                width = if (selected) 2.5.dp else 0.dp,
                                color = if (selected) cs.onSurface else Color.Transparent,
                                shape = CircleShape
                            )
                            .clickable { onSelect(argb) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = null,
                                tint = checkTint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StudySwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val trackColor by animateColorAsState(
        targetValue = if (checked) cs.primary else cs.surfaceContainerHigh,
        animationSpec = M4naMotion.snappySpring(),
        label = "switchTrack"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = M4naMotion.snappySpring(),
        label = "switchThumb"
    )
    val thumbColor = if (checked) cs.onPrimary else cs.onSurfaceVariant

    Box(
        modifier = modifier
            .size(width = 50.dp, height = 28.dp)
            .clip(CircleShape)
            .background(trackColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onCheckedChange(!checked) }
            .padding(2.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(22.dp)
                .clip(CircleShape)
                .background(thumbColor)
        )
    }
}

/**
 * Custom infinite vertical scroll wheel picker (drum roll).
 * Wraps seamlessly around [0 .. maxValue].
 */
@Composable
fun InfiniteWheelPicker(
    value: Int,
    maxValue: Int,
    unitLabel: String,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    itemHeightDp: Dp = 42.dp
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val count = maxValue + 1
    val visibleItems = 3
    val middleOffset = (Int.MAX_VALUE / 2) - ((Int.MAX_VALUE / 2) % count)
    val initialIndex = middleOffset + value.coerceIn(0, maxValue)

    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex - 1)
    val snapFling = rememberSnapFlingBehavior(lazyListState = listState)

    val centerItemIndex by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val visible = info.visibleItemsInfo
            if (visible.isEmpty()) {
                listState.firstVisibleItemIndex + 1
            } else {
                val viewportCenter = (info.viewportStartOffset + info.viewportEndOffset) / 2
                visible.minByOrNull { abs((it.offset + it.size / 2) - viewportCenter) }?.index
                    ?: (listState.firstVisibleItemIndex + 1)
            }
        }
    }

    LaunchedEffect(centerItemIndex) {
        val mod = ((centerItemIndex % count) + count) % count
        if (mod != value && listState.isScrollInProgress) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .filter { !it }
            .collect {
                val mod = ((centerItemIndex % count) + count) % count
                if (mod != value) {
                    onValueChange(mod)
                }
            }
    }

    Box(
        modifier = modifier.height(itemHeightDp * visibleItems),
        contentAlignment = Alignment.Center
    ) {
        LazyColumn(
            state = listState,
            flingBehavior = snapFling,
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            items(Int.MAX_VALUE) { index ->
                val num = ((index % count) + count) % count
                val distance = abs(index - centerItemIndex)
                val alpha = when (distance) {
                    0 -> 1f
                    1 -> 0.36f
                    else -> 0.14f
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(itemHeightDp)
                        .alpha(alpha),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = String.format("%02d", num),
                            fontSize = if (distance == 0) 24.sp else 17.sp,
                            fontWeight = if (distance == 0) FontWeight.ExtraBold else FontWeight.Medium,
                            color = if (distance == 0) cs.onSurface else cs.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        if (distance == 0) {
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = unitLabel,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MinuteSecondWheelPicker(
    totalSeconds: Int,
    maxMinutes: Int = 90,
    onSecondsChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
    itemHeightDp: Dp = 42.dp
) {
    val cs = MaterialTheme.colorScheme
    val minutes = (totalSeconds / 60).coerceIn(0, maxMinutes)
    val seconds = (totalSeconds % 60).coerceIn(0, 59)

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        // Single unified selection band across both wheels (no twin AI capsules)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(itemHeightDp + 2.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(cs.surfaceContainer)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            InfiniteWheelPicker(
                value = minutes,
                maxValue = maxMinutes,
                unitLabel = "分",
                onValueChange = { newMin ->
                    val next = (newMin * 60 + seconds).coerceAtLeast(10)
                    onSecondsChanged(next)
                },
                itemHeightDp = itemHeightDp,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = ":",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = cs.onSurfaceVariant
            )
            InfiniteWheelPicker(
                value = seconds,
                maxValue = 59,
                unitLabel = "秒",
                onValueChange = { newSec ->
                    val next = (minutes * 60 + newSec).coerceAtLeast(10)
                    onSecondsChanged(next)
                },
                itemHeightDp = itemHeightDp,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

fun microStripShape(index: Int, total: Int): RoundedCornerShape {
    val outer = 24.dp
    val inner = 6.dp
    return when {
        total <= 1 -> RoundedCornerShape(outer)
        index == 0 -> RoundedCornerShape(topStart = outer, topEnd = outer, bottomStart = inner, bottomEnd = inner)
        index == total - 1 -> RoundedCornerShape(topStart = inner, topEnd = inner, bottomStart = outer, bottomEnd = outer)
        else -> RoundedCornerShape(inner)
    }
}

@Composable
fun StudyBottomBar(
    currentTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = cs.surfaceContainerHigh.copy(alpha = 0.94f),
            shadowElevation = 10.dp,
            border = BorderStroke(1.dp, cs.onSurface.copy(alpha = 0.10f)),
            modifier = Modifier.height(58.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MainTab.entries.forEach { tab ->
                    val selected = tab == currentTab
                    val icon = when (tab) {
                        MainTab.Home -> Icons.Rounded.Home
                        MainTab.History -> Icons.Rounded.History
                        MainTab.Analytics -> Icons.Rounded.BarChart
                        MainTab.Settings -> Icons.Rounded.Settings
                    }
                    val bg by animateColorAsState(
                        targetValue = if (selected) cs.primaryContainer else Color.Transparent,
                        animationSpec = M4naMotion.snappySpring(),
                        label = "tabBg"
                    )
                    val fg by animateColorAsState(
                        targetValue = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                        animationSpec = M4naMotion.snappySpring(),
                        label = "tabFg"
                    )
                    Box(
                        modifier = Modifier
                            .size(width = 56.dp, height = 42.dp)
                            .clip(CircleShape)
                            .background(bg)
                            .clickable { onSelectTab(tab) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = tab.label,
                            tint = fg,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AppIconBadge(
    preset: AppIconPreset,
    size: Dp = 54.dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(preset.bgHex)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = ";",
            fontSize = (size.value * 0.56f).sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color(preset.fgHex)
        )
    }
}
