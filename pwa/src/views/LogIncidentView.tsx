import React, { useRef } from 'react';
import {
  Camera,
  CheckCircle2,
  CloudOff,
  Mic,
  Send,
  Sparkles,
  Square,
  Trash2,
} from 'lucide-react';
import { useVoiceCapture } from '../hooks/useVoiceCapture';
import type {
  FurtherActionPriority,
  IncidentFormState,
  RemediationStatus,
  RiskLevel,
  UserPermission,
} from '../types';

interface LogIncidentViewProps {
  currentUser: UserPermission;
  formState: IncidentFormState;
  isOnline: boolean;
  onUpdateForm: (patch: Partial<IncidentFormState>) => void;
  onRunAnalysis: () => void;
  onSubmit: (forceOffline: boolean) => void;
}

const SAMPLE_TRANSCRIPTS = [
  {
    label: 'Reception water spill (+F)',
    text: "Hi, this is Sarah Jenkins from the science department. I'm reporting a slip hazard in the main reception area, near the lift. A student spilled a large bottle of water about ten minutes ago. I've placed a wet floor sign and cordoned off the area.",
  },
  {
    label: 'Blocked fire exits (Resolved)',
    text: 'Last week on Wednesday the 2nd of September, myself and Sue Baker did a walk-around, we had two dealt with it. Two fire exits in the food court and in Cafe Repro had sort of slightly blocked, so we unblocked them.',
  },
  {
    label: 'Workshop cable hazard (+F)',
    text: 'Marcus here in the Main Workshop Machine Bay 3 this morning. Spotted a damaged conduit cable near the walkway. I isolated the local breaker and flagged it with a warning tag, needs permanent electrical repair.',
  },
];

