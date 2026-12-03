package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.example.ui.components.TeamsBottomNav
import com.example.ui.components.TeamsHeaderBar
import com.example.ui.screens.AdminSettingsScreen
import com.example.ui.screens.LogIncidentScreen
import com.example.ui.screens.ReportsHubScreen
import com.example.ui.screens.TeamsFeedScreen
import com.example.ui.theme.DealtWithItTheme
import com.example.ui.viewmodel.TeamsAppViewModel
import com.example.ui.viewmodel.TeamsTab

class MainActivity : ComponentActivity() {

    private val viewModel: TeamsAppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val activeOrg by viewModel.activeOrg.collectAsState()
            val currentUser by viewModel.currentUser.collectAsState()
            val allUsers by viewModel.allUsers.collectAsState()
            val currentTab by viewModel.currentTab.collectAsState()
            val isOnline by viewModel.isOnline.collectAsState()
            val pendingCount by viewModel.pendingCount.collectAsState()
            val isSyncing by viewModel.isSyncing.collectAsState()
            val syncMonitorState by viewModel.syncMonitorState.collectAsState()

            val brandColor = viewModel.getBrandColor()
            val isAdmin = currentUser.hasAdminAccess

            DealtWithItTheme(primaryColor = brandColor) {
                // Back navigation handling
                BackHandler(enabled = currentTab != TeamsTab.LOG_INCIDENT) {
                    viewModel.setTab(TeamsTab.LOG_INCIDENT)
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    topBar = {
                        TeamsHeaderBar(
                            orgConfig = activeOrg,
                            currentUser = currentUser,
                            allUsers = allUsers,
                            brandColor = brandColor,
                            isOnline = isOnline,
                            pendingSyncCount = pendingCount,
                            isSyncing = isSyncing,
                            syncMonitorState = syncMonitorState,
                            onRoleChange = { role -> viewModel.switchUserRole(role) },
                            onSwitchActiveUser = { user -> viewModel.switchActiveUser(user) },
                            onTriggerSync = { viewModel.triggerManualSync() },
                            onStageTestOfflineReport = { viewModel.stageTestOfflineReport() },
                            onDismissSyncBanner = { viewModel.dismissSyncSuccessBanner() }
                        )
                    },
                    bottomBar = {
                        TeamsBottomNav(
                            currentTab = currentTab,
                            pendingSyncCount = pendingCount,
                            brandColor = brandColor,
                            isAdmin = isAdmin,
                            onTabSelected = { tab -> viewModel.setTab(tab) }
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        Crossfade(targetState = currentTab, label = "tab_fade") { tab ->
                            when (tab) {
                                TeamsTab.LOG_INCIDENT -> {
                                    LogIncidentScreen(
                                        viewModel = viewModel,
                                        brandColor = brandColor
                                    )
                                }
                                TeamsTab.REPORTS_HUB -> {
                                    ReportsHubScreen(
                                        viewModel = viewModel,
                                        brandColor = brandColor
                                    )
                                }
                                TeamsTab.TEAMS_FEED -> {
                                    TeamsFeedScreen(
                                        viewModel = viewModel,
                                        brandColor = brandColor
                                    )
                                }
                                TeamsTab.ADMIN_SETTINGS -> {
                                    if (isAdmin) {
                                        AdminSettingsScreen(
                                            viewModel = viewModel,
                                            brandColor = brandColor
                                        )
                                    } else {
                                        LogIncidentScreen(
                                            viewModel = viewModel,
                                            brandColor = brandColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
