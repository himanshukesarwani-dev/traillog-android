package com.traillog.steps.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.traillog.steps.data.CloudConfig
import com.traillog.steps.ui.theme.TrailPalette
import java.text.NumberFormat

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
    onImportJson: () -> Unit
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
                        checkedThumbColor = TrailPalette.StoneElevated,
                        checkedTrackColor = TrailPalette.ForestGreen,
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
                label = "Rooms Sync",
                value = if (cloudConfig.isConfigured) cloudConfig.athleteName else "Connect",
                valueColor = if (cloudConfig.isConfigured) TrailPalette.ForestGreen else TrailPalette.Vermilion,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalEditorSheet(
    currentGoal: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit
) {
    var goalText by remember(currentGoal) { mutableStateOf(currentGoal.toString()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = TrailPalette.StoneElevated,
        contentColor = TrailPalette.InkPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp)
                .imePadding()
        ) {
            Text(
                text = "Daily Goal",
                style = MaterialTheme.typography.headlineSmall,
                color = TrailPalette.InkPrimary
            )
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedTextField(
                value = goalText,
                onValueChange = { next -> goalText = next.filter { it.isDigit() } },
                label = { Text("Target steps") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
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
                    onClick = {
                        val parsed = goalText.toIntOrNull() ?: currentGoal
                        onSave(parsed.coerceIn(500, 100_000))
                    },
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
