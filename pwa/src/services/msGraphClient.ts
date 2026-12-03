import type { IncidentRecord, OrgConfig, UserPermission } from '../types';

export interface MsInstanceDirectoryUser {
  userId: string;
  displayName: string;
  department: string;
  assignedTeam: string;
  existsInMsInstance: boolean;
}

const simulatedMsDirectory = new Map<string, MsInstanceDirectoryUser>([
  [
    'darren.hankey@college.ac.uk',
    {
      userId: 'darren.hankey@college.ac.uk',
      displayName: 'Darren Hankey',
      department: 'College Executive & HSE Admin',
      assignedTeam: 'School of Science & Estates',
      existsInMsInstance: true,
    },
  ],
  [
    'sue.baker@college.ac.uk',
    {
      userId: 'sue.baker@college.ac.uk',
      displayName: 'Sue Baker',
      department: 'School Operations Lead',
      assignedTeam: 'School of Science & Estates',
      existsInMsInstance: true,
    },
  ],
  [
    'sarah.jenkins@college.ac.uk',
    {
      userId: 'sarah.jenkins@college.ac.uk',
      displayName: 'Sarah Jenkins',
      department: 'Science Department',
      assignedTeam: 'School of Science & Estates',
      existsInMsInstance: true,
    },
  ],
  [
    'marcus.vance@college.ac.uk',
    {
      userId: 'marcus.vance@college.ac.uk',
      displayName: 'Marcus Vance',
      department: 'Engineering & Workshops',
      assignedTeam: 'School of Engineering',
      existsInMsInstance: true,
    },
  ],
  [
    'priya.patel@college.ac.uk',
    {
      userId: 'priya.patel@college.ac.uk',
      displayName: 'Priya Patel',
      department: 'Student Services & Catering',
      assignedTeam: 'School of Hospitality',
      existsInMsInstance: true,
    },
  ],
  [
    'tom.bradley@college.ac.uk',
    {
      userId: 'tom.bradley@college.ac.uk',
      displayName: 'Tom Bradley',
      department: 'Estates & Maintenance',
      assignedTeam: 'School of Science & Estates',
      existsInMsInstance: false,
    },
  ],
]);

export function generateMsListTitleId(date = new Date()): string {
  const pad = (n: number) => String(n).padStart(2, '0');
  const y = date.getFullYear();
  const m = pad(date.getMonth() + 1);
  const d = pad(date.getDate());
  const h = pad(date.getHours());
  const min = pad(date.getMinutes());
  const rand = Math.floor(1000 + Math.random() * 9000);
  return `${y}${m}${d}-${h}${min}-${rand}`;
}

export function buildMicrosoftListPayload(incident: IncidentRecord, orgConfig: OrgConfig) {
  const transcriptText =
    incident.rawVoiceTranscript.trim() || `${incident.what}. Action: ${incident.actionTaken}`;

  return {
    fields: {
      Title: incident.msListItemId || generateMsListTitleId(new Date(incident.createdAt)),
      'Telegram Sender': `${incident.reporterName} (${incident.teamId})`,
      'Full Transcript': transcriptText,
      Who: incident.who,
      Where: incident.whereLocation,
      What: incident.what,
      When: incident.whenTime,
      'Action Taken': incident.actionTaken,
      'Further Action Required': incident.furtherActionRequired,
      'Further Action': incident.furtherActionDescription,
      'Reporter Email': incident.reporterId.toLowerCase(),
      Team: incident.teamId,
      'AI Processed': incident.aiProcessed,
      Organization: orgConfig.orgName,
      RemediationStatus: incident.remediationStatus,
      RiskLevel: incident.riskLevel,
      FurtherActionOwner: incident.furtherActionOwner,
      FurtherActionPriority: incident.furtherActionPriority,
      PhotoCount: incident.photoDataUrls.length,
    },
  };
}

export function buildTeamsAdaptiveCard(incident: IncidentRecord, orgConfig: OrgConfig) {
  const body: Record<string, unknown>[] = [
    {
      type: 'TextBlock',
      text: 'Dealt With It — Remediated Hazard',
      weight: 'Bolder',
      size: 'Medium',
      color: 'Accent',
    },
    {
      type: 'TextBlock',
      text: `${orgConfig.orgName} · ${incident.teamId}`,
      size: 'Small',
      isSubtle: true,
      spacing: 'None',
    },
    {
      type: 'TextBlock',
      text: `**Hazard:** ${incident.what}`,
      wrap: true,
    },
    {
      type: 'TextBlock',
      text: `**Remediation Taken:** ${incident.actionTaken}`,
      wrap: true,
      color: 'Good',
    },
    {
      type: 'FactSet',
      facts: [
        { title: 'Who:', value: incident.who },
        { title: 'Where:', value: incident.whereLocation },
        { title: 'When:', value: incident.whenTime },
        { title: 'Status:', value: incident.remediationStatus },
      ],
    },
  ];

  if (incident.furtherActionRequired) {
    body.push({
      type: 'Container',
      style: 'Attention',
      items: [
        {
          type: 'TextBlock',
          text: `**Further Action Required:** ${incident.furtherActionDescription}`,
          wrap: true,
          weight: 'Bolder',
          color: 'Attention',
        },
        {
          type: 'TextBlock',
          text: `Owner: ${incident.furtherActionOwner} · Priority: ${incident.furtherActionPriority}`,
          size: 'Small',
          isSubtle: true,
        },
      ],
    });
  }

  return {
    type: 'AdaptiveCard',
    $schema: 'http://adaptivecards.io/schemas/adaptive-card.json',
    version: '1.4',
    body,
  };
}