export const LogIncidentView: React.FC<LogIncidentViewProps> = ({
  currentUser,
  formState,
  isOnline,
  onUpdateForm,
  onRunAnalysis,
  onSubmit,
}) => {
  const fileInputRef = useRef<HTMLInputElement | null>(null);
  const disabled = !currentUser.isActive;

  const { isRecording, elapsedSeconds, amplitudes, voiceError, start, stop } = useVoiceCapture(
    (text) => onUpdateForm({ voiceTranscript: text })
  );

  const formatTimer = (secs: number) => {
    const mins = Math.floor(secs / 60);
    const rem = secs % 60;
    return `${String(mins).padStart(2, '0')}:${String(rem).padStart(2, '0')}`;
  };

  const handlePhotoUpload = (e: React.ChangeEvent<HTMLInputElement>) => {
    const files = e.target.files;
    if (!files || files.length === 0) return;

    Array.from(files).forEach((file) => {
      const reader = new FileReader();
      reader.onload = () => {
        if (typeof reader.result === 'string') {
          onUpdateForm({ photos: [...formState.photos, reader.result] });
        }
      };
      reader.readAsDataURL(file);
    });
    e.target.value = '';
  };

  const removePhoto = (index: number) => {
    onUpdateForm({ photos: formState.photos.filter((_, i) => i !== index) });
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-1">
        <h2 className="text-xl font-bold tracking-tight text-slate-900">
          Capture a remediated hazard
        </h2>
        <p className="text-sm text-slate-600">
          Dictate what you dealt with, attach site photos, and extract the structured 4W-A+F record.
        </p>
      </div>

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-12 items-start">
        {/* Left Column: Voice & Photo Capture */}
        <section className="space-y-5 rounded-2xl border border-slate-200 bg-white p-5 lg:col-span-5">
          <div className="flex items-center justify-between gap-2">
            <div>
              <h3 className="text-sm font-semibold text-slate-900">Voice Dictation</h3>
              <p className="text-xs text-slate-500">Speak naturally in English (en-GB)</p>
            </div>
            {isRecording && (
              <span className="font-mono-tabular text-xs font-semibold text-red-600">
                REC {formatTimer(elapsedSeconds)}
              </span>
            )}
          </div>

          {/* Primary Voice Control */}
          <div className="flex flex-col items-center rounded-xl border border-slate-200 bg-slate-50 px-4 py-6">
            <button
              type="button"
              disabled={disabled}
              onClick={() => (isRecording ? stop() : start(formState.voiceTranscript))}
              style={!isRecording ? { backgroundColor: 'var(--brand-color)' } : undefined}
              className={`flex h-16 w-16 items-center justify-center rounded-full text-white shadow-sm transition-transform active:scale-95 disabled:opacity-40 cursor-pointer ${
                isRecording ? 'bg-red-600 hover:bg-red-700' : 'hover:opacity-90'
              }`}
              aria-label={isRecording ? 'Stop voice recording' : 'Start voice recording'}
            >
              {isRecording ? <Square className="h-6 w-6 fill-current" /> : <Mic className="h-7 w-7" />}
            </button>
            <span className="mt-3 text-sm font-medium text-slate-800">
              {isRecording ? 'Tap to finish dictation' : 'Tap to dictate what you dealt with'}
            </span>

            {/* Live Waveform Bars */}
            <div
              aria-hidden="true"
              className="mt-4 flex h-10 w-full max-w-xs items-center justify-center gap-1"
            >
              {amplitudes.map((amp, idx) => (
                <div
                  key={idx}
                  style={{
                    height: `${Math.round(amp * 36)}px`,
                    backgroundColor: isRecording ? 'var(--brand-color)' : '#CBD5E1',
                  }}
                  className="w-1.5 rounded-full transition-all duration-100"
                />
              ))}
            </div>
          </div>

          {voiceError && (
            <p className="text-xs text-amber-800 bg-amber-50 border border-amber-200 rounded-lg px-3 py-2">
              {voiceError}
            </p>
          )}

          {/* Transcript Textarea */}
          <div>
            <div className="flex items-center justify-between">
              <label htmlFor="voice-transcript" className="text-xs font-semibold text-slate-700">
                Full Transcript
              </label>
              {formState.voiceTranscript && (
                <button
                  type="button"
                  onClick={() => onUpdateForm({ voiceTranscript: '' })}
                  className="text-xs font-medium text-slate-500 hover:text-slate-800 cursor-pointer"
                >
                  Clear
                </button>
              )}
            </div>
            <textarea
              id="voice-transcript"
              rows={4}
              disabled={disabled}
              value={formState.voiceTranscript}
              onChange={(e) => onUpdateForm({ voiceTranscript: e.target.value })}
              placeholder="Example: Spotted a trailing extension lead in Block B corridor, unplugged and taped it safely along the skirting board..."
              className="mt-1.5 w-full rounded-xl border border-slate-200 bg-white px-3 py-2.5 text-sm text-slate-900 placeholder:text-slate-400 focus:border-slate-400 focus:outline-none disabled:bg-slate-100"
            />
          </div>

          {/* Quick Sample Transcripts */}
          <div>
            <div className="text-xs font-medium text-slate-500">Load sample voice transcript</div>
            <div className="mt-2 flex flex-wrap gap-2">
              {SAMPLE_TRANSCRIPTS.map((sample) => (
                <button
                  key={sample.label}
                  type="button"
                  disabled={disabled}
                  onClick={() => onUpdateForm({ voiceTranscript: sample.text })}
                  className="min-h-[36px] rounded-lg border border-slate-200 bg-slate-50 px-2.5 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-100 disabled:opacity-40 transition-colors cursor-pointer"
                >
                  {sample.label}
                </button>
              ))}
            </div>
          </div>

          {/* Site Photo Evidence */}
          <div className="border-t border-slate-200 pt-4">
            <div className="flex items-center justify-between gap-2">
              <div>
                <h4 className="text-xs font-semibold text-slate-800">Site Photos</h4>
                <p className="text-xs text-slate-500">
                  Stored locally offline until uploaded ({formState.photos.length} attached)
                </p>
              </div>
              <input
                ref={fileInputRef}
                type="file"
                accept="image/*"
                capture="environment"
                multiple
                onChange={handlePhotoUpload}
                className="hidden"
              />
              <button
                type="button"
                disabled={disabled}
                onClick={() => fileInputRef.current?.click()}
                className="inline-flex min-h-[40px] items-center gap-2 rounded-lg border border-slate-200 bg-white px-3 py-2 text-xs font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-40 cursor-pointer whitespace-nowrap shrink-0"
              >
                <Camera className="h-4 w-4" />
                Add Photo
              </button>
            </div>

            {formState.photos.length > 0 && (
              <div className="mt-3 grid grid-cols-3 gap-2.5">
                {formState.photos.map((src, idx) => (
                  <div
                    key={idx}
                    className="group relative aspect-square overflow-hidden rounded-lg border border-slate-200 bg-slate-100"
                  >
                    <img
                      src={src}
                      alt={`Site evidence ${idx + 1}`}
                      className="h-full w-full object-cover"
                    />
                    <button
                      type="button"
                      onClick={() => removePhoto(idx)}
                      aria-label={`Remove photo ${idx + 1}`}
                      className="absolute right-1.5 top-1.5 flex h-7 w-7 items-center justify-center rounded-md bg-slate-900/75 text-white hover:bg-red-600 cursor-pointer"
                    >
                      <Trash2 className="h-3.5 w-3.5" />
                    </button>
                  </div>
                ))}
              </div>
            )}
          </div>

          <button
            type="button"
            disabled={disabled || formState.isAnalyzing}
            onClick={onRunAnalysis}
            style={{ backgroundColor: 'var(--brand-color)' }}
            className="flex w-full min-h-[44px] items-center justify-center gap-2 rounded-xl px-4 py-2.5 text-sm font-semibold text-white hover:opacity-90 disabled:opacity-50 transition-opacity cursor-pointer"
          >
            <Sparkles className="h-4 w-4" />
            {formState.isAnalyzing ? 'Analyzing 4W-A+F...' : 'Extract 4W-A+F Fields'}
          </button>
        </section>

        {/* Right Column: Structured 4W-A+F Review Form */}
        <section className="space-y-5 rounded-2xl border border-slate-200 bg-white p-5 lg:col-span-7">
          <div className="flex items-center justify-between gap-3 border-b border-slate-100 pb-3">
            <div>
              <h3 className="text-sm font-semibold text-slate-900">
                4W-A+F Structured Report
              </h3>
              <p className="text-xs text-slate-500">
                Review or edit fields before logging to Microsoft Lists
              </p>
            </div>
            {formState.hasExtracted && (
              <span className="inline-flex items-center gap-1.5 text-xs font-medium text-emerald-700">
                <CheckCircle2 className="h-4 w-4" />
                Extracted
              </span>
            )}
          </div>

          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div>
              <label htmlFor="field-who" className="block text-xs font-semibold text-slate-700">
                Who
              </label>
              <input
                id="field-who"
                type="text"
                disabled={disabled}
                value={formState.who}
                onChange={(e) => onUpdateForm({ who: e.target.value })}
                placeholder={currentUser.userName}
                className="mt-1 w-full min-h-[42px] rounded-lg border border-slate-200 px-3 py-2 text-sm text-slate-900 focus:border-slate-400 focus:outline-none disabled:bg-slate-100"
              />
            </div>

            <div>
              <label htmlFor="field-when" className="block text-xs font-semibold text-slate-700">
                When
              </label>
              <input
                id="field-when"
                type="text"
                disabled={disabled}
                value={formState.whenTime}
                onChange={(e) => onUpdateForm({ whenTime: e.target.value })}
                placeholder="e.g., Ten minutes ago"
                className="mt-1 w-full min-h-[42px] rounded-lg border border-slate-200 px-3 py-2 text-sm text-slate-900 focus:border-slate-400 focus:outline-none disabled:bg-slate-100"
              />
            </div>

            <div className="sm:col-span-2">
              <label htmlFor="field-where" className="block text-xs font-semibold text-slate-700">
                Where
              </label>
              <input
                id="field-where"
                type="text"
                disabled={disabled}
                value={formState.whereLocation}
                onChange={(e) => onUpdateForm({ whereLocation: e.target.value })}
                placeholder="e.g., Main reception area, near the lift"
                className="mt-1 w-full min-h-[42px] rounded-lg border border-slate-200 px-3 py-2 text-sm text-slate-900 focus:border-slate-400 focus:outline-none disabled:bg-slate-100"
              />
            </div>

            <div className="sm:col-span-2">
              <label htmlFor="field-what" className="block text-xs font-semibold text-slate-700">
                What (Hazard / Near-Miss)
              </label>
              <textarea
                id="field-what"
                rows={2}
                disabled={disabled}
                value={formState.what}
                onChange={(e) => onUpdateForm({ what: e.target.value })}
                placeholder="Describe the hazard or near-miss encountered"
                className="mt-1 w-full rounded-lg border border-slate-200 px-3 py-2 text-sm text-slate-900 focus:border-slate-400 focus:outline-none disabled:bg-slate-100"
              />
            </div>

            <div className="sm:col-span-2">
              <label htmlFor="field-action" className="block text-xs font-semibold text-slate-700">
                Action Taken (How you dealt with it)
              </label>
              <textarea
                id="field-action"
                rows={2}
                disabled={disabled}
                value={formState.actionTaken}
                onChange={(e) => onUpdateForm({ actionTaken: e.target.value })}
                placeholder="Immediate remediation steps taken on site"
                className="mt-1 w-full rounded-lg border border-slate-200 px-3 py-2 text-sm text-slate-900 focus:border-slate-400 focus:outline-none disabled:bg-slate-100"
              />
            </div>

            <div>
              <label htmlFor="field-remediation" className="block text-xs font-semibold text-slate-700">
                Remediation Status
              </label>
              <select
                id="field-remediation"
                disabled={disabled}
                value={formState.remediationStatus}
                onChange={(e) =>
                  onUpdateForm({ remediationStatus: e.target.value as RemediationStatus })
                }
                className="mt-1 w-full min-h-[42px] rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm text-slate-900 focus:border-slate-400 focus:outline-none disabled:bg-slate-100"
              >
                <option value="Fully Remediated">Fully Remediated</option>
                <option value="Partially Remediated">Partially Remediated</option>
              </select>
            </div>

            <div>
              <label htmlFor="field-risk" className="block text-xs font-semibold text-slate-700">
                Risk Level
              </label>
              <select
                id="field-risk"
                disabled={disabled}
                value={formState.riskLevel}
                onChange={(e) => onUpdateForm({ riskLevel: e.target.value as RiskLevel })}
                className="mt-1 w-full min-h-[42px] rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm text-slate-900 focus:border-slate-400 focus:outline-none disabled:bg-slate-100"
              >
                <option value="Low">Low</option>
                <option value="Medium">Medium</option>
                <option value="High">High</option>
              </select>
            </div>
          </div>

          {/* +F Further Action Section */}
          <div className="rounded-xl border border-slate-200 bg-slate-50 p-4 space-y-3">
            <label className="flex items-center justify-between gap-3 cursor-pointer">
              <div>
                <div className="text-sm font-semibold text-slate-900">
                  Further Action Required (+F)
                </div>
                <div className="text-xs text-slate-500">
                  Flag if Estates, Maintenance, or HSE follow-up is needed
                </div>
              </div>
              <input
                type="checkbox"
                disabled={disabled}
                checked={formState.furtherActionRequired}
                onChange={(e) =>
                  onUpdateForm({
                    furtherActionRequired: e.target.checked,
                    remediationStatus: e.target.checked ? 'Partially Remediated' : 'Fully Remediated',
                  })
                }
                className="h-5 w-5 rounded border-slate-300 accent-indigo-600 cursor-pointer"
              />
            </label>

            {formState.furtherActionRequired && (
              <div className="grid grid-cols-1 gap-3 pt-2 sm:grid-cols-2 border-t border-slate-200">
                <div className="sm:col-span-2">
                  <label htmlFor="field-further-desc" className="block text-xs font-semibold text-slate-700">
                    Further Action Details
                  </label>
                  <textarea
                    id="field-further-desc"
                    rows={2}
                    disabled={disabled}
                    value={formState.furtherActionDescription}
                    onChange={(e) => onUpdateForm({ furtherActionDescription: e.target.value })}
                    placeholder="Specify follow-up inspection, cleaning, or repair work required"
                    className="mt-1 w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm text-slate-900 focus:border-slate-400 focus:outline-none"
                  />
                </div>

                <div>
                  <label htmlFor="field-further-owner" className="block text-xs font-semibold text-slate-700">
                    Recommended Owner
                  </label>
                  <input
                    id="field-further-owner"
                    type="text"
                    disabled={disabled}
                    value={formState.furtherActionOwner}
                    onChange={(e) => onUpdateForm({ furtherActionOwner: e.target.value })}
                    className="mt-1 w-full min-h-[40px] rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-sm text-slate-900 focus:border-slate-400 focus:outline-none"
                  />
                </div>

                <div>
                  <label htmlFor="field-further-priority" className="block text-xs font-semibold text-slate-700">
                    Priority
                  </label>
                  <select
                    id="field-further-priority"
                    disabled={disabled}
                    value={formState.furtherActionPriority}
                    onChange={(e) =>
                      onUpdateForm({
                        furtherActionPriority: e.target.value as FurtherActionPriority,
                      })
                    }
                    className="mt-1 w-full min-h-[40px] rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-sm text-slate-900 focus:border-slate-400 focus:outline-none"
                  >
                    <option value="LOW">Low</option>
                    <option value="MEDIUM">Medium</option>
                    <option value="HIGH">High</option>
                    <option value="CRITICAL">Critical</option>
                  </select>
                </div>
              </div>
            )}
          </div>

          {/* Submit Actions */}
          <div className="flex flex-col gap-3 pt-1 sm:flex-row sm:items-center sm:justify-between">
            <button
              type="button"
              disabled={disabled || formState.isAnalyzing}
              onClick={() => onSubmit(true)}
              className="inline-flex min-h-[44px] items-center justify-center gap-2 rounded-xl border border-slate-300 bg-white px-4 py-2.5 text-sm font-medium text-slate-800 hover:bg-slate-50 disabled:opacity-40 transition-colors cursor-pointer whitespace-nowrap"
            >
              <CloudOff className="h-4 w-4" />
              Save to Offline Queue
            </button>

            <button
              type="button"
              disabled={disabled || formState.isAnalyzing}
              onClick={() => onSubmit(false)}
              style={{ backgroundColor: 'var(--brand-color)' }}
              className="inline-flex min-h-[44px] flex-1 items-center justify-center gap-2 rounded-xl px-5 py-2.5 text-sm font-semibold text-white hover:opacity-90 disabled:opacity-40 transition-opacity cursor-pointer whitespace-nowrap sm:flex-none"
            >
              <Send className="h-4 w-4" />
              {isOnline ? 'Submit to Microsoft Lists' : 'Queue Report Offline'}
            </button>
          </div>
        </section>
      </div>
    </div>
  );
};
