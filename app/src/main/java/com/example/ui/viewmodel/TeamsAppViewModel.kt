package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Color as AndroidColor
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.network.MicrosoftGraphClient
import com.example.data.repository.IncidentRepository
import com.example.data.repository.SyncMonitorState
import com.example.model.AppUserRole
import com.example.model.CopilotExtractionResult
import com.example.model.IncidentEntity
import com.example.model.OrgConfig
import com.example.model.ReportScope
import com.example.model.UserPermission
import com.example.model.UserRole
import com.example.ui.theme.TeamsPurple
import com.example.util.AudioRecorderHelper
import com.example.util.NetworkMonitor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TeamsTab {
    LOG_INCIDENT,
    REPORTS_HUB,
    TEAMS_FEED,
    ADMIN_SETTINGS
}

data class IncidentFormState(
    val who: String = "",
    val what: String = "",
    val whereLocation: String = "",
    val whenTime: String = "",
    val actionTaken: String = "",
    val furtherActionRequired: Boolean = false,
    val furtherActionDescription: String = "",
    val furtherActionOwner: String = "Facilities & Operations",
    val furtherActionPriority: String = "MEDIUM",
    val remediationStatus: String = "Fully Remediated",
    val riskLevel: String = "Medium",
    val photos: List<String> = emptyList(),
    val audioPath: String? = null,
    val voiceTranscript: String = "",
    val isAnalyzing: Boolean = false,
    val hasExtracted: Boolean = false
)

class TeamsAppViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application, viewModelScope)
    private val networkMonitor = NetworkMonitor(application)
    val audioHelper = AudioRecorderHelper(application)

    private val repository = IncidentRepository(
        incidentDao = database.incidentDao(),
        orgConfigDao = database.orgConfigDao(),
        userPermissionDao = database.userPermissionDao(),
        graphClient = MicrosoftGraphClient(),
        networkMonitor = networkMonitor,
        scope = viewModelScope
    )

    // Active Navigation Tab
    private val _currentTab = MutableStateFlow(TeamsTab.LOG_INCIDENT)
    val currentTab: StateFlow<TeamsTab> = _currentTab.asStateFlow()

    // Active Organization
    val activeOrg: StateFlow<OrgConfig> = repository.activeOrgConfig
        .map { it ?: OrgConfig() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = OrgConfig()
        )

    val allOrgs: StateFlow<List<OrgConfig>> = repository.allOrgConfigs
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Current Logged-In User Profile (Read from MS List on first run & updated on every sync)
    private val _currentUser = MutableStateFlow(
        UserPermission(
            userId = "darren.hankey@college.ac.uk",
            userName = "Darren Hankey",
            role = UserRole.COLLEGE,
            appRole = AppUserRole.ADMIN,
            isActive = true,
            assignedTeam = "School of Science & Estates",
            orgId = "org-metro",
            department = "College Executive & HSE Admin",
            isAdmin = true
        )
    )
    val currentUser: StateFlow<UserPermission> = _currentUser.asStateFlow()

    // Full User List auto-populated from all current users setup in the MS instance
    val allUsers: StateFlow<List<UserPermission>> = activeOrg
        .flatMapLatest { org -> repository.getAllUsers(org.orgId) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    init {
        // Keep currentUser synchronized with MS List updates on first run and on every sync
        viewModelScope.launch {
            allUsers.collect { users ->
                val matching = users.find { it.userId.equals(_currentUser.value.userId, ignoreCase = true) }
                if (matching != null && matching != _currentUser.value) {
                    _currentUser.value = matching
                    enforceAccessRestrictions(matching)
                }
            }
        }
    }

    // Report Hub Filter & Scope State
    private val _selectedScope = MutableStateFlow(ReportScope.MY_REPORTS)
    val selectedScope: StateFlow<ReportScope> = _selectedScope.asStateFlow()

    private val _statusFilter = MutableStateFlow("ALL") // "ALL", "CLOSED", "ACTION_PENDING", "OFFLINE"
    val statusFilter: StateFlow<String> = _statusFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Connectivity & Offline Queue
    val isOnline: StateFlow<Boolean> = repository.isOnline
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = true
        )

    val pendingCount: StateFlow<Int> = repository.pendingCount
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage.asStateFlow()

    val syncMonitorState: StateFlow<SyncMonitorState> = repository.syncMonitorState

    // Incident Form & 4W-A+F Copilot Extraction State
    private val _formState = MutableStateFlow(IncidentFormState())
    val formState: StateFlow<IncidentFormState> = _formState.asStateFlow()

    // Filtered Incidents Flow (Only Active = Yes users can see reports)
    val incidents: StateFlow<List<IncidentEntity>> = combine(
        activeOrg,
        currentUser,
        selectedScope,
        statusFilter,
        searchQuery
    ) { org, user, scope, filter, query ->
        RepoQuery(org.orgId, user, scope, filter, query)
    }.flatMapLatest { q ->
        repository.getIncidentsForUserAndScope(q.orgId, q.user, q.scope)
            .combine(MutableStateFlow(q)) { list, queryState ->
                if (!queryState.user.isActive) {
                    emptyList()
                } else {
                    list.filter { incident ->
                        val matchesFilter = when (queryState.filter) {
                            "CLOSED" -> incident.remediationStatus == "Fully Remediated" && !incident.furtherActionRequired
                            "ACTION_PENDING" -> incident.furtherActionRequired
                            "OFFLINE" -> incident.syncStatus == "PENDING"
                            else -> true
                        }
                        val matchesQuery = queryState.query.isBlank() ||
                                incident.what.contains(queryState.query, ignoreCase = true) ||
                                incident.whereLocation.contains(queryState.query, ignoreCase = true) ||
                                incident.who.contains(queryState.query, ignoreCase = true) ||
                                incident.actionTaken.contains(queryState.query, ignoreCase = true)

                        matchesFilter && matchesQuery
                    }
                }
            }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private data class RepoQuery(
        val orgId: String,
        val user: UserPermission,
        val scope: ReportScope,
        val filter: String,
        val query: String
    )

    private fun enforceAccessRestrictions(user: UserPermission) {
        // Settings tab is strictly restricted to active Administrators (Role = Admin & Active = Yes)
        if (!user.hasAdminAccess && _currentTab.value == TeamsTab.ADMIN_SETTINGS) {
            _currentTab.value = TeamsTab.LOG_INCIDENT
        }
        // Adjust report scope if user's access level does not permit current scope
        when (user.role) {
            UserRole.REPORTER -> {
                if (_selectedScope.value != ReportScope.MY_REPORTS) {
                    _selectedScope.value = ReportScope.MY_REPORTS
                }
            }
            UserRole.SCHOOL -> {
                if (_selectedScope.value == ReportScope.ALL_REPORTS) {
                    _selectedScope.value = ReportScope.TEAM_REPORTS
                }
            }
            UserRole.COLLEGE -> { /* Full access to Reporter, School, and College scopes */ }
        }
    }

    // Switch Active Signed-In User Identity (to preview app as different current users)
    fun switchActiveUser(user: UserPermission) {
        _currentUser.value = user
        enforceAccessRestrictions(user)
    }

    // Helper to switch between the seeded test accounts corresponding to Reporter, School, and College
    fun switchUserRole(role: UserRole) {
        val targetFromList = allUsers.value.find { it.role == role && it.isActive }
        val updated = targetFromList ?: when (role) {
            UserRole.REPORTER -> UserPermission(
                userId = "sarah.jenkins@college.ac.uk",
                userName = "Sarah Jenkins",
                role = UserRole.REPORTER,
                appRole = AppUserRole.REPORTER,
                isActive = true,
                assignedTeam = "School of Science & Estates",
                orgId = activeOrg.value.orgId,
                department = "Science Department",
                isAdmin = false
            )
            UserRole.SCHOOL -> UserPermission(
                userId = "sue.baker@college.ac.uk",
                userName = "Sue Baker",
                role = UserRole.SCHOOL,
                appRole = AppUserRole.REPORTER,
                isActive = true,
                assignedTeam = "School of Science & Estates",
                orgId = activeOrg.value.orgId,
                department = "School Operations Lead",
                isAdmin = false
            )
            UserRole.COLLEGE -> UserPermission(
                userId = "darren.hankey@college.ac.uk",
                userName = "Darren Hankey",
                role = UserRole.COLLEGE,
                appRole = AppUserRole.ADMIN,
                isActive = true,
                assignedTeam = "School of Science & Estates",
                orgId = activeOrg.value.orgId,
                department = "College Executive & HSE Admin",
                isAdmin = true
            )
        }
        switchActiveUser(updated)
    }

    fun setTab(tab: TeamsTab) {
        // Block non-administrators from opening Admin Settings
        if (tab == TeamsTab.ADMIN_SETTINGS && !_currentUser.value.hasAdminAccess) {
            return
        }
        _currentTab.value = tab
    }

    fun setScope(scope: ReportScope) {
        _selectedScope.value = scope
    }

    fun setStatusFilter(filter: String) {
        _statusFilter.value = filter
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    // Audio & Photo Capture
    fun startAudioRecording() {
        if (!_currentUser.value.isActive) return
        audioHelper.startRecording(viewModelScope)
    }

    fun stopAudioRecording() {
        val path = audioHelper.stopRecording()
        if (path != null) {
            _formState.value = _formState.value.copy(
                audioPath = path,
                voiceTranscript = "Audio note recorded: ${audioHelper.elapsedSeconds.value}s"
            )
        }
    }

    fun addPhoto(uri: String) {
        if (!_currentUser.value.isActive) return
        val updated = _formState.value.photos + uri
        _formState.value = _formState.value.copy(photos = updated)
    }

    fun removePhoto(uri: String) {
        val updated = _formState.value.photos.filter { it != uri }
        _formState.value = _formState.value.copy(photos = updated)
    }

    fun updateVoiceTranscript(transcript: String) {
        if (!_currentUser.value.isActive) return
        _formState.value = _formState.value.copy(voiceTranscript = transcript)
    }

    // Copilot 4W-A+F Analysis
    fun runCopilotAnalysis() {
        if (!_currentUser.value.isActive) return
        viewModelScope.launch {
            _formState.value = _formState.value.copy(isAnalyzing = true)
            val result = repository.analyzeWithCopilot(
                voiceTranscript = _formState.value.voiceTranscript,
                photoCount = _formState.value.photos.size
            )
            _formState.value = _formState.value.copy(
                who = result.who,
                what = result.what,
                whereLocation = result.whereLocation,
                whenTime = result.whenTime,
                actionTaken = result.actionTaken,
                furtherActionRequired = result.furtherActionRequired,
                furtherActionDescription = result.furtherActionDescription,
                furtherActionOwner = result.furtherActionOwner,
                furtherActionPriority = result.furtherActionPriority,
                remediationStatus = result.remediationStatus,
                riskLevel = result.riskLevel,
                isAnalyzing = false,
                hasExtracted = true
            )
        }
    }

    fun updateFormField(
        who: String? = null,
        what: String? = null,
        where: String? = null,
        whenTime: String? = null,
        action: String? = null,
        furtherRequired: Boolean? = null,
        furtherDescription: String? = null,
        furtherOwner: String? = null,
        furtherPriority: String? = null,
        status: String? = null,
        risk: String? = null
    ) {
        val current = _formState.value
        _formState.value = current.copy(
            who = who ?: current.who,
            what = what ?: current.what,
            whereLocation = where ?: current.whereLocation,
            whenTime = whenTime ?: current.whenTime,
            actionTaken = action ?: current.actionTaken,
            furtherActionRequired = furtherRequired ?: current.furtherActionRequired,
            furtherActionDescription = furtherDescription ?: current.furtherActionDescription,
            furtherActionOwner = furtherOwner ?: current.furtherActionOwner,
            furtherActionPriority = furtherPriority ?: current.furtherActionPriority,
            remediationStatus = status ?: current.remediationStatus,
            riskLevel = risk ?: current.riskLevel
        )
    }

    // Submit Incident (Only active users with Active = Yes are allowed to submit reports)
    fun submitIncident(forceOffline: Boolean = false, onComplete: () -> Unit) {
        val user = _currentUser.value
        if (!user.isActive) {
            return
        }
        viewModelScope.launch {
            _formState.value = _formState.value.copy(isAnalyzing = true)
            val initialState = _formState.value
            val org = activeOrg.value

            val state = if (!initialState.hasExtracted && initialState.what.isBlank()) {
                val result = repository.analyzeWithCopilot(
                    voiceTranscript = initialState.voiceTranscript,
                    photoCount = initialState.photos.size
                )
                initialState.copy(
                    who = result.who,
                    what = result.what,
                    whereLocation = result.whereLocation,
                    whenTime = result.whenTime,
                    actionTaken = result.actionTaken,
                    furtherActionRequired = result.furtherActionRequired,
                    furtherActionDescription = result.furtherActionDescription,
                    furtherActionOwner = result.furtherActionOwner,
                    furtherActionPriority = result.furtherActionPriority,
                    remediationStatus = result.remediationStatus,
                    riskLevel = result.riskLevel,
                    isAnalyzing = false,
                    hasExtracted = true
                )
            } else {
                initialState.copy(isAnalyzing = false)
            }

            val incident = IncidentEntity(
                orgId = org.orgId,
                reporterId = user.userId,
                reporterName = user.userName,
                teamId = user.assignedTeam,
                who = state.who.ifBlank { user.userName },
                what = state.what.ifBlank { "Proactively remediated hazard" },
                whereLocation = state.whereLocation.ifBlank { "Site Bay" },
                whenTime = state.whenTime.ifBlank { "Current Shift" },
                actionTaken = state.actionTaken.ifBlank { "Dealt with it on site" },
                furtherActionRequired = state.furtherActionRequired,
                furtherActionDescription = state.furtherActionDescription,
                furtherActionOwner = state.furtherActionOwner,
                furtherActionPriority = state.furtherActionPriority,
                remediationStatus = state.remediationStatus,
                riskLevel = state.riskLevel,
                audioPath = state.audioPath,
                photoPaths = "[${state.photos.joinToString(",") { "\"$it\"" }}]",
                rawVoiceTranscript = state.voiceTranscript
            )

            repository.submitIncident(incident, forceOffline = forceOffline)
            // Reset form
            _formState.value = IncidentFormState()
            _currentTab.value = TeamsTab.REPORTS_HUB
            onComplete()
        }
    }

    // Manual Trigger for Syncing Offline Queue & Refreshing MS List Users
    fun triggerManualSync() {
        viewModelScope.launch {
            _isSyncing.value = true
            val count = repository.syncPendingQueue()
            _syncMessage.value = if (count > 0) "Synced $count incident(s) & updated user directory!" else "Synced with MS List & updated user directory."
            _isSyncing.value = false
        }
    }

    // Explicit trigger to sync Dealt_With_It_Users with all current users in the MS Instance
    fun syncUsersWithMsInstance(onComplete: (Int) -> Unit = {}) {
        viewModelScope.launch {
            _isSyncing.value = true
            val count = repository.syncUsersWithMsInstanceAndList()
            _isSyncing.value = false
            onComplete(count)
        }
    }

    fun dismissSyncSuccessBanner() {
        repository.dismissSyncSuccessState()
    }

    // Stages a sample offline report into the Local DB queue so the user can test the visual sync indicator
    fun stageTestOfflineReport() {
        viewModelScope.launch {
            val user = _currentUser.value
            if (!user.isActive) return@launch
            val org = activeOrg.value
            val staged = IncidentEntity(
                orgId = org.orgId,
                reporterId = user.userId,
                reporterName = user.userName,
                teamId = user.assignedTeam,
                who = user.userName,
                what = "Trailing extension lead across main corridor walkway",
                whereLocation = "Block B Ground Floor Corridor",
                whenTime = "Just now (Offline Queue)",
                actionTaken = "Unplugged and taped cable safely along skirting board",
                furtherActionRequired = false,
                remediationStatus = "Fully Remediated",
                riskLevel = "Low",
                rawVoiceTranscript = "Hi, it's ${user.userName}. Found a trailing extension lead across Block B corridor and taped it safely.",
                syncStatus = "PENDING"
            )
            repository.submitIncident(staged, forceOffline = true)
        }
    }

    fun clearSyncMessage() {
        _syncMessage.value = null
    }

    // Admin & Org Branding
    fun updateOrgBranding(
        orgName: String,
        tagline: String,
        brandColorHex: String,
        sharePointSiteUrl: String,
        msListName: String,
        teamsChannel: String,
        webhookUrl: String
    ) {
        viewModelScope.launch {
            val current = activeOrg.value
            val updated = current.copy(
                orgName = orgName,
                tagline = tagline,
                brandColorHex = brandColorHex,
                sharePointSiteUrl = sharePointSiteUrl,
                msListName = msListName,
                teamsChannelName = teamsChannel,
                teamsWebhookOrGraph = webhookUrl
            )
            repository.updateOrgConfig(updated)
        }
    }

    fun switchActiveOrganization(orgId: String) {
        viewModelScope.launch {
            repository.switchActiveOrg(orgId)
        }
    }

    /**
     * Access Level ('Reporter', 'School', 'College'), Role ('Admin', 'Reporter'), and Active ('Yes' / 'No')
     * can ONLY be modified by Administrators and are synced with the 'Dealt_With_It_Users' MS List.
     */
    fun updateUserPermissions(
        user: UserPermission,
        newAccessLevel: UserRole = user.role,
        newAppRole: AppUserRole = user.appRole,
        newIsActive: Boolean = user.isActive,
        newTeam: String = user.assignedTeam
    ) {
        if (!_currentUser.value.hasAdminAccess) return
        viewModelScope.launch {
            val updated = user.copy(
                role = newAccessLevel,
                appRole = newAppRole,
                isActive = newIsActive,
                assignedTeam = newTeam,
                isAdmin = newIsActive && newAppRole == AppUserRole.ADMIN
            )
            repository.saveUserPermission(updated)
        }
    }

    /**
     * Simulates deleting or restoring a user in the Microsoft 365 instance and triggers a sync.
     * Users deleted from the MS instance are changed to Active = No (they are never deleted).
     */
    fun setMsInstanceUserDeleted(
        user: UserPermission,
        deletedFromInstance: Boolean,
        onComplete: () -> Unit = {}
    ) {
        if (!_currentUser.value.hasAdminAccess) return
        viewModelScope.launch {
            repository.setMsInstanceUserDeleted(user, deletedFromInstance)
            onComplete()
        }
    }

    fun testConnection(onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val result = repository.testOrgConnection(activeOrg.value)
            onResult(result.first, result.second)
        }
    }

    fun deleteIncident(id: Long) {
        viewModelScope.launch {
            repository.deleteIncident(id)
        }
    }

    fun getBrandColor(): Color {
        val hex = activeOrg.value.brandColorHex
        return try {
            Color(AndroidColor.parseColor(hex))
        } catch (e: Exception) {
            TeamsPurple
        }
    }
}
