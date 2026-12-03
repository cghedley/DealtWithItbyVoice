import type { IncidentRecord, OrgConfig, UserPermission } from '../types';

function escapeCsv(value: string | boolean | number | undefined): string {
  const str = value === undefined ? '' : String(value);
  if (/[",\n\r]/.test(str)) {
    return `"${str.replace(/"/g, '""')}"`;
  }
  return str;
}

function downloadCsv(filename: string, headers: string[], rows: (string | boolean | number | undefined)[][]) {
  const lines = [
    headers.map(escapeCsv).join(','),
    ...rows.map((row) => row.map(escapeCsv).join(',')),
  ];
  const blob = new Blob([lines.join('\r\n')], { type: 'text/csv;charset=utf-8;' });
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = filename;
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
  URL.revokeObjectURL(url);
}

export function exportIncidentsCsv(incidents: IncidentRecord[]) {
  const headers = [
    'Title',
    'Telegram Sender',
    'Full Transcript',
    'Who',
    'Where',
    'What',
    'When',
    'Action Taken',
    'Further Action Required',
    'Further Action',
    'Reporter Email',
    'Team',
    'AI Processed',
  ];

  const rows = incidents.map((i) => [
    i.msListItemId || i.id,
    i.reporterName,
    i.rawVoiceTranscript,
    i.who,
    i.whereLocation,
    i.what,
    i.whenTime,
    i.actionTaken,
    i.furtherActionRequired ? 'Yes' : 'No',
    i.furtherActionDescription,
    i.reporterId,
    i.teamId,
    i.aiProcessed ? 'Yes' : 'No',
  ]);

  downloadCsv('Dealt_With_It_Log.csv', headers, rows);
}

export function exportUsersCsv(users: UserPermission[]) {
  const headers = ['Title', 'UserEmail', 'AccessLevel', 'UserRole', 'Active', 'AssignedTeam'];
  const rows = users.map((u) => [
    u.userName,
    u.userId,
    u.accessLevel,
    u.appRole,
    u.isActive ? 'Yes' : 'No',
    u.assignedTeam,
  ]);
  downloadCsv('Dealt_With_It_Users.csv', headers, rows);
}

export function exportOrgConfigCsv(orgs: OrgConfig[]) {
  const headers = ['Title', 'OrgName', 'Tagline', 'BrandColorHex', 'TeamsChannelName', 'IsActive'];
  const rows = orgs.map((o) => [
    o.orgId,
    o.orgName,
    o.tagline,
    o.brandColorHex,
    o.teamsChannelName,
    o.isActive ? 'Yes' : 'No',
  ]);
  downloadCsv('Dealt_With_It_OrgConfig.csv', headers, rows);
}
