export type AccessLevel = 'Reporter' | 'School' | 'College';
export type AppUserRole = 'Admin' | 'Reporter';
export type ReportScope = 'MY_REPORTS' | 'TEAM_REPORTS' | 'ALL_REPORTS';
export type SyncStatus = 'PENDING' | 'SYNCING' | 'SYNCED' | 'FAILED';
export type FurtherActionPriority = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
export type RemediationStatus = 'Fully Remediated' | 'Partially Remediated';
export type RiskLevel = 'Low' | 'Medium' | 'High';
export type AppTab = 'LOG_INCIDENT' | 'REPORTS_HUB' | 'TEAMS_FEED' | 'ADMIN_SETTINGS';

export interface IncidentRecord {
  id: string;
  orgId: string;
  reporterId: string;
  reporterName: string;
  teamId: string;
  // 4W-A Model Fields
  who: string;
  what: string;
  whereLocation: string;
  whenTime: string;
  actionTaken: string;
  // +F Further Action Fields
  furtherActionRequired: boolean;
  furtherActionDescription: string;
  furtherActionOwner: string;
  furtherActionPriority: FurtherActionPriority;
  // Classification & Evidence
  remediationStatus: RemediationStatus;
  riskLevel: RiskLevel;
  photoDataUrls: string[];
  rawVoiceTranscript: string;
  // Sync Status to Microsoft 365
  syncStatus: SyncStatus;
  msListItemId?: string;
  teamsMessageId?: string;
  syncErrorMessage?: string;
  aiProcessed: boolean;
  createdAt: number;
  syncedAt?: number;
}

export interface OrgConfig {
  orgId: string;
  orgName: string;
  tagline: string;
  brandColorHex: string;
  sharePointSiteUrl: string;
  msListName: string;
  tenantId: string;
  clientId: string;
  teamsChannelName: string;
  teamsWebhookOrGraph: string;
  isActive: boolean;
}

export interface UserPermission {
  userId: string; // Microsoft UPN / Email
  userName: string;
  accessLevel: AccessLevel;
  appRole: AppUserRole;
  isActive: boolean;
  assignedTeam: string;
  orgId: string;
  department: string;
  msListRecordId?: string;
  deletedFromMsInstance: boolean;
}

export interface CopilotExtractionResult {
  who: string;
  what: string;
  whereLocation: string;
  whenTime: string;
  actionTaken: string;
  furtherActionRequired: boolean;
  furtherActionDescription: string;
  furtherActionOwner: string;
  furtherActionPriority: FurtherActionPriority;
  remediationStatus: RemediationStatus;
  riskLevel: RiskLevel;
  detectedHazards: string[];
}

export interface SyncMonitorState {
  phase: 'IDLE_SYNCED' | 'QUEUED_IN_LOCAL_DB' | 'UPLOADING_TO_GRAPH' | 'UPLOAD_SUCCESS' | 'UPLOAD_ERROR';
  pendingCount: number;
  uploadingCurrentIndex: number;
  uploadingTotalCount: number;
  activeItemTitle: string;
  lastSyncedCount: number;
  lastMsListItemId: string;
  lastSyncedTimestamp: string;
  targetListName: string;
  userListSyncStatus: string;
  statusDetail: string;
}

export interface IncidentFormState {
  who: string;
  what: string;
  whereLocation: string;
  whenTime: string;
  actionTaken: string;
  furtherActionRequired: boolean;
  furtherActionDescription: string;
  furtherActionOwner: string;
  furtherActionPriority: FurtherActionPriority;
  remediationStatus: RemediationStatus;
  riskLevel: RiskLevel;
  photos: string[];
  voiceTranscript: string;
  isAnalyzing: boolean;
  hasExtracted: boolean;
}

export function hasAdminAccess(user: UserPermission): boolean {
  return user.isActive && user.appRole === 'Admin';
}
