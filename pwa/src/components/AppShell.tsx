import React from 'react';
import {
  ClipboardList,
  MessageSquareText,
  Mic,
  RefreshCw,
  Settings,
  ShieldCheck,
  Wifi,
  WifiOff,
} from 'lucide-react';
import type { AppTab, OrgConfig, SyncMonitorState, UserPermission } from '../types';
import { hasAdminAccess } from '../types';
import { PWAInstallButton } from './PWAInstallButton';

interface AppShellProps {
  activeOrg: OrgConfig;
  currentUser: UserPermission;
  allUsers: UserPermission[];
  currentTab: AppTab;
  isOnline: boolean;
  pendingCount: number;
  isSyncing: boolean;
  syncMonitor: SyncMonitorState;
  onSelectTab: (tab: AppTab) => void;
  onSwitchUser: (user: UserPermission) => void;
  onTriggerSync: () => void;
  children: React.ReactNode;
}

interface NavItem {
  id: AppTab;
  label: string;
  shortLabel: string;
  icon: React.ComponentType<{ className?: string }>;
}

export const AppShell: React.FC<AppShellProps> = ({
  activeOrg,
  currentUser,
  allUsers,
  currentTab,
  isOnline,
  pendingCount,
  isSyncing,
  syncMonitor,
  onSelectTab,
  onSwitchUser,
  onTriggerSync,
  children,
}) => {
  const isAdmin = hasAdminAccess(currentUser);

  const navItems: NavItem[] = [
    { id: 'LOG_INCIDENT', label: 'Log Incident', shortLabel: 'Log', icon: Mic },
    { id: 'REPORTS_HUB', label: 'Reports Hub', shortLabel: 'Reports', icon: ClipboardList },
    { id: 'TEAMS_FEED', label: 'Teams Feed', shortLabel: 'Feed', icon: MessageSquareText },
    ...(isAdmin
      ? [{ id: 'ADMIN_SETTINGS' as AppTab, label: 'Admin Settings', shortLabel: 'Admin', icon: Settings }]
      : []),
  ];

  const activeNavTitle = navItems.find((item) => item.id === currentTab)?.label ?? 'Dealt with it';

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900 md:flex">
      {/* Desktop Sidebar */}
      <aside className="hidden md:flex md:w-64 md:shrink-0 md:flex-col md:border-r md:border-slate-200 md:bg-white">
        <div className="flex h-16 items-center gap-3 border-b border-slate-200 px-5">
          <div
            style={{ backgroundColor: 'var(--brand-color)' }}
            className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg text-white"
          >
            <ShieldCheck className="h-5 w-5" />
          </div>
          <div className="min-w-0">
            <div className="truncate text-sm font-bold tracking-tight text-slate-900">
              Dealt with it
            </div>
            <div className="truncate text-xs text-slate-500">{activeOrg.orgName}</div>
          </div>
        </div>

        <nav aria-label="Primary navigation" className="flex-1 space-y-1 px-3 py-4">
          {navItems.map((item) => {
            const Icon = item.icon;
            const active = currentTab === item.id;
            return (
              <button
                key={item.id}
                type="button"
                onClick={() => onSelectTab(item.id)}
                style={active ? { backgroundColor: 'var(--brand-soft)', color: 'var(--brand-color)' } : undefined}
                className={`flex w-full min-h-[44px] items-center justify-between rounded-lg px-3 py-2.5 text-sm font-medium transition-colors whitespace-nowrap cursor-pointer ${
                  active ? 'font-semibold' : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900'
                }`}
              >
                <span className="flex items-center gap-3">
                  <Icon className="h-4 w-4 shrink-0" />
                  <span>{item.label}</span>
                </span>
                {item.id === 'REPORTS_HUB' && pendingCount > 0 && (
                  <span className="font-mono-tabular text-xs font-semibold text-amber-700">
                    {pendingCount}
                  </span>
                )}
              </button>
            );
          })}
        </nav>

        {/* Active User Preview Switcher */}
        <div className="border-t border-slate-200 p-4">
          <label
            htmlFor="desktop-user-switcher"
            className="block text-xs font-medium text-slate-500"
          >
            Signed-in profile
          </label>
          <select
            id="desktop-user-switcher"
            value={currentUser.userId}
            onChange={(e) => {
              const found = allUsers.find((u) => u.userId === e.target.value);
              if (found) onSwitchUser(found);
            }}
            className="mt-1.5 w-full min-h-[40px] rounded-lg border border-slate-200 bg-slate-50 px-2.5 py-1.5 text-xs font-medium text-slate-900 focus:border-slate-400 focus:outline-none"
          >
            {allUsers.map((user) => (
              <option key={user.userId} value={user.userId}>
                {user.userName} ({user.accessLevel} · {user.isActive ? user.appRole : 'Inactive'})
              </option>
            ))}
          </select>
          <div className="mt-2 text-xs text-slate-500">
            {currentUser.accessLevel} scope · {currentUser.isActive ? currentUser.appRole : 'Inactive account'}
          </div>
        </div>
      </aside>

      {/* Main Column */}
      <div className="flex min-w-0 flex-1 flex-col">
        {/* Top Bar (3-zone contract, compact height) */}
        <header className="sticky top-0 z-30 flex h-14 items-center justify-between gap-4 border-b border-slate-200 bg-white/95 px-4 backdrop-blur-md md:h-16 md:px-8">
          <div className="flex min-w-0 items-center gap-2.5">
            <div
              style={{ backgroundColor: 'var(--brand-color)' }}
              className="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg text-white md:hidden"
            >
              <ShieldCheck className="h-4 w-4" />
            </div>
            <h1 className="truncate text-base font-bold tracking-tight text-slate-900 md:text-lg">
              {activeNavTitle}
            </h1>
          </div>

          <div className="hidden lg:flex items-center gap-2 text-xs text-slate-500 truncate">
            {isOnline ? (
              <Wifi className="h-3.5 w-3.5 text-emerald-600 shrink-0" />
            ) : (
              <WifiOff className="h-3.5 w-3.5 text-amber-600 shrink-0" />
            )}
            <span>{isOnline ? 'Online' : 'Offline'}</span>
            <span aria-hidden="true">·</span>
            <span className="truncate">{syncMonitor.targetListName}</span>
            <span aria-hidden="true">·</span>
            <span className="font-mono-tabular">
              {pendingCount > 0 ? `${pendingCount} pending upload` : 'Synced'}
            </span>
          </div>

          <div className="flex items-center gap-2.5 shrink-0">
            <button
              type="button"
              onClick={onTriggerSync}
              disabled={isSyncing || !isOnline}
              className="inline-flex min-h-[40px] items-center gap-2 rounded-lg border border-slate-200 bg-white px-3 py-2 text-xs font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-50 transition-colors whitespace-nowrap shrink-0 cursor-pointer"
            >
              <RefreshCw className={`h-3.5 w-3.5 ${isSyncing ? 'animate-spin' : ''}`} />
              <span>{isSyncing ? 'Syncing' : pendingCount > 0 ? `Sync (${pendingCount})` : 'Sync'}</span>
            </button>
            <PWAInstallButton />
          </div>
        </header>

        {/* Mobile Profile Bar (only shown on small viewports, non-sticky so sticky cap stays <= 15%) */}
        <div className="flex items-center justify-between gap-3 border-b border-slate-200 bg-slate-50 px-4 py-2 md:hidden">
          <div className="min-w-0 text-xs text-slate-600 truncate">
            <span className="font-medium text-slate-900">{activeOrg.orgName}</span>
            <span aria-hidden="true"> · </span>
            <span>{isOnline ? 'Online' : 'Offline'}</span>
          </div>
          <select
            aria-label="Switch signed-in user"
            value={currentUser.userId}
            onChange={(e) => {
              const found = allUsers.find((u) => u.userId === e.target.value);
              if (found) onSwitchUser(found);
            }}
            className="max-w-[180px] rounded-md border border-slate-200 bg-white px-2 py-1 text-xs font-medium text-slate-800"
          >
            {allUsers.map((user) => (
              <option key={user.userId} value={user.userId}>
                {user.userName} ({user.isActive ? user.accessLevel : 'Inactive'})
              </option>
            ))}
          </select>
        </div>

        {/* Inactive User Warning Banner */}
        {!currentUser.isActive && (
          <div className="border-b border-red-200 bg-red-50 px-4 py-3 text-sm text-red-900 md:px-8">
            <strong className="font-semibold">Account inactive:</strong> {currentUser.userName} is marked{' '}
            <span className="font-mono-tabular font-semibold">Active = No</span> in{' '}
            <span className="font-mono-tabular">Dealt_With_It_Users</span>
            {currentUser.deletedFromMsInstance ? ' (removed from Microsoft 365 directory)' : ''}. Submitting and viewing reports are disabled.
          </div>
        )}

        {/* Sync Progress Feedback Bar */}
        {syncMonitor.phase === 'UPLOADING_TO_GRAPH' && (
          <div className="border-b border-indigo-200 bg-indigo-50 px-4 py-2.5 text-xs font-medium text-indigo-900 md:px-8">
            {syncMonitor.statusDetail}
          </div>
        )}

        {/* Main Content Viewport */}
        <main className="mx-auto w-full max-w-6xl flex-1 px-4 py-6 pb-24 md:px-8 md:py-8 md:pb-10">
          {children}
        </main>
      </div>

      {/* Mobile Fixed Bottom Tab Bar */}
      <nav
        aria-label="Mobile navigation"
        className="fixed bottom-0 left-0 right-0 z-40 border-t border-slate-200 bg-white/95 backdrop-blur-md md:hidden"
      >
        <div
          className={`grid h-16 items-center pb-safe ${
            navItems.length === 4 ? 'grid-cols-4' : 'grid-cols-3'
          }`}
        >
          {navItems.map((item) => {
            const Icon = item.icon;
            const active = currentTab === item.id;
            return (
              <button
                key={item.id}
                type="button"
                onClick={() => onSelectTab(item.id)}
                style={active ? { color: 'var(--brand-color)' } : undefined}
                className={`relative flex min-h-[48px] flex-col items-center justify-center gap-1 text-[11px] font-medium transition-colors cursor-pointer ${
                  active ? 'font-semibold' : 'text-slate-500'
                }`}
              >
                <Icon className="h-5 w-5" />
                <span>{item.shortLabel}</span>
                {item.id === 'REPORTS_HUB' && pendingCount > 0 && (
                  <span className="font-mono-tabular absolute right-4 top-1.5 text-[10px] font-bold text-amber-700">
                    {pendingCount}
                  </span>
                )}
              </button>
            );
          })}
        </div>
      </nav>
    </div>
  );
};
