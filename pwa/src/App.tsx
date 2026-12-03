import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { AppShell } from './components/AppShell';
import { OfflineIndicator } from './components/OfflineIndicator';
import { dbStore, getSeedData } from './db/indexedDb';
import { useOnlineStatus } from './hooks/useOnlineStatus';
import { analyzeIncident4WAF } from './services/copilotEngine';
import {
  setMsInstanceUserDeletedState,
  syncIncidentToHostInstance,
  syncUsersWithMsDirectory,
  testHostConnection,
} from './services/msGraphClient';
import type {
  AppTab,
  IncidentFormState,
  IncidentRecord,
  OrgConfig,
  ReportScope,
  SyncMonitorState,
  UserPermission,
} from './types';
import { hasAdminAccess } from './types';
import { AdminSettingsView } from './views/AdminSettingsView';
import { LogIncidentView } from './views/LogIncidentView';
import { ReportsHubView } from './views/ReportsHubView';
import { TeamsFeedView } from './views/TeamsFeedView';

const INITIAL_FORM: IncidentFormState = {
  who: '',
  what: '',
  whereLocation: '',
  whenTime: '',
  actionTaken: '',
  furtherActionRequired: false,
  furtherActionDescription: '',
  furtherActionOwner: 'Estates & Facilities',
  furtherActionPriority: 'MEDIUM',
  remediationStatus: 'Fully Remediated',
  riskLevel: 'Medium',
  photos: [],
  voiceTranscript: '',
  isAnalyzing: false,
  hasExtracted: false,
};

function formatNowTime() {
  return new Date().toLocaleTimeString('en-GB', {
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
  });
}

