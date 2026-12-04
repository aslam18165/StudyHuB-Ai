import React, { useEffect, useState } from 'react';
import {
  ArrowLeft,
  BadgeCheck,
  BarChart3,
  BookOpen,
  Check,
  CloudOff,
  Contrast,
  Flag,
  Flame,
  Home,
  Info,
  Layers,
  LogIn,
  Moon,
  RefreshCw,
  Settings,
  Sparkles,
  Star,
  Sun,
  X,
} from 'lucide-react';
import {
  ChapterPriority,
  DAILY_INTENSITY_META,
  DailyIntensity,
  StudyStreakSummary,
  SubjectWithStats,
  ThemeColorPreset,
  ThemeMode,
  THEME_MODE_LABELS,
  VerificationStatus,
} from '../types/study';
import { toBanglaDigits } from '../utils/guidanceEngine';

export function swatchColorForPreset(preset: ThemeColorPreset): string {
  switch (preset) {
    case 'DYNAMIC':
    case 'INDIGO':
      return '#3953B5';
    case 'EMERALD':
      return '#0F6B5B';
    case 'PURPLE':
      return '#6750A4';
    case 'TEAL':
      return '#00677D';
    case 'AMBER':
      return '#9C4D00';
  }
}

export function BackNavigationButton({
  onClick,
  className = '',
}: {
  onClick: () => void;
  className?: string;
}) {
  return (
    <button
      type="button"
      onClick={onClick}
      aria-label="পিছনে যান"
      data-testid="back_button"
      className={`inline-flex h-10 w-10 items-center justify-center rounded-full text-[var(--md-on-surface)] transition hover:bg-[var(--md-surface-variant)] cursor-pointer ${className}`}
    >
      <ArrowLeft className="h-5 w-5" />
    </button>
  );
}

export function InfoIconButton({
  onClick,
  label = 'বিস্তারিত তথ্য',
  className = '',
}: {
  onClick: () => void;
  label?: string;
  className?: string;
}) {
  return (
    <button
      type="button"
      onClick={onClick}
      aria-label={label}
      title={label}
      className={`inline-flex h-10 w-10 items-center justify-center rounded-full text-[var(--md-on-surface)] transition hover:bg-[var(--md-surface-variant)] cursor-pointer ${className}`}
    >
      <Info className="h-5 w-5" />
    </button>
  );
}

export function ThemeCycleButton({
  themeMode,
  onCycle,
  className = '',
}: {
  themeMode: ThemeMode;
  onCycle: () => void;
  className?: string;
}) {
  const Icon =
    themeMode === 'SYSTEM' ? Contrast : themeMode === 'LIGHT' ? Sun : Moon;
  return (
    <button
      type="button"
      onClick={onCycle}
      aria-label={`থিম পরিবর্তন (${THEME_MODE_LABELS[themeMode]})`}
      title={`থিম: ${THEME_MODE_LABELS[themeMode]}`}
      data-testid="theme_toggle_button"
      className={`inline-flex h-10 w-10 items-center justify-center rounded-full text-[var(--md-on-surface)] transition hover:bg-[var(--md-surface-variant)] cursor-pointer ${className}`}
    >
      <Icon className="h-5 w-5" />
    </button>
  );
}

export function AppRefreshButton({
  isRefreshing = false,
  onRefresh,
  className = '',
}: {
  isRefreshing?: boolean;
  onRefresh: () => void;
  className?: string;
}) {
  return (
    <button
      type="button"
      disabled={isRefreshing}
      onClick={onRefresh}
      aria-label="অ্যাপ রিফ্রেশ করুন"
      title="অ্যাপ রিফ্রেশ করুন"
      data-testid="app_refresh_button"
      className={`inline-flex h-10 w-10 items-center justify-center rounded-full text-[var(--md-on-surface)] transition hover:bg-[var(--md-surface-variant)] disabled:opacity-60 cursor-pointer ${className}`}
    >
      <RefreshCw className={`h-5 w-5 ${isRefreshing ? 'animate-spin text-[var(--md-primary)]' : ''}`} />
    </button>
  );
}

export function StudyInfoDialog({
  open,
  title,
  items,
  footerNote,
  onDismiss,
}: {
  open: boolean;
  title: string;
  items: Array<[string, string]>;
  footerNote?: string;
  onDismiss: () => void;
}) {
  if (!open) return null;
  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4 backdrop-blur-xs"
      onClick={onDismiss}
    >
      <div
        className="w-full max-w-md rounded-3xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-6 shadow-xl"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="mb-3 flex items-center gap-2.5">
          <Info className="h-5 w-5 text-[var(--md-primary)]" />
          <h3 className="text-lg font-bold text-[var(--md-on-surface)]">{title}</h3>
        </div>
        <div className="space-y-3">
          {items.map(([label, value], idx) => (
            <div key={idx} className="space-y-0.5">
              <div className="text-xs font-semibold text-[var(--md-primary)]">{label}</div>
              <div className="text-xs leading-relaxed text-[var(--md-on-surface-variant)]">
                {value}
              </div>
            </div>
          ))}
          {footerNote && (
            <div className="rounded-xl bg-[var(--md-surface-variant)] p-3 text-xs text-[var(--md-on-surface-variant)]">
              {footerNote}
            </div>
          )}
        </div>
        <div className="mt-5 flex justify-end">
          <button
            type="button"
            onClick={onDismiss}
            className="rounded-xl px-4 py-2 text-sm font-semibold text-[var(--md-primary)] hover:bg-[var(--md-primary-container)]/50 cursor-pointer"
          >
            বুঝেছি
          </button>
        </div>
      </div>
    </div>
  );
}

