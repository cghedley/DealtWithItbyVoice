package com.example.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

enum class UserRole {
    REPORTER,
    SCHOOL,
    COLLEGE;

    fun getDisplayName(): String = when (this) {
        REPORTER -> "Reporter"
        SCHOOL -> "School"
        COLLEGE -> "College"
    }

    fun getAccessDescription(): String = when (this) {
        REPORTER -> "Own submitted reports only"
        SCHOOL -> "School / Department reports + own reports"
        COLLEGE -> "All College reports across organization"
    }
}

enum class AppUserRole {
    ADMIN,
    REPORTER;

    fun getDisplayName(): String = when (this) {
        ADMIN -> "Admin"
        REPORTER -> "Reporter"
    }
}

enum class ReportScope {
    MY_REPORTS,
    TEAM_REPORTS,
    ALL_REPORTS;

    fun getLabel(): String = when (this) {
        MY_REPORTS -> "Reporter"
        TEAM_REPORTS -> "School"
        ALL_REPORTS -> "College"
    }
}

@Entity(tableName = "incidents")
data class IncidentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val orgId: String = "org-default",
    val reporterId: String,
    val reporterName: String,
    val teamId: String,
    // 4W-A Model Fields
    val who: String,
    val what: String,
    val whereLocation: String,
    val whenTime: String,
    val actionTaken: String,
    // +F Further Action Fields
    val furtherActionRequired: Boolean = false,
    val furtherActionDescription: String = "",
    val furtherActionOwner: String = "Site Operations",
    val furtherActionPriority: String = "MEDIUM", // LOW, MEDIUM, HIGH, CRITICAL
    // Classification & Evidence
    val remediationStatus: String = "Fully Remediated", // "Fully Remediated", "Partially Remediated"
    val riskLevel: String = "Medium", // "Low", "Medium", "High"
    val audioPath: String? = null,
    val photoPaths: String = "[]", // JSON array of photo URIs
    val rawVoiceTranscript: String = "",
    // Sync Status to Microsoft 356
    val syncStatus: String = "PENDING", // "PENDING", "SYNCING", "SYNCED", "FAILED"
    val msListItemId: String? = null,
    val teamsMessageId: String? = null,
    val syncErrorMessage: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val syncedAt: Long? = null
)

@Entity(tableName = "org_configs")
data class OrgConfig(
    @PrimaryKey
    val orgId: String = "org-default",
    val orgName: String = "College Health & Safety",
    val tagline: String = "Proactive Safety • Dealt With It",
    val brandColorHex: String = "#5B5FC7", // Teams Purple default
    val sharePointSiteUrl: String = "https://college.sharepoint.com/sites/HealthAndSafety",
    val msListName: String = "Dealt With It",
    val tenantId: String = "72f988bf-86f1-41af-91ab-2d7cd011db47",
    val clientId: String = "e3f14502-b052-474d-91b4-dealtwithitapp",
    val teamsChannelName: String = "Health & Safety Alerts",
    val teamsWebhookOrGraph: String = "https://default.teams.ms.graph/v1.0/webhook",
    val isActive: Boolean = true
)

@Entity(tableName = "user_permissions")
data class UserPermission(
    @PrimaryKey
    val userId: String, // Microsoft UPN / Email
    val userName: String,
    val role: UserRole = UserRole.REPORTER, // Access Level: Reporter, School, College
    val appRole: AppUserRole = AppUserRole.REPORTER, // Role: Admin, Reporter
    val isActive: Boolean = true, // Active: Yes (true) / No (false)
    val assignedTeam: String = "School of Science & Estates",
    val orgId: String = "org-metro",
    val department: String = "Science Department",
    val isAdmin: Boolean = false,
    val msListRecordId: String? = null,
    val deletedFromMsInstance: Boolean = false,
    val avatarUrl: String? = null
) {
    val hasAdminAccess: Boolean
        get() = isActive && (appRole == AppUserRole.ADMIN || isAdmin)

    fun getActiveDisplay(): String = if (isActive) "Yes" else "No"
}

data class CopilotExtractionResult(
    val who: String = "",
    val what: String = "",
    val whereLocation: String = "",
    val whenTime: String = "",
    val actionTaken: String = "",
    val furtherActionRequired: Boolean = false,
    val furtherActionDescription: String = "",
    val furtherActionOwner: String = "Estates & Maintenance",
    val furtherActionPriority: String = "MEDIUM",
    val remediationStatus: String = "Fully Remediated",
    val riskLevel: String = "Medium",
    val detectedHazards: List<String> = emptyList(),
    val confidenceScore: Float = 0.94f
)