export const App: React.FC = () => {
  const seed = useMemo(() => getSeedData(), []);
  const isOnline = useOnlineStatus();

  const [orgs, setOrgs] = useState<OrgConfig[]>(seed.orgs);
  const [users, setUsers] = useState<UserPermission[]>(seed.users);
  const [incidents, setIncidents] = useState<IncidentRecord[]>(seed.incidents);
  const [currentUserId, setCurrentUserId] = useState<string>(seed.users[0].userId);

  const [currentTab, setCurrentTab] = useState<AppTab>('LOG_INCIDENT');
  const [selectedScope, setSelectedScope] = useState<ReportScope>('ALL_REPORTS');
  const [statusFilter, setStatusFilter] = useState<string>('ALL');
  const [searchQuery, setSearchQuery] = useState<string>('');
  const [formState, setFormState] = useState<IncidentFormState>(INITIAL_FORM);
  const [isSyncing, setIsSyncing] = useState(false);

  const [syncMonitor, setSyncMonitor] = useState<SyncMonitorState>({
    phase: 'IDLE_SYNCED',
    pendingCount: 0,
    uploadingCurrentIndex: 0,
    uploadingTotalCount: 0,
    activeItemTitle: '',
    lastSyncedCount: 0,
    lastMsListItemId: '20260907-0935-5119',
    lastSyncedTimestamp: 'Synced on startup',
    targetListName: 'Dealt With It',
    userListSyncStatus: 'Dealt_With_It_Users synced with MS 365 directory',
    statusDetail: 'IndexedDB cache is in sync with Microsoft Lists.',
  });

  const activeOrg = useMemo(
    () => orgs.find((o) => o.isActive) ?? orgs[0],
    [orgs]
  );

  const currentUser = useMemo(
    () =>
      users.find((u) => u.userId.toLowerCase() === currentUserId.toLowerCase()) ??
      users[0],
    [users, currentUserId]
  );

  // Sync dynamic brand accent color to CSS variable & theme-color meta tag
  useEffect(() => {
    const color = activeOrg?.brandColorHex || '#5B5FC7';
    document.documentElement.style.setProperty('--brand-color', color);
    const metaTheme = document.querySelector('meta[name="theme-color"]');
    if (metaTheme) metaTheme.setAttribute('content', color);
  }, [activeOrg?.brandColorHex]);

  // Initial IndexedDB hydration
  useEffect(() => {
    let active = true;
    dbStore
      .initAndLoad()
      .then((loaded) => {
        if (!active) return;
        setOrgs(loaded.orgs);
        setUsers(loaded.users);
        setIncidents(loaded.incidents);
      })
      .catch(() => {
        // Fallback to in-memory seed if IndexedDB is blocked in private iframe
      });
    return () => {
      active = false;
    };
  }, []);

  // Enforce RBAC restrictions whenever currentUser changes
  const enforceUserConstraints = useCallback((user: UserPermission) => {
    if (!hasAdminAccess(user)) {
      setCurrentTab((prev) => (prev === 'ADMIN_SETTINGS' ? 'LOG_INCIDENT' : prev));
    }
    if (user.accessLevel === 'Reporter') {
      setSelectedScope('MY_REPORTS');
    } else if (user.accessLevel === 'School') {
      setSelectedScope((prev) => (prev === 'ALL_REPORTS' ? 'TEAM_REPORTS' : prev));
    }
  }, []);

  const handleSwitchUser = (user: UserPermission) => {
    setCurrentUserId(user.userId);
    enforceUserConstraints(user);
  };

  const handleSelectTab = (tab: AppTab) => {
    if (tab === 'ADMIN_SETTINGS' && !hasAdminAccess(currentUser)) return;
    setCurrentTab(tab);
  };

  const pendingCount = useMemo(
    () => incidents.filter((i) => i.orgId === activeOrg.orgId && i.syncStatus === 'PENDING').length,
    [incidents, activeOrg.orgId]
  );

  // Sync directory helper
  const syncDirectory = useCallback(async () => {
    const result = syncUsersWithMsDirectory(activeOrg.orgId, users);
    setUsers(result.syncedUsers);
    await dbStore.saveUsers(result.syncedUsers).catch(() => {});

    const activeCount = result.syncedUsers.filter((u) => u.isActive).length;
    const inactiveCount = result.syncedUsers.length - activeCount;
    const now = formatNowTime();

    setSyncMonitor((prev) => ({
      ...prev,
      lastSyncedTimestamp: now,
      userListSyncStatus: `${result.syncedUsers.length} users (${activeCount} Active=Yes, ${inactiveCount} Active=No) · Synced at ${now}`,
    }));

    const refreshedCurrent = result.syncedUsers.find(
      (u) => u.userId.toLowerCase() === currentUserId.toLowerCase()
    );
    if (refreshedCurrent) {
      enforceUserConstraints(refreshedCurrent);
    }
  }, [activeOrg.orgId, users, currentUserId, enforceUserConstraints]);

  // Sync pending offline queue
  const syncPendingQueue = useCallback(async () => {
    if (!isOnline || isSyncing) return;
    setIsSyncing(true);

    await syncDirectory();

    const pendingItems = incidents.filter(
      (i) => i.orgId === activeOrg.orgId && (i.syncStatus === 'PENDING' || i.syncStatus === 'FAILED')
    );

    if (pendingItems.length === 0) {
      setSyncMonitor((prev) => ({
        ...prev,
        phase: 'IDLE_SYNCED',
        pendingCount: 0,
        targetListName: activeOrg.msListName,
        lastSyncedTimestamp: formatNowTime(),
        statusDetail: `All reports are synced with '${activeOrg.msListName}'.`,
      }));
      setIsSyncing(false);
      return;
    }

    let synced = 0;
    let updatedAll = [...incidents];

    for (let idx = 0; idx < pendingItems.length; idx++) {
      const item = pendingItems[idx];
      setSyncMonitor((prev) => ({
        ...prev,
        phase: 'UPLOADING_TO_GRAPH',
        uploadingCurrentIndex: idx + 1,
        uploadingTotalCount: pendingItems.length,
        activeItemTitle: `${item.reporterName} · ${item.whereLocation}`,
        targetListName: activeOrg.msListName,
        statusDetail: `Uploading ${idx + 1} of ${pendingItems.length} queued reports to '${activeOrg.msListName}'...`,
      }));

      const res = await syncIncidentToHostInstance(item, activeOrg);
      const nextItem: IncidentRecord = res.ok
        ? {
            ...item,
            syncStatus: 'SYNCED',
            msListItemId: res.msListItemId,
            teamsMessageId: res.teamsMessageId,
            syncedAt: Date.now(),
            syncErrorMessage: undefined,
          }
        : {
            ...item,
            syncStatus: 'FAILED',
            syncErrorMessage: res.error,
          };

      if (res.ok) synced++;
      updatedAll = updatedAll.map((entry) => (entry.id === item.id ? nextItem : entry));
      setIncidents(updatedAll);
      await dbStore.saveIncident(nextItem).catch(() => {});
    }

    const remaining = updatedAll.filter(
      (i) => i.orgId === activeOrg.orgId && i.syncStatus === 'PENDING'
    ).length;

    setSyncMonitor((prev) => ({
      ...prev,
      phase: remaining === 0 ? 'UPLOAD_SUCCESS' : 'UPLOAD_ERROR',
      pendingCount: remaining,
      lastSyncedCount: synced,
      lastSyncedTimestamp: formatNowTime(),
      statusDetail:
        synced > 0
          ? `Uploaded ${synced} report(s) to '${activeOrg.msListName}'.`
          : 'Upload encountered an error; reports remain queued in IndexedDB.',
    }));
    setIsSyncing(false);
  }, [isOnline, isSyncing, syncDirectory, incidents, activeOrg]);

  // Auto-sync queued items when connectivity returns
  useEffect(() => {
    if (isOnline && pendingCount > 0 && !isSyncing) {
      void syncPendingQueue();
    }
  }, [isOnline, pendingCount, isSyncing, syncPendingQueue]);

  // 4W-A+F Analysis
  const handleRunAnalysis = async () => {
    if (!currentUser.isActive) return;
    setFormState((prev) => ({ ...prev, isAnalyzing: true }));
    const result = await analyzeIncident4WAF(formState.voiceTranscript);
    setFormState((prev) => ({
      ...prev,
      who: result.who,
      what: result.what,
      whereLocation: result.whereLocation,
      whenTime: result.whenTime,
      actionTaken: result.actionTaken,
      furtherActionRequired: result.furtherActionRequired,
      furtherActionDescription: result.furtherActionDescription,
      furtherActionOwner: result.furtherActionOwner,
      furtherActionPriority: result.furtherActionPriority,
      remediationStatus: result.remediationStatus,
      riskLevel: result.riskLevel,
      isAnalyzing: false,
      hasExtracted: true,
    }));
  };

  // Submit Incident
  const handleSubmitIncident = async (forceOffline: boolean) => {
    if (!currentUser.isActive) return;

    let state = formState;
    if (!state.hasExtracted && !state.what.trim()) {
      setFormState((prev) => ({ ...prev, isAnalyzing: true }));
      const result = await analyzeIncident4WAF(state.voiceTranscript);
      state = {
        ...state,
        who: result.who,
        what: result.what,
        whereLocation: result.whereLocation,
        whenTime: result.whenTime,
        actionTaken: result.actionTaken,
        furtherActionRequired: result.furtherActionRequired,
        furtherActionDescription: result.furtherActionDescription,
        furtherActionOwner: result.furtherActionOwner,
        furtherActionPriority: result.furtherActionPriority,
        remediationStatus: result.remediationStatus,
        riskLevel: result.riskLevel,
        isAnalyzing: false,
        hasExtracted: true,
      };
    }

    const baseRecord: IncidentRecord = {
      id: `inc-${Date.now()}-${Math.random().toString(36).slice(2, 7)}`,
      orgId: activeOrg.orgId,
      reporterId: currentUser.userId,
      reporterName: currentUser.userName,
      teamId: currentUser.assignedTeam,
      who: state.who.trim() || currentUser.userName,
      what: state.what.trim() || 'Proactively remediated hazard',
      whereLocation: state.whereLocation.trim() || 'Campus Operations Area',
      whenTime: state.whenTime.trim() || 'Current Shift',
      actionTaken: state.actionTaken.trim() || 'Dealt with it on site',
      furtherActionRequired: state.furtherActionRequired,
      furtherActionDescription: state.furtherActionDescription.trim(),
      furtherActionOwner: state.furtherActionOwner.trim() || 'Estates & Facilities',
      furtherActionPriority: state.furtherActionPriority,
      remediationStatus: state.remediationStatus,
      riskLevel: state.riskLevel,
      photoDataUrls: state.photos,
      rawVoiceTranscript: state.voiceTranscript.trim(),
      syncStatus: 'PENDING',
      aiProcessed: state.hasExtracted,
      createdAt: Date.now(),
    };

    let finalRecord = baseRecord;
    if (!forceOffline && isOnline) {
      setSyncMonitor((prev) => ({
        ...prev,
        phase: 'UPLOADING_TO_GRAPH',
        targetListName: activeOrg.msListName,
        statusDetail: `Uploading report to '${activeOrg.msListName}'...`,
      }));
      const res = await syncIncidentToHostInstance(baseRecord, activeOrg);
      finalRecord = res.ok
        ? {
            ...baseRecord,
            syncStatus: 'SYNCED',
            msListItemId: res.msListItemId,
            teamsMessageId: res.teamsMessageId,
            syncedAt: Date.now(),
          }
        : {
            ...baseRecord,
            syncStatus: 'PENDING',
            syncErrorMessage: res.error,
          };
      setSyncMonitor((prev) => ({
        ...prev,
        phase: res.ok ? 'UPLOAD_SUCCESS' : 'QUEUED_IN_LOCAL_DB',
        lastSyncedTimestamp: formatNowTime(),
        statusDetail: res.ok
          ? `Uploaded report to '${activeOrg.msListName}' (${res.msListItemId}).`
          : 'Saved to IndexedDB offline queue for automatic retry.',
      }));
    }

    setIncidents((prev) => [finalRecord, ...prev]);
    await dbStore.saveIncident(finalRecord).catch(() => {});
    setFormState(INITIAL_FORM);
    setCurrentTab('REPORTS_HUB');
  };

  // Stage offline test report
  const handleStageOfflineDemo = async () => {
    if (!currentUser.isActive) return;
    const staged: IncidentRecord = {
      id: `inc-offline-${Date.now()}`,
      orgId: activeOrg.orgId,
      reporterId: currentUser.userId,
      reporterName: currentUser.userName,
      teamId: currentUser.assignedTeam,
      who: currentUser.userName,
      what: 'Trailing extension lead across main corridor walkway',
      whereLocation: 'Block B Ground Floor Corridor',
      whenTime: 'Just now (Offline Queue)',
      actionTaken: 'Unplugged and taped cable safely along skirting board',
      furtherActionRequired: false,
      furtherActionDescription: 'None required; walkway cleared and secured.',
      furtherActionOwner: 'Completed on site',
      furtherActionPriority: 'LOW',
      remediationStatus: 'Fully Remediated',
      riskLevel: 'Low',
      photoDataUrls: [],
      rawVoiceTranscript: `Hi, it's ${currentUser.userName}. Found a trailing extension lead across Block B corridor and taped it safely.`,
      syncStatus: 'PENDING',
      aiProcessed: true,
      createdAt: Date.now(),
    };
    setIncidents((prev) => [staged, ...prev]);
    await dbStore.saveIncident(staged).catch(() => {});
  };

  const handleDeleteIncident = async (id: string) => {
    setIncidents((prev) => prev.filter((i) => i.id !== id));
    await dbStore.deleteIncident(id).catch(() => {});
  };

  // RBAC-scoped incidents
  const scopedIncidents = useMemo(() => {
    if (!currentUser.isActive) return [];
    return incidents.filter((item) => {
      if (item.orgId !== activeOrg.orgId) return false;
      if (selectedScope === 'MY_REPORTS' || currentUser.accessLevel === 'Reporter') {
        return item.reporterId.toLowerCase() === currentUser.userId.toLowerCase();
      }
      if (selectedScope === 'TEAM_REPORTS' || currentUser.accessLevel === 'School') {
        return (
          item.teamId.toLowerCase() === currentUser.assignedTeam.toLowerCase() ||
          item.reporterId.toLowerCase() === currentUser.userId.toLowerCase()
        );
      }
      return true;
    });
  }, [incidents, activeOrg.orgId, currentUser, selectedScope]);

  const filteredIncidents = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return scopedIncidents.filter((item) => {
      const matchesStatus =
        statusFilter === 'CLOSED'
          ? item.remediationStatus === 'Fully Remediated' && !item.furtherActionRequired
          : statusFilter === 'ACTION_PENDING'
            ? item.furtherActionRequired
            : statusFilter === 'OFFLINE'
              ? item.syncStatus === 'PENDING'
              : true;

      const matchesQuery =
        !q ||
        item.what.toLowerCase().includes(q) ||
        item.whereLocation.toLowerCase().includes(q) ||
        item.who.toLowerCase().includes(q) ||
        item.actionTaken.toLowerCase().includes(q) ||
        item.reporterName.toLowerCase().includes(q);

      return matchesStatus && matchesQuery;
    });
  }, [scopedIncidents, statusFilter, searchQuery]);

  // Org & User Admin Handlers
  const handleSaveOrg = async (updated: OrgConfig) => {
    const nextOrgs = orgs.map((o) => (o.orgId === updated.orgId ? updated : o));
    setOrgs(nextOrgs);
    await dbStore.saveOrg(updated).catch(() => {});
  };

  const handleSwitchOrg = async (orgId: string) => {
    const nextOrgs = orgs.map((o) => ({ ...o, isActive: o.orgId === orgId }));
    setOrgs(nextOrgs);
    await dbStore.saveOrgs(nextOrgs).catch(() => {});
  };

  const handleUpdateUser = async (updated: UserPermission) => {
    if (!hasAdminAccess(currentUser)) return;
    const enforced: UserPermission = {
      ...updated,
      isActive: updated.deletedFromMsInstance ? false : updated.isActive,
    };
    setUsers((prev) => prev.map((u) => (u.userId === enforced.userId ? enforced : u)));
    await dbStore.saveUser(enforced).catch(() => {});
    if (enforced.userId.toLowerCase() === currentUserId.toLowerCase()) {
      enforceUserConstraints(enforced);
    }
  };

  const handleToggleMsInstanceDeleted = async (user: UserPermission, deleted: boolean) => {
    if (!hasAdminAccess(currentUser)) return;
    setMsInstanceUserDeletedState(user, deleted);
    const result = syncUsersWithMsDirectory(activeOrg.orgId, users);
    setUsers(result.syncedUsers);
    await dbStore.saveUsers(result.syncedUsers).catch(() => {});
    const refreshed = result.syncedUsers.find(
      (u) => u.userId.toLowerCase() === currentUserId.toLowerCase()
    );
    if (refreshed) enforceUserConstraints(refreshed);
  };

  return (
    <>
      <AppShell
        activeOrg={activeOrg}
        currentUser={currentUser}
        allUsers={users}
        currentTab={currentTab}
        isOnline={isOnline}
        pendingCount={pendingCount}
        isSyncing={isSyncing}
        syncMonitor={syncMonitor}
        onSelectTab={handleSelectTab}
        onSwitchUser={handleSwitchUser}
        onTriggerSync={() => void syncPendingQueue()}
      >
        {currentTab === 'LOG_INCIDENT' && (
          <LogIncidentView
            currentUser={currentUser}
            formState={formState}
            isOnline={isOnline}
            onUpdateForm={(patch) => setFormState((prev) => ({ ...prev, ...patch }))}
            onRunAnalysis={() => void handleRunAnalysis()}
            onSubmit={(forceOffline) => void handleSubmitIncident(forceOffline)}
          />
        )}

        {currentTab === 'REPORTS_HUB' && (
          <ReportsHubView
            currentUser={currentUser}
            incidents={filteredIncidents}
            allVisibleBeforeFilter={scopedIncidents}
            selectedScope={selectedScope}
            statusFilter={statusFilter}
            searchQuery={searchQuery}
            onSelectScope={setSelectedScope}
            onSelectStatusFilter={setStatusFilter}
            onSearchChange={setSearchQuery}
            onDeleteIncident={(id) => void handleDeleteIncident(id)}
            onStageOfflineDemo={() => void handleStageOfflineDemo()}
            onNavigateToLog={() => setCurrentTab('LOG_INCIDENT')}
          />
        )}

        {currentTab === 'TEAMS_FEED' && (
          <TeamsFeedView
            activeOrg={activeOrg}
            currentUser={currentUser}
            incidents={scopedIncidents}
          />
        )}

        {currentTab === 'ADMIN_SETTINGS' && hasAdminAccess(currentUser) && (
          <AdminSettingsView
            activeOrg={activeOrg}
            allOrgs={orgs}
            allUsers={users}
            allIncidents={incidents}
            userSyncStatus={syncMonitor.userListSyncStatus}
            onSaveOrg={(org) => void handleSaveOrg(org)}
            onSwitchOrg={(id) => void handleSwitchOrg(id)}
            onTestConnection={testHostConnection}
            onUpdateUser={(u) => void handleUpdateUser(u)}
            onSyncDirectory={() => void syncDirectory()}
            onToggleMsInstanceDeleted={(u, del) => void handleToggleMsInstanceDeleted(u, del)}
          />
        )}
      </AppShell>

      <OfflineIndicator isOnline={isOnline} pendingCount={pendingCount} />
    </>
  );
};

export default App;
