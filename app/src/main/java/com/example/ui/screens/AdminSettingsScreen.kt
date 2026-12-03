package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppUserRole
import com.example.model.UserPermission
import com.example.model.UserRole
import com.example.ui.theme.ActionRequiredRed
import com.example.ui.theme.OrgAccentCobalt
import com.example.ui.theme.OrgAccentEmerald
import com.example.ui.theme.OrgAccentHighVisGold
import com.example.ui.theme.OrgAccentSafetyOrange
import com.example.ui.theme.OrgAccentTeams
import com.example.ui.theme.RemediatedGreen
import com.example.ui.viewmodel.TeamsAppViewModel

@Composable
fun AdminSettingsScreen(
    viewModel: TeamsAppViewModel,
    brandColor: Color,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activeOrg by viewModel.activeOrg.collectAsState()
    val allOrgs by viewModel.allOrgs.collectAsState()
    val allUsers by viewModel.allUsers.collectAsState()

    // Editable Org Branding State
    var orgName by remember(activeOrg) { mutableStateOf(activeOrg.orgName) }
    var tagline by remember(activeOrg) { mutableStateOf(activeOrg.tagline) }
    var selectedColorHex by remember(activeOrg) { mutableStateOf(activeOrg.brandColorHex) }
    var sharePointUrl by remember(activeOrg) { mutableStateOf(activeOrg.sharePointSiteUrl) }
    var listName by remember(activeOrg) { mutableStateOf(activeOrg.msListName) }
    var channelName by remember(activeOrg) { mutableStateOf(activeOrg.teamsChannelName) }
    var webhookUrl by remember(activeOrg) { mutableStateOf(activeOrg.teamsWebhookOrGraph) }

    // Diagnostic Connection Test State
    var isTestingConnection by remember { mutableStateOf(false) }
    var connectionResult by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    val presetSwatches = listOf(
        Pair("#5B5FC7", OrgAccentTeams),
        Pair("#EA580C", OrgAccentSafetyOrange),
        Pair("#D97706", OrgAccentHighVisGold),
        Pair("#0284C7", OrgAccentCobalt),
        Pair("#059669", OrgAccentEmerald)
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Admin Banner
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = brandColor.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, brandColor.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.AdminPanelSettings,
                    contentDescription = null,
                    tint = brandColor,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Administrator Management Console",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Customize organization branding, configure Microsoft List routing, and manage MS List user Access Levels, Roles, and Active status.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // SECTION 1: Dynamic Organization Branding Manager
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Palette, contentDescription = null, tint = brandColor)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Organization Branding",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // Switch preset organization profile
                    if (allOrgs.size > 1) {
                        OutlinedButton(
                            onClick = {
                                val nextOrg = allOrgs.firstOrNull { it.orgId != activeOrg.orgId }
                                if (nextOrg != null) {
                                    viewModel.switchActiveOrganization(nextOrg.orgId)
                                    Toast.makeText(context, "Switched to ${nextOrg.orgName}", Toast.LENGTH_SHORT).show()
                                }
                            },
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Icon(imageVector = Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Switch Client Org", fontSize = 10.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = orgName,
                    onValueChange = { orgName = it },
                    label = { Text("Company / Organization Name") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_org_name_input")
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = tagline,
                    onValueChange = { tagline = it },
                    label = { Text("Safety Slogan / Tagline") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Brand Accent Color:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    presetSwatches.forEach { (hex, color) ->
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (selectedColorHex == hex) 3.dp else 1.dp,
                                    color = if (selectedColorHex == hex) Color.White else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { selectedColorHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selectedColorHex == hex) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        viewModel.updateOrgBranding(
                            orgName = orgName,
                            tagline = tagline,
                            brandColorHex = selectedColorHex,
                            sharePointSiteUrl = sharePointUrl,
                            msListName = listName,
                            teamsChannel = channelName,
                            webhookUrl = webhookUrl
                        )
                        Toast.makeText(context, "Organization branding updated!", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_branding_button"),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = brandColor)
                ) {
                    Text("Apply Branding Changes", fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // SECTION 2: Microsoft 365 Tenant & MS List Destination Settings
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.CloudSync, contentDescription = null, tint = brandColor)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Microsoft 365 & MS List Routing",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Configure the host SharePoint site and Microsoft List ('Dealt With It' & 'Dealt_With_It_Users').",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = sharePointUrl,
                    onValueChange = { sharePointUrl = it },
                    label = { Text("SharePoint Site URL") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_sharepoint_url_input")
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = listName,
                    onValueChange = { listName = it },
                    label = { Text("Destination Microsoft List Name / ID") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_list_name_input")
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = channelName,
                    onValueChange = { channelName = it },
                    label = { Text("Target MS Teams Channel Name") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = webhookUrl,
                    onValueChange = { webhookUrl = it },
                    label = { Text("Teams Webhook / Graph API Endpoint") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Test Connection Diagnostic Button
                OutlinedButton(
                    onClick = {
                        isTestingConnection = true
                        connectionResult = null
                        viewModel.testConnection { success, message ->
                            isTestingConnection = false
                            connectionResult = Pair(success, message)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("test_connection_button"),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    if (isTestingConnection) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Pinging Host Microsoft Instance...")
                    } else {
                        Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Test Connection to Microsoft List")
                    }
                }

                if (connectionResult != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (connectionResult!!.first) RemediatedGreen.copy(alpha = 0.15f) else MaterialTheme.colorScheme.error.copy(alpha = 0.15f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = connectionResult!!.second,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (connectionResult!!.first) RemediatedGreen else MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // SECTION 3: Dealt_With_It_Users MS List Directory (Access Level, Role, Active Yes/No)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(imageVector = Icons.Default.Security, contentDescription = null, tint = brandColor)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "MS List User Directory ('Dealt_With_It_Users')",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            viewModel.syncUsersWithMsInstance { syncedCount ->
                                Toast.makeText(
                                    context,
                                    "Synced $syncedCount users with MS Instance & 'Dealt_With_It_Users' MS List",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .height(28.dp)
                            .testTag("sync_ms_users_button")
                    ) {
                        Icon(imageVector = Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Sync MS Users", fontSize = 10.sp)
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                val activeCount = allUsers.count { it.isActive }
                val inactiveCount = allUsers.count { !it.isActive }
                Text(
                    text = "Auto-populated from all current users in the MS Instance ($activeCount Active = Yes, $inactiveCount Active = No). Read on first run and updated on every sync. Users deleted from the MS instance are set to Active = No (never deleted).",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))

                allUsers.forEach { user ->
                    UserPermissionRow(
                        user = user,
                        brandColor = brandColor,
                        onUpdatePermissions = { newAccessLevel, newAppRole, newIsActive ->
                            viewModel.updateUserPermissions(
                                user = user,
                                newAccessLevel = newAccessLevel,
                                newAppRole = newAppRole,
                                newIsActive = newIsActive
                            )
                            Toast.makeText(
                                context,
                                "Updated ${user.userName}: Access=${newAccessLevel.getDisplayName()}, Role=${newAppRole.getDisplayName()}, Active=${if (newIsActive) "Yes" else "No"}",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        onToggleMsInstanceDeletion = { deletedFromInstance ->
                            viewModel.setMsInstanceUserDeleted(user, deletedFromInstance) {
                                val msg = if (deletedFromInstance) {
                                    "${user.userName} removed from MS Instance → Retained in MS List with Active = No"
                                } else {
                                    "${user.userName} restored in MS Instance → Set to Active = Yes"
                                }
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(30.dp))
    }
}

@Composable
private fun UserPermissionRow(
    user: UserPermission,
    brandColor: Color,
    onUpdatePermissions: (UserRole, AppUserRole, Boolean) -> Unit,
    onToggleMsInstanceDeletion: (Boolean) -> Unit
) {
    var showAccessMenu by remember { mutableStateOf(false) }
    var showRoleMenu by remember { mutableStateOf(false) }
    var showActiveMenu by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (user.isActive) MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
            else ActionRequiredRed.copy(alpha = 0.45f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("user_row_${user.userId}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = user.userName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (user.isActive) MaterialTheme.colorScheme.onSurface else ActionRequiredRed
                        )
                        if (user.deletedFromMsInstance) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = ActionRequiredRed.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = "Deleted from MS Instance → Active = No",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ActionRequiredRed,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "${user.userId} • ${user.assignedTeam}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Simulate MS Instance user deletion / restoration to verify soft-deactivation (Active = No)
                OutlinedButton(
                    onClick = { onToggleMsInstanceDeletion(!user.deletedFromMsInstance) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .height(26.dp)
                        .testTag("toggle_ms_deletion_${user.userId}")
                ) {
                    Icon(
                        imageVector = if (user.deletedFromMsInstance) Icons.Default.PersonOutline else Icons.Default.PersonOff,
                        contentDescription = null,
                        modifier = Modifier.size(12.dp),
                        tint = if (user.deletedFromMsInstance) RemediatedGreen else ActionRequiredRed
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (user.deletedFromMsInstance) "Restore in MS" else "Delete in MS",
                        fontSize = 9.sp,
                        color = if (user.deletedFromMsInstance) RemediatedGreen else ActionRequiredRed
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
            Spacer(modifier = Modifier.height(8.dp))

            // 3 MS List Fields: Access Level (Reporter, School, College) | Role (Admin, Reporter) | Active (Yes, No)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. Access Level: Reporter | School | College
                Box(modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = when (user.role) {
                            UserRole.COLLEGE -> brandColor.copy(alpha = 0.18f)
                            UserRole.SCHOOL -> OrgAccentCobalt.copy(alpha = 0.18f)
                            UserRole.REPORTER -> MaterialTheme.colorScheme.surfaceVariant
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showAccessMenu = true }
                            .testTag("access_level_selector_${user.userId}")
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                            Text(
                                text = "Access Level",
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${user.role.getDisplayName()} ▾",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = when (user.role) {
                                    UserRole.COLLEGE -> brandColor
                                    UserRole.SCHOOL -> OrgAccentCobalt
                                    UserRole.REPORTER -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showAccessMenu,
                        onDismissRequest = { showAccessMenu = false }
                    ) {
                        UserRole.entries.forEach { accessLevel ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(
                                            text = accessLevel.getDisplayName(),
                                            fontWeight = if (user.role == accessLevel) FontWeight.Bold else FontWeight.Normal
                                        )
                                        Text(
                                            text = accessLevel.getAccessDescription(),
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                },
                                onClick = {
                                    onUpdatePermissions(accessLevel, user.appRole, user.isActive)
                                    showAccessMenu = false
                                }
                            )
                        }
                    }
                }

                // 2. Role: Admin | Reporter
                Box(modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (user.appRole == AppUserRole.ADMIN) brandColor.copy(alpha = 0.18f)
                        else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showRoleMenu = true }
                            .testTag("role_selector_${user.userId}")
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                            Text(
                                text = "Role",
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${user.appRole.getDisplayName()} ▾",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (user.appRole == AppUserRole.ADMIN) brandColor
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showRoleMenu,
                        onDismissRequest = { showRoleMenu = false }
                    ) {
                        AppUserRole.entries.forEach { appRole ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(
                                            text = appRole.getDisplayName(),
                                            fontWeight = if (user.appRole == appRole) FontWeight.Bold else FontWeight.Normal
                                        )
                                        Text(
                                            text = if (appRole == AppUserRole.ADMIN) "Can access Settings & manage users"
                                            else "Standard reporting user (No Settings tab)",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                },
                                onClick = {
                                    onUpdatePermissions(user.role, appRole, user.isActive)
                                    showRoleMenu = false
                                }
                            )
                        }
                    }
                }

                // 3. Active: Yes | No
                Box(modifier = Modifier.weight(0.85f)) {
                    val activeColor = if (user.isActive) RemediatedGreen else ActionRequiredRed
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = activeColor.copy(alpha = 0.16f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !user.deletedFromMsInstance) { showActiveMenu = true }
                            .testTag("active_selector_${user.userId}")
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                            Text(
                                text = "Active",
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${user.getActiveDisplay()} ▾",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = activeColor
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showActiveMenu,
                        onDismissRequest = { showActiveMenu = false }
                    ) {
                        listOf(true to "Yes", false to "No").forEach { (activeVal, label) ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(
                                            text = label,
                                            fontWeight = if (user.isActive == activeVal) FontWeight.Bold else FontWeight.Normal,
                                            color = if (activeVal) RemediatedGreen else ActionRequiredRed
                                        )
                                        Text(
                                            text = if (activeVal) "Can submit reports & view reports"
                                            else "Blocked from reporting & viewing reports",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                },
                                onClick = {
                                    onUpdatePermissions(user.role, user.appRole, activeVal)
                                    showActiveMenu = false
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