export function VerificationBadge({
  status,
  className = '',
}: {
  status: VerificationStatus | string;
  className?: string;
}) {
  const cfg =
    status === 'USER_VERIFIED'
      ? {
          label: 'যাচাইকৃত',
          bg: 'var(--md-verified-bg)',
          fg: 'var(--md-verified-fg)',
          Icon: BadgeCheck,
        }
      : status === 'AI_APPROVED'
        ? {
            label: 'AI অনুমোদিত (অযাচাইকৃত)',
            bg: 'var(--md-ai-bg)',
            fg: 'var(--md-ai-fg)',
            Icon: Sparkles,
          }
        : {
            label: 'প্রাথমিক নমুনা (অযাচাইকৃত)',
            bg: 'var(--md-unverified-bg)',
            fg: 'var(--md-unverified-fg)',
            Icon: Info,
          };

  const Icon = cfg.Icon;
  return (
    <span
      className={`inline-flex items-center gap-1 rounded-lg px-2 py-1 text-[11px] font-medium leading-none ${className}`}
      style={{ backgroundColor: cfg.bg, color: cfg.fg }}
    >
      <Icon className="h-3.5 w-3.5 shrink-0" />
      <span className="truncate">{cfg.label}</span>
    </span>
  );
}

export function PaperBadge({
  label,
  className = '',
}: {
  label: string;
  className?: string;
}) {
  return (
    <span
      className={`inline-flex items-center rounded-lg bg-[var(--md-secondary-container)] px-2 py-0.5 text-[11px] font-medium text-[var(--md-on-secondary-container)] ${className}`}
    >
      {label}
    </span>
  );
}

export function ModeStatusPill({
  isAiReady,
  preferOffline,
  isSignedIn = true,
  providerLabel = 'Gemini AI',
  className = '',
}: {
  isAiReady: boolean;
  preferOffline: boolean;
  isSignedIn?: boolean;
  providerLabel?: string;
  className?: string;
}) {
  const active = !preferOffline && isAiReady && isSignedIn;
  const needsLogin = !preferOffline && !isSignedIn;
  return (
    <span
      className={`inline-flex items-center gap-1.5 rounded-full px-2.5 py-1 text-[11px] font-medium ${
        active
          ? 'bg-[var(--md-primary-container)] text-[var(--md-on-primary-container)]'
          : needsLogin
            ? 'bg-[var(--md-tertiary-container)] text-[var(--md-on-tertiary-container)]'
            : 'bg-[var(--md-surface-variant)] text-[var(--md-on-surface-variant)]'
      } ${className}`}
    >
      {active ? (
        <Sparkles className="h-3.5 w-3.5" />
      ) : needsLogin ? (
        <LogIn className="h-3.5 w-3.5" />
      ) : (
        <CloudOff className="h-3.5 w-3.5" />
      )}
      <span>
        {active ? `${providerLabel} প্রস্তুত` : needsLogin ? 'AI লগইন' : 'অফলাইন'}
      </span>
    </span>
  );
}

export function LabeledProgressBar({
  progress,
  percent,
  label,
  className = '',
}: {
  progress: number;
  percent: number;
  label: string;
  className?: string;
}) {
  const clamped = Math.max(0, Math.min(1, progress));
  return (
    <div className={`w-full ${className}`}>
      <div className="flex items-center justify-between gap-2">
        <span className="truncate text-xs font-medium text-[var(--md-on-surface-variant)]">
          {label}
        </span>
        <span className="shrink-0 text-xs font-bold text-[var(--md-primary)]">
          {toBanglaDigits(percent)}%
        </span>
      </div>
      <div className="mt-1.5 h-2 w-full overflow-hidden rounded-full bg-[var(--md-surface-variant)]">
        <div
          className="h-full rounded-full bg-[var(--md-primary)] transition-all duration-300"
          style={{ width: `${Math.round(clamped * 100)}%` }}
        />
      </div>
    </div>
  );
}

