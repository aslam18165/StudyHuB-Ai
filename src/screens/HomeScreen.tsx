import React, { useEffect, useRef, useState } from 'react';
import {
  AlertTriangle,
  BarChart3,
  BookOpen,
  Bookmark,
  CheckCircle2,
  Circle,
  Contrast,
  Edit3,
  HelpCircle,
  Info,
  Loader2,
  Moon,
  MoreVertical,
  RefreshCw,
  Search,
  Sparkles,
  Sun,
  Target,
  TrendingUp,
} from 'lucide-react';
import {
  ChapterPriorityBadge,
  EmptyStateCard,
  LabeledProgressBar,
  ModeStatusPill,
  PaperBadge,
  SectionHeaderRow,
  StudyGoalDialog,
  StudyInfoDialog,
  SubjectProgressRingCard,
  WeeklyStreakStripCard,
} from '../components/StudyComponents';
import { useStudyHub } from '../context/StudyHubContext';
import {
  DAILY_INTENSITY_META,
  FOCUS_PROBLEM_LABELS,
  FocusProblemType,
  THEME_MODE_LABELS,
} from '../types/study';
import { toBanglaDigits } from '../utils/guidanceEngine';

export function HomeScreen() {
  const {
    themeMode,
    cycleThemeMode,
    dailyIntensity,
    targetDays,
    aiModeStatus,
    subjectsWithStats,
    summaryStats,
    dailyStudyGuidance,
    focusProblems,
    studyStreakSummary,
    dailyAiInsightState,
    setDailyIntensity,
    setTargetDays,
    toggleChapterCompleted,
    requestDailyAiInsight,
    dismissDailyAiInsight,
    authActionBusy,
    authError,
    clearAuthError,
    isRefreshingApp,
    refreshApp,
    signInWithGoogle,
    pushRoute,
    navigateTopLevel,
  } = useStudyHub();

  const [showGoalDialog, setShowGoalDialog] = useState(false);
  const [showInfoDialog, setShowInfoDialog] = useState(false);
  const [menuOpen, setMenuOpen] = useState(false);
  const menuContainerRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    if (!menuOpen) return;
    const handlePointerDown = (event: MouseEvent | TouchEvent) => {
      if (
        menuContainerRef.current &&
        !menuContainerRef.current.contains(event.target as Node)
      ) {
        setMenuOpen(false);
      }
    };
    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        setMenuOpen(false);
      }
    };
    document.addEventListener('mousedown', handlePointerDown);
    document.addEventListener('touchstart', handlePointerDown);
    document.addEventListener('keydown', handleKeyDown);
    return () => {
      document.removeEventListener('mousedown', handlePointerDown);
      document.removeEventListener('touchstart', handlePointerDown);
      document.removeEventListener('keydown', handleKeyDown);
    };
  }, [menuOpen]);

  const ThemeModeIcon =
    themeMode === 'SYSTEM' ? Contrast : themeMode === 'LIGHT' ? Sun : Moon;

  const remainingChapters = Math.max(
    0,
    summaryStats.totalChapters - summaryStats.completedChapters,
  );
  const goalLabel =
    targetDays !== null
      ? `${toBanglaDigits(targetDays)} দিনের লক্ষ্য`
      : DAILY_INTENSITY_META[dailyIntensity].labelBn;

  return (
    <div className="mx-auto w-full max-w-4xl space-y-4 px-4 pt-3 pb-28 md:px-6 md:pb-10">
      {/* Top Bar */}
      <header className="flex items-center justify-between gap-2 py-1">
        <div className="flex min-w-0 items-center gap-2.5">
          <img
            src="/images/studyhub_logo.jpg"
            alt="StudyHub লোগো"
            className="h-9 w-9 shrink-0 rounded-xl object-cover border border-[var(--md-outline-variant)] md:hidden"
          />
          <h1 className="truncate text-xl font-bold text-[var(--md-on-surface)]">StudyHub</h1>
          <button
            type="button"
            onClick={() => pushRoute({ name: 'AI_SETTINGS' })}
            className="shrink-0 cursor-pointer"
          >
            <ModeStatusPill
              isAiReady={aiModeStatus.isAiActive}
              preferOffline={aiModeStatus.preferOfflineMode}
              isSignedIn={aiModeStatus.isSignedIn}
              providerLabel={aiModeStatus.activeProviderLabel}
            />
          </button>
        </div>

        <div className="flex shrink-0 items-center gap-2">
          <button
            type="button"
            onClick={() => pushRoute({ name: 'GLOBAL_SEARCH' })}
            aria-label="অনুসন্ধান"
            data-testid="home_search_button"
            className="inline-flex h-11 w-11 items-center justify-center rounded-full text-[var(--md-on-surface)] transition hover:bg-[var(--md-surface-variant)] cursor-pointer"
          >
            <Search className="h-5 w-5" />
          </button>

          <div ref={menuContainerRef} className="relative">
            <button
              type="button"
              data-testid="home_more_menu_button"
              aria-label="অতিরিক্ত অপশন"
              aria-haspopup="menu"
              aria-expanded={menuOpen}
              onClick={() => setMenuOpen((prev) => !prev)}
              className="inline-flex h-11 w-11 items-center justify-center rounded-full border border-[var(--md-outline-variant)]/80 bg-[var(--md-surface)] text-[var(--md-on-surface)] shadow-md shadow-black/10 transition hover:bg-[var(--md-surface-variant)]/70 dark:shadow-black/35 cursor-pointer"
            >
              <MoreVertical className="h-5 w-5" />
            </button>

            {menuOpen && (
              <div
                role="menu"
                data-testid="home_more_menu_popover"
                className="absolute right-0 top-full z-40 mt-2 w-52 origin-top-right rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-1.5 shadow-xl shadow-black/15 dark:shadow-black/45"
              >
                <button
                  type="button"
                  role="menuitem"
                  data-testid="home_menu_info_button"
                  onClick={() => {
                    setMenuOpen(false);
                    setShowInfoDialog(true);
                  }}
                  className="flex min-h-[44px] w-full items-center gap-2.5 rounded-xl px-3 py-2 text-left text-xs font-semibold text-[var(--md-on-surface)] transition hover:bg-[var(--md-surface-variant)]/65 cursor-pointer"
                >
                  <Info className="h-4 w-4 shrink-0 text-[var(--md-primary)]" />
                  <span className="whitespace-nowrap">হোম নির্দেশিকা</span>
                </button>

                <button
                  type="button"
                  role="menuitem"
                  data-testid="theme_toggle_button"
                  onClick={() => {
                    cycleThemeMode();
                  }}
                  className="flex min-h-[44px] w-full items-center justify-between gap-2 rounded-xl px-3 py-2 text-left text-xs font-semibold text-[var(--md-on-surface)] transition hover:bg-[var(--md-surface-variant)]/65 cursor-pointer"
                >
                  <span className="flex items-center gap-2.5 whitespace-nowrap">
                    <ThemeModeIcon className="h-4 w-4 shrink-0 text-[var(--md-primary)]" />
                    <span>দিন/রাত থিম</span>
                  </span>
                  <span className="text-[11px] font-medium text-[var(--md-primary)]">
                    {THEME_MODE_LABELS[themeMode]}
                  </span>
                </button>

                <button
                  type="button"
                  role="menuitem"
                  disabled={isRefreshingApp}
                  data-testid="app_refresh_button"
                  onClick={() => {
                    setMenuOpen(false);
                    void refreshApp(true);
                  }}
                  className="flex min-h-[44px] w-full items-center gap-2.5 rounded-xl px-3 py-2 text-left text-xs font-semibold text-[var(--md-on-surface)] transition hover:bg-[var(--md-surface-variant)]/65 disabled:opacity-60 cursor-pointer"
                >
                  <RefreshCw
                    className={`h-4 w-4 shrink-0 text-[var(--md-primary)] ${
                      isRefreshingApp ? 'animate-spin' : ''
                    }`}
                  />
                  <span className="whitespace-nowrap">অ্যাপ রিলোড করুন</span>
                </button>
              </div>
            )}
          </div>
        </div>
      </header>

      {/* Unified Today Goal & Overall Progress Card */}
      <section className="rounded-3xl bg-[var(--md-primary-container)]/75 p-4 text-[var(--md-on-surface)] shadow-xs">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div className="flex items-center gap-2">
            <Target className="h-5 w-5 text-[var(--md-primary)]" />
            <span className="text-base font-bold text-[var(--md-on-primary-container)]">
              আজকের লক্ষ্য ও অগ্রগতি
            </span>
          </div>
          <button
            type="button"
            data-testid="home_goal_chip"
            onClick={() => setShowGoalDialog(true)}
            className="inline-flex items-center gap-1.5 rounded-full bg-[var(--md-surface)] px-3 py-1.5 text-xs font-semibold text-[var(--md-primary)] shadow-2xs transition hover:opacity-90 cursor-pointer"
          >
            <span>{goalLabel}</span>
            <Edit3 className="h-3.5 w-3.5" />
          </button>
        </div>

        <p className="mt-2 text-xs leading-relaxed text-[var(--md-on-primary-container)]">
          {dailyStudyGuidance.summaryBn}
        </p>

        {dailyStudyGuidance.dailyPaceNoteBn && (
          <p className="mt-1 text-xs font-medium text-[var(--md-primary)]">
            {dailyStudyGuidance.dailyPaceNoteBn}
          </p>
        )}

        <div className="mt-3">
          <LabeledProgressBar
            progress={summaryStats.overallProgressFraction}
            percent={summaryStats.overallPercent}
            label={`সম্পন্ন অধ্যায়: ${toBanglaDigits(summaryStats.completedChapters)}/${toBanglaDigits(summaryStats.totalChapters)} • টপিক: ${toBanglaDigits(summaryStats.completedTopics)}/${toBanglaDigits(summaryStats.totalTopics)}`}
          />
        </div>
      </section>

      {/* Weekly Streak Strip Card */}
      <WeeklyStreakStripCard streak={studyStreakSummary} />

      {/* Revision Quiz Banner */}
      <button
        type="button"
        data-testid="home_revision_quiz_banner"
        onClick={() => pushRoute({ name: 'REVISION_QUIZ' })}
        className="flex w-full items-center gap-3 rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-tertiary-container)]/55 p-3.5 text-left transition hover:border-[var(--md-primary)]/50 cursor-pointer"
      >
        <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-[var(--md-tertiary-container)] text-[var(--md-on-tertiary-container)]">
          <HelpCircle className="h-5 w-5" />
        </div>
        <div className="min-w-0 flex-1">
          <div className="text-sm font-bold text-[var(--md-on-surface)]">
            অধ্যায়ভিত্তিক কুইজ ও রিভিশন
          </div>
          <div className="text-xs text-[var(--md-on-surface-variant)]">
            অধ্যায়ে সংরক্ষিত প্রশ্ন, ভুল MCQ, বুকমার্ক ও ফ্ল্যাশকার্ড অনুশীলন করুন
          </div>
        </div>
        <span className="shrink-0 text-xs font-bold text-[var(--md-primary)]">শুরু করুন</span>
      </button>

      {/* Subject Progress Carousel */}
      {subjectsWithStats.length > 0 && (
        <section className="space-y-2.5">
          <SectionHeaderRow
            icon={BarChart3}
            title="বিষয়ভিত্তিক অগ্রগতি"
            actionLabel="সব দেখুন"
            onActionClick={() => navigateTopLevel('SUBJECTS')}
            actionTestTag="home_view_all_subjects"
          />
          <div className="flex gap-2.5 overflow-x-auto pb-1">
            {subjectsWithStats.map((stat) => (
              <SubjectProgressRingCard
                key={stat.subject.id}
                item={stat}
                onClick={() => pushRoute({ name: 'SUBJECT_DETAILS', subjectId: stat.subject.id })}
              />
            ))}
          </div>
        </section>
      )}

      {/* Today's Actionable Chapters */}
      <section className="space-y-2.5">
        <SectionHeaderRow
          icon={TrendingUp}
          title="আজকের পড়ার অধ্যায়"
          badgeText={`${toBanglaDigits(dailyStudyGuidance.recommendations.length)}টি প্রস্তাবনা`}
        />

        {dailyStudyGuidance.isAllCompleted || dailyStudyGuidance.recommendations.length === 0 ? (
          <EmptyStateCard
            icon={CheckCircle2}
            title="সব নির্ধারিত অধ্যায় সম্পন্ন!"
            subtitle="আপনার বর্তমান সিলেবাসের অধ্যায়গুলো সম্পন্ন হয়েছে। নতুন টপিক যোগ বা রিভিশন শুরু করতে পারেন।"
          />
        ) : (
          <div className="space-y-2.5">
            {dailyStudyGuidance.recommendations.map((rec) => (
              <div
                key={rec.chapterId}
                data-testid={`home_rec_chapter_${rec.chapterId}`}
                onClick={() => pushRoute({ name: 'CHAPTER_DETAILS', chapterId: rec.chapterId })}
                className="flex cursor-pointer items-center gap-3 rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-3.5 transition hover:border-[var(--md-primary)]/50"
              >
                <div className="min-w-0 flex-1 space-y-1">
                  <div className="flex flex-wrap items-center gap-1.5">
                    <span className="truncate text-xs font-semibold text-[var(--md-primary)]">
                      {rec.subjectNameBn}
                    </span>
                    <PaperBadge label={rec.paperLabel} />
                    <ChapterPriorityBadge priorityLevel={rec.priorityLevel} />
                    {rec.isBookmarked && (
                      <Bookmark className="h-3.5 w-3.5 fill-current text-[var(--md-primary)]" />
                    )}
                  </div>
                  <div className="text-sm font-bold text-[var(--md-on-surface)]">
                    অধ্যায় {toBanglaDigits(rec.chapterNumber)}: {rec.chapterTitleBn}
                  </div>
                  {rec.pendingTopicTitles.length > 0 && (
                    <div className="line-clamp-1 text-xs text-[var(--md-on-surface-variant)]">
                      বাকি টপিক: {rec.pendingTopicTitles.join(', ')}
                    </div>
                  )}
                  <div className="text-[11px] font-medium text-[var(--md-secondary)]">
                    {rec.reasonBn}
                  </div>
                </div>

                <button
                  type="button"
                  onClick={(e) => {
                    e.stopPropagation();
                    toggleChapterCompleted(rec.chapterId, true);
                  }}
                  aria-label="অধ্যায় সম্পন্ন চিহ্নিত করুন"
                  className="shrink-0 rounded-full p-1.5 text-[var(--md-outline)] hover:bg-[var(--md-surface-variant)] hover:text-[var(--md-primary)] cursor-pointer"
                >
                  <Circle className="h-5 w-5" />
                </button>
              </div>
            ))}
          </div>
        )}
      </section>

      {/* Compact AI Strategy Insight Card */}
      <section className="rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface-variant)]/45 p-3.5 space-y-2.5">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div className="flex items-center gap-2">
            <Sparkles className="h-4 w-4 text-[var(--md-primary)]" />
            <span className="text-sm font-bold text-[var(--md-on-surface)]">AI অধ্যয়ন কৌশল</span>
          </div>
          {aiModeStatus.isAiActive ? (
            <button
              type="button"
              data-testid="request_daily_ai_insight_button"
              disabled={dailyAiInsightState.status === 'loading'}
              onClick={() => requestDailyAiInsight(false)}
              className="rounded-xl bg-[var(--md-primary)] px-3 py-1.5 text-xs font-semibold text-[var(--md-on-primary)] disabled:opacity-50 cursor-pointer"
            >
              {dailyAiInsightState.status === 'loading' ? 'তৈরি হচ্ছে...' : 'পরামর্শ নিন'}
            </button>
          ) : !aiModeStatus.preferOfflineMode && !aiModeStatus.isSignedIn ? (
            <button
              type="button"
              data-testid="home_google_sign_in_button"
              disabled={authActionBusy}
              onClick={() => void signInWithGoogle()}
              className="rounded-xl bg-[var(--md-primary)] px-3 py-1.5 text-xs font-semibold text-[var(--md-on-primary)] disabled:opacity-50 cursor-pointer"
            >
              {authActionBusy ? 'সাইন-ইন হচ্ছে...' : 'Google সাইন-ইন'}
            </button>
          ) : (
            <button
              type="button"
              onClick={() => pushRoute({ name: 'AI_SETTINGS' })}
              className="rounded-xl px-2.5 py-1 text-xs font-semibold text-[var(--md-primary)] hover:bg-[var(--md-primary-container)]/40 cursor-pointer"
            >
              {aiModeStatus.preferOfflineMode ? 'অফলাইন চালু' : 'AI মোড দেখুন'}
            </button>
          )}
        </div>

        {authError && !aiModeStatus.isSignedIn && !aiModeStatus.preferOfflineMode && (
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

        {dailyAiInsightState.status === 'idle' && (
          <p className="text-xs text-[var(--md-on-surface-variant)]">
            {aiModeStatus.isAiActive
              ? 'সার্ভারভিত্তিক Gemini AI থেকে আজকের পড়ার ধারাবাহিকতা অনুযায়ী সংক্ষিপ্ত কৌশল নিন।'
              : aiModeStatus.preferOfflineMode
                ? 'অফলাইন মোড চালু আছে। উপরের স্থানীয় গাইড কার্ড অনুযায়ী পড়া চালিয়ে যান।'
                : !aiModeStatus.isSignedIn
                  ? 'AI পড়ার পরামর্শ ব্যবহার করতে Google অ্যাকাউন্ট দিয়ে সাইন-ইন করুন। সব স্থানীয় ফিচার অফলাইনে সচল আছে।'
                  : 'সার্ভারে GEMINI_API_KEY সেট করা নেই। AI পরামর্শ চালু করতে Settings > Secrets প্যানেলে GEMINI_API_KEY যোগ করুন।'}
          </p>
        )}

        {dailyAiInsightState.status === 'loading' && (
          <div className="flex items-center gap-2 text-xs text-[var(--md-on-surface-variant)]">
            <Loader2 className="h-4 w-4 animate-spin text-[var(--md-primary)]" />
            <span>AI পরামর্শ তৈরি করা হচ্ছে...</span>
          </div>
        )}

        {dailyAiInsightState.status === 'success' && (
          <div className="space-y-1.5">
            <div className="whitespace-pre-line text-xs leading-relaxed text-[var(--md-on-surface)]">
              {dailyAiInsightState.data}
            </div>
            <div className="flex justify-end gap-3">
              <button
                type="button"
                onClick={() => requestDailyAiInsight(true)}
                className="text-xs font-semibold text-[var(--md-secondary)] cursor-pointer"
              >
                নতুন করে আনুন
              </button>
              <button
                type="button"
                onClick={dismissDailyAiInsight}
                className="text-xs font-semibold text-[var(--md-primary)] cursor-pointer"
              >
                বন্ধ করুন
              </button>
            </div>
          </div>
        )}

        {dailyAiInsightState.status === 'error' && (
          <p className="text-xs text-[var(--md-error)]">{dailyAiInsightState.message}</p>
        )}
      </section>

      {/* Focus Problems Section */}
      <section className="space-y-2.5">
        <SectionHeaderRow
          icon={AlertTriangle}
          title="আমার সমস্যাসমূহ"
          badgeText={
            focusProblems.length > 0 ? `${toBanglaDigits(focusProblems.length)}টি` : undefined
          }
        />

        {focusProblems.length === 0 ? (
          <EmptyStateCard
            icon={BookOpen}
            title="বিশেষ কোনো বকেয়া সমস্যা নেই"
            subtitle="অসমাপ্ত বা বুকমার্ক করা অধ্যায় থাকলে তা এখানে অগ্রাধিকার হিসেবে দেখাবে।"
          />
        ) : (
          <div className="space-y-2">
            {focusProblems.map((problem) => (
              <ProblemFocusCard
                key={problem.id}
                type={problem.type}
                subjectNameBn={problem.subjectNameBn}
                paperLabel={problem.paperLabel}
                chapterNumber={problem.chapterNumber}
                chapterTitleBn={problem.chapterTitleBn}
                detailBn={problem.detailBn}
                onClick={() => pushRoute({ name: 'CHAPTER_DETAILS', chapterId: problem.chapterId })}
              />
            ))}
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

      <StudyInfoDialog
        open={showInfoDialog}
        title="হোম ড্যাশবোর্ড নির্দেশিকা"
        items={[
          [
            'আজকের লক্ষ্য ও অগ্রগতি',
            'ডানদিকের চিপে ট্যাপ করে নির্দিষ্ট দিন সংখ্যা বা দৈনিক পড়ার গতি নির্ধারণ করুন। এটি আপনার পড়ার স্থানীয় অগ্রগতির সাথে স্বয়ংক্রিয়ভাবে মানিয়ে নেয়।',
          ],
          [
            'বিষয়ভিত্তিক অগ্রগতি',
            'যেকোনো বিষয়ের প্রোগ্রেস রিং কার্ডে ট্যাপ করলে সরাসরি সেই বিষয়ের অধ্যায়সমূহ খুলবে।',
          ],
          [
            'আমার সমস্যাসমূহ',
            'চলমান অসমাপ্ত অধ্যায়, বুকমার্ক করা পড়া বা টপিকবিহীন অধ্যায় এখানে আলাদাভাবে চিহ্নিত করা থাকে।',
          ],
          [
            'AI ও অফলাইন মোড',
            'AI পুরোপুরি ঐচ্ছিক এবং সার্ভার থেকে পরিচালিত হয়। অফলাইনেও সব পড়ার তালিকা, নোট ও কুইজ কাজ করে।',
          ],
        ]}
        onDismiss={() => setShowInfoDialog(false)}
      />
    </div>
  );
}

function ProblemFocusCard({
  type,
  subjectNameBn,
  paperLabel,
  chapterNumber,
  chapterTitleBn,
  detailBn,
  onClick,
}: {
  type: FocusProblemType;
  subjectNameBn: string;
  paperLabel: string;
  chapterNumber: number;
  chapterTitleBn: string;
  detailBn: string;
  onClick: () => void;
}) {
  return (
    <button
      type="button"
      onClick={onClick}
      className="flex w-full items-center gap-3 rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-3.5 text-left transition hover:border-[var(--md-primary)]/50 cursor-pointer"
    >
      <div className="min-w-0 flex-1 space-y-1">
        <div className="flex flex-wrap items-center gap-1.5">
          <span className="rounded-lg bg-[var(--md-tertiary-container)] px-2 py-0.5 text-[11px] font-semibold text-[var(--md-on-tertiary-container)]">
            {FOCUS_PROBLEM_LABELS[type]}
          </span>
          <span className="truncate text-xs text-[var(--md-on-surface-variant)]">
            {subjectNameBn} ({paperLabel})
          </span>
        </div>
        <div className="text-sm font-semibold text-[var(--md-on-surface)]">
          অধ্যায় {toBanglaDigits(chapterNumber)}: {chapterTitleBn}
        </div>
        <div className="text-xs text-[var(--md-secondary)]">{detailBn}</div>
      </div>
      <BookOpen className="h-4 w-4 shrink-0 text-[var(--md-primary)]" />
    </button>
  );
}
