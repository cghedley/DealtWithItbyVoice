package com.example.data.repository

import android.util.Log
import com.example.data.local.IncidentDao
import com.example.data.local.OrgConfigDao
import com.example.data.local.UserPermissionDao
import com.example.data.network.CopilotEngine
import com.example.data.network.GraphSyncResult
import com.example.data.network.MicrosoftGraphClient
import com.example.model.CopilotExtractionResult
import com.example.model.IncidentEntity
import com.example.model.OrgConfig
import com.example.model.ReportScope
import com.example.model.UserPermission
import com.example.util.NetworkMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import kotlinx.coroutines.flow.flowOf

enum class SyncPhase {
    IDLE_SYNCED,
    QUEUED_IN_LOCAL_DB,
    UPLOADING_TO_GRAPH,
    UPLOAD_SUCCESS,
    UPLOAD_ERROR
}

data class SyncMonitorState(
    val phase: SyncPhase = SyncPhase.IDLE_SYNCED,
    val pendingCount: Int = 0,
    val uploadingCurrentIndex: Int = 0,
    val uploadingTotalCount: Int = 0,
    val activeItemTitle: String = "",
    val lastSyncedCount: Int = 0,
    val lastMsListItemId: String = "MSList-20260907-0935-5119",
    val lastSyncedTimestamp: String = "Synced on startup",
    val targetListName: String = "Dealt With It",
    val userListSyncStatus: String = "Dealt_With_It_Users synced with MS Instance",
    val statusDetail: String = "Local IndexedDB / Room cache is in sync with 'Dealt With It' & 'Dealt_With_It_Users' MS Lists"
)

