import React, { useEffect, useState } from 'react';
import {
  CheckCircle2,
  Download,
  RefreshCw,
  Save,
  UserCheck,
  UserX,
  Wifi,
} from 'lucide-react';
import type {
  AccessLevel,
  AppUserRole,
  IncidentRecord,
  OrgConfig,
  UserPermission,
} from '../types';
import { exportIncidentsCsv, exportOrgConfigCsv, exportUsersCsv } from '../services/csvExport';

interface AdminSettingsViewProps {
  activeOrg: OrgConfig;
  allOrgs: OrgConfig[];
  allUsers: UserPermission[];
  allIncidents: IncidentRecord[];
  userSyncStatus: string;
  onSaveOrg: (org: OrgConfig) => void;
  onSwitchOrg: (orgId: string) => void;
  onTestConnection: (org: OrgConfig) => Promise<{ ok: boolean; message: string }>;
  onUpdateUser: (user: UserPermission) => void;
  onSyncDirectory: () => void;
  onToggleMsInstanceDeleted: (user: UserPermission, deleted: boolean) => void;
}

const BRAND_SWATCHES = ['#5B5FC7', '#0F766E', '#1D4ED8', '#EA580C', '#0F172A', '#B91C1C'];

export const AdminSettingsView: React.FC<AdminSettingsViewProps> = ({
  activeOrg,
  allOrgs,
  allUsers,
  allIncidents,
  userSyncStatus,
  onSaveOrg,
  onSwitchOrg,
  onTestConnection,
  onUpdateUser,
  onSyncDirectory,
  onToggleMsInstanceDeleted,
}) => {
  const [draft, setDraft] = useState<OrgConfig>(activeOrg);
  const [savedNotice, setSavedNotice] = useState(false);
  const [testResult, setTestResult] = useState<{ ok: boolean; message: string } | null>(null);
  const [isTesting, setIsTesting] = useState(false);

  useEffect(() => {
    setDraft(activeOrg);
    setTestResult(null);
  }, [activeOrg]);

  const handleSave = (e: React.FormEvent) => {
    e.preventDefault();
    onSaveOrg(draft);
    setSavedNotice(true);
    window.setTimeout(() => setSavedNotice(false), 2000);
  };

  const handleTest = async () => {
    setIsTesting(true);
    const result = await onTestConnection(draft);
    setTestResult(result);
    setIsTesting(false);
  };

  return (
    <div className="space-y-8">
      <div>
        <h2 className="text-xl font-bold tracking-tight text-slate-900">Admin Settings</h2>
        <p className="text-sm text-slate-600">
          Manage organization branding, Microsoft 365 endpoints, and 3-tier RBAC directory permissions.
        </p>
      </div>

      {/* Section 1: Organization & Microsoft 365 Config */}
      <section className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6">
        <div className="flex flex-col gap-3 border-b border-slate-100 pb-4 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <h3 className="text-base font-semibold text-slate-900">
              Organization &amp; Microsoft 365 Connection
            </h3>
            <p className="text-xs text-slate-500">
              Synced with Dealt_With_It_OrgConfig and Power Automate / Graph endpoints
            </p>
          </div>
          <div className="flex items-center gap-1 rounded-xl border border-slate-200 bg-slate-100 p-1">
            {allOrgs.map((org) => (
              <button
                key={org.orgId}
                type="button"
                onClick={() => onSwitchOrg(org.orgId)}
                className={`min-h-[36px] rounded-lg px-3 py-1.5 text-xs font-medium transition-colors whitespace-nowrap cursor-pointer ${
                  org.orgId === activeOrg.orgId
                    ? 'bg-white text-slate-900 shadow-xs font-semibold'
                    : 'text-slate-600 hover:text-slate-900'
                }`}
              >
                {org.orgName}
              </button>
            ))}
          </div>
        </div>

        <form onSubmit={handleSave} className="mt-5 grid grid-cols-1 gap-4 sm:grid-cols-2">
          <div>
            <label htmlFor="org-name" className="block text-xs font-semibold text-slate-700">
              Organization Name
            </label>
            <input
              id="org-name"
              type="text"
              value={draft.orgName}
              onChange={(e) => setDraft({ ...draft, orgName: e.target.value })}
              className="mt-1 w-full min-h-[42px] rounded-lg border border-slate-200 px-3 py-2 text-sm text-slate-900 focus:border-slate-400 focus:outline-none"
            />
          </div>

          <div>
            <label htmlFor="org-tagline" className="block text-xs font-semibold text-slate-700">
              Tagline
            </label>
            <input
              id="org-tagline"
              type="text"
              value={draft.tagline}
              onChange={(e) => setDraft({ ...draft, tagline: e.target.value })}
              className="mt-1 w-full min-h-[42px] rounded-lg border border-slate-200 px-3 py-2 text-sm text-slate-900 focus:border-slate-400 focus:outline-none"
            />
          </div>

          <div>
            <label htmlFor="org-color" className="block text-xs font-semibold text-slate-700">
              Brand Accent Color
            </label>
            <div className="mt-1 flex items-center gap-2.5">
              <input
                id="org-color"
                type="text"
                value={draft.brandColorHex}
                onChange={(e) => setDraft({ ...draft, brandColorHex: e.target.value })}
                className="w-28 min-h-[42px] rounded-lg border border-slate-200 px-3 py-2 font-mono-tabular text-xs text-slate-900 focus:border-slate-400 focus:outline-none"
              />
              <div className="flex items-center gap-1.5">
                {BRAND_SWATCHES.map((hex) => (
                  <button
                    key={hex}
                    type="button"
                    aria-label={`Select color ${hex}`}
                    onClick={() => setDraft({ ...draft, brandColorHex: hex })}
                    style={{ backgroundColor: hex }}
                    className={`h-7 w-7 rounded-full border-2 cursor-pointer transition-transform ${
                      draft.brandColorHex.toUpperCase() === hex
                        ? 'scale-110 border-slate-900'
                        : 'border-white shadow-xs'
                    }`}
                  />
                ))}
              </div>
            </div>
          </div>

          <div>
            <label htmlFor="org-list" className="block text-xs font-semibold text-slate-700">
              Target Microsoft List Name
            </label>
            <input
              id="org-list"
              type="text"
              value={draft.msListName}
              onChange={(e) => setDraft({ ...draft, msListName: e.target.value })}
              className="mt-1 w-full min-h-[42px] rounded-lg border border-slate-200 px-3 py-2 text-sm text-slate-900 focus:border-slate-400 focus:outline-none"
            />
          </div>

          <div>
            <label htmlFor="org-site" className="block text-xs font-semibold text-slate-700">
              SharePoint Site URL
            </label>
            <input
              id="org-site"
              type="url"
              value={draft.sharePointSiteUrl}
              onChange={(e) => setDraft({ ...draft, sharePointSiteUrl: e.target.value })}
              className="mt-1 w-full min-h-[42px] rounded-lg border border-slate-200 px-3 py-2 text-sm text-slate-900 focus:border-slate-400 focus:outline-none"
            />
          </div>

          <div>
            <label htmlFor="org-channel" className="block text-xs font-semibold text-slate-700">
              Teams Channel Name
            </label>
            <input
              id="org-channel"
              type="text"
              value={draft.teamsChannelName}
              onChange={(e) => setDraft({ ...draft, teamsChannelName: e.target.value })}
              className="mt-1 w-full min-h-[42px] rounded-lg border border-slate-200 px-3 py-2 text-sm text-slate-900 focus:border-slate-400 focus:outline-none"
            />
          </div>

          <div className="sm:col-span-2">
            <label htmlFor="org-webhook" className="block text-xs font-semibold text-slate-700">
              Power Automate HTTP Trigger or Microsoft Graph Endpoint (Optional)
            </label>
            <input
              id="org-webhook"
              type="text"
              value={draft.teamsWebhookOrGraph}
              onChange={(e) => setDraft({ ...draft, teamsWebhookOrGraph: e.target.value })}
              placeholder="Leave blank for offline-first local simulation, or paste https://prod-xx.logic.azure.com/..."
              className="mt-1 w-full min-h-[42px] rounded-lg border border-slate-200 px-3 py-2 text-sm text-slate-900 placeholder:text-slate-400 focus:border-slate-400 focus:outline-none"
            />
          </div>

          <div>
            <label htmlFor="org-tenant" className="block text-xs font-semibold text-slate-700">
              Entra ID Tenant ID (MSAL PKCE)
            </label>
            <input
              id="org-tenant"
              type="text"
              value={draft.tenantId}
              onChange={(e) => setDraft({ ...draft, tenantId: e.target.value })}
              className="mt-1 w-full min-h-[42px] rounded-lg border border-slate-200 px-3 py-2 font-mono-tabular text-xs text-slate-900 focus:border-slate-400 focus:outline-none"
            />
          </div>

          <div>
            <label htmlFor="org-client" className="block text-xs font-semibold text-slate-700">
              App Registration Client ID (MSAL PKCE)
            </label>
            <input
              id="org-client"
              type="text"
              value={draft.clientId}
              onChange={(e) => setDraft({ ...draft, clientId: e.target.value })}
              className="mt-1 w-full min-h-[42px] rounded-lg border border-slate-200 px-3 py-2 font-mono-tabular text-xs text-slate-900 focus:border-slate-400 focus:outline-none"
            />
          </div>

          <div className="flex flex-wrap items-center gap-3 pt-2 sm:col-span-2">
            <button
              type="submit"
              style={{ backgroundColor: 'var(--brand-color)' }}
              className="inline-flex min-h-[42px] items-center gap-2 rounded-xl px-4 py-2 text-sm font-semibold text-white hover:opacity-90 cursor-pointer"
            >
              <Save className="h-4 w-4" />
              Save Configuration
            </button>
            <button
              type="button"
              disabled={isTesting}
              onClick={handleTest}
              className="inline-flex min-h-[42px] items-center gap-2 rounded-xl border border-slate-300 bg-white px-4 py-2 text-sm font-medium text-slate-800 hover:bg-slate-50 disabled:opacity-40 cursor-pointer"
            >
              <Wifi className="h-4 w-4" />
              {isTesting ? 'Testing...' : 'Test Connection'}
            </button>
            {savedNotice && (
              <span className="inline-flex items-center gap-1.5 text-xs font-medium text-emerald-700">
                <CheckCircle2 className="h-4 w-4" />
                Saved to IndexedDB
              </span>
            )}
          </div>
        </form>

        {testResult && (
          <div
            className={`mt-4 rounded-xl border px-4 py-3 text-xs font-medium ${
              testResult.ok
                ? 'border-emerald-200 bg-emerald-50 text-emerald-900'
                : 'border-red-200 bg-red-50 text-red-900'
            }`}
          >
            {testResult.message}
          </div>
        )}
      </section>

      {/* Section 2: User Directory & 3-Tier RBAC */}
      <section className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6">
        <div className="flex flex-col gap-3 border-b border-slate-100 pb-4 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <h3 className="text-base font-semibold text-slate-900">
              Dealt_With_It_Users Directory &amp; RBAC
            </h3>
            <p className="text-xs text-slate-500">
              {userSyncStatus}. Users removed from Microsoft 365 are retained and set to Active = No.
            </p>
          </div>
          <button
            type="button"
            onClick={onSyncDirectory}
            className="inline-flex min-h-[40px] items-center gap-2 rounded-lg border border-slate-200 bg-white px-3.5 py-2 text-xs font-medium text-slate-700 hover:bg-slate-50 cursor-pointer whitespace-nowrap shrink-0"
          >
            <RefreshCw className="h-3.5 w-3.5" />
            Sync MS 365 Directory
          </button>
        </div>

        <div className="mt-4 overflow-x-auto">
          <table className="w-full min-w-[720px] text-left text-sm">
            <thead>
              <tr className="border-b border-slate-200 text-xs font-semibold text-slate-500">
                <th className="py-2.5 pr-4">User</th>
                <th className="py-2.5 pr-4">Assigned Team</th>
                <th className="py-2.5 pr-4">Access Level</th>
                <th className="py-2.5 pr-4">Role</th>
                <th className="py-2.5 pr-4">Active</th>
                <th className="py-2.5 text-right">MS 365 Directory</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {allUsers.map((user) => (
                <tr key={user.userId} className="hover:bg-slate-50/70">
                  <td className="py-3 pr-4">
                    <div className="font-medium text-slate-900">{user.userName}</div>
                    <div className="font-mono-tabular text-xs text-slate-500">{user.userId}</div>
                  </td>
                  <td className="py-3 pr-4">
                    <input
                      type="text"
                      aria-label={`Assigned team for ${user.userName}`}
                      value={user.assignedTeam}
                      onChange={(e) => onUpdateUser({ ...user, assignedTeam: e.target.value })}
                      className="w-48 rounded-lg border border-slate-200 bg-white px-2.5 py-1.5 text-xs text-slate-800 focus:border-slate-400 focus:outline-none"
                    />
                  </td>
                  <td className="py-3 pr-4">
                    <select
                      aria-label={`Access level for ${user.userName}`}
                      value={user.accessLevel}
                      onChange={(e) =>
                        onUpdateUser({ ...user, accessLevel: e.target.value as AccessLevel })
                      }
                      className="rounded-lg border border-slate-200 bg-white px-2.5 py-1.5 text-xs font-medium text-slate-800"
                    >
                      <option value="Reporter">Reporter</option>
                      <option value="School">School</option>
                      <option value="College">College</option>
                    </select>
                  </td>
                  <td className="py-3 pr-4">
                    <select
                      aria-label={`App role for ${user.userName}`}
                      value={user.appRole}
                      onChange={(e) =>
                        onUpdateUser({ ...user, appRole: e.target.value as AppUserRole })
                      }
                      className="rounded-lg border border-slate-200 bg-white px-2.5 py-1.5 text-xs font-medium text-slate-800"
                    >
                      <option value="Reporter">Reporter</option>
                      <option value="Admin">Admin</option>
                    </select>
                  </td>
                  <td className="py-3 pr-4">
                    <select
                      aria-label={`Active status for ${user.userName}`}
                      disabled={user.deletedFromMsInstance}
                      value={user.isActive ? 'Yes' : 'No'}
                      onChange={(e) =>
                        onUpdateUser({ ...user, isActive: e.target.value === 'Yes' })
                      }
                      className="rounded-lg border border-slate-200 bg-white px-2.5 py-1.5 text-xs font-medium text-slate-800 disabled:bg-slate-100 disabled:text-slate-500"
                    >
                      <option value="Yes">Yes</option>
                      <option value="No">No</option>
                    </select>
                  </td>
                  <td className="py-3 text-right">
                    <button
                      type="button"
                      onClick={() => onToggleMsInstanceDeleted(user, !user.deletedFromMsInstance)}
                      className={`inline-flex min-h-[34px] items-center gap-1.5 rounded-lg border px-2.5 py-1 text-xs font-medium cursor-pointer whitespace-nowrap ${
                        user.deletedFromMsInstance
                          ? 'border-emerald-200 bg-emerald-50 text-emerald-800 hover:bg-emerald-100'
                          : 'border-slate-200 bg-white text-slate-700 hover:bg-slate-50'
                      }`}
                    >
                      {user.deletedFromMsInstance ? (
                        <>
                          <UserCheck className="h-3.5 w-3.5" />
                          Restore in MS 365
                        </>
                      ) : (
                        <>
                          <UserX className="h-3.5 w-3.5" />
                          Remove from MS 365
                        </>
                      )}
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>

      {/* Section 3: Microsoft Lists CSV Templates Export */}
      <section className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6">
        <h3 className="text-base font-semibold text-slate-900">
          Microsoft Lists Schema Exports
        </h3>
        <p className="mt-1 text-xs text-slate-500">
          Export live IndexedDB records in the exact 13-column and companion list CSV schemas for SharePoint import.
        </p>

        <div className="mt-4 flex flex-wrap gap-3">
          <button
            type="button"
            onClick={() => exportIncidentsCsv(allIncidents)}
            className="inline-flex min-h-[42px] items-center gap-2 rounded-xl border border-slate-200 bg-white px-4 py-2 text-xs font-medium text-slate-800 hover:bg-slate-50 cursor-pointer"
          >
            <Download className="h-4 w-4" />
            Dealt_With_It_Log.csv ({allIncidents.length})
          </button>
          <button
            type="button"
            onClick={() => exportUsersCsv(allUsers)}
            className="inline-flex min-h-[42px] items-center gap-2 rounded-xl border border-slate-200 bg-white px-4 py-2 text-xs font-medium text-slate-800 hover:bg-slate-50 cursor-pointer"
          >
            <Download className="h-4 w-4" />
            Dealt_With_It_Users.csv ({allUsers.length})
          </button>
          <button
            type="button"
            onClick={() => exportOrgConfigCsv(allOrgs)}
            className="inline-flex min-h-[42px] items-center gap-2 rounded-xl border border-slate-200 bg-white px-4 py-2 text-xs font-medium text-slate-800 hover:bg-slate-50 cursor-pointer"
          >
            <Download className="h-4 w-4" />
            Dealt_With_It_OrgConfig.csv ({allOrgs.length})
          </button>
        </div>
      </section>
    </div>
  );
};