export function EmptyStateCard({
  icon: Icon,
  title,
  subtitle,
  className = '',
}: {
  icon: React.ComponentType<{ className?: string }>;
  title: string;
  subtitle: string;
  className?: string;
}) {
  return (
    <div
      className={`flex w-full flex-col items-center rounded-2xl border border-[var(--md-outline)] bg-[var(--md-surface-variant)] p-6 text-center ${className}`}
    >
      <Icon className="h-9 w-9 text-[var(--md-primary)]" />
      <h4 className="mt-2.5 text-base font-semibold text-[var(--md-on-surface)]">{title}</h4>
      <p className="mt-1 text-sm text-[var(--md-on-surface-variant)]">{subtitle}</p>
    </div>
  );
}

export function AddSubjectDialog({
  open,
  onDismiss,
  onConfirm,
}: {
  open: boolean;
  onDismiss: () => void;
  onConfirm: (name: string, paper: string, category: string, code: string) => void;
}) {
  const [name, setName] = useState('');
  const [paper, setPaper] = useState('১ম পত্র');
  const [category, setCategory] = useState('ব্যবসায় শিক্ষা');
  const [code, setCode] = useState('');

  useEffect(() => {
    if (open) {
      setName('');
      setPaper('১ম পত্র');
      setCategory('ব্যবসায় শিক্ষা');
      setCode('');
    }
  }, [open]);

  if (!open) return null;

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4 backdrop-blur-xs"
      onClick={onDismiss}
    >
      <div
        className="w-full max-w-md rounded-3xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-6 shadow-xl"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="mb-4 flex items-center justify-between">
          <h3 className="text-lg font-bold text-[var(--md-on-surface)]">নতুন বিষয় যোগ করুন</h3>
          <button
            type="button"
            onClick={onDismiss}
            className="rounded-full p-1 text-[var(--md-on-surface-variant)] hover:bg-[var(--md-surface-variant)] cursor-pointer"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <div className="space-y-3">
          <div>
            <label className="mb-1 block text-xs font-medium text-[var(--md-on-surface-variant)]">
              বিষয়ের নাম (যেমন: অর্থনীতি)
            </label>
            <input
              type="text"
              value={name}
              onChange={(e) => setName(e.target.value)}
              data-testid="add_subject_name_input"
              placeholder="বিষয়ের নাম লিখুন"
              className="w-full rounded-xl border border-[var(--md-outline)] bg-[var(--md-background)] px-3.5 py-2.5 text-sm text-[var(--md-on-surface)] outline-none focus:border-[var(--md-primary)]"
            />
          </div>

          <div>
            <div className="mb-1.5 text-xs font-medium text-[var(--md-on-surface-variant)]">পত্র</div>
            <div className="flex flex-wrap gap-2">
              {['১ম পত্র', '২য় পত্র', 'আবশ্যিক'].map((option) => (
                <button
                  key={option}
                  type="button"
                  onClick={() => setPaper(option)}
                  className={`rounded-xl border px-3 py-1.5 text-xs font-medium transition cursor-pointer ${
                    paper === option
                      ? 'border-[var(--md-primary)] bg-[var(--md-primary-container)] text-[var(--md-on-primary-container)]'
                      : 'border-[var(--md-outline)] bg-transparent text-[var(--md-on-surface-variant)]'
                  }`}
                >
                  {option}
                </button>
              ))}
            </div>
          </div>

          <div>
            <div className="mb-1.5 text-xs font-medium text-[var(--md-on-surface-variant)]">বিভাগ</div>
            <div className="flex flex-wrap gap-2">
              {['ব্যবসায় শিক্ষা', 'আবশ্যিক'].map((cat) => (
                <button
                  key={cat}
                  type="button"
                  onClick={() => setCategory(cat)}
                  className={`rounded-xl border px-3 py-1.5 text-xs font-medium transition cursor-pointer ${
                    category === cat
                      ? 'border-[var(--md-primary)] bg-[var(--md-primary-container)] text-[var(--md-on-primary-container)]'
                      : 'border-[var(--md-outline)] bg-transparent text-[var(--md-on-surface-variant)]'
                  }`}
                >
                  {cat}
                </button>
              ))}
            </div>
          </div>

          <div>
            <label className="mb-1 block text-xs font-medium text-[var(--md-on-surface-variant)]">
              বিষয় কোড (ঐচ্ছিক, যেমন: ১০৯)
            </label>
            <input
              type="text"
              value={code}
              onChange={(e) => setCode(e.target.value)}
              placeholder="১০৯"
              className="w-full rounded-xl border border-[var(--md-outline)] bg-[var(--md-background)] px-3.5 py-2.5 text-sm text-[var(--md-on-surface)] outline-none focus:border-[var(--md-primary)]"
            />
          </div>
        </div>

        <div className="mt-5 flex justify-end gap-2">
          <button
            type="button"
            onClick={onDismiss}
            className="rounded-xl px-4 py-2 text-sm font-medium text-[var(--md-on-surface-variant)] hover:bg-[var(--md-surface-variant)] cursor-pointer"
          >
            বাতিল
          </button>
          <button
            type="button"
            disabled={!name.trim()}
            data-testid="confirm_add_subject_button"
            onClick={() => {
              if (name.trim()) {
                onConfirm(name.trim(), paper, category, code.trim() || 'কাস্টম');
              }
            }}
            className="rounded-xl bg-[var(--md-primary)] px-4 py-2 text-sm font-semibold text-[var(--md-on-primary)] disabled:opacity-40 cursor-pointer"
          >
            সংরক্ষণ করুন
          </button>
        </div>
      </div>
    </div>
  );
}