class IncidentRepository(
    private val incidentDao: IncidentDao,
    private val orgConfigDao: OrgConfigDao,
    private val userPermissionDao: UserPermissionDao,
    private val graphClient: MicrosoftGraphClient = MicrosoftGraphClient(),
    private val copilotEngine: CopilotEngine = CopilotEngine(),
    private val networkMonitor: NetworkMonitor,
    private val scope: CoroutineScope
) {
    private val TAG = "IncidentRepository"

    val activeOrgConfig: Flow<OrgConfig?> = orgConfigDao.getActiveOrgConfig()
    val allOrgConfigs: Flow<List<OrgConfig>> = orgConfigDao.getAllOrgConfigs()
    val pendingCount: Flow<Int> = incidentDao.getPendingCountFlow()
    val isOnline: Flow<Boolean> = networkMonitor.isOnline

    private val _syncMonitorState = MutableStateFlow(SyncMonitorState())
    val syncMonitorState: StateFlow<SyncMonitorState> = _syncMonitorState.asStateFlow()

    private fun currentFormattedTime(): String {
        return SimpleDateFormat("HH:mm:ss", Locale.UK).format(Date())
    }

    init {
        // First run: Read Access Level, Role, and Active (Yes/No) from 'Dealt_With_It_Users' MS List
        // and auto-populate from all current users in the MS Instance
        scope.launch(Dispatchers.IO) {
            delay(150) // Wait briefly for initial DB seed if first install
            syncUsersWithMsInstanceAndList()
        }

        // Observe local DB pending count to keep SyncMonitorState accurate
        scope.launch {
            pendingCount.collect { count ->
                val current = _syncMonitorState.value
                if (current.phase != SyncPhase.UPLOADING_TO_GRAPH) {
                    val nextPhase = when {
                        count > 0 -> SyncPhase.QUEUED_IN_LOCAL_DB
                        current.phase == SyncPhase.UPLOAD_SUCCESS -> SyncPhase.UPLOAD_SUCCESS
                        else -> SyncPhase.IDLE_SYNCED
                    }
                    val detail = when {
                        count > 0 -> "$count report(s) stored in Local DB (IndexedDB/Room) awaiting MS Graph upload"
                        current.phase == SyncPhase.UPLOAD_SUCCESS -> current.statusDetail
                        else -> "Local DB cache is synchronized with '${current.targetListName}' & 'Dealt_With_It_Users' MS Lists"
                    }
                    _syncMonitorState.value = current.copy(
                        phase = nextPhase,
                        pendingCount = count,
                        statusDetail = detail
                    )
                }
            }
        }

        // Automatically sync queued incidents & refresh user access levels/roles/active status when network returns online
        scope.launch {
            networkMonitor.isOnline.collect { online ->
                if (online) {
                    Log.d(TAG, "Device back online! Triggering offline sync queue & MS List user sync...")
                    syncUsersWithMsInstanceAndList()
                    syncPendingQueue()
                }
            }
        }
    }

    /**
     * Synchronizes 'Dealt_With_It_Users' MS List with all current users in the MS Instance:
     * - Auto-populates any new MS Instance users into the MS List.
     * - Marks users deleted from the MS Instance as Active = No (never deletes them).
     * - Updates local UserPermission records with Access Level (Reporter, School, College), Role (Admin, Reporter), and Active (Yes/No).
     */
    suspend fun syncUsersWithMsInstanceAndList(): Int = withContext(Dispatchers.IO) {
        val org = orgConfigDao.getActiveOrgConfig().firstOrNull()
        val orgId = org?.orgId ?: "org-metro"
        val existingLocal = userPermissionDao.getAllUsersOnce(orgId)
        val summary = graphClient.syncUsersWithMsInstanceAndList(orgId, existingLocal)
        userPermissionDao.insertUsers(summary.syncedUsers)

        val activeUsersCount = summary.syncedUsers.count { it.isActive }
        val inactiveUsersCount = summary.syncedUsers.count { !it.isActive }
        val timeStr = currentFormattedTime()
        _syncMonitorState.value = _syncMonitorState.value.copy(
            lastSyncedTimestamp = timeStr,
            userListSyncStatus = "Dealt_With_It_Users: ${summary.syncedUsers.size} total ($activeUsersCount Active=Yes, $inactiveUsersCount Active=No) • Synced at $timeStr"
        )
        summary.syncedUsers.size
    }

    fun getIncidentsForUserAndScope(
        orgId: String,
        currentUser: UserPermission,
        scope: ReportScope
    ): Flow<List<IncidentEntity>> {
        // Requirement: Only active users (Active = Yes) are allowed to see reports
        if (!currentUser.isActive) {
            return flowOf(emptyList())
        }
        return when (scope) {
            ReportScope.MY_REPORTS -> {
                incidentDao.getIncidentsByReporter(orgId, currentUser.userId)
            }
            ReportScope.TEAM_REPORTS -> {
                incidentDao.getIncidentsByTeam(orgId, currentUser.assignedTeam)
            }
            ReportScope.ALL_REPORTS -> {
                incidentDao.getAllIncidents(orgId)
            }
        }
    }

    fun getAllUsers(orgId: String): Flow<List<UserPermission>> {
        return userPermissionDao.getAllUsers(orgId)
    }

    suspend fun saveUserPermission(user: UserPermission) {
        graphClient.updateMsListUserRecord(user)
        // Re-sync from MS List so any MS instance deletion rules (Active = No) are preserved
        syncUsersWithMsInstanceAndList()
    }

    suspend fun setMsInstanceUserDeleted(user: UserPermission, deletedFromInstance: Boolean) {
        graphClient.setUserDeletedInMsInstance(user, deletedFromInstance)
        syncUsersWithMsInstanceAndList()
    }

    suspend fun analyzeWithCopilot(
        voiceTranscript: String,
        photoCount: Int,
        manualNotes: String = ""
    ): CopilotExtractionResult {
        return copilotEngine.analyzeIncident(voiceTranscript, photoCount, manualNotes)
    }

    suspend fun submitIncident(
        incident: IncidentEntity,
        forceOffline: Boolean = false
    ): Long = withContext(Dispatchers.IO) {
        val insertedId = incidentDao.insertIncident(incident.copy(syncStatus = "PENDING"))
        val savedIncident = incident.copy(id = insertedId, syncStatus = "PENDING")

        val org = orgConfigDao.getOrgConfigById(incident.orgId)
            ?: orgConfigDao.getActiveOrgConfig().firstOrNull()
        val listName = org?.msListName ?: "Dealt With It"

        if (!forceOffline && networkMonitor.isCurrentlyOnline() && org != null) {
            // Visual telemetry: transition through UPLOADING_TO_GRAPH so the user sees the live upload indicator
            _syncMonitorState.value = _syncMonitorState.value.copy(
                phase = SyncPhase.UPLOADING_TO_GRAPH,
                uploadingCurrentIndex = 1,
                uploadingTotalCount = 1,
                activeItemTitle = "${savedIncident.reporterName} • ${savedIncident.whereLocation}",
                targetListName = listName,
                statusDetail = "Uploading report from Local DB to '$listName' via Microsoft Graph..."
            )
            incidentDao.updateIncident(savedIncident.copy(syncStatus = "SYNCING"))
            delay(450)

            val result = graphClient.syncIncidentToHostInstance(savedIncident, org)
            when (result) {
                is GraphSyncResult.Success -> {
                    val nowMs = System.currentTimeMillis()
                    incidentDao.updateIncident(
                        savedIncident.copy(
                            syncStatus = "SYNCED",
                            msListItemId = result.msListItemId,
                            teamsMessageId = result.teamsMessageId,
                            syncedAt = nowMs
                        )
                    )
                    // Update Access Level, Role, and Active from MS List on every sync
                    syncUsersWithMsInstanceAndList()
                    val remaining = incidentDao.getPendingSyncIncidents(org.orgId).size
                    val timeStr = currentFormattedTime()
                    _syncMonitorState.value = _syncMonitorState.value.copy(
                        phase = if (remaining > 0) SyncPhase.QUEUED_IN_LOCAL_DB else SyncPhase.UPLOAD_SUCCESS,
                        pendingCount = remaining,
                        uploadingCurrentIndex = 1,
                        uploadingTotalCount = 1,
                        lastSyncedCount = 1,
                        lastMsListItemId = result.msListItemId,
                        lastSyncedTimestamp = timeStr,
                        targetListName = listName,
                        statusDetail = "Uploaded 1 report to '$listName' MS List & refreshed user roles (${result.msListItemId} at $timeStr)"
                    )
                }
                is GraphSyncResult.Failure -> {
                    incidentDao.updateIncident(
                        savedIncident.copy(
                            syncStatus = "FAILED",
                            syncErrorMessage = result.error
                        )
                    )
                    _syncMonitorState.value = _syncMonitorState.value.copy(
                        phase = SyncPhase.UPLOAD_ERROR,
                        statusDetail = "Microsoft Graph upload failed: ${result.error}"
                    )
                }
            }
        } else {
            // Keep status as PENDING (Cached in Local DB / IndexedDB equivalent)
            incidentDao.updateIncident(savedIncident.copy(syncStatus = "PENDING"))
            val currentPending = incidentDao.getPendingSyncIncidents(incident.orgId).size
            _syncMonitorState.value = _syncMonitorState.value.copy(
                phase = SyncPhase.QUEUED_IN_LOCAL_DB,
                pendingCount = currentPending,
                targetListName = listName,
                statusDetail = "Saved to Local DB queue ($currentPending pending). Will auto-upload to '$listName' via MS Graph."
            )
        }

        insertedId
    }

    suspend fun syncPendingQueue(): Int = withContext(Dispatchers.IO) {
        val org = orgConfigDao.getActiveOrgConfig().firstOrNull() ?: return@withContext 0
        val listName = org.msListName
        // Always update user Access Level, Role, and Active (Yes/No) from MS List on every sync
        syncUsersWithMsInstanceAndList()
        val pending = incidentDao.getPendingSyncIncidents(org.orgId)
        if (pending.isEmpty()) {
            _syncMonitorState.value = _syncMonitorState.value.copy(
                phase = SyncPhase.UPLOAD_SUCCESS,
                pendingCount = 0,
                lastSyncedCount = 0,
                lastSyncedTimestamp = currentFormattedTime(),
                targetListName = listName,
                statusDetail = "All Local DB reports & 'Dealt_With_It_Users' permissions are synchronized with '$listName'."
            )
            return@withContext 0
        }

        var syncedCount = 0
        var lastItemId = _syncMonitorState.value.lastMsListItemId
        val total = pending.size

        for ((index, item) in pending.withIndex()) {
            val stepIndex = index + 1
            _syncMonitorState.value = _syncMonitorState.value.copy(
                phase = SyncPhase.UPLOADING_TO_GRAPH,
                pendingCount = total - index,
                uploadingCurrentIndex = stepIndex,
                uploadingTotalCount = total,
                activeItemTitle = "${item.reporterName} • ${item.whereLocation}",
                targetListName = listName,
                statusDetail = "Uploading $stepIndex of $total from Local DB to '$listName' via Microsoft Graph..."
            )

            incidentDao.updateIncident(item.copy(syncStatus = "SYNCING"))
            delay(500) // Allow smooth visual progress bar feedback per item

            val result = graphClient.syncIncidentToHostInstance(item, org)
            if (result is GraphSyncResult.Success) {
                incidentDao.updateIncident(
                    item.copy(
                        syncStatus = "SYNCED",
                        msListItemId = result.msListItemId,
                        teamsMessageId = result.teamsMessageId,
                        syncedAt = System.currentTimeMillis()
                    )
                )
                lastItemId = result.msListItemId
                syncedCount++
            } else if (result is GraphSyncResult.Failure) {
                incidentDao.updateIncident(
                    item.copy(
                        syncStatus = "FAILED",
                        syncErrorMessage = result.error
                    )
                )
            }
        }

        val remaining = incidentDao.getPendingSyncIncidents(org.orgId).size
        val timeStr = currentFormattedTime()
        _syncMonitorState.value = _syncMonitorState.value.copy(
            phase = if (remaining == 0) SyncPhase.UPLOAD_SUCCESS else SyncPhase.UPLOAD_ERROR,
            pendingCount = remaining,
            uploadingCurrentIndex = total,
            uploadingTotalCount = total,
            lastSyncedCount = syncedCount,
            lastMsListItemId = lastItemId,
            lastSyncedTimestamp = timeStr,
            targetListName = listName,
            statusDetail = if (syncedCount > 0) {
                "Successfully uploaded $syncedCount pending report(s) from Local DB to '$listName' MS List via Microsoft Graph ($lastItemId)"
            } else {
                "Upload encountered an error; $remaining report(s) remain queued in Local DB."
            }
        )
        syncedCount
    }

    fun dismissSyncSuccessState() {
        val current = _syncMonitorState.value
        if (current.phase == SyncPhase.UPLOAD_SUCCESS || current.phase == SyncPhase.UPLOAD_ERROR) {
            _syncMonitorState.value = current.copy(
                phase = if (current.pendingCount > 0) SyncPhase.QUEUED_IN_LOCAL_DB else SyncPhase.IDLE_SYNCED
            )
        }
    }

    suspend fun updateOrgConfig(config: OrgConfig) {
        orgConfigDao.updateOrgConfig(config)
    }

    suspend fun switchActiveOrg(orgId: String) {
        orgConfigDao.deactivateAll()
        orgConfigDao.setActiveOrg(orgId)
    }

    suspend fun testOrgConnection(config: OrgConfig): Pair<Boolean, String> {
        return graphClient.testConnection(config)
    }

    suspend fun deleteIncident(id: Long) {
        incidentDao.deleteIncidentById(id)
    }
}
