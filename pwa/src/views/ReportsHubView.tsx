import React, { useState } from 'react';
import {
  ChevronDown,
  ChevronUp,
  Download,
  Plus,
  Search,
  Trash2,
} from 'lucide-react';
import type { IncidentRecord, ReportScope, UserPermission } from '../types';
import { hasAdminAccess } from '../types';
import { exportIncidentsCsv } from '../services/csvExport';

interface ReportsHubViewProps {
  currentUser: UserPermission;
  incidents: IncidentRecord[];
  allVisibleBeforeFilter: IncidentRecord[];
  selectedScope: ReportScope;
  statusFilter: string;
  searchQuery: string;
  onSelectScope: (scope: ReportScope) => void;
  onSelectStatusFilter: (filter: string) => void;
  onSearchChange: (q: string) => void;
  onDeleteIncident: (id: string) => void;
  onStageOfflineDemo: () => void;
  onNavigateToLog: () => void;
}

export const ReportsHubView: React.FC<ReportsHubViewProps> = ({
  currentUser,
  incidents,
  allVisibleBeforeFilter,
  selectedScope,
  statusFilter,
  searchQuery,
  onSelectScope,
  onSelectStatusFilter,
  onSearchChange,
  onDeleteIncident,
  onStageOfflineDemo,
  onNavigateToLog,
}) => {
  const [expandedId, setExpandedId] = useState<string | null>(null);
  const isAdmin = hasAdminAccess(currentUser);

  const allowedScopes: { id: ReportScope; label: string }[] = [
    { id: 'MY_REPORTS', label: 'Reporter' },
    ...(currentUser.accessLevel === 'School' || currentUser.accessLevel === 'College'
      ? [{ id: 'TEAM_REPORTS' as ReportScope, label: 'School' }]
      : []),
    ...(currentUser.accessLevel === 'College'
      ? [{ id: 'ALL_REPORTS' as ReportScope, label: 'College' }]
      : []),
  ];

  const totalCount = allVisibleBeforeFilter.length;
  const closedCount = allVisibleBeforeFilter.filter(
    (i) => i.remediationStatus === 'Fully Remediated' && !i.furtherActionRequired
  ).length;
  const actionPendingCount = allVisibleBeforeFilter.filter((i) => i.furtherActionRequired).length;
  const offlineCount = allVisibleBeforeFilter.filter((i) => i.syncStatus === 'PENDING').length;

  const formatTime = (ts: number) =>
    new Date(ts).toLocaleString('en-GB', {
      day: '2-digit',
      month: 'short',
      hour: '2-digit',
      minute: '2-digit',
    });

  return (
    <div className="space-y-6">
      {/* Header Row */}
      <div className="flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <h2 className="text-xl font-bold tracking-tight text-slate-900">Reports Hub</h2>
          <p className="text-sm text-slate-600">
            Access level: <span className="font-medium text-slate-900">{currentUser.accessLevel}</span>
            <span aria-hidden="true"> · </span>
            <span>{currentUser.assignedTeam}</span>
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2.5">
          {currentUser.isActive && (
            <button
              type="button"
              onClick={onStageOfflineDemo}
              className="inline-flex min-h-[40px] items-center gap-2 rounded-lg border border-slate-200 bg-white px-3 py-2 text-xs font-medium text-slate-700 hover:bg-slate-50 transition-colors cursor-pointer whitespace-nowrap"
            >
              <Plus className="h-3.5 w-3.5" />
              Stage Offline Test
            </button>
          )}
          <button
            type="button"
            disabled={incidents.length === 0}
            onClick={() => exportIncidentsCsv(incidents)}
            className="inline-flex min-h-[40px] items-center gap-2 rounded-lg border border-slate-200 bg-white px-3 py-2 text-xs font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-40 transition-colors cursor-pointer whitespace-nowrap"
          >
            <Download className="h-3.5 w-3.5" />
            Export CSV
          </button>
        </div>
      </div>

      {/* Summary Strip */}
      <div className="grid grid-cols-2 divide-y divide-slate-200 rounded-2xl border border-slate-200 bg-white sm:grid-cols-4 sm:divide-x sm:divide-y-0">
        <div className="p-4">
          <div className="text-xs font-medium text-slate-500">Visible Reports</div>
          <div className="mt-1 font-mono-tabular text-2xl font-bold text-slate-900">
            {totalCount}
          </div>
        </div>
        <div className="p-4">
          <div className="text-xs font-medium text-slate-500">Fully Remediated</div>
          <div className="mt-1 font-mono-tabular text-2xl font-bold text-emerald-700">
            {closedCount}
          </div>
        </div>
        <div className="p-4">
          <div className="text-xs font-medium text-slate-500">Further Action (+F)</div>
          <div className="mt-1 font-mono-tabular text-2xl font-bold text-amber-700">
            {actionPendingCount}
          </div>
        </div>
        <div className="p-4">
          <div className="text-xs font-medium text-slate-500">Queued Offline</div>
          <div className="mt-1 font-mono-tabular text-2xl font-bold text-slate-900">
            {offlineCount}
          </div>
        </div>
      </div>

      {/* RBAC Scope, Status Filter, and Search */}
      <div className="flex flex-col gap-3 lg:flex-row lg:items-center lg:justify-between">
        <div className="flex flex-wrap items-center gap-3">
          {/* 3-Tier Scope Switcher */}
          <div className="inline-flex items-center gap-1 rounded-xl border border-slate-200 bg-slate-100 p-1">
            {allowedScopes.map((scope) => {
              const active = selectedScope === scope.id;
              return (
                <button
                  key={scope.id}
                  type="button"
                  onClick={() => onSelectScope(scope.id)}
                  className={`min-h-[36px] rounded-lg px-3 py-1.5 text-xs font-medium transition-colors whitespace-nowrap cursor-pointer ${
                    active
                      ? 'bg-white text-slate-900 shadow-xs font-semibold'
                      : 'text-slate-600 hover:text-slate-900'
                  }`}
                >
                  {scope.label}
                </button>
              );
            })}
          </div>

          {/* Filter Tabs */}
          <div className="inline-flex flex-wrap items-center gap-1 rounded-xl border border-slate-200 bg-slate-100 p-1">
            {[
              { id: 'ALL', label: 'All' },
              { id: 'CLOSED', label: 'Closed' },
              { id: 'ACTION_PENDING', label: 'Action Pending' },
              { id: 'OFFLINE', label: 'Offline Queue' },
            ].map((tab) => {
              const active = statusFilter === tab.id;
              return (
                <button
                  key={tab.id}
                  type="button"
                  onClick={() => onSelectStatusFilter(tab.id)}
                  className={`min-h-[36px] rounded-lg px-3 py-1.5 text-xs font-medium transition-colors whitespace-nowrap cursor-pointer ${
                    active
                      ? 'bg-white text-slate-900 shadow-xs font-semibold'
                      : 'text-slate-600 hover:text-slate-900'
                  }`}
                >
                  {tab.label}
                </button>
              );
            })}
          </div>
        </div>

        {/* Search Input */}
        <div className="relative w-full lg:max-w-xs">
          <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
          <input
            type="search"
            value={searchQuery}
            onChange={(e) => onSearchChange(e.target.value)}
            placeholder="Search hazard, location, or reporter..."
            className="w-full min-h-[42px] rounded-xl border border-slate-200 bg-white pl-9 pr-3 py-2 text-sm text-slate-900 placeholder:text-slate-400 focus:border-slate-400 focus:outline-none"
          />
        </div>
      </div>

      {/* Report List */}
      {incidents.length === 0 ? (
        <div className="rounded-2xl border border-slate-200 bg-white px-6 py-12 text-center">
          <h3 className="text-base font-semibold text-slate-900">
            {currentUser.isActive ? 'No matching reports' : 'Reports unavailable'}
          </h3>
          <p className="mt-1 text-sm text-slate-500">
            {currentUser.isActive
              ? 'Adjust your filters or log a new proactively remediated hazard.'
              : 'Your account is marked Active = No in Dealt_With_It_Users.'}
          </p>
          {currentUser.isActive && (
            <button
              type="button"
              onClick={onNavigateToLog}
              style={{ backgroundColor: 'var(--brand-color)' }}
              className="mt-4 inline-flex min-h-[44px] items-center justify-center rounded-xl px-4 py-2 text-sm font-semibold text-white hover:opacity-90 cursor-pointer"
            >
              Log First Entry
            </button>
          )}
        </div>
      ) : (
        <div className="divide-y divide-slate-200 overflow-hidden rounded-2xl border border-slate-200 bg-white">
          {incidents.map((item) => {
            const expanded = expandedId === item.id;
            const canDelete = isAdmin || item.reporterId === currentUser.userId;
            return (
              <article key={item.id} className="p-5">
                <div className="flex items-start justify-between gap-4">
                  <div className="min-w-0 flex-1">
                    <div className="flex flex-wrap items-center gap-x-2 gap-y-0.5 text-xs text-slate-500">
                      <span className="font-mono-tabular text-slate-700 font-medium">
                        {item.msListItemId || 'LOCAL-QUEUE'}
                      </span>
                      <span aria-hidden="true">·</span>
                      <span>{item.whereLocation}</span>
                      <span aria-hidden="true">·</span>
                      <span className="font-mono-tabular">{formatTime(item.createdAt)}</span>
                      <span aria-hidden="true">·</span>
                      <span
                        className={
                          item.syncStatus === 'SYNCED'
                            ? 'font-medium text-emerald-700'
                            : item.syncStatus === 'FAILED'
                              ? 'font-medium text-red-700'
                              : 'font-medium text-amber-700'
                        }
                      >
                        {item.syncStatus === 'SYNCED'
                          ? 'Synced'
                          : item.syncStatus === 'PENDING'
                            ? 'Queued Offline'
                            : item.syncStatus}
                      </span>
                    </div>

                    <h3 className="mt-1.5 text-base font-semibold text-slate-900">
                      {item.what}
                    </h3>

                    <p className="mt-1 text-sm text-slate-700">
                      <span className="font-medium text-emerald-800">Action taken:</span>{' '}
                      {item.actionTaken}
                    </p>

                    <div className="mt-2 flex flex-wrap items-center gap-x-2 gap-y-1 text-xs text-slate-500">
                      <span>Who: {item.who}</span>
                      <span aria-hidden="true">·</span>
                      <span>{item.remediationStatus}</span>
                      <span aria-hidden="true">·</span>
                      <span>Risk: {item.riskLevel}</span>
                      {item.furtherActionRequired && (
                        <>
                          <span aria-hidden="true">·</span>
                          <span className="font-semibold text-amber-800">
                            Further Action ({item.furtherActionPriority})
                          </span>
                        </>
                      )}
                    </div>
                  </div>

                  <button
                    type="button"
                    onClick={() => setExpandedId(expanded ? null : item.id)}
                    aria-expanded={expanded}
                    className="inline-flex min-h-[40px] min-w-[40px] items-center justify-center rounded-lg border border-slate-200 text-slate-600 hover:bg-slate-50 hover:text-slate-900 cursor-pointer shrink-0"
                    aria-label={expanded ? 'Collapse details' : 'Expand details'}
                  >
                    {expanded ? <ChevronUp className="h-4 w-4" /> : <ChevronDown className="h-4 w-4" />}
                  </button>
                </div>

                {expanded && (
                  <div className="mt-4 space-y-4 border-t border-slate-100 pt-4 text-sm">
                    <dl className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-4">
                      <div>
                        <dt className="text-xs font-medium text-slate-500">Reporter</dt>
                        <dd className="mt-0.5 text-slate-900">{item.reporterName}</dd>
                      </div>
                      <div>
                        <dt className="text-xs font-medium text-slate-500">Team / School</dt>
                        <dd className="mt-0.5 text-slate-900">{item.teamId}</dd>
                      </div>
                      <div>
                        <dt className="text-xs font-medium text-slate-500">When</dt>
                        <dd className="mt-0.5 text-slate-900">{item.whenTime}</dd>
                      </div>
                      <div>
                        <dt className="text-xs font-medium text-slate-500">Teams Message ID</dt>
                        <dd className="mt-0.5 font-mono-tabular text-slate-700">
                          {item.teamsMessageId || 'Awaiting sync'}
                        </dd>
                      </div>
                    </dl>

                    {item.furtherActionRequired && (
                      <div className="rounded-xl border border-amber-200 bg-amber-50 p-3.5 text-amber-950">
                        <div className="text-xs font-semibold">
                          Further Action Required · Owner: {item.furtherActionOwner} · Priority:{' '}
                          {item.furtherActionPriority}
                        </div>
                        <p className="mt-1 text-sm">{item.furtherActionDescription}</p>
                      </div>
                    )}

                    {item.rawVoiceTranscript && (
                      <div>
                        <div className="text-xs font-medium text-slate-500">Full Voice Transcript</div>
                        <p className="mt-1 text-sm text-slate-700 italic">
                          &ldquo;{item.rawVoiceTranscript}&rdquo;
                        </p>
                      </div>
                    )}

                    {item.photoDataUrls.length > 0 && (
                      <div>
                        <div className="text-xs font-medium text-slate-500">Attached Photos</div>
                        <div className="mt-2 grid grid-cols-3 gap-2 sm:grid-cols-5">
                          {item.photoDataUrls.map((src, idx) => (
                            <img
                              key={idx}
                              src={src}
                              alt={`Incident evidence ${idx + 1}`}
                              className="aspect-square w-full rounded-lg border border-slate-200 object-cover"
                            />
                          ))}
                        </div>
                      </div>
                    )}

                    {canDelete && (
                      <div className="flex justify-end pt-1">
                        <button
                          type="button"
                          onClick={() => onDeleteIncident(item.id)}
                          className="inline-flex min-h-[36px] items-center gap-1.5 rounded-lg border border-red-200 px-3 py-1.5 text-xs font-medium text-red-700 hover:bg-red-50 cursor-pointer"
                        >
                          <Trash2 className="h-3.5 w-3.5" />
                          Delete Report
                        </button>
                      </div>
                    )}
                  </div>
                )}
              </article>
            );
          })}
        </div>
      )}
    </div>
  );
};
