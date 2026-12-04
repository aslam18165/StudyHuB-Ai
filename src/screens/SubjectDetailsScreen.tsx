import React, { useMemo, useState } from 'react';
import {
  BookOpen,
  Bookmark,
  Check,
  CheckCircle2,
  Circle,
  Edit3,
  Loader2,
  Plus,
  Search,
  Sparkles,
  Trash2,
  X,
} from 'lucide-react';
import {
  BackNavigationButton,
  ChapterPriorityBadge,
  EmptyStateCard,
  InfoIconButton,
  LabeledProgressBar,
  PaperBadge,
  StudyInfoDialog,
  VerificationBadge,
} from '../components/StudyComponents';
import { useStudyHub } from '../context/StudyHubContext';
import { ChapterEntity, ChapterPriority } from '../types/study';
import { toBanglaDigits } from '../utils/guidanceEngine';

export function SubjectDetailsScreen({ subjectId }: { subjectId: number }) {
  const {
    subjectsWithStats,
    topics,
    aiModeStatus,
    chapterSuggestionState,
    getSubjectById,
    getChaptersForSubject,
    addChapter,
    toggleChapterCompleted,
    toggleChapterBookmarked,
    deleteChapter,
    requestChapterSuggestions,
    toggleChapterDraftSelection,
    approveAndSaveChapterDrafts,
    clearChapterSuggestions,
    authActionBusy,
    authError,
    clearAuthError,
    signInWithGoogle,
    goBack,
    pushRoute,
  } = useStudyHub();

  const subject = getSubjectById(subjectId);
  const subjectChapters = getChaptersForSubject(subjectId);
  const subjectStats = subjectsWithStats.find((s) => s.subject.id === subjectId);

  const [chapterQuery, setChapterQuery] = useState('');
  const [selectedPriorityFilter, setSelectedPriorityFilter] = useState<
    'ALL' | ChapterPriority
  >('ALL');
  const [showAddDialog, setShowAddDialog] = useState(false);
  const [showInfoDialog, setShowInfoDialog] = useState(false);
  const [chapterPendingDelete, setChapterPendingDelete] = useState<ChapterEntity | null>(null);

  const scopedSuggestionState =
    chapterSuggestionState.targetId === subjectId
      ? chapterSuggestionState.state
      : { status: 'idle' as const };

  const filteredChapters = useMemo(() => {
    const q = chapterQuery.trim().toLowerCase();
    return subjectChapters.filter((chapter) => {
      const matchesPriority =
        selectedPriorityFilter === 'ALL' || chapter.priorityLevel === selectedPriorityFilter;
      const matchesQuery =
        !q ||
        chapter.titleBn.toLowerCase().includes(q) ||
        chapter.summaryBn.toLowerCase().includes(q) ||
        toBanglaDigits(chapter.chapterNumber).includes(q) ||
        String(chapter.chapterNumber).includes(q);
      return matchesPriority && matchesQuery;
    });
  }, [subjectChapters, selectedPriorityFilter, chapterQuery]);

  if (!subject) {
    return (
      <div className="mx-auto w-full max-w-3xl space-y-4 px-4 pt-3">
        <div className="flex items-center gap-2">
          <BackNavigationButton onClick={goBack} />
          <h1 className="text-lg font-bold text-[var(--md-on-surface)]">বিষয়ের বিবরণ</h1>
        </div>
        <EmptyStateCard
          icon={BookOpen}
          title="বিষয় পাওয়া যায়নি"
          subtitle="সম্ভবত বিষয়টি মুছে ফেলা হয়েছে।"
        />
      </div>
    );
  }

  return (
    <div className="relative mx-auto w-full max-w-4xl space-y-4 px-4 pt-3 pb-28 md:px-6 md:pb-12">
      {/* Top Bar */}
      <header className="flex items-center justify-between gap-2 pt-1">
        <div className="flex min-w-0 items-center gap-2">
          <BackNavigationButton onClick={goBack} />
          <div className="min-w-0">
            <h1 className="truncate text-lg font-bold text-[var(--md-on-surface)]">
              {subject.nameBn}
            </h1>
            <div className="flex items-center gap-2">
              <PaperBadge label={subject.paperLabel} />
              <span className="truncate text-xs text-[var(--md-on-surface-variant)]">
                {subject.category} • {subject.codeLabel}
              </span>
            </div>
          </div>
        </div>
        <InfoIconButton onClick={() => setShowInfoDialog(true)} label="অধ্যায় তালিকা তথ্য" />
      </header>

      {/* Summary & Progress Card */}
      <section className="space-y-3 rounded-3xl bg-[var(--md-primary-container)]/75 p-4 text-[var(--md-on-surface)]">
        <LabeledProgressBar
          progress={subjectStats?.progressFraction ?? 0}
          percent={subjectStats?.progressPercent ?? 0}
          label={`অধ্যায় সম্পন্ন: ${toBanglaDigits(subjectStats?.completedChapters ?? 0)}/${toBanglaDigits(subjectStats?.totalChapters ?? subjectChapters.length)} • টপিক: ${toBanglaDigits(subjectStats?.completedTopics ?? 0)}/${toBanglaDigits(subjectStats?.totalTopics ?? 0)}`}
        />
        <div className="flex flex-wrap gap-2">
          <button
            type="button"
            data-testid="subject_open_syllabus_button"
            onClick={() => pushRoute({ name: 'SYLLABUS', initialSubjectId: subject.id })}
            className="inline-flex flex-1 items-center justify-center rounded-xl border border-[var(--md-outline)] bg-[var(--md-surface)] px-3 py-2 text-xs font-semibold text-[var(--md-primary)] hover:opacity-90 cursor-pointer"
          >
            সিলেবাস দেখুন
          </button>
          <button
            type="button"
            onClick={() => pushRoute({ name: 'REVISION_QUIZ', initialSubjectId: subject.id })}
            className="inline-flex flex-1 items-center justify-center rounded-xl bg-[var(--md-surface)] px-3 py-2 text-xs font-semibold text-[var(--md-on-surface)] hover:opacity-90 cursor-pointer"
          >
            অধ্যায়ভিত্তিক কুইজ
          </button>
        </div>
      </section>

      {/* Search & Priority Filters */}
      <div className="space-y-2.5">
        <div className="relative">
          <Search className="pointer-events-none absolute top-1/2 left-3.5 h-4 w-4 -translate-y-1/2 text-[var(--md-on-surface-variant)]" />
          <input
            type="text"
            value={chapterQuery}
            onChange={(e) => setChapterQuery(e.target.value)}
            placeholder="অধ্যায়ের নাম বা নম্বর খুঁজুন..."
            className="w-full rounded-2xl border border-[var(--md-outline)] bg-[var(--md-surface)] py-2.5 pr-9 pl-10 text-sm text-[var(--md-on-surface)] outline-none focus:border-[var(--md-primary)]"
          />
          {chapterQuery && (
            <button
              type="button"
              onClick={() => setChapterQuery('')}
              className="absolute top-1/2 right-2.5 -translate-y-1/2 rounded-full p-1 text-[var(--md-on-surface-variant)] hover:bg-[var(--md-surface-variant)] cursor-pointer"
            >
              <X className="h-4 w-4" />
            </button>
          )}
        </div>

        <div className="flex flex-wrap gap-2">
          {(
            [
              { key: 'ALL', label: 'সব অধ্যায়' },
              { key: 'BOARD_FOCUS', label: 'বোর্ড ফোকাস' },
              { key: 'IMPORTANT', label: 'গুরুত্বপূর্ণ' },
            ] as const
          ).map((f) => {
            const active = selectedPriorityFilter === f.key;
            return (
              <button
                key={f.key}
                type="button"
                onClick={() => setSelectedPriorityFilter(f.key)}
                className={`rounded-xl border px-3 py-1.5 text-xs font-semibold transition cursor-pointer ${
                  active
                    ? 'border-[var(--md-primary)] bg-[var(--md-primary-container)] text-[var(--md-on-primary-container)]'
                    : 'border-[var(--md-outline)] text-[var(--md-on-surface-variant)]'
                }`}
              >
                {f.label}
              </button>
            );
          })}
        </div>
      </div>

      {/* Chapters List */}
      {filteredChapters.length === 0 ? (
        <EmptyStateCard
          icon={BookOpen}
          title="কোনো অধ্যায় পাওয়া যায়নি"
          subtitle="ফিল্টার পরিবর্তন করুন অথবা '+' বোতামে ক্লিক করে নতুন অধ্যায় যোগ করুন।"
        />
      ) : (
        <div className="space-y-2.5">
          {filteredChapters.map((chapter) => {
            const chapterTopics = topics.filter((t) => t.chapterId === chapter.id);
            const completedTopicCount = chapterTopics.filter((t) => t.isCompleted).length;
            return (
              <div
                key={chapter.id}
                data-testid={`chapter_card_${chapter.id}`}
                onClick={() => pushRoute({ name: 'CHAPTER_DETAILS', chapterId: chapter.id })}
                className="cursor-pointer space-y-2 rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-4 transition hover:border-[var(--md-primary)]/50"
              >
                <div className="flex items-start gap-3">
                  <button
                    type="button"
                    aria-label={chapter.isCompleted ? 'অসমাপ্ত করুন' : 'সম্পন্ন চিহ্নিত করুন'}
                    onClick={(e) => {
                      e.stopPropagation();
                      toggleChapterCompleted(chapter.id, !chapter.isCompleted);
                    }}
                    className="mt-0.5 shrink-0 text-[var(--md-primary)] cursor-pointer"
                  >
                    {chapter.isCompleted ? (
                      <CheckCircle2 className="h-5 w-5" />
                    ) : (
                      <Circle className="h-5 w-5 text-[var(--md-outline)]" />
                    )}
                  </button>

                  <div className="min-w-0 flex-1 space-y-1">
                    <div className="text-sm font-bold text-[var(--md-on-surface)]">
                      অধ্যায় {toBanglaDigits(chapter.chapterNumber)}: {chapter.titleBn}
                    </div>
                    {chapter.summaryBn && (
                      <p className="line-clamp-2 text-xs text-[var(--md-on-surface-variant)]">
                        {chapter.summaryBn}
                      </p>
                    )}
                  </div>

                  <div className="flex shrink-0 items-center gap-1">
                    <button
                      type="button"
                      aria-label="বুকমার্ক"
                      onClick={(e) => {
                        e.stopPropagation();
                        toggleChapterBookmarked(chapter.id, !chapter.isBookmarked);
                      }}
                      className="rounded-full p-1.5 text-[var(--md-primary)] hover:bg-[var(--md-surface-variant)] cursor-pointer"
                    >
                      <Bookmark
                        className={`h-4 w-4 ${chapter.isBookmarked ? 'fill-current' : 'text-[var(--md-outline)]'}`}
                      />
                    </button>
                    <button
                      type="button"
                      aria-label="অধ্যায় মুছুন"
                      onClick={(e) => {
                        e.stopPropagation();
                        setChapterPendingDelete(chapter);
                      }}
                      className="rounded-full p-1.5 text-[var(--md-error)] hover:bg-[var(--md-error-container)]/40 cursor-pointer"
                    >
                      <Trash2 className="h-4 w-4" />
                    </button>
                  </div>
                </div>

                <div className="flex flex-wrap items-center gap-2 pl-8">
                  <VerificationBadge status={chapter.verificationStatus} />
                  <ChapterPriorityBadge priorityLevel={chapter.priorityLevel} />
                  {chapterTopics.length > 0 && (
                    <span className="text-xs font-medium text-[var(--md-on-surface-variant)]">
                      টপিক: {toBanglaDigits(completedTopicCount)}/
                      {toBanglaDigits(chapterTopics.length)}
                    </span>
                  )}
                  {chapter.noteText.trim().length > 0 && (
                    <span className="inline-flex items-center gap-1 text-xs font-medium text-[var(--md-primary)]">
                      <Edit3 className="h-3 w-3" />
                      নোট আছে
                    </span>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      )}

      {/* Floating Add Chapter Button */}
      <button
        type="button"
        data-testid="add_chapter_fab"
        onClick={() => setShowAddDialog(true)}
        className="fixed right-5 bottom-6 z-20 inline-flex items-center gap-2 rounded-2xl bg-[var(--md-primary)] px-4 py-3.5 text-sm font-semibold text-[var(--md-on-primary)] shadow-lg transition hover:opacity-95 md:right-8 md:bottom-8 cursor-pointer"
      >
        <Plus className="h-5 w-5" />
        <span>নতুন অধ্যায়</span>
      </button>

      {/* Add Chapter / AI Suggestions Modal */}
      {showAddDialog && (
        <AddChapterModal
          subjectName={subject.nameBn}
          nextSuggestedNumber={
            subjectChapters.reduce((m, c) => Math.max(m, c.chapterNumber), 0) + 1
          }
          isAiAvailable={aiModeStatus.isAiActive}
          preferOfflineMode={aiModeStatus.preferOfflineMode}
          isSignedIn={aiModeStatus.isSignedIn}
          authActionBusy={authActionBusy}
          authError={authError}
          suggestionState={scopedSuggestionState}
          onDismiss={() => setShowAddDialog(false)}
          onAddManual={(num, title, summary) => {
            addChapter(subject.id, num, title, summary, 'USER_VERIFIED');
            setShowAddDialog(false);
          }}
          onRequestAiSuggestions={(hint, forceRefresh = false) =>
            requestChapterSuggestions(subject, subjectChapters, hint, forceRefresh)
          }
          onToggleDraft={(draftId) => toggleChapterDraftSelection(subject.id, draftId)}
          onApproveDrafts={() => {
            approveAndSaveChapterDrafts(subject.id);
            setShowAddDialog(false);
          }}
          onClearDrafts={clearChapterSuggestions}
          onSignInWithGoogle={() => {
            void signInWithGoogle();
          }}
          onClearAuthError={clearAuthError}
          onOpenAiSettings={() => {
            setShowAddDialog(false);
            pushRoute({ name: 'AI_SETTINGS' });
          }}
        />
      )}

      {/* Delete Confirmation Modal */}
      {chapterPendingDelete && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4 backdrop-blur-xs"
          onClick={() => setChapterPendingDelete(null)}
        >
          <div
            className="w-full max-w-sm rounded-3xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-5 shadow-xl"
            onClick={(e) => e.stopPropagation()}
          >
            <h3 className="text-base font-bold text-[var(--md-on-surface)]">
              অধ্যায়টি মুছে ফেলবেন?
            </h3>
            <p className="mt-2 text-xs text-[var(--md-on-surface-variant)]">
              “অধ্যায় {toBanglaDigits(chapterPendingDelete.chapterNumber)}:{' '}
              {chapterPendingDelete.titleBn}” এবং এর সকল টপিক, ফ্ল্যাশকার্ড ও প্রশ্ন স্থায়ীভাবে মুছে যাবে।
            </p>
            <div className="mt-4 flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setChapterPendingDelete(null)}
                className="rounded-xl px-3.5 py-2 text-xs font-semibold text-[var(--md-on-surface-variant)] hover:bg-[var(--md-surface-variant)] cursor-pointer"
              >
                বাতিল
              </button>
              <button
                type="button"
                onClick={() => {
                  deleteChapter(chapterPendingDelete.id);
                  setChapterPendingDelete(null);
                }}
                className="rounded-xl bg-[var(--md-error)] px-3.5 py-2 text-xs font-semibold text-white cursor-pointer"
              >
                মুছে ফেলুন
              </button>
            </div>
          </div>
        </div>
      )}

      <StudyInfoDialog
        open={showInfoDialog}
        title="অধ্যায়সমূহ ও অগ্রাধিকার নির্দেশিকা"
        items={[
          [
            'অধ্যায়ের অবস্থা',
            'অধ্যায়ের বাম পাশের বৃত্তে ক্লিক করে দ্রুত সম্পন্ন চিহ্নিত করতে পারেন।',
          ],
          [
            'গুরুত্ব ও বোর্ড ফোকাস',
            'যেকোনো অধ্যায়ের ভেতরে গিয়ে সেটিকে গুরুত্বপূর্ণ বা বোর্ড ফোকাস হিসেবে চিহ্নিত করা যায়।',
          ],
          [
            'নতুন অধ্যায় বা AI সাজেশন',
            "নিচের 'নতুন অধ্যায়' বোতাম থেকে নিজে অধ্যায় যোগ করতে অথবা AI দিয়ে অনুপস্থিত অধ্যায়ের খসড়া আনতে পারেন।",
          ],
        ]}
        onDismiss={() => setShowInfoDialog(false)}
      />
    </div>
  );
}

function AddChapterModal({
  subjectName,
  nextSuggestedNumber,
  isAiAvailable,
  preferOfflineMode,
  isSignedIn,
  authActionBusy,
  authError,
  suggestionState,
  onDismiss,
  onAddManual,
  onRequestAiSuggestions,
  onToggleDraft,
  onApproveDrafts,
  onClearDrafts,
  onSignInWithGoogle,
  onClearAuthError,
  onOpenAiSettings,
}: {
  subjectName: string;
  nextSuggestedNumber: number;
  isAiAvailable: boolean;
  preferOfflineMode: boolean;
  isSignedIn: boolean;
  authActionBusy: boolean;
  authError: string | null;
  suggestionState:
    | { status: 'idle' }
    | { status: 'loading' }
    | { status: 'error'; message: string }
    | {
        status: 'success';
        data: Array<{
          id: string;
          chapterNumber: number;
          titleBn: string;
          summaryBn: string;
          isSelected: boolean;
        }>;
      };
  onDismiss: () => void;
  onAddManual: (num: number, title: string, summary: string) => void;
  onRequestAiSuggestions: (hint: string, forceRefresh?: boolean) => void;
  onToggleDraft: (id: string) => void;
  onApproveDrafts: () => void;
  onClearDrafts: () => void;
  onSignInWithGoogle: () => void;
  onClearAuthError: () => void;
  onOpenAiSettings: () => void;
}) {
  const [tab, setTab] = useState<0 | 1>(0);
  const [chapterNum, setChapterNum] = useState(String(nextSuggestedNumber));
  const [title, setTitle] = useState('');
  const [summary, setSummary] = useState('');
  const [aiHint, setAiHint] = useState('');

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4 backdrop-blur-xs"
      onClick={onDismiss}
    >
      <div
        className="max-h-[90vh] w-full max-w-md overflow-y-auto rounded-3xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-5 shadow-xl"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="mb-3 flex items-center justify-between">
          <div>
            <h3 className="text-lg font-bold text-[var(--md-on-surface)]">নতুন অধ্যায় যোগ করুন</h3>
            <p className="text-xs text-[var(--md-primary)]">{subjectName}</p>
          </div>
          <button
            type="button"
            onClick={onDismiss}
            className="rounded-full p-1 text-[var(--md-on-surface-variant)] hover:bg-[var(--md-surface-variant)] cursor-pointer"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <div className="mb-4 grid grid-cols-2 gap-2">
          <button
            type="button"
            onClick={() => setTab(0)}
            className={`rounded-xl border py-2 text-xs font-semibold cursor-pointer ${
              tab === 0
                ? 'border-[var(--md-primary)] bg-[var(--md-primary-container)] text-[var(--md-on-primary-container)]'
                : 'border-[var(--md-outline)] text-[var(--md-on-surface-variant)]'
            }`}
          >
            নিজে লিখুন
          </button>
          <button
            type="button"
            onClick={() => setTab(1)}
            className={`inline-flex items-center justify-center gap-1 rounded-xl border py-2 text-xs font-semibold cursor-pointer ${
              tab === 1
                ? 'border-[var(--md-primary)] bg-[var(--md-primary-container)] text-[var(--md-on-primary-container)]'
                : 'border-[var(--md-outline)] text-[var(--md-on-surface-variant)]'
            }`}
          >
            <Sparkles className="h-3.5 w-3.5" />
            <span>AI সাজেশন</span>
          </button>
        </div>

        {tab === 0 ? (
          <div className="space-y-3">
            <div>
              <label className="mb-1 block text-xs font-medium text-[var(--md-on-surface-variant)]">
                অধ্যায় নম্বর
              </label>
              <input
                type="text"
                inputMode="numeric"
                value={chapterNum}
                onChange={(e) => setChapterNum(e.target.value.replace(/\D/g, ''))}
                className="w-full rounded-xl border border-[var(--md-outline)] bg-[var(--md-background)] px-3.5 py-2 text-sm text-[var(--md-on-surface)] outline-none focus:border-[var(--md-primary)]"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-[var(--md-on-surface-variant)]">
                অধ্যায়ের শিরোনাম
              </label>
              <input
                type="text"
                value={title}
                onChange={(e) => setTitle(e.target.value)}
                data-testid="add_chapter_title_input"
                placeholder="যেমন: ব্যাংক সমন্বয় বিবরণী"
                className="w-full rounded-xl border border-[var(--md-outline)] bg-[var(--md-background)] px-3.5 py-2 text-sm text-[var(--md-on-surface)] outline-none focus:border-[var(--md-primary)]"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-[var(--md-on-surface-variant)]">
                সংক্ষিপ্ত বিবরণ (ঐচ্ছিক)
              </label>
              <textarea
                rows={2}
                value={summary}
                onChange={(e) => setSummary(e.target.value)}
                placeholder="অধ্যায়ের মূল আলোচ্য বিষয়..."
                className="w-full rounded-xl border border-[var(--md-outline)] bg-[var(--md-background)] px-3.5 py-2 text-sm text-[var(--md-on-surface)] outline-none focus:border-[var(--md-primary)]"
              />
            </div>
            <div className="flex justify-end gap-2 pt-1">
              <button
                type="button"
                onClick={onDismiss}
                className="rounded-xl px-4 py-2 text-xs font-semibold text-[var(--md-on-surface-variant)] hover:bg-[var(--md-surface-variant)] cursor-pointer"
              >
                বাতিল
              </button>
              <button
                type="button"
                data-testid="confirm_add_chapter_button"
                disabled={!title.trim()}
                onClick={() => {
                  const n = Math.max(1, parseInt(chapterNum, 10) || nextSuggestedNumber);
                  if (title.trim()) onAddManual(n, title.trim(), summary.trim());
                }}
                className="rounded-xl bg-[var(--md-primary)] px-4 py-2 text-xs font-semibold text-[var(--md-on-primary)] disabled:opacity-40 cursor-pointer"
              >
                সংরক্ষণ করুন
              </button>
            </div>
          </div>
        ) : (
          <div className="space-y-3">
            {!isAiAvailable ? (
              <div className="space-y-2.5 rounded-2xl bg-[var(--md-secondary-container)]/40 p-3">
                <p className="text-xs text-[var(--md-on-surface)]">
                  {preferOfflineMode
                    ? 'অফলাইন মোড চালু আছে। অনুপস্থিত অধ্যায়ের সাজেশন পেতে AI ও অফলাইন মোড সেটিংস পরিবর্তন করুন।'
                    : !isSignedIn
                      ? 'AI সাজেশন পেতে আপনার Google অ্যাকাউন্ট দিয়ে সাইন-ইন করুন।'
                      : 'সার্ভারে GEMINI_API_KEY সেট করা নেই। AI সাজেশন চালু করতে Settings > Secrets প্যানেলে GEMINI_API_KEY যোগ করুন।'}
                </p>
                {authError && !isSignedIn && !preferOfflineMode && (
                  <div className="flex items-center justify-between gap-2 rounded-xl bg-[var(--md-error-container)] px-3 py-2 text-xs text-[var(--md-error)]">
                    <span>{authError}</span>
                    <button
                      type="button"
                      onClick={onClearAuthError}
                      className="shrink-0 font-bold underline cursor-pointer"
                    >
                      বন্ধ
                    </button>
                  </div>
                )}
                {!preferOfflineMode && !isSignedIn ? (
                  <button
                    type="button"
                    disabled={authActionBusy}
                    onClick={onSignInWithGoogle}
                    className="w-full rounded-xl bg-[var(--md-primary)] py-2 text-xs font-semibold text-[var(--md-on-primary)] disabled:opacity-50 cursor-pointer"
                  >
                    {authActionBusy ? 'সাইন-ইন হচ্ছে...' : 'Google অ্যাকাউন্ট দিয়ে সাইন-ইন করুন'}
                  </button>
                ) : (
                  <button
                    type="button"
                    onClick={onOpenAiSettings}
                    className="w-full rounded-xl border border-[var(--md-outline)] py-2 text-xs font-semibold text-[var(--md-primary)] cursor-pointer"
                  >
                    AI ও অফলাইন মোড দেখুন
                  </button>
                )}
              </div>
            ) : (
              <>
                <input
                  type="text"
                  value={aiHint}
                  onChange={(e) => setAiHint(e.target.value)}
                  placeholder="নির্দেশনা (ঐচ্ছিক, যেমন: ২য় পত্রের অংশীদারি)"
                  className="w-full rounded-xl border border-[var(--md-outline)] bg-[var(--md-background)] px-3.5 py-2 text-sm text-[var(--md-on-surface)] outline-none focus:border-[var(--md-primary)]"
                />
                <button
                  type="button"
                  disabled={suggestionState.status === 'loading'}
                  onClick={() => onRequestAiSuggestions(aiHint, false)}
                  className="inline-flex w-full items-center justify-center gap-1.5 rounded-xl bg-[var(--md-primary)] py-2.5 text-xs font-semibold text-[var(--md-on-primary)] disabled:opacity-50 cursor-pointer"
                >
                  {suggestionState.status === 'loading' ? (
                    <>
                      <Loader2 className="h-4 w-4 animate-spin" />
                      <span>খোঁজা হচ্ছে...</span>
                    </>
                  ) : (
                    <>
                      <Sparkles className="h-4 w-4" />
                      <span>অনুপস্থিত অধ্যায়ের সাজেশন আনুন</span>
                    </>
                  )}
                </button>

                {suggestionState.status === 'error' && (
                  <p className="text-xs text-[var(--md-error)]">{suggestionState.message}</p>
                )}

                {suggestionState.status === 'success' && (() => {
                  const safeDrafts = Array.isArray(suggestionState.data) ? suggestionState.data : [];
                  return (
                  <div className="space-y-2">
                    <div className="flex items-center justify-between gap-2">
                      <div className="text-xs font-semibold text-[var(--md-primary)]">
                        পর্যালোচনা করে যেসব অধ্যায় যোগ করতে চান টিক দিন:
                      </div>
                      <button
                        type="button"
                        onClick={() => onRequestAiSuggestions(aiHint, true)}
                        className="text-xs font-semibold text-[var(--md-secondary)] hover:underline cursor-pointer"
                      >
                        নতুন করে আনুন
                      </button>
                    </div>
                    {safeDrafts.length === 0 ? (
                      <p className="text-xs text-[var(--md-on-surface-variant)]">
                        নতুন কোনো অনুপস্থিত অধ্যায়ের সাজেশন পাওয়া যায়নি।
                      </p>
                    ) : (
                      safeDrafts.map((draft) => (
                      <label
                        key={draft.id}
                        className="flex cursor-pointer items-start gap-2 rounded-xl border border-[var(--md-outline-variant)] p-2.5"
                      >
                        <input
                          type="checkbox"
                          checked={Boolean(draft.isSelected)}
                          onChange={() => onToggleDraft(draft.id)}
                          className="mt-1 h-4 w-4 accent-[var(--md-primary)]"
                        />
                        <div className="min-w-0 flex-1">
                          <div className="text-xs font-bold text-[var(--md-on-surface)]">
                            অধ্যায় {toBanglaDigits(draft.chapterNumber)}: {draft.titleBn}
                          </div>
                          {draft.summaryBn && (
                            <div className="text-[11px] text-[var(--md-on-surface-variant)]">
                              {draft.summaryBn}
                            </div>
                          )}
                        </div>
                      </label>
                      ))
                    )}
                    <div className="flex gap-2">
                      <button
                        type="button"
                        onClick={onClearDrafts}
                        className="flex-1 rounded-xl border border-[var(--md-outline)] py-2 text-xs font-semibold text-[var(--md-on-surface-variant)] cursor-pointer"
                      >
                        মুছুন
                      </button>
                      <button
                        type="button"
                        disabled={!safeDrafts.some((d) => d.isSelected)}
                        onClick={onApproveDrafts}
                        className="inline-flex flex-1 items-center justify-center gap-1 rounded-xl bg-[var(--md-primary)] py-2 text-xs font-semibold text-[var(--md-on-primary)] disabled:opacity-40 cursor-pointer"
                      >
                        <Check className="h-3.5 w-3.5" />
                        <span>অনুমোদন ও সংরক্ষণ</span>
                      </button>
                    </div>
                  </div>
                  );
                })()}
              </>
            )}
          </div>
        )}
      </div>
    </div>
  );
}
