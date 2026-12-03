package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ReportScope
import com.example.model.UserRole
import com.example.ui.components.AdaptiveCardView
import com.example.ui.theme.HazardAmber
import com.example.ui.theme.RemediatedGreen
import com.example.ui.viewmodel.TeamsAppViewModel

@Composable
fun ReportsHubScreen(
    viewModel: TeamsAppViewModel,
    brandColor: Color,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentUser by viewModel.currentUser.collectAsState()
    val activeOrg by viewModel.activeOrg.collectAsState()
    val selectedScope by viewModel.selectedScope.collectAsState()
    val statusFilter by viewModel.statusFilter.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val incidents by viewModel.incidents.collectAsState()
    val pendingCount by viewModel.pendingCount.collectAsState()
    val isSyncing by viewModel.isSyncing.collectAsState()
    val syncMessage by viewModel.syncMessage.collectAsState()

    // Determine allowed scopes based on Access Level ('Reporter', 'School', 'College')
    val canViewTeamReports = currentUser.role == UserRole.SCHOOL || currentUser.role == UserRole.COLLEGE
    val canViewAllReports = currentUser.role == UserRole.COLLEGE

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Access Level Scope Tabs (Reporter, School, College)
        TabRow(
            selectedTabIndex = selectedScope.ordinal,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = brandColor,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    Modifier.tabIndicatorOffset(tabPositions[selectedScope.ordinal]),
                    color = brandColor
                )
            }
        ) {
            ReportScope.entries.forEach { scope ->
                val isScopeAllowed = when (scope) {
                    ReportScope.MY_REPORTS -> true
                    ReportScope.TEAM_REPORTS -> canViewTeamReports
                    ReportScope.ALL_REPORTS -> canViewAllReports
                }

                Tab(
                    selected = selectedScope == scope,
                    onClick = {
                        if (isScopeAllowed) {
                            viewModel.setScope(scope)
                        } else {
                            Toast.makeText(
                                context,
                                "Access restricted to '${if (scope == ReportScope.TEAM_REPORTS) "School" else "College"}' access level. Only Administrators can change access levels in Settings.",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = scope.getLabel(),
                                fontSize = 12.sp,
                                fontWeight = if (selectedScope == scope) FontWeight.Bold else FontWeight.Normal,
                                color = if (isScopeAllowed) {
                                    if (selectedScope == scope) brandColor else MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                }
                            )
                            if (!isScopeAllowed) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "Locked",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    },
                    modifier = Modifier.testTag("tab_scope_${scope.name.lowercase()}")
                )
            }
        }

        // Subheader: Scope summary & Source MS List indicator
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when (selectedScope) {
                        ReportScope.MY_REPORTS -> "Reporter Level — Showing submissions by: ${currentUser.userName}"
                        ReportScope.TEAM_REPORTS -> "School Level — Showing submissions for: ${currentUser.assignedTeam}"
                        ReportScope.ALL_REPORTS -> "College Level — Showing all reports across: ${activeOrg.orgName}"
                    },
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Pending Offline Sync Trigger Button
                if (pendingCount > 0) {
                    Button(
                        onClick = { viewModel.triggerManualSync() },
                        colors = ButtonDefaults.buttonColors(containerColor = HazardAmber),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(12.dp))
                        } else {
                            Icon(imageVector = Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Sync $pendingCount Now", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Search & Filters Row
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.setSearchQuery(it) },
                placeholder = { Text("Search by hazard, location, who, or action...", fontSize = 12.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", modifier = Modifier.size(18.dp)) },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("search_reports_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = brandColor
                ),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Filter Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = statusFilter == "ALL",
                    onClick = { viewModel.setStatusFilter("ALL") },
                    label = { Text("All (${incidents.size})", fontSize = 11.sp) }
                )
                FilterChip(
                    selected = statusFilter == "CLOSED",
                    onClick = { viewModel.setStatusFilter("CLOSED") },
                    label = { Text("Closed", fontSize = 11.sp) }
                )
                FilterChip(
                    selected = statusFilter == "ACTION_PENDING",
                    onClick = { viewModel.setStatusFilter("ACTION_PENDING") },
                    label = { Text("Action Needed (+F)", fontSize = 11.sp) }
                )
                FilterChip(
                    selected = statusFilter == "OFFLINE",
                    onClick = { viewModel.setStatusFilter("OFFLINE") },
                    label = { Text("Offline Queued", fontSize = 11.sp) }
                )
            }
        }

        // Incidents List (Only Active = Yes users can view reports)
        if (!currentUser.isActive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp)
                    .testTag("inactive_user_reports_locked"),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Inactive Account",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(54.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Account Inactive (Active = No)",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${currentUser.userName} is marked Active = No in the 'Dealt_With_It_Users' Microsoft List. Only active users (Active = Yes) are permitted to report or view reports.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        } else if (incidents.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.AssignmentTurnedIn,
                        contentDescription = "Empty",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(54.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No 'Dealt with it' incidents found",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = when (selectedScope) {
                            ReportScope.MY_REPORTS -> "You haven't logged any remediated hazards yet. Tap 'Log 4W-A+F' to record your first!"
                            ReportScope.TEAM_REPORTS -> "No incidents logged for team ${currentUser.assignedTeam}."
                            ReportScope.ALL_REPORTS -> "No incidents in organization ${activeOrg.orgName}."
                        },
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { Spacer(modifier = Modifier.height(4.dp)) }
                items(incidents, key = { it.id }) { incident ->
                    AdaptiveCardView(
                        incident = incident,
                        brandColor = brandColor,
                        onPlayAudio = if (incident.audioPath != null) {
                            {
                                viewModel.audioHelper.playAudio(incident.audioPath) {
                                    Toast.makeText(context, "Voice playback finished", Toast.LENGTH_SHORT).show()
                                }
                            }
                        } else null
                    )
                }
                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }
}
