package com.traillog.steps.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.traillog.steps.data.CloudConfig
import com.traillog.steps.ui.theme.TrailPalette
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    dailyGoal: Int,
    trackingEnabled: Boolean,
    darkTheme: Boolean,
    cloudConfig: CloudConfig,
    onDismiss: () -> Unit,
    onToggleTracking: (Boolean) -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onOpenGoalEditor: () -> Unit,
    onOpenCloudSetup: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onOpenBackgroundSetup: () -> Unit
) {
    val nf = NumberFormat.getIntegerInstance()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = TrailPalette.StoneElevated,
        contentColor = TrailPalette.InkPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineSmall,
                color = TrailPalette.InkPrimary
            )
            Spacer(modifier = Modifier.height(14.dp))

            SettingsRow(
                label = "Daily Goal",
                value = "${nf.format(dailyGoal)} steps",
                valueColor = TrailPalette.Vermilion,
                onClick = {
                    onDismiss()
                    onOpenGoalEditor()
                }
            )
            HorizontalDivider(color = TrailPalette.RuleLine)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Auto-Tracking",
                    style = MaterialTheme.typography.titleMedium,
                    color = TrailPalette.InkPrimary
                )
                Switch(
                    checked = trackingEnabled,
                    onCheckedChange = onToggleTracking,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = TrailPalette.PuttyGround,
                        checkedTrackColor = TrailPalette.InkPrimary,
                        uncheckedThumbColor = TrailPalette.InkSecondary,
                        uncheckedTrackColor = TrailPalette.StoneSurface
                    )
                )
            }
            HorizontalDivider(color = TrailPalette.RuleLine)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Dark Mode",
                    style = MaterialTheme.typography.titleMedium,
                    color = TrailPalette.InkPrimary
                )
                Switch(
                    checked = darkTheme,
                    onCheckedChange = onToggleDarkTheme,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = TrailPalette.PuttyGround,
                        checkedTrackColor = TrailPalette.InkPrimary,
                        uncheckedThumbColor = TrailPalette.InkSecondary,
                        uncheckedTrackColor = TrailPalette.StoneSurface
                    )
                )
            }
            HorizontalDivider(color = TrailPalette.RuleLine)

            SettingsRow(
                label = "Name",
                value = if (cloudConfig.isConfigured) cloudConfig.athleteName else "Set Name",
                valueColor = TrailPalette.Vermilion,
                onClick = {
                    onDismiss()
                    onOpenCloudSetup()
                }
            )
            HorizontalDivider(color = TrailPalette.RuleLine)

            SettingsRow(
                label = "Export Backup",
                value = "Save JSON",
                valueColor = TrailPalette.Vermilion,
                onClick = {
                    onDismiss()
                    onExportJson()
                }
            )
            HorizontalDivider(color = TrailPalette.RuleLine)

            SettingsRow(
                label = "Restore Backup",
                value = "Load JSON",
                valueColor = TrailPalette.InkSecondary,
                onClick = {
                    onDismiss()
                    onImportJson()
                }
            )
            HorizontalDivider(color = TrailPalette.RuleLine)

            SettingsRow(
                label = "Background Keep-Alive",
                value = "Allow Autostart",
                valueColor = TrailPalette.Vermilion,
                onClick = {
                    onDismiss()
                    onOpenBackgroundSetup()
                }
            )
        }
    }
}

@Composable
private fun SettingsRow(
    label: String,
    value: String,
    valueColor: Color = TrailPalette.InkSecondary,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 18.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = TrailPalette.InkPrimary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = valueColor
        )
    }
}

object GoalDialSpec {
    const val MIN_STEPS = 500
    const val MAX_STEPS = 30_000
    const val STEP_INCREMENT = 250
    const val TICK_COUNT = ((MAX_STEPS - MIN_STEPS) / STEP_INCREMENT) + 1

    fun stepsForIndex(index: Int): Int {
        val safeIndex = index.coerceIn(0, TICK_COUNT - 1)
        return MIN_STEPS + safeIndex * STEP_INCREMENT
    }

    fun nearestIndexForGoal(goal: Int): Int {
        val clamped = goal.coerceIn(MIN_STEPS, MAX_STEPS)
        val rounded = (clamped - MIN_STEPS + STEP_INCREMENT / 2) / STEP_INCREMENT
        return rounded.coerceIn(0, TICK_COUNT - 1)
    }

    fun majorLabelForSteps(steps: Int): String? {
        return if (steps % 1_000 == 0) "${steps / 1_000}k" else null
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalEditorSheet(
    currentGoal: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit
) {
    val initialIndex = remember(currentGoal) { GoalDialSpec.nearestIndexForGoal(currentGoal) }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    val snapFlingBehavior = rememberSnapFlingBehavior(lazyListState = listState)
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val selectedIndex by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val visibleItems = layoutInfo.visibleItemsInfo
            if (visibleItems.isEmpty()) {
                initialIndex
            } else {
                val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
                visibleItems.minByOrNull { info ->
                    abs((info.offset + info.size / 2) - viewportCenter)
                }?.index ?: initialIndex
            }
        }
    }

