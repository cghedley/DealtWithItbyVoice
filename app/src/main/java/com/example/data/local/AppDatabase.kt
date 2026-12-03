package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.model.AppUserRole
import com.example.model.IncidentEntity
import com.example.model.OrgConfig
import com.example.model.UserPermission
import com.example.model.UserRole
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [IncidentEntity::class, OrgConfig::class, UserPermission::class],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun incidentDao(): IncidentDao
    abstract fun orgConfigDao(): OrgConfigDao
    abstract fun userPermissionDao(): UserPermissionDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "dealt_with_it_database"
                )
                .addCallback(DatabaseCallback(scope))
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class DatabaseCallback(
        private val scope: CoroutineScope
    ) : RoomDatabase.Callback() {
        override fun onOpen(db: SupportSQLiteDatabase) {
            super.onOpen(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    val existing = database.orgConfigDao().getOrgConfigById("org-metro")
                    if (existing == null) {
                        populateInitialData(
                            database.orgConfigDao(),
                            database.userPermissionDao(),
                            database.incidentDao()
                        )
                    }
                }
            }
        }

        suspend fun populateInitialData(
            orgDao: OrgConfigDao,
            userDao: UserPermissionDao,
            incidentDao: IncidentDao
        ) {
            val defaultOrg = OrgConfig(
                orgId = "org-metro",
                orgName = "College Health & Safety",
                tagline = "Proactive Safety • Dealt With It",
                brandColorHex = "#5B5FC7", // Teams Purple
                sharePointSiteUrl = "https://college.sharepoint.com/sites/HealthAndSafety",
                msListName = "Dealt With It",
                tenantId = "college-365-tenant-id",
                clientId = "dealt-with-it-teams-app",
                teamsChannelName = "Health & Safety Alerts",
                isActive = true
            )
            val contractorOrg = OrgConfig(
                orgId = "org-apex",
                orgName = "Estates & Facilities Ops",
                tagline = "Zero Harm Every Shift",
                brandColorHex = "#EA580C", // Safety Orange
                sharePointSiteUrl = "https://college.sharepoint.com/sites/Estates",
                msListName = "Dealt With It",
                tenantId = "estates-tenant-id",
                clientId = "estates-teams-app-client",
                teamsChannelName = "Estates Incident Response",
                isActive = false
            )
            orgDao.insertOrgConfig(defaultOrg)
            orgDao.insertOrgConfig(contractorOrg)

            // Seed initial MS List users (Access Level: Reporter/School/College, Role: Admin/Reporter, Active: Yes/No)
            val users = listOf(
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
                    msListRecordId = "USR-101"
                ),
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
                    msListRecordId = "USR-102"
                ),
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
                    msListRecordId = "USR-103"
                ),
                UserPermission(
                    userId = "tom.bradley@college.ac.uk",
                    userName = "Tom Bradley",
                    role = UserRole.REPORTER,
                    appRole = AppUserRole.REPORTER,
                    isActive = false,
                    assignedTeam = "School of Science & Estates",
                    orgId = "org-metro",
                    department = "Estates & Maintenance (Removed from MS Instance)",
                    isAdmin = false,
                    msListRecordId = "USR-104",
                    deletedFromMsInstance = true
                )
            )
            userDao.insertUsers(users)

            // Seed Actual Incidents from Dealt_With_It_0fdc57b9.csv + additional current users to demonstrate auto-discovery
            val now = System.currentTimeMillis()
            val sample1 = IncidentEntity(
                orgId = "org-metro",
                reporterId = "sarah.jenkins@college.ac.uk",
                reporterName = "Sarah Jenkins",
                teamId = "School of Science & Estates",
                who = "Sarah Jenkins (Science Department)",
                what = "A large bottle of water was spilled, creating a slip hazard.",
                whereLocation = "Main reception area, near the lift",
                whenTime = "Ten minutes ago",
                actionTaken = "Placed a wet floor sign and cordoned off the area.",
                furtherActionRequired = true,
                furtherActionDescription = "Cleaning/Estates team to mop and dry the cordoned reception floor area and remove wet floor signs once dry.",
                furtherActionOwner = "Estates & Cleaning",
                furtherActionPriority = "MEDIUM",
                remediationStatus = "Partially Remediated",
                riskLevel = "Medium",
                rawVoiceTranscript = "Hi, this is Sarah Jenkins from the science department. I'm reporting a slip hazard in the main reception area, near the lift. A student spilled a large bottle of water about ten minutes ago. I've placed a wet floor sign and cordoned off the area.",
                syncStatus = "SYNCED",
                msListItemId = "20260907-0932-2076",
                teamsMessageId = "TM-2076",
                createdAt = now - 3600_000 * 2,
                syncedAt = now - 3600_000 * 2
            )

            val sample2 = IncidentEntity(
                orgId = "org-metro",
                reporterId = "darren.hankey@college.ac.uk",
                reporterName = "Darren Hankey",
                teamId = "School of Science & Estates",
                who = "The speaker (Darren Hankey) and Sue Baker",
                what = "Blocked fire exits",
                whereLocation = "Food court and Cafe Repro",
                whenTime = "Wednesday 2nd September",
                actionTaken = "The fire exits were unblocked",
                furtherActionRequired = false,
                furtherActionDescription = "None required; both fire exits in the food court and Cafe Repro were unblocked on the walk-around.",
                furtherActionOwner = "Completed on site",
                furtherActionPriority = "LOW",
                remediationStatus = "Fully Remediated",
                riskLevel = "Medium",
                rawVoiceTranscript = "Last week on Wednesday the 2nd of September, myself and Sue Baker did a walk-around, we had two dealt with it. Two fire exits in the food court and in Cafe Repro had sort of slightly blocked, so we unblocked them.",
                syncStatus = "SYNCED",
                msListItemId = "20260907-0935-5119",
                teamsMessageId = "TM-5119",
                createdAt = now - 3600_000 * 18,
                syncedAt = now - 3600_000 * 18
            )

            incidentDao.insertIncident(sample1)
            incidentDao.insertIncident(sample2)
        }
    }
}
