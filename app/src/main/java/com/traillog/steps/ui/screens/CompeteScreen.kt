package com.traillog.steps.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.traillog.steps.data.CloudConfig
import com.traillog.steps.data.LeaderboardEntry
import com.traillog.steps.data.SocialGroup
import com.traillog.steps.data.SupabaseSyncClient
import com.traillog.steps.ui.LeaderboardPeriod
import com.traillog.steps.ui.components.RoutePathThumbnail
import com.traillog.steps.ui.components.generateQrBitmap
import com.traillog.steps.ui.theme.TrailPalette
import java.text.NumberFormat

@Composable
fun CompeteScreen(
    cloudConfig: CloudConfig,
    groups: List<SocialGroup>,
    selectedGroup: SocialGroup?,
    leaderboard: List<LeaderboardEntry>,
    period: LeaderboardPeriod,
    syncError: String?,
    onStartPolling: () -> Unit,
    onStopPolling: () -> Unit,
    onSelectGroup: (SocialGroup) -> Unit,
    onSelectPeriod: (LeaderboardPeriod) -> Unit,
    onSelectMember: (LeaderboardEntry) -> Unit,
    onOpenRoomMap: () -> Unit,
    onOpenRoomInviteQr: (SocialGroup) -> Unit,
    onScanQrToJoin: () -> Unit,
    onOpenCreateGroup: () -> Unit,
    onOpenJoinGroup: () -> Unit,
    onOpenCloudSetup: () -> Unit,
    isVisible: Boolean = true,
    modifier: Modifier = Modifier
) {
    DisposableEffect(isVisible) {
        if (isVisible) {
            onStartPolling()
        } else {
            onStopPolling()
        }
        onDispose { onStopPolling() }
    }

    val nf = NumberFormat.getIntegerInstance()

    if (!cloudConfig.isConfigured) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Walk With Friends",
                style = MaterialTheme.typography.headlineSmall,
                color = TrailPalette.InkPrimary
            )
            Text(
                text = "Create a private room, share a QR code or invite link, and follow live daily and weekly step leaderboards together.",
                style = MaterialTheme.typography.bodyMedium,
                color = TrailPalette.InkSecondary
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(TrailPalette.StoneSurface)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "1. Pick your leaderboard display name",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TrailPalette.InkPrimary
                )
                Text(
                    text = "2. Enter your room sync server URL & key",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TrailPalette.InkPrimary
                )
                Text(
                    text = "3. Create or join a room with a friend's QR",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TrailPalette.InkPrimary
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onOpenCloudSetup,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TrailPalette.InkPrimary,
                    contentColor = TrailPalette.PuttyGround
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
            ) {
                Text("Set Up Live Rooms", style = MaterialTheme.typography.labelLarge)
            }
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                groups.forEach { group ->
                    val active = selectedGroup?.id == group.id
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (active) TrailPalette.InkPrimary else TrailPalette.StoneSurface)
                            .semantics {
                                role = Role.Tab
                                selected = active
                            }
                            .clickable { onSelectGroup(group) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = group.name,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) TrailPalette.PuttyGround else TrailPalette.InkPrimary
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(TrailPalette.Vermilion)
                        .clickable(onClick = onOpenCreateGroup)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "+ New Room",
                        style = MaterialTheme.typography.labelLarge,
                        color = TrailPalette.OnVermilion
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Showing as ${cloudConfig.athleteName.ifBlank { "Athlete" }}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TrailPalette.InkSecondary
                )
                Text(
                    text = "Edit name",
                    style = MaterialTheme.typography.labelLarge,
                    color = TrailPalette.Vermilion,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenCloudSetup)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        if (!syncError.isNullOrBlank()) {
            item {
                Text(
                    text = syncError,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TrailPalette.CrimsonError,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        }

        val group = selectedGroup
        if (group == null) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "No rooms yet",
                        style = MaterialTheme.typography.headlineSmall,
                        color = TrailPalette.InkPrimary
                    )
                    Text(
                        text = "Create a room or scan a friend's QR code to compete live.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TrailPalette.InkSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = onOpenCreateGroup,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TrailPalette.Vermilion,
                            contentColor = TrailPalette.OnVermilion
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                    ) {
                        Text("Create Room", style = MaterialTheme.typography.labelLarge)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onScanQrToJoin,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TrailPalette.InkPrimary,
                                contentColor = TrailPalette.PuttyGround
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                        ) {
                            Text("Scan QR", style = MaterialTheme.typography.labelLarge)
                        }
                        Button(
                            onClick = onOpenJoinGroup,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TrailPalette.StoneSurface,
                                contentColor = TrailPalette.InkPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                        ) {
                            Text("Enter Code", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        } else {
            item {
                Column(modifier = Modifier.padding(top = 6.dp, bottom = 14.dp)) {
                    Text(
                        text = group.name,
                        style = MaterialTheme.typography.headlineSmall,
                        color = TrailPalette.InkPrimary
                    )
                    Text(
                        text = "Live · ${group.memberCount} member${if (group.memberCount == 1) "" else "s"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TrailPalette.InkSecondary
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onOpenRoomInviteQr(group) },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TrailPalette.Vermilion,
                                contentColor = TrailPalette.OnVermilion
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 54.dp)
                        ) {
                            Text("Invite QR / Link", style = MaterialTheme.typography.labelLarge)
                        }
                        Button(
                            onClick = onOpenJoinGroup,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TrailPalette.InkPrimary,
                                contentColor = TrailPalette.PuttyGround
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 54.dp)
                        ) {
                            Text("Join Room", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                // Segmented Today / This Week toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(TrailPalette.StoneSurface)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LeaderboardPeriod.entries.forEach { tab ->
                        val active = period == tab
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(if (active) TrailPalette.InkPrimary else Color.Transparent)
                                .semantics {
                                    role = Role.Tab
                                    selected = active
                                }
                                .clickable { onSelectPeriod(tab) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) TrailPalette.PuttyGround else TrailPalette.InkSecondary
                            )
                        }
                    }
                }
                val totalPaths = leaderboard.sumOf { it.routeCount }
                val liveWalkers = leaderboard.count { it.isLiveWalking }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val summaryLabel = buildString {
                        append("$totalPaths ${if (totalPaths == 1) "path" else "paths"} in room")
                        if (liveWalkers > 0) {
                            append(" · $liveWalkers live")
                        }
                    }
                    Text(
                        text = summaryLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TrailPalette.InkSecondary
                    )
                    Text(
                        text = "Room Map",
                        style = MaterialTheme.typography.labelLarge,
                        color = TrailPalette.Vermilion,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onOpenRoomMap)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
            }

            itemsIndexed(leaderboard, key = { _, row -> row.deviceId }) { idx, row ->
                val rank = idx + 1
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectMember(row) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 15.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = rank.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                color = TrailPalette.InkSecondary,
                                modifier = Modifier.width(28.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = row.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (row.isMe) TrailPalette.Vermilion else TrailPalette.InkPrimary
                                    )
                                    if (row.isLiveWalking) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(TrailPalette.VermilionTint)
                                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "Live",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TrailPalette.Vermilion
                                            )
                                        }
                                    }
                                }
                                val pathText = "${row.routeCount} ${if (row.routeCount == 1) "path" else "paths"}"
                                Text(
                                    text = "%.1f km · %s".format(row.totalMeters / 1000.0, pathText),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TrailPalette.InkSecondary
                                )
                            }
                        }

                        if (row.previewPoints.size >= 2) {
                            RoutePathThumbnail(
                                points = row.previewPoints,
                                modifier = Modifier
                                    .padding(end = 12.dp)
                                    .size(42.dp)
                            )
                        }

                        Text(
                            text = nf.format(row.totalSteps),
                            style = MaterialTheme.typography.headlineSmall,
                            color = TrailPalette.InkPrimary
                        )
                    }
                    HorizontalDivider(color = TrailPalette.RuleLine)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomInviteQrSheet(
    group: SocialGroup,
    onDismiss: () -> Unit,
    onShareLink: (SocialGroup) -> Unit,
    onCopiedCode: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val qrPayload = remember(group.inviteCode) { SupabaseSyncClient.buildQrPayload(group) }
    val qrBitmap = remember(qrPayload) { generateQrBitmap(qrPayload, 512) }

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
                text = "Invite to ${group.name}",
                style = MaterialTheme.typography.headlineSmall,
                color = TrailPalette.InkPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Friends can scan with any camera to download & join · Code: ${group.inviteCode}",
                style = MaterialTheme.typography.bodyMedium,
                color = TrailPalette.InkSecondary,
                modifier = Modifier.clickable {
                    clipboard.setText(AnnotatedString(group.inviteCode))
                    onCopiedCode()
                }
            )
            Spacer(modifier = Modifier.height(18.dp))

            if (qrBitmap != null) {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Image(
                        bitmap = qrBitmap,
                        contentDescription = "Room QR Code",
                        modifier = Modifier
                            .size(196.dp)
                            .padding(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Text("Close", style = MaterialTheme.typography.labelLarge, color = TrailPalette.InkSecondary)
                }
                Button(
                    onClick = { onShareLink(group) },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TrailPalette.InkPrimary,
                        contentColor = TrailPalette.PuttyGround
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Text("Share Link", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateGroupSheet(
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = TrailPalette.StoneElevated,
        contentColor = TrailPalette.InkPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 26.dp)
                .imePadding()
        ) {
            Text(
                text = "New Room",
                style = MaterialTheme.typography.headlineSmall,
                color = TrailPalette.InkPrimary
            )
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Room name") },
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
                    onClick = { onCreate(name) },
                    enabled = name.trim().isNotEmpty(),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TrailPalette.InkPrimary,
                        contentColor = TrailPalette.PuttyGround
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Text("Create", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JoinGroupSheet(
    initialCode: String,
    onDismiss: () -> Unit,
    onScanQr: () -> Unit,
    onJoin: (String) -> Unit
) {
    var codeOrLink by remember(initialCode) { mutableStateOf(initialCode) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = TrailPalette.StoneElevated,
        contentColor = TrailPalette.InkPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 26.dp)
                .imePadding()
        ) {
            Text(
                text = "Join Room",
                style = MaterialTheme.typography.headlineSmall,
                color = TrailPalette.InkPrimary
            )
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedTextField(
                value = codeOrLink,
                onValueChange = { codeOrLink = it },
                label = { Text("Invite link or code") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onScanQr,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TrailPalette.Vermilion,
                        contentColor = TrailPalette.OnVermilion
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Text("Scan QR", style = MaterialTheme.typography.labelLarge)
                }
                Button(
                    onClick = { onJoin(codeOrLink) },
                    enabled = codeOrLink.trim().isNotEmpty(),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TrailPalette.InkPrimary,
                        contentColor = TrailPalette.PuttyGround
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Text("Join", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloudSetupSheet(
    currentConfig: CloudConfig,
    onDismiss: () -> Unit,
    onSave: (url: String, key: String, athleteName: String) -> Unit
) {
    var athleteName by remember(currentConfig.athleteName) { mutableStateOf(currentConfig.athleteName) }
    var supabaseUrl by remember(currentConfig.supabaseUrl) { mutableStateOf(currentConfig.supabaseUrl) }
    var supabaseKey by remember(currentConfig.supabaseAnonKey) { mutableStateOf(currentConfig.supabaseAnonKey) }
    var showServerFields by remember(currentConfig.isConfigured) { mutableStateOf(!currentConfig.isConfigured) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = TrailPalette.StoneElevated,
        contentColor = TrailPalette.InkPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 26.dp)
                .imePadding()
        ) {
            Text(
                text = "Your Name",
                style = MaterialTheme.typography.headlineSmall,
                color = TrailPalette.InkPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Shown to friends on your room leaderboards.",
                style = MaterialTheme.typography.bodyMedium,
                color = TrailPalette.InkSecondary
            )
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedTextField(
                value = athleteName,
                onValueChange = { athleteName = it },
                label = { Text("Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (showServerFields) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = supabaseUrl,
                    onValueChange = { supabaseUrl = it },
                    label = { Text("Sync URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = supabaseKey,
                    onValueChange = { supabaseKey = it },
                    label = { Text("Sync Key") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Custom server settings",
                    style = MaterialTheme.typography.labelMedium,
                    color = TrailPalette.InkSecondary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showServerFields = true }
                        .padding(vertical = 6.dp)
                )
            }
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
                    onClick = { onSave(supabaseUrl, supabaseKey, athleteName) },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TrailPalette.InkPrimary,
                        contentColor = TrailPalette.PuttyGround
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Text("Save", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
