package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.data.repository.SyncMonitorState
import com.example.data.repository.SyncPhase
import com.example.model.OrgConfig
import com.example.model.UserPermission
import com.example.model.UserRole
import com.example.ui.theme.ActionRequiredRed
import com.example.ui.theme.HazardAmber
import com.example.ui.theme.OrgAccentCobalt
import com.example.ui.theme.RemediatedGreen

@Composable
fun TeamsHeaderBar(
    orgConfig: OrgConfig,
    currentUser: UserPermission,
    allUsers: List<UserPermission> = emptyList(),
    brandColor: Color,
    isOnline: Boolean,
    pendingSyncCount: Int,
    isSyncing: Boolean,
    syncMonitorState: SyncMonitorState = SyncMonitorState(),
    onRoleChange: (UserRole) -> Unit,
    onSwitchActiveUser: (UserPermission) -> Unit = {},
    onTriggerSync: () -> Unit,
    onStageTestOfflineReport: () -> Unit = {},
    onDismissSyncBanner: () -> Unit = {}
) {
    var showRoleMenu by remember { mutableStateOf(false) }
    var isHoveringSyncPill by remember { mutableStateOf(false) }
    var isHoveringSyncPopover by remember { mutableStateOf(false) }
    var isSyncPopoverPinned by remember { mutableStateOf(false) }

    val showSyncHoverPopover = isHoveringSyncPill || isHoveringSyncPopover || isSyncPopoverPinned

    val infiniteTransition = rememberInfiniteTransition(label = "sync_spin")
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sync_rotation"
    )

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Left: Organization Logo & Name
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(brandColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = "Org Shield",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Text(
                            text = orgConfig.orgName,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = orgConfig.tagline,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 11.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Right: Header Synced Pill (Hoverable / Clickable Popover) & Active User Switcher
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val isUploading = isSyncing || syncMonitorState.phase == SyncPhase.UPLOADING_TO_GRAPH
                    val pillColor = when {
                        isUploading -> OrgAccentCobalt
                        pendingSyncCount > 0 -> HazardAmber
                        syncMonitorState.phase == SyncPhase.UPLOAD_SUCCESS -> RemediatedGreen
                        isOnline -> RemediatedGreen
                        else -> MaterialTheme.colorScheme.error
                    }

                    Box {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = pillColor.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, pillColor.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .pointerInput(Unit) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            when (event.type) {
                                                PointerEventType.Enter -> isHoveringSyncPill = true
                                                PointerEventType.Exit -> isHoveringSyncPill = false
                                            }
                                        }
                                    }
                                }
                                .clickable { isSyncPopoverPinned = !isSyncPopoverPinned }
                                .padding(end = 8.dp)
                                .testTag(if (pendingSyncCount > 0) "sync_queue_badge" else "sync_status_indicator_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = when {
                                        isUploading -> Icons.Default.Sync
                                        pendingSyncCount > 0 -> Icons.Default.Storage
                                        isOnline -> Icons.Default.CloudDone
                                        else -> Icons.Default.CloudOff
                                    },
                                    contentDescription = "Hover or tap to view Microsoft Graph Sync status",
                                    tint = pillColor,
                                    modifier = Modifier
                                        .size(14.dp)
                                        .then(if (isUploading) Modifier.rotate(rotationAngle) else Modifier)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = when {
                                        isUploading -> "Syncing ${syncMonitorState.uploadingCurrentIndex}/${syncMonitorState.uploadingTotalCount.coerceAtLeast(1)}"
                                        pendingSyncCount > 0 -> "$pendingSyncCount queued"
                                        isOnline -> "Synced"
                                        else -> "Offline"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = pillColor
                                )
                            }
                        }

                        // Hover / Popover Tooltip anchored to the 'Synced' badge in the header
                        if (showSyncHoverPopover) {
                            Popup(
                                alignment = Alignment.TopEnd,
                                offset = IntOffset(0, 88),
                                onDismissRequest = {
                                    isSyncPopoverPinned = false
                                    isHoveringSyncPill = false
                                    isHoveringSyncPopover = false
                                },
                                properties = PopupProperties(focusable = false)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .pointerInput(Unit) {
                                            awaitPointerEventScope {
                                                while (true) {
                                                    val event = awaitPointerEvent()
                                                    when (event.type) {
                                                        PointerEventType.Enter -> isHoveringSyncPopover = true
                                                        PointerEventType.Exit -> isHoveringSyncPopover = false
                                                    }
                                                }
                                            }
                                        }
                                ) {
                                    HeaderSyncHoverTooltipCard(
                                        syncMonitorState = syncMonitorState,
                                        pendingSyncCount = pendingSyncCount,
                                        isSyncing = isSyncing,
                                        rotationAngle = rotationAngle,
                                        brandColor = brandColor,
                                        onTriggerSync = onTriggerSync,
                                        onStageTestOfflineReport = onStageTestOfflineReport,
                                        onDismiss = {
                                            isSyncPopoverPinned = false
                                            isHoveringSyncPill = false
                                            isHoveringSyncPopover = false
                                            onDismissSyncBanner()
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // User Identity & Role Pill
                    Box {
                        val userBadgeColor = if (currentUser.isActive) brandColor else ActionRequiredRed
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = userBadgeColor.copy(alpha = 0.15f),
                            modifier = Modifier
                                .clickable { showRoleMenu = true }
                                .testTag("user_role_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(userBadgeColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = currentUser.userName.take(1),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = buildString {
                                        append(currentUser.role.getDisplayName())
                                        append(" • ")
                                        append(currentUser.appRole.getDisplayName())
                                        if (!currentUser.isActive) {
                                            append(" (Inactive)")
                                        }
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = userBadgeColor
                                )
                            }
                        }

                        // Active User Identity Switcher (Read from 'Dealt_With_It_Users' MS List)
                        DropdownMenu(
                            expanded = showRoleMenu,
                            onDismissRequest = { showRoleMenu = false }
                        ) {
                            Text(
                                text = "Signed in: ${currentUser.userName} (Active: ${currentUser.getActiveDisplay()})",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Switch user to test MS List Access Level, Role & Active (Yes/No) rules:",
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val usersToDisplay = if (allUsers.isNotEmpty()) allUsers else listOf(currentUser)
                            usersToDisplay.forEach { user ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(
                                                text = "${user.userName} — Access: ${user.role.getDisplayName()} | Role: ${user.appRole.getDisplayName()} | Active: ${user.getActiveDisplay()}",
                                                fontWeight = if (currentUser.userId.equals(user.userId, ignoreCase = true)) FontWeight.Bold else FontWeight.Normal,
                                                fontSize = 12.sp,
                                                color = if (user.isActive) MaterialTheme.colorScheme.onSurface else ActionRequiredRed
                                            )
                                            Text(
                                                text = if (user.isActive) {
                                                    "${user.assignedTeam} • ${user.role.getAccessDescription()}"
                                                } else {
                                                    "Inactive User (Active = No) — Blocked from reporting & viewing reports"
                                                },
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    },
                                    onClick = {
                                        onSwitchActiveUser(user)
                                        showRoleMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderSyncHoverTooltipCard(
    syncMonitorState: SyncMonitorState,
    pendingSyncCount: Int,
    isSyncing: Boolean,
    rotationAngle: Float,
    brandColor: Color,
    onTriggerSync: () -> Unit,
    onStageTestOfflineReport: () -> Unit,
    onDismiss: () -> Unit
) {
    val isUploading = isSyncing || syncMonitorState.phase == SyncPhase.UPLOADING_TO_GRAPH
    val accentColor = when {
        isUploading -> OrgAccentCobalt
        pendingSyncCount > 0 -> HazardAmber
        syncMonitorState.phase == SyncPhase.UPLOAD_ERROR -> MaterialTheme.colorScheme.error
        else -> RemediatedGreen
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp,
        shadowElevation = 10.dp,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f)),
        modifier = Modifier
            .widthIn(min = 280.dp, max = 360.dp)
            .padding(horizontal = 8.dp)
            .testTag("header_sync_hover_popover")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = when {
                            isUploading -> Icons.Default.Sync
                            pendingSyncCount > 0 -> Icons.Default.CloudUpload
                            syncMonitorState.phase == SyncPhase.UPLOAD_ERROR -> Icons.Default.Warning
                            else -> Icons.Default.CheckCircle
                        },
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier
                            .size(16.dp)
                            .then(if (isUploading) Modifier.rotate(rotationAngle) else Modifier)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            isUploading -> "Uploading Queue to '${syncMonitorState.targetListName}'..."
                            pendingSyncCount > 0 -> "Local DB Queue: $pendingSyncCount Pending"
                            syncMonitorState.phase == SyncPhase.UPLOAD_ERROR -> "Microsoft Graph Sync Issue"
                            else -> "Microsoft Graph & MS Lists Synced"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(22.dp)
                        .testTag("dismiss_sync_popover_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close sync popover",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = syncMonitorState.statusDetail,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = syncMonitorState.userListSyncStatus,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = brandColor
            )

            Text(
                text = "Last MS List Item: ${syncMonitorState.lastMsListItemId} (${syncMonitorState.lastSyncedTimestamp})",
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (isUploading) {
                Spacer(modifier = Modifier.height(8.dp))
                val total = syncMonitorState.uploadingTotalCount.coerceAtLeast(1)
                val progress = (syncMonitorState.uploadingCurrentIndex.toFloat() / total.toFloat()).coerceIn(0.15f, 1f)
                LinearProgressIndicator(
                    progress = { progress },
                    color = OrgAccentCobalt,
                    trackColor = OrgAccentCobalt.copy(alpha = 0.2f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = onStageTestOfflineReport,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .height(28.dp)
                        .weight(1f)
                        .testTag("stage_offline_report_button")
                ) {
                    Text("+ Queue Test Item", fontSize = 10.sp)
                }

                Button(
                    onClick = onTriggerSync,
                    colors = ButtonDefaults.buttonColors(containerColor = brandColor),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .height(28.dp)
                        .weight(1f)
                        .testTag("upload_pending_to_graph_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Sync,
                        contentDescription = null,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (pendingSyncCount > 0) "Sync $pendingSyncCount Now" else "Sync MS Lists",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