    LaunchedEffect(selectedIndex) {
        if (listState.isScrollInProgress) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val selectedSteps = GoalDialSpec.stepsForIndex(selectedIndex)
    val numberFmt = remember { NumberFormat.getIntegerInstance() }
    val approxKm = remember(selectedSteps) {
        String.format(Locale.US, "~%.1f km", selectedSteps * 0.74 / 1000.0)
    }
    val tickSlotWidth = 24.dp

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = TrailPalette.StoneElevated,
        contentColor = TrailPalette.InkPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "DAILY GOAL",
                style = MaterialTheme.typography.labelSmall,
                color = TrailPalette.InkSecondary,
                letterSpacing = 1.6.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = numberFmt.format(selectedSteps),
                style = MaterialTheme.typography.displayMedium.copy(
                    fontSize = 46.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = TrailPalette.InkPrimary
            )
            Text(
                text = "steps/day · $approxKm",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFeatureSettings = "tnum"
                ),
                color = TrailPalette.InkSecondary
            )

            Spacer(modifier = Modifier.height(18.dp))

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = TrailPalette.StoneSurface,
                border = BorderStroke(1.dp, TrailPalette.RuleLine),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val sidePadding = (maxWidth - tickSlotWidth) / 2f

                    LazyRow(
                        state = listState,
                        flingBehavior = snapFlingBehavior,
                        contentPadding = PaddingValues(horizontal = sidePadding),
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.Top
                    ) {
                        items(GoalDialSpec.TICK_COUNT) { index ->
                            val steps = GoalDialSpec.stepsForIndex(index)
                            val majorLabel = GoalDialSpec.majorLabelForSteps(steps)
                            val isMajor = majorLabel != null
                            val isHalfThousand = steps % 500 == 0 && !isMajor
                            val isCentered = index == selectedIndex

                            val tickHeight = when {
                                isMajor -> 34.dp
                                isHalfThousand -> 22.dp
                                else -> 13.dp
                            }
                            val tickWidth = if (isMajor) 2.dp else if (isHalfThousand) 1.5.dp else 1.dp
                            val tickColor = when {
                                isCentered -> TrailPalette.Vermilion
                                isMajor -> TrailPalette.InkPrimary.copy(alpha = 0.8f)
                                isHalfThousand -> TrailPalette.InkSecondary
                                else -> TrailPalette.RuleStrong
                            }

                            Column(
                                modifier = Modifier
                                    .width(tickSlotWidth)
                                    .fillMaxHeight()
                                    .clickable {
                                        scope.launch { listState.animateScrollToItem(index) }
                                    }
                                    .padding(top = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(tickWidth)
                                        .height(tickHeight)
                                        .clip(RoundedCornerShape(1.dp))
                                        .background(tickColor)
                                )
                                if (majorLabel != null) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = majorLabel,
                                        maxLines = 1,
                                        softWrap = false,
                                        textAlign = TextAlign.Center,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isCentered) FontWeight.Bold else FontWeight.Medium,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = if (isCentered) TrailPalette.Vermilion else TrailPalette.InkSecondary,
                                        modifier = Modifier.wrapContentWidth(unbounded = true)
                                    )
                                }
                            }
                        }
                    }

                    // Left and right dial bezel fade scrims
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .width(44.dp)
                            .fillMaxHeight()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(TrailPalette.StoneSurface, Color.Transparent)
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .width(44.dp)
                            .fillMaxHeight()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color.Transparent, TrailPalette.StoneSurface)
                                )
                            )
                    )

                    // Fixed center clock needle & triangle pointer
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val needleColor = TrailPalette.Vermilion
                        Canvas(modifier = Modifier.width(12.dp).height(8.dp)) {
                            val path = Path().apply {
                                moveTo(0f, 0f)
                                lineTo(size.width, 0f)
                                lineTo(size.width / 2f, size.height)
                                close()
                            }
                            drawPath(path = path, color = needleColor)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .width(2.5.dp)
                                .height(46.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(TrailPalette.Vermilion)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Slide or tap any mark",
                style = MaterialTheme.typography.labelSmall,
                color = TrailPalette.InkSecondary
            )

            Spacer(modifier = Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Text("Cancel", style = MaterialTheme.typography.labelLarge, color = TrailPalette.InkSecondary)
                }
                Button(
                    onClick = { onSave(selectedSteps) },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TrailPalette.InkPrimary,
                        contentColor = TrailPalette.PuttyGround
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Text("Save Goal", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
