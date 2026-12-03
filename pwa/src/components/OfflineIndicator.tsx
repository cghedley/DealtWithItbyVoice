import React from 'react';
import { WifiOff } from 'lucide-react';

interface OfflineIndicatorProps {
  isOnline: boolean;
  pendingCount: number;
}

export const OfflineIndicator: React.FC<OfflineIndicatorProps> = ({ isOnline, pendingCount }) => {
  if (isOnline) return null;

  return (
    <div
      role="status"
      className="fixed bottom-20 left-4 right-4 z-40 mx-auto flex max-w-md items-center justify-between gap-3 rounded-xl border border-amber-300 bg-amber-50 px-4 py-2.5 text-xs font-medium text-amber-950 shadow-sm md:bottom-4 md:left-auto md:right-6"
    >
      <div className="flex items-center gap-2.5">
        <WifiOff className="h-4 w-4 shrink-0 text-amber-700" />
        <span>Offline Mode — Reports are cached safely in IndexedDB.</span>
      </div>
      {pendingCount > 0 && (
        <span className="font-mono-tabular font-semibold text-amber-900 shrink-0">
          {pendingCount} queued
        </span>
      )}
    </div>
  );
};
