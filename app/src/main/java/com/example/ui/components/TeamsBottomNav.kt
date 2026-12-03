package com.example.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.viewmodel.TeamsTab

@Composable
fun TeamsBottomNav(
    currentTab: TeamsTab,
    pendingSyncCount: Int,
    brandColor: Color,
    isAdmin: Boolean,
    onTabSelected: (TeamsTab) -> Unit
) {
    NavigationBar(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp
    ) {
        // Tab 1: Log Incident
        NavigationBarItem(
            modifier = Modifier.testTag("tab_log_incident"),
            selected = currentTab == TeamsTab.LOG_INCIDENT,
            onClick = { onTabSelected(TeamsTab.LOG_INCIDENT) },
            icon = {
                Icon(
                    imageVector = if (currentTab == TeamsTab.LOG_INCIDENT) Icons.Filled.Mic else Icons.Outlined.Mic,
                    contentDescription = "Log Incident"
                )
            },
            label = { Text("Log 4W-A+F") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = brandColor,
                selectedTextColor = brandColor,
                indicatorColor = brandColor.copy(alpha = 0.15f)
            )
        )

        // Tab 2: Reports Hub
        NavigationBarItem(
            modifier = Modifier.testTag("tab_reports_hub"),
            selected = currentTab == TeamsTab.REPORTS_HUB,
            onClick = { onTabSelected(TeamsTab.REPORTS_HUB) },
            icon = {
                BadgedBox(
                    badge = {
                        if (pendingSyncCount > 0) {
                            Badge { Text("$pendingSyncCount") }
                        }
                    }
                ) {
                    Icon(
                        imageVector = if (currentTab == TeamsTab.REPORTS_HUB) Icons.Filled.Assignment else Icons.Outlined.Assignment,
                        contentDescription = "Reports Hub"
                    )
                }
            },
            label = { Text("Reports") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = brandColor,
                selectedTextColor = brandColor,
                indicatorColor = brandColor.copy(alpha = 0.15f)
            )
        )

        // Tab 3: Teams Channel Feed
        NavigationBarItem(
            modifier = Modifier.testTag("tab_teams_feed"),
            selected = currentTab == TeamsTab.TEAMS_FEED,
            onClick = { onTabSelected(TeamsTab.TEAMS_FEED) },
            icon = {
                Icon(
                    imageVector = if (currentTab == TeamsTab.TEAMS_FEED) Icons.Filled.Forum else Icons.Outlined.Forum,
                    contentDescription = "Teams Feed"
                )
            },
            label = { Text("Teams Feed") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = brandColor,
                selectedTextColor = brandColor,
                indicatorColor = brandColor.copy(alpha = 0.15f)
            )
        )

        // Tab 4: Settings (Strictly visible ONLY to Administrators)
        if (isAdmin) {
            NavigationBarItem(
                modifier = Modifier.testTag("tab_admin_settings"),
                selected = currentTab == TeamsTab.ADMIN_SETTINGS,
                onClick = { onTabSelected(TeamsTab.ADMIN_SETTINGS) },
                icon = {
                    Icon(
                        imageVector = if (currentTab == TeamsTab.ADMIN_SETTINGS) Icons.Filled.Settings else Icons.Outlined.Settings,
                        contentDescription = "Settings (Administrators Only)"
                    )
                },
                label = { Text("Settings") },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = brandColor,
                    selectedTextColor = brandColor,
                    indicatorColor = brandColor.copy(alpha = 0.15f)
                )
            )
        }
    }
}
