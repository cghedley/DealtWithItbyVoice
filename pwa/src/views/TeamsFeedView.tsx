import React, { useState } from 'react';
import { Check, Code2, Copy } from 'lucide-react';
import type { IncidentRecord, OrgConfig, UserPermission } from '../types';
import { buildMicrosoftListPayload, buildTeamsAdaptiveCard } from '../services/msGraphClient';

interface TeamsFeedViewProps {
  activeOrg: OrgConfig;
  currentUser: UserPermission;
  incidents: IncidentRecord[];
}

export const TeamsFeedView: React.FC<TeamsFeedViewProps> = ({
  activeOrg,
  currentUser,
  incidents,
}) => {
  const [openJsonId, setOpenJsonId] = useState<string | null>(null);
  const [copiedKey, setCopiedKey] = useState<string | null>(null);

  const copyPayload = async (key: string, payload: unknown) => {
    try {
      await navigator.clipboard.writeText(JSON.stringify(payload, null, 2));
      setCopiedKey(key);
      window.setTimeout(() => setCopiedKey(null), 1800);
    } catch {
      // Clipboard blocked in restricted contexts
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-xl font-bold tracking-tight text-slate-900">
          Teams Adaptive Card Feed
        </h2>
        <p className="text-sm text-slate-600">
          Channel: <span className="font-medium text-slate-900">{activeOrg.teamsChannelName}</span>
          <span aria-hidden="true"> · </span>
          <span>Target list: {activeOrg.msListName}</span>
        </p>
      </div>

      {!currentUser.isActive || incidents.length === 0 ? (
        <div className="rounded-2xl border border-slate-200 bg-white px-6 py-12 text-center">
          <h3 className="text-base font-semibold text-slate-900">No Teams cards to display</h3>
          <p className="mt-1 text-sm text-slate-500">
            {currentUser.isActive
              ? 'Logged hazards appear here formatted as Microsoft Teams Adaptive Cards v1.4.'
              : 'Active = Yes is required to view channel activity.'}
          </p>
        </div>
      ) : (
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
          {incidents.map((incident) => {
            const cardJson = buildTeamsAdaptiveCard(incident, activeOrg);
            const listJson = buildMicrosoftListPayload(incident, activeOrg);
            const showJson = openJsonId === incident.id;

            return (
              <article
                key={incident.id}
                className="flex flex-col justify-between rounded-2xl border border-slate-200 bg-white p-5"
              >
                <div className="space-y-4">
                  {/* Adaptive Card Header */}
                  <div className="flex items-start justify-between gap-3 border-b border-slate-100 pb-3">
                    <div>
                      <div
                        style={{ color: 'var(--brand-color)' }}
                        className="text-sm font-bold tracking-tight"
                      >
                        Dealt With It — Remediated Hazard
                      </div>
                      <div className="mt-0.5 text-xs text-slate-500">
                        {activeOrg.orgName} · {incident.teamId}
                      </div>
                    </div>
                    <span className="font-mono-tabular text-xs text-slate-500 shrink-0">
                      {incident.teamsMessageId || 'Pending'}
                    </span>
                  </div>

                  {/* Hazard & Action Taken */}
                  <div className="space-y-2 text-sm">
                    <p className="text-slate-900">
                      <strong className="font-semibold">Hazard:</strong> {incident.what}
                    </p>
                    <p className="text-emerald-800">
                      <strong className="font-semibold">Remediation Taken:</strong>{' '}
                      {incident.actionTaken}
                    </p>
                  </div>

                  {/* FactSet Table */}
                  <dl className="grid grid-cols-2 gap-x-4 gap-y-2 rounded-xl bg-slate-50 p-3.5 text-xs border border-slate-100">
                    <div>
                      <dt className="text-slate-500">Who</dt>
                      <dd className="mt-0.5 font-medium text-slate-900">{incident.who}</dd>
                    </div>
                    <div>
                      <dt className="text-slate-500">Where</dt>
                      <dd className="mt-0.5 font-medium text-slate-900">{incident.whereLocation}</dd>
                    </div>
                    <div>
                      <dt className="text-slate-500">When</dt>
                      <dd className="mt-0.5 font-medium text-slate-900">{incident.whenTime}</dd>
                    </div>
                    <div>
                      <dt className="text-slate-500">Status</dt>
                      <dd className="mt-0.5 font-medium text-slate-900">
                        {incident.remediationStatus}
                      </dd>
                    </div>
                  </dl>

                  {/* +F Callout */}
                  {incident.furtherActionRequired && (
                    <div className="rounded-xl border border-amber-200 bg-amber-50 p-3.5">
                      <div className="text-xs font-semibold text-amber-950">
                        Further Action Required · {incident.furtherActionPriority}
                      </div>
                      <p className="mt-1 text-xs text-amber-900">
                        {incident.furtherActionDescription}
                      </p>
                      <div className="mt-1.5 text-xs text-amber-800">
                        Owner: {incident.furtherActionOwner}
                      </div>
                    </div>
                  )}
                </div>

                {/* Payload Actions */}
                <div className="mt-5 border-t border-slate-100 pt-3">
                  <div className="flex flex-wrap items-center gap-2">
                    <button
                      type="button"
                      onClick={() => setOpenJsonId(showJson ? null : incident.id)}
                      className="inline-flex min-h-[36px] items-center gap-1.5 rounded-lg border border-slate-200 px-2.5 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50 cursor-pointer"
                    >
                      <Code2 className="h-3.5 w-3.5" />
                      {showJson ? 'Hide JSON' : 'Inspect JSON'}
                    </button>

                    <button
                      type="button"
                      onClick={() => copyPayload(`card-${incident.id}`, cardJson)}
                      className="inline-flex min-h-[36px] items-center gap-1.5 rounded-lg border border-slate-200 px-2.5 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50 cursor-pointer"
                    >
                      {copiedKey === `card-${incident.id}` ? (
                        <Check className="h-3.5 w-3.5 text-emerald-600" />
                      ) : (
                        <Copy className="h-3.5 w-3.5" />
                      )}
                      {copiedKey === `card-${incident.id}` ? 'Copied Card' : 'Copy Card JSON'}
                    </button>

                    <button
                      type="button"
                      onClick={() => copyPayload(`list-${incident.id}`, listJson)}
                      className="inline-flex min-h-[36px] items-center gap-1.5 rounded-lg border border-slate-200 px-2.5 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50 cursor-pointer"
                    >
                      {copiedKey === `list-${incident.id}` ? (
                        <Check className="h-3.5 w-3.5 text-emerald-600" />
                      ) : (
                        <Copy className="h-3.5 w-3.5" />
                      )}
                      {copiedKey === `list-${incident.id}` ? 'Copied List' : 'Copy MS List JSON'}
                    </button>
                  </div>

                  {showJson && (
                    <pre className="mt-3 max-h-64 overflow-auto rounded-xl bg-slate-900 p-3 font-mono-tabular text-[11px] leading-relaxed text-slate-100">
                      {JSON.stringify(cardJson, null, 2)}
                    </pre>
                  )}
                </div>
              </article>
            );
          })}
        </div>
      )}
    </div>
  );
};