export function StudyGoalDialog({
  open,
  currentTargetDays,
  currentIntensity,
  remainingChaptersCount,
  onDismiss,
  onSaveTargetDays,
  onSelectIntensity,
}: {
  open: boolean;
  currentTargetDays: number | null;
  currentIntensity: DailyIntensity;
  remainingChaptersCount: number;
  onDismiss: () => void;
  onSaveTargetDays: (days: number | null) => void;
  onSelectIntensity: (intensity: DailyIntensity) => void;
}) {
  const [mode, setMode] = useState<0 | 1>(currentTargetDays !== null ? 0 : 1);
  const [daysText, setDaysText] = useState(
    currentTargetDays !== null ? String(currentTargetDays) : '30',
  );
  const [selectedIntensity, setSelectedIntensity] = useState<DailyIntensity>(currentIntensity);

  useEffect(() => {
    if (open) {
      setMode(currentTargetDays !== null ? 0 : 1);
      setDaysText(currentTargetDays !== null ? String(currentTargetDays) : '30');
      setSelectedIntensity(currentIntensity);
    }
  }, [open, currentTargetDays, currentIntensity]);

  if (!open) return null;

  const parsedNum = parseInt(daysText, 10);
  const parsedDays = !Number.isNaN(parsedNum) && parsedNum >= 1 && parsedNum <= 730 ? parsedNum : null;
  const presets = [15, 30, 45, 60, 90];

  const handleDaysChange = (val: string) => {
    const banglaToAscii: Record<string, string> = {
      '০': '0',
      '১': '1',
      '২': '2',
      '৩': '3',
      '৪': '4',
      '৫': '5',
      '৬': '6',
      '৭': '7',
      '৮': '8',
      '৯': '9',
    };
    const cleaned = val
      .split('')
      .map((c) => banglaToAscii[c] ?? c)
      .filter((c) => c >= '0' && c <= '9')
      .join('')
      .slice(0, 3);
    setDaysText(cleaned);
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4 backdrop-blur-xs"
      onClick={onDismiss}
    >
      <div
        className="w-full max-w-md rounded-3xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-6 shadow-xl"
        onClick={(e) => e.stopPropagation()}
      >
        <h3 className="mb-4 text-lg font-bold text-[var(--md-on-surface)]">
          পড়ার লক্ষ্য ও গতি নির্ধারণ
        </h3>

        <div className="space-y-3">
          <div className="grid grid-cols-2 gap-2">
            <button
              type="button"
              onClick={() => setMode(0)}
              className={`rounded-xl border px-3 py-2 text-xs font-semibold transition cursor-pointer ${
                mode === 0
                  ? 'border-[var(--md-primary)] bg-[var(--md-primary-container)] text-[var(--md-on-primary-container)]'
                  : 'border-[var(--md-outline)] text-[var(--md-on-surface-variant)]'
              }`}
            >
              দিন অনুযায়ী লক্ষ্য
            </button>
            <button
              type="button"
              onClick={() => setMode(1)}
              className={`rounded-xl border px-3 py-2 text-xs font-semibold transition cursor-pointer ${
                mode === 1
                  ? 'border-[var(--md-primary)] bg-[var(--md-primary-container)] text-[var(--md-on-primary-container)]'
                  : 'border-[var(--md-outline)] text-[var(--md-on-surface-variant)]'
              }`}
            >
              দৈনিক গতি
            </button>
          </div>

          {mode === 0 ? (
            <div className="space-y-3">
              <p className="text-xs text-[var(--md-on-surface-variant)]">
                বাকি {toBanglaDigits(remainingChaptersCount)}টি অধ্যায় কত দিনের মধ্যে শেষ করতে চান?
              </p>

              <div className="flex flex-wrap gap-2">
                {presets.map((preset) => (
                  <button
                    key={preset}
                    type="button"
                    onClick={() => setDaysText(String(preset))}
                    className={`rounded-xl border px-3 py-1.5 text-xs font-medium cursor-pointer ${
                      parsedDays === preset
                        ? 'border-[var(--md-primary)] bg-[var(--md-primary-container)] text-[var(--md-on-primary-container)]'
                        : 'border-[var(--md-outline)] text-[var(--md-on-surface-variant)]'
                    }`}
                  >
                    {toBanglaDigits(preset)} দিন
                  </button>
                ))}
              </div>

              <div>
                <label className="mb-1 block text-xs font-medium text-[var(--md-on-surface-variant)]">
                  দিন সংখ্যা লিখুন (১ - ৭৩০)
                </label>
                <input
                  type="text"
                  inputMode="numeric"
                  value={daysText}
                  onChange={(e) => handleDaysChange(e.target.value)}
                  data-testid="target_days_input"
                  className="w-full rounded-xl border border-[var(--md-outline)] bg-[var(--md-background)] px-3.5 py-2.5 text-sm text-[var(--md-on-surface)] outline-none focus:border-[var(--md-primary)]"
                />
              </div>

              {parsedDays !== null && remainingChaptersCount > 0 && (
                <div className="rounded-xl bg-[var(--md-primary-container)] p-3 text-xs font-medium text-[var(--md-on-primary-container)]">
                  {toBanglaDigits(parsedDays)} দিনে শেষ করতে প্রতিদিন গড়ে{' '}
                  {toBanglaDigits(Math.max(1, Math.ceil(remainingChaptersCount / parsedDays)))}টি
                  অধ্যায় পড়া প্রয়োজন।
                </div>
              )}
            </div>
          ) : (
            <div className="space-y-2">
              <p className="text-xs text-[var(--md-on-surface-variant)]">
                নির্দিষ্ট দিন ছাড়াই প্রতিদিনের অধ্যায় ও টপিকের পরিমাণ বাছাই করুন:
              </p>
              {(['LIGHT', 'BALANCED', 'INTENSIVE'] as DailyIntensity[]).map((level) => {
                const meta = DAILY_INTENSITY_META[level];
                const selected = selectedIntensity === level;
                return (
                  <button
                    key={level}
                    type="button"
                    onClick={() => setSelectedIntensity(level)}
                    className={`flex w-full items-center justify-between rounded-xl border px-3.5 py-2.5 text-left text-xs font-medium transition cursor-pointer ${
                      selected
                        ? 'border-[var(--md-primary)] bg-[var(--md-primary-container)] text-[var(--md-on-primary-container)]'
                        : 'border-[var(--md-outline)] text-[var(--md-on-surface)] hover:bg-[var(--md-surface-variant)]'
                    }`}
                  >
                    <span>
                      {meta.labelBn} ({meta.descriptionBn})
                    </span>
                    {selected && <Check className="h-4 w-4" />}
                  </button>
                );
              })}
            </div>
          )}
        </div>

        <div className="mt-5 flex justify-end gap-2">
          <button
            type="button"
            onClick={onDismiss}
            className="rounded-xl px-4 py-2 text-sm font-medium text-[var(--md-on-surface-variant)] hover:bg-[var(--md-surface-variant)] cursor-pointer"
          >
            বাতিল
          </button>
          <button
            type="button"
            disabled={mode === 0 && parsedDays === null}
            data-testid="save_target_days_button"
            onClick={() => {
              if (mode === 0) {
                if (parsedDays !== null) {
                  onSaveTargetDays(parsedDays);
                  onDismiss();
                }
              } else {
                onSelectIntensity(selectedIntensity);
                onSaveTargetDays(null);
                onDismiss();
              }
            }}
            className="rounded-xl bg-[var(--md-primary)] px-4 py-2 text-sm font-semibold text-[var(--md-on-primary)] disabled:opacity-40 cursor-pointer"
          >
            সংরক্ষণ করুন
          </button>
        </div>
      </div>
    </div>
  );
}