export async function syncIncidentToHostInstance(
  incident: IncidentRecord,
  orgConfig: OrgConfig
): Promise<{ ok: true; msListItemId: string; teamsMessageId: string } | { ok: false; error: string }> {
  const listPayload = buildMicrosoftListPayload(incident, orgConfig);
  const adaptiveCard = buildTeamsAdaptiveCard(incident, orgConfig);
  const endpoint = orgConfig.teamsWebhookOrGraph.trim();

  if (endpoint.startsWith('http://') || endpoint.startsWith('https://')) {
    try {
      const response = await fetch(endpoint, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          listFields: listPayload.fields,
          teamsAdaptiveCard: adaptiveCard,
          incidentId: incident.id,
          timestamp: Date.now(),
        }),
      });
      if (!response.ok) {
        return { ok: false, error: `Endpoint responded with HTTP ${response.status}` };
      }
      return {
        ok: true,
        msListItemId: listPayload.fields.Title,
        teamsMessageId: `TM-${incident.id.slice(-6)}`,
      };
    } catch (err) {
      return {
        ok: false,
        error: err instanceof Error ? err.message : 'Network request failed',
      };
    }
  }

  // Simulated Microsoft 365 Graph / Power Automate response when no live endpoint is configured
  await new Promise((r) => setTimeout(r, 450));
  return {
    ok: true,
    msListItemId: listPayload.fields.Title,
    teamsMessageId: `TM-${incident.id.slice(-6)}`,
  };
}

export async function testHostConnection(orgConfig: OrgConfig): Promise<{ ok: boolean; message: string }> {
  const endpoint = orgConfig.teamsWebhookOrGraph.trim();
  if (!endpoint) {
    return {
      ok: true,
      message: `Validated local configuration for ${orgConfig.orgName} (Target list: ${orgConfig.msListName}). Add a Power Automate HTTP Trigger or Microsoft Graph URL for live cloud writes.`,
    };
  }

  if (!endpoint.startsWith('http://') && !endpoint.startsWith('https://')) {
    return { ok: false, message: 'Endpoint URL must start with https://' };
  }

  try {
    const res = await fetch(endpoint, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        test: true,
        pingFrom: 'Dealt with it PWA',
        orgName: orgConfig.orgName,
        targetList: orgConfig.msListName,
        timestamp: Date.now(),
      }),
    });
    if (res.ok) {
      return { ok: true, message: `Connected successfully (HTTP ${res.status}).` };
    }
    return { ok: false, message: `Host responded with HTTP ${res.status} (${res.statusText}).` };
  } catch (err) {
    return {
      ok: false,
      message: `Network or CORS error: ${err instanceof Error ? err.message : 'Unable to reach endpoint'}`,
    };
  }
}

export function setMsInstanceUserDeletedState(user: UserPermission, deletedFromInstance: boolean) {
  const key = user.userId.toLowerCase();
  const current = simulatedMsDirectory.get(key);
  if (current) {
    simulatedMsDirectory.set(key, { ...current, existsInMsInstance: !deletedFromInstance });
  } else {
    simulatedMsDirectory.set(key, {
      userId: key,
      displayName: user.userName,
      department: user.department,
      assignedTeam: user.assignedTeam,
      existsInMsInstance: !deletedFromInstance,
    });
  }
}

export function syncUsersWithMsDirectory(
  orgId: string,
  existingUsers: UserPermission[]
): { syncedUsers: UserPermission[]; autoPopulatedCount: number; deactivatedCount: number } {
  const userMap = new Map<string, UserPermission>();
  existingUsers.forEach((u) => userMap.set(u.userId.toLowerCase(), { ...u }));

  let autoPopulatedCount = 0;
  let deactivatedCount = 0;

  // 1. Auto-populate active directory users into Dealt_With_It_Users
  for (const [emailKey, dirUser] of simulatedMsDirectory.entries()) {
    if (dirUser.existsInMsInstance) {
      const existing = userMap.get(emailKey);
      if (!existing) {
        userMap.set(emailKey, {
          userId: emailKey,
          userName: dirUser.displayName,
          accessLevel: 'Reporter',
          appRole: 'Reporter',
          isActive: true,
          assignedTeam: dirUser.assignedTeam,
          orgId,
          department: dirUser.department,
          msListRecordId: `USR-${100 + userMap.size + 1}`,
          deletedFromMsInstance: false,
        });
        autoPopulatedCount++;
      } else if (existing.deletedFromMsInstance) {
        userMap.set(emailKey, {
          ...existing,
          orgId,
          isActive: true,
          deletedFromMsInstance: false,
        });
      }
    }
  }

  // 2. Retain users deleted from the MS instance, strictly forcing Active = No
  for (const [emailKey, record] of userMap.entries()) {
    const dirUser = simulatedMsDirectory.get(emailKey);
    const isDeleted = !dirUser || !dirUser.existsInMsInstance;
    if (isDeleted) {
      if (record.isActive || !record.deletedFromMsInstance) {
        deactivatedCount++;
      }
      userMap.set(emailKey, {
        ...record,
        orgId,
        isActive: false,
        deletedFromMsInstance: true,
      });
    } else {
      userMap.set(emailKey, {
        ...record,
        orgId,
        deletedFromMsInstance: false,
      });
    }
  }

  const syncedUsers = Array.from(userMap.values()).sort((a, b) =>
    a.userName.localeCompare(b.userName)
  );

  return { syncedUsers, autoPopulatedCount, deactivatedCount };
}
