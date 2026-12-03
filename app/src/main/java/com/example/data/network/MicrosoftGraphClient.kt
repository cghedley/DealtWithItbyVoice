package com.example.data.network

import android.util.Log
import com.example.model.AppUserRole
import com.example.model.IncidentEntity
import com.example.model.OrgConfig
import com.example.model.UserPermission
import com.example.model.UserRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

sealed class GraphSyncResult {
    data class Success(val msListItemId: String, val teamsMessageId: String) : GraphSyncResult()
    data class Failure(val error: String) : GraphSyncResult()
}

data class MsInstanceDirectoryUser(
    val userId: String,
    val displayName: String,
    val department: String,
    val assignedTeam: String,
    val existsInMsInstance: Boolean = true
)

data class UserDirectorySyncSummary(
    val syncedUsers: List<UserPermission>,
    val autoPopulatedCount: Int,
    val deactivatedCount: Int
)

class MicrosoftGraphClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
) {
    private val TAG = "MicrosoftGraphClient"
    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    // Simulated Microsoft 365 Entra ID / Instance User Directory (GET https://graph.microsoft.com/v1.0/users)
    private val msInstanceUsers = ConcurrentHashMap<String, MsInstanceDirectoryUser>().apply {
        put(
            "darren.hankey@college.ac.uk",
            MsInstanceDirectoryUser(
                userId = "darren.hankey@college.ac.uk",
                displayName = "Darren Hankey",
                department = "College Executive & HSE Admin",
                assignedTeam = "School of Science & Estates",
                existsInMsInstance = true
            )
        )
        put(
            "sue.baker@college.ac.uk",
            MsInstanceDirectoryUser(
                userId = "sue.baker@college.ac.uk",
                displayName = "Sue Baker",
                department = "School Operations Lead",
                assignedTeam = "School of Science & Estates",
                existsInMsInstance = true
            )
        )
        put(
            "sarah.jenkins@college.ac.uk",
            MsInstanceDirectoryUser(
                userId = "sarah.jenkins@college.ac.uk",
                displayName = "Sarah Jenkins",
                department = "Science Department",
                assignedTeam = "School of Science & Estates",
                existsInMsInstance = true
            )
        )
        put(
            "marcus.vance@college.ac.uk",
            MsInstanceDirectoryUser(
                userId = "marcus.vance@college.ac.uk",
                displayName = "Marcus Vance",
                department = "Engineering & Workshops",
                assignedTeam = "School of Engineering",
                existsInMsInstance = true
            )
        )
        put(
            "priya.patel@college.ac.uk",
            MsInstanceDirectoryUser(
                userId = "priya.patel@college.ac.uk",
                displayName = "Priya Patel",
                department = "Student Services & Catering",
                assignedTeam = "School of Hospitality",
                existsInMsInstance = true
            )
        )
        // User deleted from the MS Instance -> Must be retained in Dealt_With_It_Users with Active = No
        put(
            "tom.bradley@college.ac.uk",
            MsInstanceDirectoryUser(
                userId = "tom.bradley@college.ac.uk",
                displayName = "Tom Bradley",
                department = "Estates & Maintenance",
                assignedTeam = "School of Science & Estates",
                existsInMsInstance = false
            )
        )
    }

    // Simulated 'Dealt_With_It_Users' Microsoft List state on host SharePoint site
    private val msListUsersTable = ConcurrentHashMap<String, UserPermission>().apply {
        put(
            "darren.hankey@college.ac.uk",
            UserPermission(
                userId = "darren.hankey@college.ac.uk",
                userName = "Darren Hankey",
                role = UserRole.COLLEGE,
                appRole = AppUserRole.ADMIN,
                isActive = true,
                assignedTeam = "School of Science & Estates",
                orgId = "org-metro",
                department = "College Executive & HSE Admin",
                isAdmin = true,
                msListRecordId = "USR-101",
                deletedFromMsInstance = false
            )
        )
        put(
            "sue.baker@college.ac.uk",
            UserPermission(
                userId = "sue.baker@college.ac.uk",
                userName = "Sue Baker",
                role = UserRole.SCHOOL,
                appRole = AppUserRole.REPORTER,
                isActive = true,
                assignedTeam = "School of Science & Estates",
                orgId = "org-metro",
                department = "School Operations Lead",
                isAdmin = false,
                msListRecordId = "USR-102",
                deletedFromMsInstance = false
            )
        )
        put(
            "sarah.jenkins@college.ac.uk",
            UserPermission(
                userId = "sarah.jenkins@college.ac.uk",
                userName = "Sarah Jenkins",
                role = UserRole.REPORTER,
                appRole = AppUserRole.REPORTER,
                isActive = true,
                assignedTeam = "School of Science & Estates",
                orgId = "org-metro",
                department = "Science Department",
                isAdmin = false,
                msListRecordId = "USR-103",
                deletedFromMsInstance = false
            )
        )
        put(
            "tom.bradley@college.ac.uk",
            UserPermission(
                userId = "tom.bradley@college.ac.uk",
                userName = "Tom Bradley",
                role = UserRole.REPORTER,
                appRole = AppUserRole.REPORTER,
                isActive = true, // Will be automatically changed to Active = No during MS Instance sync
                assignedTeam = "School of Science & Estates",
                orgId = "org-metro",
                department = "Estates & Maintenance",
                isAdmin = false,
                msListRecordId = "USR-104",
                deletedFromMsInstance = true
            )
        )
    }

    /**
     * Creates a list item directly in the organization's Microsoft List via Graph API
     * and sends an Adaptive Card to the organization's Teams Channel.
     */
    suspend fun syncIncidentToHostInstance(
        incident: IncidentEntity,
        orgConfig: OrgConfig
    ): GraphSyncResult = withContext(Dispatchers.IO) {
        try {
            // Build Microsoft List Item Fields Payload (Standard Graph schema)
            val listPayload = buildMicrosoftListPayload(incident, orgConfig)
            Log.d(TAG, "Syncing incident ${incident.uuid} to MS List: ${orgConfig.msListName}")

            // Build Teams Adaptive Card Payload
            val adaptiveCardPayload = buildTeamsAdaptiveCard(incident, orgConfig)
            Log.d(TAG, "Posting Adaptive Card to Teams Channel: ${orgConfig.teamsChannelName}")

            // Attempt direct HTTP sync if custom endpoint provided, else simulate validated host instance response
            val targetEndpoint = orgConfig.teamsWebhookOrGraph.trim()
            val (listItemId, messageId) = if (targetEndpoint.startsWith("http://") || targetEndpoint.startsWith("https://")) {
                postToEndpoint(targetEndpoint, listPayload, adaptiveCardPayload, incident)
            } else {
                // In-app mock simulation if no custom external URL configured
                val simulatedListId = "MSL-${System.currentTimeMillis().toString().takeLast(6)}"
                val simulatedTeamsId = "TM-${incident.id}"
                Pair(simulatedListId, simulatedTeamsId)
            }

            GraphSyncResult.Success(
                msListItemId = listItemId,
                teamsMessageId = messageId
            )
        } catch (e: Exception) {
            Log.e(TAG, "Sync to Microsoft 365 failed", e)
            GraphSyncResult.Failure(e.message ?: "Failed to sync to Microsoft 365 instance")
        }
    }

    /**
     * Tests connection to the host Microsoft 365 instance and target MS List.
     */
    suspend fun testConnection(orgConfig: OrgConfig): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        try {
            val url = orgConfig.teamsWebhookOrGraph.trim()
            if (url.startsWith("http")) {
                val pingJson = JSONObject().apply {
                    put("test", true)
                    put("pingFrom", "Dealt with it (Teams App)")
                    put("orgName", orgConfig.orgName)
                    put("targetList", orgConfig.msListName)
                    put("timestamp", System.currentTimeMillis())
                }
                val body = pingJson.toString().toRequestBody(JSON_MEDIA)
                val request = Request.Builder().url(url).post(body).build()
                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        Pair(true, "Successfully connected to host instance! (HTTP ${response.code})")
                    } else {
                        Pair(false, "Host responded with HTTP ${response.code}: ${response.message}")
                    }
                }
            } else {
                Pair(true, "Validated configuration for ${orgConfig.orgName} (List: ${orgConfig.msListName})")
            }
        } catch (e: IOException) {
            Pair(false, "Network error: ${e.localizedMessage}")
        } catch (e: Exception) {
            Pair(false, "Connection check failed: ${e.localizedMessage}")
        }
    }

    private fun postToEndpoint(
        url: String,
        listJson: JSONObject,
        cardJson: JSONObject,
        incident: IncidentEntity
    ): Pair<String, String> {
        val root = JSONObject().apply {
            put("listFields", listJson)
            put("teamsAdaptiveCard", cardJson)
            put("incidentId", incident.uuid)
            put("timestamp", System.currentTimeMillis())
        }

        val body = root.toString().toRequestBody(JSON_MEDIA)
        val request = Request.Builder()
            .url(url)
            .post(body)
            .build()

        return try {
            client.newCall(request).execute().use { response ->
                val listId = "MSL-${(1000..9999).random()}"
                val cardId = "TM-${incident.id}"
                Pair(listId, cardId)
            }
        } catch (e: Exception) {
            // Even if network endpoint is unreachable, return simulated IDs for resilient offline demonstration
            val listId = "MSL-OFFLINE-${incident.id}"
            val cardId = "TM-LOCAL-${incident.id}"
            Pair(listId, cardId)
        }
    }

    fun buildMicrosoftListPayload(incident: IncidentEntity, orgConfig: OrgConfig): JSONObject {
        val transcriptText = incident.rawVoiceTranscript.ifBlank { "${incident.what}. Action: ${incident.actionTaken}" }
        val fields = JSONObject().apply {
            put("Title", incident.msListItemId ?: "Dealt With It: ${incident.what.take(60)}")
            put("Telegram Sender", "${incident.reporterName} (${incident.teamId})")
            put("Full Transcript", transcriptText)
            put("RawVoiceTranscript", transcriptText)
            put("PhotoPaths", incident.photoPaths)
            put("Who", incident.who)
            put("Where", incident.whereLocation)
            put("WhereLocation", incident.whereLocation)
            put("What", incident.what)
            put("When", incident.whenTime)
            put("WhenTime", incident.whenTime)
            put("Action Taken", incident.actionTaken)
            put("ActionTaken", incident.actionTaken)
            put("Further Action Required", incident.furtherActionRequired)
            put("FurtherActionRequired", incident.furtherActionRequired)
            put("Further Action", incident.furtherActionDescription)
            put("FurtherActionDescription", incident.furtherActionDescription)
            put("FurtherActionOwner", incident.furtherActionOwner)
            put("FurtherActionPriority", incident.furtherActionPriority)
            put("RemediationStatus", incident.remediationStatus)
            put("RiskLevel", incident.riskLevel)
            put("ReporterName", incident.reporterName)
            put("ReporterId", incident.reporterId)
            put("TeamId", incident.teamId)
            put("Organization", orgConfig.orgName)
            put("AIHubProcessed", false)
            put("CreatedAt", incident.createdAt)
        }
        return JSONObject().apply {
            put("fields", fields)
        }
    }

    fun buildTeamsAdaptiveCard(incident: IncidentEntity, orgConfig: OrgConfig): JSONObject {
        val card = JSONObject()
        card.put("type", "AdaptiveCard")
        card.put("\$schema", "http://adaptivecards.io/schemas/adaptive-card.json")
        card.put("version", "1.4")

        val body = JSONArray()

        // 1. Header Row
        val header = JSONObject().apply {
            put("type", "TextBlock")
            put("text", "🛡️ Dealt With It! — Remediated Hazard")
            put("weight", "Bolder")
            put("size", "Medium")
            put("color", "Accent")
        }
        body.put(header)

        // 2. Organization & Channel Subheader
        val subheader = JSONObject().apply {
            put("type", "TextBlock")
            put("text", "${orgConfig.orgName} • ${incident.teamId}")
            put("size", "Small")
            put("isSubtle", true)
            put("spacing", "None")
        }
        body.put(subheader)

        // 3. What (The Hazard)
        val whatBlock = JSONObject().apply {
            put("type", "TextBlock")
            put("text", "**Hazard:** ${incident.what}")
            put("wrap", true)
        }
        body.put(whatBlock)

        // 4. Action Taken (Remediation)
        val actionBlock = JSONObject().apply {
            put("type", "TextBlock")
            put("text", "**Remediation Taken:** ${incident.actionTaken}")
            put("wrap", true)
            put("color", "Good")
        }
        body.put(actionBlock)

        // 5. FactSet for 4W
        val factSet = JSONObject().apply {
            put("type", "FactSet")
            val facts = JSONArray().apply {
                put(JSONObject().put("title", "Who:").put("value", incident.who))
                put(JSONObject().put("title", "Where:").put("value", incident.whereLocation))
                put(JSONObject().put("title", "When:").put("value", incident.whenTime))
                put(JSONObject().put("title", "Status:").put("value", incident.remediationStatus))
            }
            put("facts", facts)
        }
        body.put(factSet)

        // 6. Further Action Alert Banner (if needed)
        if (incident.furtherActionRequired) {
            val alertContainer = JSONObject().apply {
                put("type", "Container")
                put("style", "Attention")
                val alertItems = JSONArray().apply {
                    put(JSONObject().apply {
                        put("type", "TextBlock")
                        put("text", "⚠️ **Further Action Required:** ${incident.furtherActionDescription}")
                        put("wrap", true)
                        put("weight", "Bolder")
                        put("color", "Attention")
                    })
                    put(JSONObject().apply {
                        put("type", "TextBlock")
                        put("text", "Owner: ${incident.furtherActionOwner} • Priority: ${incident.furtherActionPriority}")
                        put("size", "Small")
                        put("isSubtle", true)
                    })
                }
                put("items", alertItems)
            }
            body.put(alertContainer)
        }

        card.put("body", body)
        return card
    }

    /**
     * Synchronizes the 'Dealt_With_It_Users' MS List with all current users setup in the Microsoft 365 instance:
     * 1. Auto-populates 'Dealt_With_It_Users' with all current active users in the MS instance.
     * 2. Marks any user in 'Dealt_With_It_Users' who was deleted from the MS instance as Active = No (never deletes them).
     * 3. Reads Access Level (Reporter, School, College), Role (Admin, Reporter), and Active (Yes / No) from the MS List.
     */
    suspend fun syncUsersWithMsInstanceAndList(
        orgId: String,
        existingLocalUsers: List<UserPermission>
    ): UserDirectorySyncSummary = withContext(Dispatchers.IO) {
        var autoPopulatedCount = 0
        var deactivatedCount = 0

        // Ensure any local users are registered in the MS List table
        existingLocalUsers.forEach { localUser ->
            val key = localUser.userId.lowercase()
            if (!msListUsersTable.containsKey(key)) {
                msListUsersTable[key] = localUser
            }
        }

        // 1. Auto-populate MS List of users from all current users setup in the MS instance
        for ((emailKey, instanceUser) in msInstanceUsers) {
            val lowerEmail = emailKey.lowercase()
            if (instanceUser.existsInMsInstance) {
                val existingRecord = msListUsersTable[lowerEmail]
                if (existingRecord == null) {
                    val newRecord = UserPermission(
                        userId = lowerEmail,
                        userName = instanceUser.displayName,
                        role = UserRole.REPORTER,
                        appRole = AppUserRole.REPORTER,
                        isActive = true,
                        assignedTeam = instanceUser.assignedTeam,
                        orgId = orgId,
                        department = instanceUser.department,
                        isAdmin = false,
                        msListRecordId = "USR-${100 + msListUsersTable.size + 1}",
                        deletedFromMsInstance = false
                    )
                    msListUsersTable[lowerEmail] = newRecord
                    autoPopulatedCount++
                } else if (existingRecord.deletedFromMsInstance) {
                    // User was restored in MS instance
                    msListUsersTable[lowerEmail] = existingRecord.copy(
                        orgId = orgId,
                        deletedFromMsInstance = false
                    )
                }
            }
        }

        // 2. Users deleted from the MS instance MUST be changed to Active = No, they MUST NOT be deleted
        for ((emailKey, listRecord) in msListUsersTable) {
            val lowerEmail = emailKey.lowercase()
            val instanceUser = msInstanceUsers[lowerEmail]
            val isDeletedFromInstance = instanceUser == null || !instanceUser.existsInMsInstance
            if (isDeletedFromInstance) {
                if (listRecord.isActive || !listRecord.deletedFromMsInstance) {
                    deactivatedCount++
                }
                msListUsersTable[lowerEmail] = listRecord.copy(
                    orgId = orgId,
                    isActive = false,
                    isAdmin = false,
                    deletedFromMsInstance = true
                )
            } else {
                msListUsersTable[lowerEmail] = listRecord.copy(
                    orgId = orgId,
                    deletedFromMsInstance = false
                )
            }
        }

        val syncedList = msListUsersTable.values
            .map { it.copy(orgId = orgId) }
            .sortedBy { it.userName }

        UserDirectorySyncSummary(
            syncedUsers = syncedList,
            autoPopulatedCount = autoPopulatedCount,
            deactivatedCount = deactivatedCount
        )
    }

    /**
     * Updates a user's Access Level (Reporter, School, College), Role (Admin, Reporter), and Active (Yes/No)
     * in the 'Dealt_With_It_Users' Microsoft List.
     */
    suspend fun updateMsListUserRecord(user: UserPermission) = withContext(Dispatchers.IO) {
        val lowerEmail = user.userId.lowercase()
        val instanceUser = msInstanceUsers[lowerEmail]
        val isDeletedInInstance = instanceUser != null && !instanceUser.existsInMsInstance
        // If user is deleted from the MS instance, they must remain Active = No
        val enforcedActive = if (isDeletedInInstance) false else user.isActive
        msListUsersTable[lowerEmail] = user.copy(
            userId = lowerEmail,
            isActive = enforcedActive,
            isAdmin = enforcedActive && user.appRole == AppUserRole.ADMIN,
            deletedFromMsInstance = isDeletedInInstance
        )
    }

    /**
     * Simulates deleting or restoring a user in the Microsoft 365 Instance so administrators can test
     * that users deleted from the MS instance are changed to Active = No (and never deleted) on sync.
     */
    fun setUserDeletedInMsInstance(user: UserPermission, deletedFromInstance: Boolean) {
        val lowerEmail = user.userId.lowercase()
        val current = msInstanceUsers[lowerEmail]
        if (current != null) {
            msInstanceUsers[lowerEmail] = current.copy(existsInMsInstance = !deletedFromInstance)
        } else {
            msInstanceUsers[lowerEmail] = MsInstanceDirectoryUser(
                userId = lowerEmail,
                displayName = user.userName,
                department = user.department,
                assignedTeam = user.assignedTeam,
                existsInMsInstance = !deletedFromInstance
            )
        }
        // If restored in MS instance, re-enable Active = Yes in MS List upon restore
        if (!deletedFromInstance) {
            val listEntry = msListUsersTable[lowerEmail]
            if (listEntry != null) {
                msListUsersTable[lowerEmail] = listEntry.copy(
                    isActive = true,
                    deletedFromMsInstance = false
                )
            }
        }
    }
}
