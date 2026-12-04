import React, { useEffect, useMemo, useState } from 'react';
import { Check, Edit3, Loader2, Plus, Settings, Sparkles, X } from 'lucide-react';
import {
  AiTaskState,
  ChapterDraftItem,
  ChapterEntity,
  SubjectEntity,
  SyllabusTopicEntity,
} from '../types/study';
import { toBanglaDigits } from '../utils/guidanceEngine';

export function ChapterTopicModal({
  open,
  subject,
  currentChapter,
  subjectChapters,
  allTopics,
  isAiAvailable,
  preferOfflineMode,
  isSignedIn = true,
  authActionBusy = false,
  authError = null,
  chapterSuggestionState,
  onDismiss,
  onSaveTopicManual,
  onSaveChapterManual,
  onRequestMissingChaptersAi,
  onToggleChapterDraftSelection,
  onApproveSelectedChapters,
  onClearChapterDrafts,
  onSignInWithGoogle,
  onClearAuthError,
  onOpenAiSettings,
}: {
  open: boolean;
  subject: SubjectEntity;
  currentChapter: ChapterEntity;
  subjectChapters: ChapterEntity[];
  allTopics: SyllabusTopicEntity[];
  isAiAvailable: boolean;
  preferOfflineMode: boolean;
  isSignedIn?: boolean;
  authActionBusy?: boolean;
  authError?: string | null;
  chapterSuggestionState: AiTaskState<ChapterDraftItem[]>;
  onDismiss: () => void;
  onSaveTopicManual: (title: string, subtopics: string) => void;
  onSaveChapterManual: (number: number, title: string, summary: string) => void;
  onRequestMissingChaptersAi: (hint: string, forceRefresh?: boolean) => void;
  onToggleChapterDraftSelection: (draftId: string) => void;
  onApproveSelectedChapters: () => void;
  onClearChapterDrafts: () => void;
  onSignInWithGoogle?: () => void;
  onClearAuthError?: () => void;
  onOpenAiSettings: () => void;
}) {
  const [selectedTab, setSelectedTab] = useState<0 | 1>(0);
  const [topicTitle, setTopicTitle] = useState('');
  const [topicSubtopics, setTopicSubtopics] = useState('');

  const nextSuggestedNum = useMemo(
    () =>
      subjectChapters.reduce((max, c) => Math.max(max, c.chapterNumber), 0) + 1,
    [subjectChapters],
  );
  const [manualChapterNum, setManualChapterNum] = useState(String(nextSuggestedNum));
  const [manualChapterTitle, setManualChapterTitle] = useState('');
  const [manualChapterSummary, setManualChapterSummary] = useState('');
  const [showInlineManualChapter, setShowInlineManualChapter] = useState(false);

  useEffect(() => {
    if (open) {
      setSelectedTab(0);
      setTopicTitle('');
      setTopicSubtopics('');
      setManualChapterNum(String(nextSuggestedNum));
      setManualChapterTitle('');
      setManualChapterSummary('');
      setShowInlineManualChapter(false);
    }
  }, [open, currentChapter.id, nextSuggestedNum]);

  useEffect(() => {
    if (open && isAiAvailable && chapterSuggestionState.status === 'idle') {
      onRequestMissingChaptersAi('যেসব অধ্যায় এখনো এই বিষয়ে যোগ করা হয়নি সেগুলো দেখান');
    }
  }, [open, isAiAvailable, chapterSuggestionState.status, onRequestMissingChaptersAi]);

  const chaptersWithoutTopics = useMemo(
    () =>
      subjectChapters.filter(
        (ch) => !allTopics.some((top) => top.chapterId === ch.id),
      ),
    [subjectChapters, allTopics],
  );

  if (!open) return null;

  return (
    <div
      className="fixed inset-0 z-50 flex items-end justify-center bg-black/50 sm:items-center sm:p-4 backdrop-blur-xs"
      onClick={onDismiss}
    >
      <div
        className="max-h-[90vh] w-full max-w-lg overflow-y-auto rounded-t-3xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-5 shadow-2xl sm:rounded-3xl"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="mb-1 flex items-center justify-between gap-2">
          <h3 className="text-lg font-bold text-[var(--md-on-surface)]">
            টপিক ও অনুপস্থিত অধ্যায়
          </h3>
          <button
            type="button"
            onClick={onDismiss}
            className="rounded-full p-1.5 text-[var(--md-on-surface-variant)] hover:bg-[var(--md-surface-variant)] cursor-pointer"
          >
            <X className="h-5 w-5" />
          </button>
        </div>
        <p className="mb-3 text-xs font-medium text-[var(--md-primary)]">
          {subject.nameBn} ({subject.paperLabel}) • অধ্যায়{' '}
          {toBanglaDigits(currentChapter.chapterNumber)}: {currentChapter.titleBn}
        </p>

        <div className="mb-4 flex gap-2">
          <button
            type="button"
            data-testid="sheet_missing_chapters_tab"
            onClick={() => setSelectedTab(0)}
            className={`inline-flex items-center gap-1.5 rounded-xl border px-3 py-1.5 text-xs font-semibold cursor-pointer ${
              selectedTab === 0
                ? 'border-[var(--md-primary)] bg-[var(--md-primary-container)] text-[var(--md-on-primary-container)]'
                : 'border-[var(--md-outline)] text-[var(--md-on-surface-variant)]'
            }`}
          >
            <Sparkles className="h-3.5 w-3.5" />
            <span>যেসব অধ্যায় দেওয়া নেই</span>
          </button>
          <button
            type="button"
            data-testid="sheet_add_topic_tab"
            onClick={() => setSelectedTab(1)}
            className={`inline-flex items-center gap-1.5 rounded-xl border px-3 py-1.5 text-xs font-semibold cursor-pointer ${
              selectedTab === 1
                ? 'border-[var(--md-primary)] bg-[var(--md-primary-container)] text-[var(--md-on-primary-container)]'
                : 'border-[var(--md-outline)] text-[var(--md-on-surface-variant)]'
            }`}
          >
            <Edit3 className="h-3.5 w-3.5" />
            <span>টপিক লিখুন</span>
          </button>
        </div>

        {selectedTab === 0 ? (
          <div className="space-y-3">
            <div className="rounded-2xl border border-[var(--md-outline)]/40 bg-[var(--md-surface-variant)]/50 p-3 space-y-1.5">
              <div className="text-xs font-bold text-[var(--md-on-surface)]">
                বর্তমানে এই বিষয়ে {toBanglaDigits(subjectChapters.length)}টি অধ্যায় যোগ করা আছে:
              </div>
              <div className="text-xs text-[var(--md-on-surface-variant)]">
                {subjectChapters.length === 0
                  ? 'কোনো অধ্যায় যোগ করা নেই।'
                  : subjectChapters
                      .map((c) => `অধ্যায় ${toBanglaDigits(c.chapterNumber)}: ${c.titleBn}`)
                      .join(' • ')}
              </div>
              {chaptersWithoutTopics.length > 0 && (
                <div className="text-[11px] text-[var(--md-secondary)]">
                  টপিকবিহীন অধ্যায়:{' '}
                  {chaptersWithoutTopics.map((c) => c.titleBn).join(', ')}
                </div>
              )}
            </div>

            <div className="text-sm font-bold text-[var(--md-on-surface)]">
              যেসব অধ্যায় এখনো দেওয়া নেই (AI সাজেশন)
            </div>

            {!isAiAvailable ? (
              <div className="rounded-2xl bg-[var(--md-secondary-container)]/40 p-3 space-y-2.5">
                <p className="text-xs text-[var(--md-on-surface)]">
                  {preferOfflineMode
                    ? 'অফলাইন মোড চালু থাকায় স্বয়ংক্রিয় AI অধ্যায় তালিকা লোড করা যাচ্ছে না। আপনি নিজে অনুপস্থিত অধ্যায় যোগ করতে বা AI মোড পরিবর্তন করতে পারেন।'
                    : !isSignedIn
                      ? 'যেসব অধ্যায় এখনো দেওয়া নেই সেগুলো AI দিয়ে স্বয়ংক্রিয়ভাবে দেখতে Google অ্যাকাউন্ট দিয়ে সাইন-ইন করুন, অথবা নিচ থেকে নিজে অধ্যায় যোগ করুন।'
                      : 'সার্ভারে GEMINI_API_KEY সেট করা নেই। AI সাজেশন চালু করতে Settings > Secrets প্যানেলে GEMINI_API_KEY যোগ করুন।'}
                </p>
                {authError && (
                  <div className="flex items-center justify-between gap-2 rounded-xl bg-[var(--md-error-container)] px-3 py-2 text-xs text-[var(--md-error)]">
                    <span>{authError}</span>
                    {onClearAuthError && (
                      <button
                        type="button"
                        onClick={onClearAuthError}
                        className="shrink-0 font-bold underline cursor-pointer"
                      >
                        বন্ধ
                      </button>
                    )}
                  </div>
                )}
                {!preferOfflineMode && !isSignedIn && onSignInWithGoogle ? (
                  <button
                    type="button"
                    disabled={authActionBusy}
                    onClick={onSignInWithGoogle}
                    className="inline-flex w-full items-center justify-center gap-1.5 rounded-xl bg-[var(--md-primary)] px-3 py-2 text-xs font-semibold text-[var(--md-on-primary)] disabled:opacity-50 cursor-pointer"
                  >
                    {authActionBusy ? (
                      <Loader2 className="h-3.5 w-3.5 animate-spin" />
                    ) : (
                      <Sparkles className="h-3.5 w-3.5" />
                    )}
                    <span>{authActionBusy ? 'সাইন-ইন হচ্ছে...' : 'Google অ্যাকাউন্ট দিয়ে সাইন-ইন করুন'}</span>
                  </button>
                ) : (
                  <button
                    type="button"
                    onClick={onOpenAiSettings}
                    className="inline-flex w-full items-center justify-center gap-1.5 rounded-xl border border-[var(--md-outline)] px-3 py-2 text-xs font-semibold text-[var(--md-primary)] hover:bg-[var(--md-surface)] cursor-pointer"
                  >
                    <Settings className="h-3.5 w-3.5" />
                    <span>AI ও অফলাইন মোড সেটিংস খুলুন</span>
                  </button>
                )}
              </div>
            ) : chapterSuggestionState.status === 'idle' ? (
              <button
                type="button"
                onClick={() =>
                  onRequestMissingChaptersAi(
                    'যেসব অধ্যায় এখনো এই বিষয়ে যোগ করা হয়নি সেগুলো দেখান',
                    false,
                  )
                }
                className="inline-flex w-full items-center justify-center gap-1.5 rounded-xl bg-[var(--md-primary)] px-4 py-2.5 text-xs font-semibold text-[var(--md-on-primary)] cursor-pointer"
              >
                <Sparkles className="h-4 w-4" />
                <span>অনুপস্থিত অধ্যায়গুলো দেখুন</span>
              </button>
            ) : chapterSuggestionState.status === 'loading' ? (
              <div className="flex items-center gap-2 py-2 text-xs text-[var(--md-on-surface-variant)]">
                <Loader2 className="h-4 w-4 animate-spin text-[var(--md-primary)]" />
                <span>যেসব অধ্যায় দেওয়া নেই তা খোঁজা হচ্ছে...</span>
              </div>
            ) : chapterSuggestionState.status === 'error' ? (
              <div className="space-y-2">
                <p className="text-xs text-[var(--md-error)]">
                  {chapterSuggestionState.message}
                </p>
                <button
                  type="button"
                  onClick={() =>
                    onRequestMissingChaptersAi(
                      'যেসব অধ্যায় এখনো এই বিষয়ে যোগ করা হয়নি সেগুলো দেখান',
                      true,
                    )
                  }
                  className="rounded-xl border border-[var(--md-outline)] px-3 py-1.5 text-xs font-semibold text-[var(--md-primary)] cursor-pointer"
                >
                  আবার চেষ্টা করুন
                </button>
              </div>
            ) : (() => {
              const safeDrafts = Array.isArray(chapterSuggestionState.data)
                ? chapterSuggestionState.data
                : [];
              return (
              <div className="space-y-2.5">
                <div className="flex items-center justify-between gap-2">
                  <p className="text-xs font-medium text-[var(--md-primary)]">
                    এই অধ্যায়গুলো তালিকায় নেই (অযাচাইকৃত) — যেগুলো যোগ করতে চান টিক দিন:
                  </p>
                  <button
                    type="button"
                    onClick={() =>
                      onRequestMissingChaptersAi(
                        'যেসব অধ্যায় এখনো এই বিষয়ে যোগ করা হয়নি সেগুলো দেখান',
                        true,
                      )
                    }
                    className="shrink-0 text-xs font-semibold text-[var(--md-secondary)] hover:underline cursor-pointer"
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
                    className="flex cursor-pointer items-start gap-2.5 rounded-xl border border-[var(--md-outline)]/40 bg-[var(--md-surface)] p-2.5"
                  >
                    <input
                      type="checkbox"
                      checked={Boolean(draft.isSelected)}
                      onChange={() => onToggleChapterDraftSelection(draft.id)}
                      className="mt-1 h-4 w-4 accent-[var(--md-primary)]"
                    />
                    <div className="min-w-0 flex-1">
                      <div className="text-xs font-semibold text-[var(--md-on-surface)]">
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
                    onClick={onClearChapterDrafts}
                    className="flex-1 rounded-xl border border-[var(--md-outline)] py-2 text-xs font-semibold text-[var(--md-on-surface-variant)] cursor-pointer"
                  >
                    বাতিল
                  </button>
                  <button
                    type="button"
                    data-testid="approve_missing_chapters_button"
                    disabled={!safeDrafts.some((d) => d.isSelected)}
                    onClick={onApproveSelectedChapters}
                    className="inline-flex flex-1 items-center justify-center gap-1 rounded-xl bg-[var(--md-primary)] py-2 text-xs font-semibold text-[var(--md-on-primary)] disabled:opacity-40 cursor-pointer"
                  >
                    <Check className="h-3.5 w-3.5" />
                    <span>অধ্যায় যোগ করুন</span>
                  </button>
                </div>
              </div>
              );
            })()}

            <button
              type="button"
              onClick={() => setShowInlineManualChapter((s) => !s)}
              className="inline-flex w-full items-center justify-center gap-1.5 rounded-xl border border-[var(--md-outline)] py-2 text-xs font-semibold text-[var(--md-primary)] hover:bg-[var(--md-surface-variant)]/50 cursor-pointer"
            >
              <Plus className="h-3.5 w-3.5" />
              <span>
                {showInlineManualChapter ? 'হাতে লেখার ফর্ম লুকান' : 'নিজে নতুন অধ্যায় লিখুন'}
              </span>
            </button>

            {showInlineManualChapter && (
              <div className="space-y-2.5 rounded-2xl border border-[var(--md-outline-variant)] p-3">
                <input
                  type="text"
                  inputMode="numeric"
                  value={manualChapterNum}
                  onChange={(e) => setManualChapterNum(e.target.value.replace(/\D/g, ''))}
                  placeholder="অধ্যায় নম্বর"
                  className="w-full rounded-xl border border-[var(--md-outline)] bg-[var(--md-background)] px-3 py-2 text-sm text-[var(--md-on-surface)] outline-none focus:border-[var(--md-primary)]"
                />
                <input
                  type="text"
                  value={manualChapterTitle}
                  onChange={(e) => setManualChapterTitle(e.target.value)}
                  placeholder="অধ্যায়ের শিরোনাম"
                  className="w-full rounded-xl border border-[var(--md-outline)] bg-[var(--md-background)] px-3 py-2 text-sm text-[var(--md-on-surface)] outline-none focus:border-[var(--md-primary)]"
                />
                <textarea
                  rows={2}
                  value={manualChapterSummary}
                  onChange={(e) => setManualChapterSummary(e.target.value)}
                  placeholder="সংক্ষিপ্ত বিবরণ (ঐচ্ছিক)"
                  className="w-full rounded-xl border border-[var(--md-outline)] bg-[var(--md-background)] px-3 py-2 text-sm text-[var(--md-on-surface)] outline-none focus:border-[var(--md-primary)]"
                />
                <button
                  type="button"
                  disabled={!manualChapterTitle.trim()}
                  onClick={() => {
                    const num = Math.max(1, parseInt(manualChapterNum, 10) || nextSuggestedNum);
                    if (manualChapterTitle.trim()) {
                      onSaveChapterManual(
                        num,
                        manualChapterTitle.trim(),
                        manualChapterSummary.trim(),
                      );
                    }
                  }}
                  className="w-full rounded-xl bg-[var(--md-primary)] py-2 text-xs font-semibold text-[var(--md-on-primary)] disabled:opacity-40 cursor-pointer"
                >
                  নতুন অধ্যায় সংরক্ষণ করুন
                </button>
              </div>
            )}
          </div>
        ) : (
          <div className="space-y-3">
            <div>
              <label className="mb-1 block text-xs font-medium text-[var(--md-on-surface-variant)]">
                টপিকের নাম
              </label>
              <input
                type="text"
                value={topicTitle}
                onChange={(e) => setTopicTitle(e.target.value)}
                data-testid="manual_topic_title_input"
                placeholder="যেমন: হিসাব সমীকরণের প্রভাব"
                className="w-full rounded-xl border border-[var(--md-outline)] bg-[var(--md-background)] px-3.5 py-2.5 text-sm text-[var(--md-on-surface)] outline-none focus:border-[var(--md-primary)]"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-[var(--md-on-surface-variant)]">
                উপ-টপিকসমূহ (ঐচ্ছিক)
              </label>
              <textarea
                rows={2}
                value={topicSubtopics}
                onChange={(e) => setTopicSubtopics(e.target.value)}
                placeholder="উপ-টপিক বা মূল পয়েন্ট..."
                className="w-full rounded-xl border border-[var(--md-outline)] bg-[var(--md-background)] px-3.5 py-2.5 text-sm text-[var(--md-on-surface)] outline-none focus:border-[var(--md-primary)]"
              />
            </div>
            <div className="flex gap-2.5">
              <button
                type="button"
                onClick={onDismiss}
                className="flex-1 rounded-xl border border-[var(--md-outline)] py-2.5 text-xs font-semibold text-[var(--md-on-surface-variant)] cursor-pointer"
              >
                বাতিল
              </button>
              <button
                type="button"
                data-testid="save_manual_topic_button"
                disabled={!topicTitle.trim()}
                onClick={() => {
                  if (topicTitle.trim()) {
                    onSaveTopicManual(topicTitle, topicSubtopics);
                  }
                }}
                className="flex-1 rounded-xl bg-[var(--md-primary)] py-2.5 text-xs font-semibold text-[var(--md-on-primary)] disabled:opacity-40 cursor-pointer"
              >
                টপিক সংরক্ষণ
              </button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