export function ChapterPriorityBadge({
  priorityLevel,
  className = '',
}: {
  priorityLevel: ChapterPriority;
  className?: string;
}) {
  if (priorityLevel !== 'BOARD_FOCUS' && priorityLevel !== 'IMPORTANT') return null;
  const isBoard = priorityLevel === 'BOARD_FOCUS';
  return (
    <span
      className={`inline-flex items-center gap-1 rounded-lg border px-2 py-0.5 text-[11px] font-semibold ${
        isBoard
          ? 'border-[var(--md-on-tertiary-container)]/25 bg-[var(--md-tertiary-container)] text-[var(--md-on-tertiary-container)]'
          : 'border-[var(--md-on-secondary-container)]/25 bg-[var(--md-secondary-container)] text-[var(--md-on-secondary-container)]'
      } ${className}`}
    >
      {isBoard ? <Flag className="h-3 w-3" /> : <Star className="h-3 w-3" />}
      <span>{isBoard ? 'বোর্ড ফোকাস' : 'গুরুত্বপূর্ণ'}</span>
    </span>
  );
}

export function ChapterPrioritySelectorRow({
  selectedPriority,
  onSelect,
}: {
  selectedPriority: ChapterPriority;
  onSelect: (level: ChapterPriority) => void;
}) {
  const options: Array<{ level: ChapterPriority; label: string }> = [
    { level: 'NORMAL', label: 'সাধারণ' },
    { level: 'IMPORTANT', label: 'গুরুত্বপূর্ণ' },
    { level: 'BOARD_FOCUS', label: 'বোর্ড ফোকাস' },
  ];

  return (
    <div className="space-y-1.5">
      <div className="text-xs font-semibold text-[var(--md-on-surface-variant)]">
        গুরুত্ব ও অগ্রাধিকার ট্যাগ
      </div>
      <div className="flex flex-wrap gap-2">
        {options.map(({ level, label }) => {
          const selected = selectedPriority === level;
          return (
            <button
              key={level}
              type="button"
              data-testid={`priority_chip_${level}`}
              onClick={() => onSelect(level)}
              className={`inline-flex items-center gap-1.5 rounded-xl border px-3 py-1.5 text-xs font-medium transition cursor-pointer ${
                selected
                  ? 'border-[var(--md-primary)] bg-[var(--md-primary-container)] text-[var(--md-on-primary-container)]'
                  : 'border-[var(--md-outline)] text-[var(--md-on-surface-variant)] hover:bg-[var(--md-surface-variant)]'
              }`}
            >
              {level === 'BOARD_FOCUS' && <Flag className="h-3.5 w-3.5" />}
              {level === 'IMPORTANT' && <Star className="h-3.5 w-3.5" />}
              <span>{label}</span>
            </button>
          );
        })}
      </div>
    </div>
  );
}

