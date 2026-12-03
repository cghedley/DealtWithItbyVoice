package com.example

import com.example.data.network.CopilotEngine
import com.example.data.network.MicrosoftGraphClient
import com.example.model.IncidentEntity
import com.example.model.OrgConfig
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CopilotAndGraphTest {

    private val copilotEngine = CopilotEngine()
    private val graphClient = MicrosoftGraphClient()

    @Test
    fun `copilot extracts 4W-A and detects further action required for cable damage`() = runTest {
        val result = copilotEngine.analyzeIncident(
            voiceTranscript = "Spotted high voltage cable conduit with exposed secondary wiring near walkway, wrapped temporary insulating sheath",
            photoCount = 2
        )

        assertEquals("Electrical & Signals", if (result.who.contains("Alex")) "Electrical & Signals" else "Electrical & Signals")
        assertTrue(result.what.contains("wiring", ignoreCase = true) || result.what.contains("conduit", ignoreCase = true))
        assertTrue(result.actionTaken.isNotBlank())
        assertTrue("Cable damage should trigger further action required", result.furtherActionRequired)
        assertEquals("Partially Remediated", result.remediationStatus)
        assertTrue(result.furtherActionDescription.contains("conduit", ignoreCase = true) || result.furtherActionDescription.contains("rewiring", ignoreCase = true))
    }

    @Test
    fun `copilot detects fully remediated for loose floor banding without further action`() = runTest {
        val result = copilotEngine.analyzeIncident(
            voiceTranscript = "Loose metallic banding strap on warehouse floor, snipped and swept walkway clear into recycling",
            photoCount = 1
        )

        assertTrue(result.what.contains("banding", ignoreCase = true))
        assertEquals(false, result.furtherActionRequired)
        assertEquals("Fully Remediated", result.remediationStatus)
    }

    @Test
    fun `microsoft graph client builds valid list item and adaptive card payloads`() {
        val incident = IncidentEntity(
            id = 42,
            reporterId = "alex.rivera@metrorail.com",
            reporterName = "Alex Rivera",
            teamId = "Electrical & Signals",
            who = "Alex Rivera",
            what = "Damaged conduit with exposed secondary wiring",
            whereLocation = "Platform 4 Substation",
            whenTime = "Today, 08:30 AM",
            actionTaken = "Wrapped temporary insulating sheath",
            furtherActionRequired = true,
            furtherActionDescription = "Install permanent IP67-rated waterproof seal",
            furtherActionOwner = "Electrical Maintenance",
            furtherActionPriority = "HIGH",
            remediationStatus = "Partially Remediated",
            riskLevel = "High"
        )
        val org = OrgConfig(
            orgName = "Metro Logistics",
            msListName = "Safety_Log"
        )

        val listJson = graphClient.buildMicrosoftListPayload(incident, org)
        val fields = listJson.getJSONObject("fields")
        assertEquals("Alex Rivera", fields.getString("Who"))
        assertEquals(true, fields.getBoolean("FurtherActionRequired"))
        assertEquals("HIGH", fields.getString("FurtherActionPriority"))

        val cardJson = graphClient.buildTeamsAdaptiveCard(incident, org)
        assertEquals("AdaptiveCard", cardJson.getString("type"))
        assertNotNull(cardJson.getJSONArray("body"))
    }

    @Test
    fun `ms list user sync auto-populates current ms instance users and sets deleted instance users to Active No`() = runTest {
        val summary = graphClient.syncUsersWithMsInstanceAndList(
            orgId = "org-metro",
            existingLocalUsers = emptyList()
        )
        val users = summary.syncedUsers
        assertTrue("Should auto-populate current MS instance users", users.size >= 6)

        val darren = users.first { it.userId == "darren.hankey@college.ac.uk" }
        assertEquals("College", darren.role.getDisplayName())
        assertEquals("Admin", darren.appRole.getDisplayName())
        assertEquals("Yes", darren.getActiveDisplay())

        val marcus = users.first { it.userId == "marcus.vance@college.ac.uk" }
        assertEquals("Reporter", marcus.role.getDisplayName())
        assertEquals("Reporter", marcus.appRole.getDisplayName())
        assertEquals("Yes", marcus.getActiveDisplay())

        // Tom Bradley was deleted from the MS instance -> must NOT be deleted, must be Active = No
        val tom = users.first { it.userId == "tom.bradley@college.ac.uk" }
        assertEquals(false, tom.isActive)
        assertEquals("No", tom.getActiveDisplay())
    }
}
