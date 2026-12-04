import React, { useRef, useState } from 'react';
import {
  BookOpen,
  Check,
  ChevronRight,
  CloudDownload,
  CloudUpload,
  Download,
  ListChecks,
  Palette,
  RefreshCw,
  RotateCcw,
  Share2,
  Sparkles,
  Target,
} from 'lucide-react';
import {
  AppRefreshButton,
  InfoIconButton,
  SectionHeaderRow,
  StudyGoalDialog,
  StudyInfoDialog,
  swatchColorForPreset,
} from '../components/StudyComponents';
import { useStudyHub } from '../context/StudyHubContext';
import {
  DAILY_INTENSITY_META,
  THEME_COLOR_PRESET_LABELS,
  THEME_MODE_LABELS,
  ThemeColorPreset,
  ThemeMode,
} from '../types/study';
import { downloadTextFile } from '../utils/backupExport';
import { toBanglaDigits } from '../utils/guidanceEngine';

export function SettingsScreen() {
  const {
    themeMode,
    themeColorPreset,
    dailyIntensity,
    targetDays,
    preferOfflineMode,
    aiModeStatus,
    authActionBusy,
    authError,
    clearAuthError,
    signInWithGoogle,
    summaryStats,
    backupFeedbackState,
    isRefreshingApp,
    refreshApp,
    setThemeMode,
    setThemeColorPreset,
    setDailyIntensity,
    setTargetDays,
    setOnlineMode,
    setOfflineMode,
    exportBackupJson,
    exportNotesText,
    importBackupJson,
    notifyBackupSuccess,
    notifyBackupError,
    clearBackupFeedback,
    resetStarterCurriculum,
    pushRoute,
  } = useStudyHub();

  const [showGoalDialog, setShowGoalDialog] = useState(false);
  const [showInfoDialog, setShowInfoDialog] = useState(false);
  const [showResetConfirm, setShowResetConfirm] = useState(false);
  const fileInputRef = useRef<HTMLInputElement | null>(null);

  const remainingChapters = Math.max(
    0,
    summaryStats.totalChapters - summaryStats.completedChapters,
  );
  const goalSummaryText =
    targetDays !== null
      ? `${toBanglaDigits(targetDays)} দিনে শেষ করার লক্ষ্য`
      : DAILY_INTENSITY_META[dailyIntensity].labelBn;

  const handleExportJson = () => {
    try {
      const json = exportBackupJson();
      downloadTextFile('studyhub_backup.json', json, 'application/json');
      notifyBackupSuccess('অফলাইন ব্যাকআপ studyhub_backup.json হিসেবে ডাউনলোড হয়েছে।');
    } catch {
      notifyBackupError('ব্যাকআপ ডাউনলোড করা যায়নি।');
    }
  };

  const handleFileChange = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;
    try {
      const raw = await file.text();
      importBackupJson(raw);
    } catch {
      notifyBackupError('ব্যাকআপ ফাইল পড়া যায়নি।');
    }
  };

  const handleExportNotesTxt = () => {
    try {
      const txt = exportNotesText();
      downloadTextFile('studyhub_notes.txt', txt, 'text/plain');
      notifyBackupSuccess('নোটসমূহ studyhub_notes.txt ফাইলে সংরক্ষণ করা হয়েছে।');
    } catch {
      notifyBackupError('নোট এক্সপোর্ট ব্যর্থ হয়েছে।');
    }
  };

  const handleShareNotes = async () => {
    const txt = exportNotesText();
    if (typeof navigator !== 'undefined' && navigator.share) {
      try {
        await navigator.share({ title: 'StudyHub HSC নোটসমূহ', text: txt });
        return;
      } catch (err) {
        if (err instanceof DOMException && err.name === 'AbortError') return;
      }
    }
    try {
      await navigator.clipboard.writeText(txt);
      notifyBackupSuccess('নোটসমূহ ক্লিপবোর্ডে কপি করা হয়েছে।');
    } catch {
      handleExportNotesTxt();
    }
  };

  return (
    <div className="mx-auto w-full max-w-4xl space-y-4 px-4 pt-3 pb-28 md:px-6 md:pb-10">
      <header className="flex items-start justify-between gap-2 pt-1">
        <div>
          <h1 className="text-xl font-bold text-[var(--md-on-surface)]">সেটিংস</h1>
          <p className="text-xs text-[var(--md-on-surface-variant)]">
            পছন্দমতো থিম, লক্ষ্য, AI মোড এবং অফলাইন ব্যাকআপ নিয়ন্ত্রণ করুন
          </p>
        </div>
        <div className="flex shrink-0 items-center gap-1">
          <AppRefreshButton
            isRefreshing={isRefreshingApp}
            onRefresh={() => void refreshApp(true)}
          />
          <InfoIconButton onClick={() => setShowInfoDialog(true)} label="সেটিংস নির্দেশিকা" />
        </div>
      </header>

      {/* Appearance & Theme */}
      <SectionHeaderRow icon={Palette} title="থিম ও রং" />
      <section className="space-y-4 rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-4">
        <div className="space-y-2">
          <div className="text-xs font-semibold text-[var(--md-on-surface-variant)]">ডিসপ্লে মোড</div>
          <div className="grid grid-cols-3 gap-2">
            {(['SYSTEM', 'LIGHT', 'DARK'] as ThemeMode[]).map((mode) => {
              const selected = themeMode === mode;
              return (
                <button
                  key={mode}
                  type="button"
                  data-testid={`theme_mode_${mode}`}
                  onClick={() => setThemeMode(mode)}
                  className={`inline-flex items-center justify-center gap-1.5 rounded-xl border px-3 py-2 text-xs font-semibold transition cursor-pointer ${
                    selected
                      ? 'border-[var(--md-primary)] bg-[var(--md-primary-container)] text-[var(--md-on-primary-container)]'
                      : 'border-[var(--md-outline)] text-[var(--md-on-surface-variant)] hover:bg-[var(--md-surface-variant)]/40'
                  }`}
                >
                  {selected && <Check className="h-3.5 w-3.5" />}
                  <span>{THEME_MODE_LABELS[mode]}</span>
                </button>
              );
            })}
          </div>
        </div>

        <div className="space-y-2 border-t border-[var(--md-outline-variant)] pt-3">
          <div className="text-xs font-semibold text-[var(--md-on-surface-variant)]">রঙের ধরন</div>
          <div className="flex gap-3 overflow-x-auto pb-1">
            {(
              ['DYNAMIC', 'INDIGO', 'EMERALD', 'PURPLE', 'TEAL', 'AMBER'] as ThemeColorPreset[]
            ).map((preset) => {
              const selected = themeColorPreset === preset;
              const color = swatchColorForPreset(preset);
              return (
                <button
                  key={preset}
                  type="button"
                  data-testid={`theme_preset_${preset}`}
                  onClick={() => setThemeColorPreset(preset)}
                  className="flex shrink-0 flex-col items-center gap-1.5 cursor-pointer"
                >
                  <span
                    className={`flex h-9 w-9 items-center justify-center rounded-full border-2 transition ${
                      selected
                        ? 'scale-105 border-[var(--md-on-surface)] shadow-sm'
                        : 'border-transparent opacity-90'
                    }`}
                    style={{ backgroundColor: color }}
                  >
                    {selected && <Check className="h-4 w-4 text-white" />}
                  </span>
                  <span
                    className={`text-[11px] ${
                      selected
                        ? 'font-bold text-[var(--md-primary)]'
                        : 'text-[var(--md-on-surface-variant)]'
                    }`}
                  >
                    {THEME_COLOR_PRESET_LABELS[preset]}
                  </span>
                </button>
              );
            })}
          </div>
        </div>
      </section>

      {/* Study Controls */}
      <SectionHeaderRow icon={Target} title="পড়ার লক্ষ্য ও বিষয়সমূহ" />
      <section className="divide-y divide-[var(--md-outline-variant)] overflow-hidden rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)]">
        <button
          type="button"
          onClick={() => setShowGoalDialog(true)}
          className="flex w-full items-center gap-3 p-4 text-left transition hover:bg-[var(--md-surface-variant)]/35 cursor-pointer"
        >
          <Target className="h-5 w-5 shrink-0 text-[var(--md-primary)]" />
          <div className="min-w-0 flex-1">
            <div className="text-sm font-semibold text-[var(--md-on-surface)]">পড়ার লক্ষ্য ও গতি</div>
            <div className="text-xs text-[var(--md-on-surface-variant)]">{goalSummaryText}</div>
          </div>
          <ChevronRight className="h-4 w-4 text-[var(--md-on-surface-variant)]" />
        </button>

        <button
          type="button"
          onClick={() => pushRoute({ name: 'MY_SUBJECTS' })}
          className="flex w-full items-center gap-3 p-4 text-left transition hover:bg-[var(--md-surface-variant)]/35 cursor-pointer"
        >
          <ListChecks className="h-5 w-5 shrink-0 text-[var(--md-primary)]" />
          <div className="min-w-0 flex-1">
            <div className="text-sm font-semibold text-[var(--md-on-surface)]">আমার বিষয়সমূহ</div>
            <div className="text-xs text-[var(--md-on-surface-variant)]">
              মোট {toBanglaDigits(summaryStats.totalSubjects)}টি বিষয় ও নতুন বিষয় ব্যবস্থাপনা
            </div>
          </div>
          <ChevronRight className="h-4 w-4 text-[var(--md-on-surface-variant)]" />
        </button>

        <button
          type="button"
          onClick={() => pushRoute({ name: 'SYLLABUS', initialSubjectId: null })}
          className="flex w-full items-center gap-3 p-4 text-left transition hover:bg-[var(--md-surface-variant)]/35 cursor-pointer"
        >
          <BookOpen className="h-5 w-5 shrink-0 text-[var(--md-primary)]" />
          <div className="min-w-0 flex-1">
            <div className="text-sm font-semibold text-[var(--md-on-surface)]">
              সিলেবাস ও বোর্ড নির্দেশনা
            </div>
            <div className="text-xs text-[var(--md-on-surface-variant)]">
              যাচাইকৃত: {toBanglaDigits(summaryStats.verifiedItemsCount)}টি • নমুনা:{' '}
              {toBanglaDigits(summaryStats.unverifiedItemsCount)}টি
            </div>
          </div>
          <ChevronRight className="h-4 w-4 text-[var(--md-on-surface-variant)]" />
        </button>
      </section>

      {/* AI & Offline Control */}
      <SectionHeaderRow icon={Sparkles} title="AI ও অফলাইন সংযোগ" />
      <section className="divide-y divide-[var(--md-outline-variant)] overflow-hidden rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)]">
        <button
          type="button"
          data-testid="settings_ai_mode_row"
          onClick={() => pushRoute({ name: 'AI_SETTINGS' })}
          className="flex w-full items-center gap-3 p-4 text-left transition hover:bg-[var(--md-surface-variant)]/35 cursor-pointer"
        >
          <Sparkles className="h-5 w-5 shrink-0 text-[var(--md-primary)]" />
          <div className="min-w-0 flex-1">
            <div className="text-sm font-semibold text-[var(--md-on-surface)]">
              AI মোড ও সার্ভার সংযোগ
            </div>
            <div className="text-xs text-[var(--md-on-surface-variant)]">
              {aiModeStatus.isAiActive
                ? 'Google অ্যাকাউন্ট যুক্ত ও Gemini AI সক্রিয়'
                : aiModeStatus.preferOfflineMode
                  ? 'অফলাইন মোড সক্রিয় রয়েছে'
                  : !aiModeStatus.isSignedIn
                    ? 'AI ব্যবহার করতে Google অ্যাকাউন্ট দিয়ে সাইন-ইন করুন'
                    : 'সার্ভারে Gemini AI অনুপস্থিত — অফলাইনে চলছে'}
            </div>
          </div>
          <ChevronRight className="h-4 w-4 text-[var(--md-on-surface-variant)]" />
        </button>

        <div className="space-y-2.5 p-4">
          <div className="flex items-center justify-between gap-3">
            <div className="min-w-0 flex-1">
              <div className="flex items-center gap-2">
                <span className="text-sm font-semibold text-[var(--md-on-surface)]">
                  অনলাইন মোড
                </span>
                {!preferOfflineMode && !aiModeStatus.isSignedIn && (
                  <span className="text-[11px] font-semibold text-[var(--md-secondary)]">
                    · সাইন-ইন প্রয়োজন
                  </span>
                )}
              </div>
              <div className="text-xs text-[var(--md-on-surface-variant)]">
                চালু করলে Google সাইন-ইন ও AI ফিচার সক্রিয় হবে এবং অফলাইন মোড বন্ধ হবে
              </div>
            </div>
            <button
              type="button"
              role="switch"
              aria-checked={!preferOfflineMode}
              disabled={authActionBusy}
              data-testid="settings_online_switch"
              onClick={() => {
                void setOnlineMode(preferOfflineMode);
              }}
              className={`relative inline-flex h-6 w-11 shrink-0 items-center rounded-full transition disabled:opacity-50 cursor-pointer ${
                !preferOfflineMode ? 'bg-[var(--md-primary)]' : 'bg-[var(--md-outline)]/60'
              }`}
            >
              <span
                className={`inline-block h-4 w-4 transform rounded-full bg-white transition ${
                  !preferOfflineMode ? 'translate-x-6' : 'translate-x-1'
                }`}
              />
            </button>
          </div>

          {!preferOfflineMode && !aiModeStatus.isSignedIn && (
            <button
              type="button"
              disabled={authActionBusy}
              onClick={() => void signInWithGoogle()}
              className="inline-flex items-center justify-center rounded-xl bg-[var(--md-primary-container)] px-3 py-1.5 text-xs font-semibold text-[var(--md-on-primary-container)] disabled:opacity-50 cursor-pointer"
            >
              {authActionBusy ? 'সাইন-ইন হচ্ছে...' : 'Google অ্যাকাউন্ট দিয়ে সাইন-ইন করুন'}
            </button>
          )}

          {authError && (
            <div className="flex items-center justify-between gap-2 rounded-xl bg-[var(--md-error-container)] px-3 py-2 text-xs text-[var(--md-error)]">
              <span>{authError}</span>
              <button
                type="button"
                onClick={clearAuthError}
                className="shrink-0 font-bold underline cursor-pointer"
              >
                বন্ধ
              </button>
            </div>
          )}
        </div>

        <div className="flex items-center justify-between gap-3 p-4">
          <div className="min-w-0 flex-1">
            <div className="text-sm font-semibold text-[var(--md-on-surface)]">
              অফলাইন মোড
            </div>
            <div className="text-xs text-[var(--md-on-surface-variant)]">
              চালু রাখলে কোনো AI অনুরোধ পাঠানো হবে না এবং অনলাইন মোড বন্ধ হবে
            </div>
          </div>
          <button
            type="button"
            role="switch"
            aria-checked={preferOfflineMode}
            disabled={authActionBusy}
            data-testid="settings_offline_switch"
            onClick={() => {
              void setOfflineMode(!preferOfflineMode);
            }}
            className={`relative inline-flex h-6 w-11 shrink-0 items-center rounded-full transition disabled:opacity-50 cursor-pointer ${
              preferOfflineMode ? 'bg-[var(--md-primary)]' : 'bg-[var(--md-outline)]/60'
            }`}
          >
            <span
              className={`inline-block h-4 w-4 transform rounded-full bg-white transition ${
                preferOfflineMode ? 'translate-x-6' : 'translate-x-1'
              }`}
            />
          </button>
        </div>
      </section>

      {/* Backup & Export */}
      <SectionHeaderRow icon={CloudUpload} title="অফলাইন ব্যাকআপ ও এক্সপোর্ট" />
      <section className="space-y-3 rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-4">
        <p className="text-xs leading-relaxed text-[var(--md-on-surface-variant)]">
          আপনার বিষয়, অধ্যায়, নোট, ফ্ল্যাশকার্ড এবং প্র্যাকটিস প্রশ্নসমূহ JSON ফাইল হিসেবে সংরক্ষণ বা পুনরুদ্ধার করুন।
        </p>

        <div className="flex flex-wrap gap-2">
          <button
            type="button"
            data-testid="settings_export_json_button"
            onClick={handleExportJson}
            className="inline-flex flex-1 items-center justify-center gap-1.5 rounded-xl bg-[var(--md-primary-container)] px-3 py-2 text-xs font-semibold text-[var(--md-on-primary-container)] hover:opacity-90 cursor-pointer"
          >
            <CloudUpload className="h-4 w-4" />
            <span>ব্যাকআপ ডাউনলোড (.json)</span>
          </button>
          <button
            type="button"
            data-testid="settings_import_json_button"
            onClick={() => fileInputRef.current?.click()}
            className="inline-flex flex-1 items-center justify-center gap-1.5 rounded-xl border border-[var(--md-outline)] px-3 py-2 text-xs font-semibold text-[var(--md-primary)] hover:bg-[var(--md-surface-variant)]/40 cursor-pointer"
          >
            <CloudDownload className="h-4 w-4" />
            <span>ব্যাকআপ পুনরুদ্ধার</span>
          </button>
          <input
            ref={fileInputRef}
            type="file"
            accept=".json,application/json,text/plain"
            onChange={handleFileChange}
            className="hidden"
          />
        </div>

        <div className="flex flex-wrap gap-2">
          <button
            type="button"
            onClick={handleExportNotesTxt}
            className="inline-flex flex-1 items-center justify-center gap-1.5 rounded-xl border border-[var(--md-outline)] px-3 py-2 text-xs font-semibold text-[var(--md-on-surface)] hover:bg-[var(--md-surface-variant)]/40 cursor-pointer"
          >
            <Download className="h-4 w-4" />
            <span>নোট এক্সপোর্ট (.txt)</span>
          </button>
          <button
            type="button"
            onClick={handleShareNotes}
            className="inline-flex flex-1 items-center justify-center gap-1.5 rounded-xl border border-[var(--md-outline)] px-3 py-2 text-xs font-semibold text-[var(--md-on-surface)] hover:bg-[var(--md-surface-variant)]/40 cursor-pointer"
          >
            <Share2 className="h-4 w-4" />
            <span>নোট শেয়ার / কপি</span>
          </button>
        </div>

        <div className="flex flex-wrap items-center justify-between gap-3 border-t border-[var(--md-outline-variant)] pt-2.5">
          <button
            type="button"
            data-testid="settings_refresh_app_button"
            disabled={isRefreshingApp}
            onClick={() => void refreshApp(true)}
            className="inline-flex items-center gap-1.5 text-xs font-semibold text-[var(--md-primary)] hover:underline disabled:opacity-50 cursor-pointer"
          >
            <RefreshCw className={`h-3.5 w-3.5 ${isRefreshingApp ? 'animate-spin' : ''}`} />
            <span>অ্যাপ রিফ্রেশ করুন (ডেটা অক্ষুণ্ণ রেখে)</span>
          </button>

          <button
            type="button"
            onClick={() => setShowResetConfirm(true)}
            className="inline-flex items-center gap-1.5 text-xs font-semibold text-[var(--md-error)] hover:underline cursor-pointer"
          >
            <RotateCcw className="h-3.5 w-3.5" />
            <span>প্রাথমিক নমুনা কারিকুলাম রিসেট করুন</span>
          </button>
        </div>

        {backupFeedbackState.status === 'success' && (
          <div className="flex items-center justify-between gap-2 rounded-xl bg-[var(--md-primary-container)] px-3 py-2 text-xs font-medium text-[var(--md-on-primary-container)]">
            <span>{backupFeedbackState.data}</span>
            <button
              type="button"
              onClick={clearBackupFeedback}
              className="font-bold underline cursor-pointer"
            >
              ঠিক আছে
            </button>
          </div>
        )}

        {backupFeedbackState.status === 'error' && (
          <div className="flex items-center justify-between gap-2 rounded-xl bg-[var(--md-error-container)] px-3 py-2 text-xs font-medium text-[var(--md-error)]">
            <span>{backupFeedbackState.message}</span>
            <button
              type="button"
              onClick={clearBackupFeedback}
              className="font-bold underline cursor-pointer"
            >
              বন্ধ
            </button>
          </div>
        )}
      </section>

      <StudyGoalDialog
        open={showGoalDialog}
        currentTargetDays={targetDays}
        currentIntensity={dailyIntensity}
        remainingChaptersCount={remainingChapters}
        onDismiss={() => setShowGoalDialog(false)}
        onSaveTargetDays={setTargetDays}
        onSelectIntensity={setDailyIntensity}
      />

      {showResetConfirm && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4 backdrop-blur-xs"
          onClick={() => setShowResetConfirm(false)}
        >
          <div
            className="w-full max-w-sm rounded-3xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-5 shadow-xl"
            onClick={(e) => e.stopPropagation()}
          >
            <h3 className="text-base font-bold text-[var(--md-on-surface)]">
              নমুনা কারিকুলাম রিসেট করবেন?
            </h3>
            <p className="mt-2 text-xs leading-relaxed text-[var(--md-on-surface-variant)]">
              এটি করলে আপনার বর্তমান সব কাস্টম বিষয়, নোট, ফ্ল্যাশকার্ড এবং অগ্রগতি মুছে প্রাথমিক ১২টি HSC বিষয় পুনরায় লোড হবে। আগে ব্যাকআপ ডাউনলোড করে নেওয়া ভালো।
            </p>
            <div className="mt-4 flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setShowResetConfirm(false)}
                className="rounded-xl px-3.5 py-2 text-xs font-semibold text-[var(--md-on-surface-variant)] hover:bg-[var(--md-surface-variant)] cursor-pointer"
              >
                বাতিল
              </button>
              <button
                type="button"
                onClick={() => {
                  resetStarterCurriculum();
                  setShowResetConfirm(false);
                }}
                className="rounded-xl bg-[var(--md-error)] px-3.5 py-2 text-xs font-semibold text-white cursor-pointer"
              >
                হ্যাঁ, রিসেট করুন
              </button>
            </div>
          </div>
        </div>
      )}

      <StudyInfoDialog
        open={showInfoDialog}
        title="StudyHub সেটিংস তথ্য"
        items={[
          [
            'স্থানীয় সংরক্ষণ',
            'আপনার সকল বিষয়, অধ্যায়, নোট এবং অগ্রগতি সরাসরি আপনার ব্রাউজারের স্থানীয় স্টোরেজে সংরক্ষিত থাকে।',
          ],
          [
            'সার্ভারভিত্তিক AI মোড',
            'সার্ভারে Gemini কনফিগার করা থাকলে AI মোড কাজ করে। সম্পূর্ণ অফলাইন সুইচ চালু করলে কোনো AI অনুরোধ পাঠানো হবে না।',
          ],
          [
            'ব্যাকআপ ও পোর্টেবিলিটি',
            'যেকোনো সময় আপনার সব ডেটা JSON ফাইলে ডাউনলোড করে রেখে অন্য ব্রাউজার বা ডিভাইসে পুনরুদ্ধার করতে পারবেন।',
          ],
        ]}
        onDismiss={() => setShowInfoDialog(false)}
      />
    </div>
  );
}