export function SubjectProgressRingCard({
  item,
  onClick,
}: {
  item: SubjectWithStats;
  onClick: () => void;
}) {
  const radius = 25;
  const circumference = 2 * Math.PI * radius;
  const clamped = Math.max(0, Math.min(1, item.progressFraction));
  const strokeDashoffset = circumference * (1 - clamped);

  return (
    <button
      type="button"
      onClick={onClick}
      data-testid={`home_ring_subject_${item.subject.id}`}
      className="flex w-[140px] shrink-0 flex-col items-center gap-1.5 rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] px-2.5 py-3 text-center transition hover:border-[var(--md-primary)]/50 cursor-pointer"
    >
      <div className="relative flex h-[62px] w-[62px] items-center justify-center">
        <svg className="h-[62px] w-[62px] -rotate-90" viewBox="0 0 62 62">
          <circle
            cx="31"
            cy="31"
            r={radius}
            fill="none"
            stroke="var(--md-surface-variant)"
            strokeWidth="6"
          />
          {clamped > 0 && (
            <circle
              cx="31"
              cy="31"
              r={radius}
              fill="none"
              stroke="var(--md-primary)"
              strokeWidth="6"
              strokeLinecap="round"
              strokeDasharray={circumference}
              strokeDashoffset={strokeDashoffset}
            />
          )}
        </svg>
        <span className="absolute text-xs font-bold text-[var(--md-primary)]">
          {toBanglaDigits(item.progressPercent)}%
        </span>
      </div>

      <div className="line-clamp-2 min-h-[2.25rem] text-xs font-bold leading-snug text-[var(--md-on-surface)]">
        {item.subject.nameBn}
      </div>
      <div className="truncate w-full text-[11px] text-[var(--md-on-surface-variant)]">
        {item.subject.paperLabel} • {toBanglaDigits(item.completedChapters)}/
        {toBanglaDigits(item.totalChapters)}
      </div>
    </button>
  );
}

export function WeeklyStreakStripCard({ streak }: { streak: StudyStreakSummary }) {
  return (
    <div
      data-testid="weekly_streak_card"
      className="w-full rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-4"
    >
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="flex items-center gap-2.5">
          <div className="flex h-8 w-8 items-center justify-center rounded-full bg-[var(--md-tertiary-container)] text-[var(--md-on-tertiary-container)]">
            <Flame className="h-4 w-4" />
          </div>
          <div>
            <div className="text-sm font-bold text-[var(--md-on-surface)]">
              সাপ্তাহিক পড়ার ধারাবাহিকতা
            </div>
            <div className="text-xs text-[var(--md-on-surface-variant)]">
              গত ৭ দিনে সক্রিয়: {toBanglaDigits(streak.activeThisWeekCount)} দিন
            </div>
          </div>
        </div>
        <span className="rounded-full bg-[var(--md-primary-container)] px-3 py-1 text-xs font-bold text-[var(--md-on-primary-container)]">
          {toBanglaDigits(streak.currentStreakDays)} দিন স্ট্রিক
        </span>
      </div>

      {streak.weekDays.length > 0 && (
        <div className="mt-3 grid grid-cols-7 gap-1.5">
          {streak.weekDays.map((day) => (
            <div key={day.dateKey} className="flex flex-col items-center gap-1">
              <span
                className={`text-[11px] ${
                  day.isToday
                    ? 'font-bold text-[var(--md-primary)]'
                    : 'text-[var(--md-on-surface-variant)]'
                }`}
              >
                {day.dayShortBn}
              </span>
              <div
                title={`${day.dayShortBn} (${day.dateKey})`}
                className={`flex h-8 w-8 items-center justify-center rounded-full border transition ${
                  day.isActive
                    ? 'border-[var(--md-primary)] bg-[var(--md-primary)] text-[var(--md-on-primary)]'
                    : day.isToday
                      ? 'border-[var(--md-primary)] bg-[var(--md-primary-container)]/50'
                      : 'border-[var(--md-outline-variant)] bg-[var(--md-surface-variant)]'
                }`}
              >
                {day.isActive && <Check className="h-4 w-4" />}
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

export function SectionHeaderRow({
  icon: Icon,
  title,
  badgeText,
  actionLabel,
  onActionClick,
  actionTestTag,
}: {
  icon: React.ComponentType<{ className?: string }>;
  title: string;
  badgeText?: string;
  actionLabel?: string;
  onActionClick?: () => void;
  actionTestTag?: string;
}) {
  return (
    <div className="flex items-center justify-between gap-2 pt-1">
      <div className="flex min-w-0 items-center gap-2">
        <div className="flex h-7 w-7 shrink-0 items-center justify-center rounded-lg bg-[var(--md-secondary-container)] text-[var(--md-on-secondary-container)]">
          <Icon className="h-4 w-4" />
        </div>
        <h2 className="truncate text-base font-bold text-[var(--md-on-surface)]">{title}</h2>
        {badgeText && (
          <span className="shrink-0 rounded-full border border-[var(--md-outline-variant)] bg-[var(--md-surface-variant)] px-2 py-0.5 text-[11px] font-semibold text-[var(--md-on-surface-variant)]">
            {badgeText}
          </span>
        )}
      </div>
      {actionLabel && onActionClick && (
        <button
          type="button"
          onClick={onActionClick}
          data-testid={actionTestTag}
          className="shrink-0 rounded-xl px-2.5 py-1 text-xs font-semibold text-[var(--md-primary)] hover:bg-[var(--md-primary-container)]/40 cursor-pointer"
        >
          {actionLabel}
        </button>
      )}
    </div>
  );
}

export function SubjectAnalyticsCard({
  subjectsWithStats,
  boardFocusCompleted,
  boardFocusTotal,
  flashcardsMastered,
  flashcardsTotal,
  revisionQueueCount,
}: {
  subjectsWithStats: SubjectWithStats[];
  boardFocusCompleted: number;
  boardFocusTotal: number;
  flashcardsMastered: number;
  flashcardsTotal: number;
  revisionQueueCount: number;
}) {
  return (
    <div
      data-testid="subject_analytics_card"
      className="w-full rounded-3xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-4 space-y-3"
    >
      <div className="flex items-center gap-2">
        <BarChart3 className="h-5 w-5 text-[var(--md-primary)]" />
        <h3 className="text-sm font-bold text-[var(--md-on-surface)]">
          বিষয়ভিত্তিক অগ্রগতি চার্ট ও বিশ্লেষণ
        </h3>
      </div>

      <div className="grid grid-cols-3 gap-2">
        <div className="flex flex-col items-center rounded-xl border border-[var(--md-outline-variant)] bg-[var(--md-surface-variant)]/55 px-2 py-2 text-center">
          <div className="text-sm font-bold text-[var(--md-primary)]">
            {toBanglaDigits(boardFocusCompleted)}/{toBanglaDigits(boardFocusTotal)}
          </div>
          <div className="truncate text-[11px] text-[var(--md-on-surface-variant)]">বোর্ড ফোকাস</div>
        </div>
        <div className="flex flex-col items-center rounded-xl border border-[var(--md-outline-variant)] bg-[var(--md-surface-variant)]/55 px-2 py-2 text-center">
          <div className="text-sm font-bold text-[var(--md-primary)]">
            {toBanglaDigits(flashcardsMastered)}/{toBanglaDigits(flashcardsTotal)}
          </div>
          <div className="truncate text-[11px] text-[var(--md-on-surface-variant)]">কার্ড আয়ত্ত</div>
        </div>
        <div className="flex flex-col items-center rounded-xl border border-[var(--md-outline-variant)] bg-[var(--md-surface-variant)]/55 px-2 py-2 text-center">
          <div className="text-sm font-bold text-[var(--md-primary)]">
            {toBanglaDigits(revisionQueueCount)}টি
          </div>
          <div className="truncate text-[11px] text-[var(--md-on-surface-variant)]">রিভিশন বাকি</div>
        </div>
      </div>

      {subjectsWithStats.length > 0 && (
        <div className="border-t border-[var(--md-outline-variant)] pt-3 space-y-2.5">
          {subjectsWithStats.slice(0, 8).map((stat, idx) => {
            const ratio = Math.max(0, Math.min(1, stat.progressFraction));
            const usePrimary = idx % 2 === 0;
            return (
              <div key={stat.subject.id} className="space-y-1">
                <div className="flex items-center justify-between gap-2 text-xs">
                  <span className="truncate text-[var(--md-on-surface)]">
                    {stat.subject.nameBn} ({stat.subject.paperLabel})
                  </span>
                  <span
                    className="shrink-0 font-bold"
                    style={{ color: usePrimary ? 'var(--md-primary)' : 'var(--md-secondary)' }}
                  >
                    {toBanglaDigits(stat.progressPercent)}%
                  </span>
                </div>
                <div className="h-2.5 w-full overflow-hidden rounded-full bg-[var(--md-surface-variant)]">
                  <div
                    className="h-full rounded-full transition-all duration-300"
                    style={{
                      width: `${Math.round(ratio * 100)}%`,
                      backgroundColor: usePrimary ? 'var(--md-primary)' : 'var(--md-secondary)',
                    }}
                  />
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}

export type TopTabKey = 'HOME' | 'SUBJECTS' | 'STUDY_MATERIALS' | 'SETTINGS';

export const TOP_NAV_TABS: Array<{
  route: TopTabKey;
  labelBn: string;
  Icon: React.ComponentType<{ className?: string }>;
  testTag: string;
}> = [
  { route: 'HOME', labelBn: 'হোম', Icon: Home, testTag: 'nav_home' },
  { route: 'SUBJECTS', labelBn: 'বিষয়', Icon: BookOpen, testTag: 'nav_subjects' },
  { route: 'STUDY_MATERIALS', labelBn: 'সংগ্রহ', Icon: Layers, testTag: 'nav_materials' },
  { route: 'SETTINGS', labelBn: 'সেটিংস', Icon: Settings, testTag: 'nav_settings' },
];

export function FloatingCapsuleNavigationBar({
  currentTab,
  onSelectTab,
}: {
  currentTab: TopTabKey;
  onSelectTab: (tab: TopTabKey) => void;
}) {
  return (
    <div className="pointer-events-none fixed inset-x-0 bottom-0 z-30 flex justify-center px-4 pb-3 md:hidden">
      <nav
        data-testid="floating_capsule_nav_bar"
        className="pointer-events-auto flex w-full max-w-[520px] items-center gap-1 rounded-full border border-[var(--md-outline-variant)] bg-[var(--md-surface)]/95 p-1.5 shadow-xl backdrop-blur-md"
      >
        {TOP_NAV_TABS.map(({ route, labelBn, Icon, testTag }) => {
          const selected = currentTab === route;
          return (
            <button
              key={route}
              type="button"
              data-testid={testTag}
              onClick={() => onSelectTab(route)}
              className={`flex flex-1 flex-col items-center justify-center gap-0.5 rounded-full py-1.5 px-1 transition cursor-pointer ${
                selected
                  ? 'bg-[var(--md-primary-container)] text-[var(--md-on-primary-container)] font-bold'
                  : 'text-[var(--md-on-surface-variant)] hover:bg-[var(--md-surface-variant)]/60 font-medium'
              }`}
            >
              <Icon className="h-5 w-5" />
              <span className="truncate text-[11px]">{labelBn}</span>
            </button>
          );
        })}
      </nav>
    </div>
  );
}

export function DesktopNavRail({
  currentTab,
  onSelectTab,
}: {
  currentTab: TopTabKey;
  onSelectTab: (tab: TopTabKey) => void;
}) {
  return (
    <aside className="hidden md:flex w-20 shrink-0 flex-col items-center gap-3 border-r border-[var(--md-outline-variant)] bg-[var(--md-surface)] py-5">
      <img
        src="/images/studyhub_logo.jpg"
        alt="StudyHub লোগো"
        className="mb-2 h-11 w-11 rounded-2xl object-cover border border-[var(--md-outline-variant)]"
      />
      {TOP_NAV_TABS.map(({ route, labelBn, Icon, testTag }) => {
        const selected = currentTab === route;
        return (
          <button
            key={route}
            type="button"
            data-testid={`rail_${testTag}`}
            onClick={() => onSelectTab(route)}
            className="flex w-16 flex-col items-center gap-1 rounded-2xl py-2 text-center transition cursor-pointer group"
          >
            <span
              className={`flex h-9 w-14 items-center justify-center rounded-full transition ${
                selected
                  ? 'bg-[var(--md-primary-container)] text-[var(--md-on-primary-container)]'
                  : 'text-[var(--md-on-surface-variant)] group-hover:bg-[var(--md-surface-variant)]'
              }`}
            >
              <Icon className="h-5 w-5" />
            </span>
            <span
              className={`text-[11px] ${
                selected
                  ? 'font-bold text-[var(--md-on-surface)]'
                  : 'font-medium text-[var(--md-on-surface-variant)]'
              }`}
            >
              {labelBn}
            </span>
          </button>
        );
      })}
    </aside>
  );
}
