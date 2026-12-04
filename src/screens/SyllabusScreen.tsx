import React, { useEffect, useMemo, useState } from 'react';
import { BadgeCheck, BookOpen, Check, Loader2, Plus, Sparkles, Trash2, X } from 'lucide-react';
import {
  BackNavigationButton,
  EmptyStateCard,
  InfoIconButton,
  PaperBadge,
  StudyInfoDialog,
  VerificationBadge,
} from '../components/StudyComponents';
import { useStudyHub } from '../context/StudyHubContext';
import { toBanglaDigits } from '../utils/guidanceEngine';

export function SyllabusScreen({ initialSubjectId }: { initialSubjectId: number | null }) {
  const {
    subjects,
    topics,
    aiModeStatus,
    syllabusAiDraftState,
    getChaptersForSubject,
    addVerifiedTopic,
    markTopicVerified,
    deleteTopic,
    requestSyllabusAiDraft,
    toggleDraftItemSelection,
    approveAndSaveSyllabusDrafts,
    clearSyllabusAiDraft,
    authActionBusy,
    authError,
    clearAuthError,
    signInWithGoogle,
    pushRoute,
    goBack,
  } = useStudyHub();

  const [selectedSubjectId, setSelectedSubjectId] = useState<number>(
    initialSubjectId ?? subjects[0]?.id ?? 0,
  );
  const subjectChapters = useMemo(
    () => getChaptersForSubject(selectedSubjectId),
    [getChaptersForSubject, selectedSubjectId],
  );
  const [selectedChapterId, setSelectedChapterId] = useState<number>(subjectChapters[0]?.id ?? 0);
  const [verificationFilter, setVerificationFilter] = useState<'ALL' | 'VERIFIED' | 'UNVERIFIED'>(
    'ALL',
  );
  const [chapterHint, setChapterHint] = useState('');
  const [showAddTopicModal, setShowAddTopicModal] = useState(false);
  const [showInfoDialog, setShowInfoDialog] = useState(false);

  useEffect(() => {
    if (!subjectChapters.some((c) => c.id === selectedChapterId)) {
      setSelectedChapterId(subjectChapters[0]?.id ?? 0);
    }
  }, [subjectChapters, selectedChapterId]);

  const selectedSubject = subjects.find((s) => s.id === selectedSubjectId);
  const selectedChapter = subjectChapters.find((c) => c.id === selectedChapterId);

  const chapterTopics = useMemo(() => {
    const base = topics.filter((t) => t.chapterId === selectedChapterId);
    if (verificationFilter === 'VERIFIED') {
      return base.filter((t) => t.verificationStatus === 'USER_VERIFIED');
    }
    if (verificationFilter === 'UNVERIFIED') {
      return base.filter((t) => t.verificationStatus !== 'USER_VERIFIED');
    }
    return base;
  }, [topics, selectedChapterId, verificationFilter]);

  const scopedDraftState =
    syllabusAiDraftState.targetId === selectedSubjectId
      ? syllabusAiDraftState.state
      : { status: 'idle' as const };

  return (
    <div className="mx-auto w-full max-w-4xl space-y-4 px-4 pt-3 pb-16 md:px-6">
      <header className="flex items-center justify-between gap-2 pt-1">
        <div className="flex items-center gap-2">
          <BackNavigationButton onClick={goBack} />
          <div>
            <h1 className="text-lg font-bold text-[var(--md-on-surface)]">
              সিলেবাস ও বোর্ড নির্দেশনা
            </h1>
            <p className="text-xs text-[var(--md-on-surface-variant)]">
              বোর্ড সিলেবাস যাচাই করুন এবং প্রয়োজনীয় টপিক সংরক্ষণ করুন
            </p>
          </div>
        </div>
        <InfoIconButton onClick={() => setShowInfoDialog(true)} label="সিলেবাস নির্দেশিকা" />
      </header>

      {/* Subject Chips */}
      <div className="flex gap-2 overflow-x-auto pb-1">
        {subjects.map((sub) => {
          const active = sub.id === selectedSubjectId;
          return (
            <button
              key={sub.id}
              type="button"
              onClick={() => setSelectedSubjectId(sub.id)}
              className={`shrink-0 rounded-xl border px-3 py-1.5 text-xs font-semibold cursor-pointer ${
                active
                  ? 'border-[var(--md-primary)] bg-[var(--md-primary-container)] text-[var(--md-on-primary-container)]'
                  : 'border-[var(--md-outline)] text-[var(--md-on-surface-variant)]'
              }`}
            >
              {sub.nameBn} ({sub.paperLabel})
            </button>
          );
        })}
      </div>

      {/* Chapter Chips */}
      {subjectChapters.length > 0 && (
        <div className="flex gap-2 overflow-x-auto pb-1">
          {subjectChapters.map((ch) => {
            const active = ch.id === selectedChapterId;
            return (
              <button
                key={ch.id}
                type="button"
                onClick={() => setSelectedChapterId(ch.id)}
                className={`shrink-0 rounded-xl border px-3 py-1.5 text-xs font-medium cursor-pointer ${
                  active
                    ? 'border-[var(--md-secondary)] bg-[var(--md-secondary-container)] text-[var(--md-on-secondary-container)] font-semibold'
                    : 'border-[var(--md-outline)] text-[var(--md-on-surface-variant)]'
                }`}
              >
                অধ্যায় {toBanglaDigits(ch.chapterNumber)}: {ch.titleBn}
              </button>
            );
          })}
        </div>
      )}

      {/* Selected Chapter Controls & AI Draft Card */}
      {selectedSubject && selectedChapter && (
        <section className="space-y-3 rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-4">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div>
              <div className="flex items-center gap-2">
                <span className="text-xs font-semibold text-[var(--md-primary)]">
                  {selectedSubject.nameBn}
                </span>
                <PaperBadge label={selectedSubject.paperLabel} />
              </div>
              <div className="text-sm font-bold text-[var(--md-on-surface)]">
                অধ্যায় {toBanglaDigits(selectedChapter.chapterNumber)}: {selectedChapter.titleBn}
              </div>
            </div>
            <button
              type="button"
              data-testid="syllabus_add_topic_button"
              onClick={() => setShowAddTopicModal(true)}
              className="inline-flex items-center gap-1 rounded-xl bg-[var(--md-primary-container)] px-3 py-1.5 text-xs font-semibold text-[var(--md-on-primary-container)] cursor-pointer"
            >
              <Plus className="h-3.5 w-3.5" />
              <span>যাচাইকৃত টপিক যোগ</span>
            </button>
          </div>

          {/* AI Syllabus Drafts */}
          <div className="space-y-2 border-t border-[var(--md-outline-variant)] pt-3">
            <div className="flex items-center justify-between gap-2">
              <div className="flex items-center gap-1.5 text-xs font-bold text-[var(--md-on-surface)]">
                <Sparkles className="h-4 w-4 text-[var(--md-primary)]" />
                <span>AI সিলেবাস টপিক খসড়া</span>
              </div>
              {!aiModeStatus.isAiActive && (
                !aiModeStatus.preferOfflineMode && !aiModeStatus.isSignedIn ? (
                  <button
                    type="button"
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
                    className="text-xs font-semibold text-[var(--md-primary)] hover:underline cursor-pointer"
                  >
                    AI ও অফলাইন মোড দেখুন
                  </button>
                )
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

            {!aiModeStatus.isAiActive && aiModeStatus.isSignedIn && !aiModeStatus.preferOfflineMode && (
              <p className="text-xs text-[var(--md-on-surface-variant)]">
                সার্ভারে GEMINI_API_KEY সেট করা নেই। AI খসড়া চালু করতে Settings &gt; Secrets প্যানেলে GEMINI_API_KEY যোগ করুন।
              </p>
            )}

            {aiModeStatus.isAiActive && (
              <div className="flex flex-wrap gap-2">
                <input
                  type="text"
                  value={chapterHint}
                  onChange={(e) => setChapterHint(e.target.value)}
                  placeholder={`অধ্যায়/টপিক ইঙ্গিত (যেমন: ${selectedChapter.titleBn})`}
                  className="min-w-[200px] flex-1 rounded-xl border border-[var(--md-outline)] bg-[var(--md-background)] px-3 py-2 text-xs text-[var(--md-on-surface)] outline-none focus:border-[var(--md-primary)]"
                />
                <button
                  type="button"
                  disabled={scopedDraftState.status === 'loading'}
                  onClick={() =>
                    requestSyllabusAiDraft(
                      selectedSubject,
                      chapterHint.trim() || selectedChapter.titleBn,
                      false,
                    )
                  }
                  className="inline-flex items-center gap-1 rounded-xl bg-[var(--md-primary)] px-3.5 py-2 text-xs font-semibold text-[var(--md-on-primary)] disabled:opacity-50 cursor-pointer"
                >
                  {scopedDraftState.status === 'loading' ? (
                    <>
                      <Loader2 className="h-3.5 w-3.5 animate-spin" />
                      <span>তৈরি হচ্ছে...</span>
                    </>
                  ) : (
                    <span>AI খসড়া আনুন</span>
                  )}
                </button>
              </div>
            )}

            {scopedDraftState.status === 'error' && (
              <p className="text-xs text-[var(--md-error)]">{scopedDraftState.message}</p>
            )}

            {scopedDraftState.status === 'success' && (() => {
              const safeDrafts = Array.isArray(scopedDraftState.data) ? scopedDraftState.data : [];
              return (
              <div className="space-y-2 rounded-xl bg-[var(--md-primary-container)]/35 p-3">
                <div className="flex items-center justify-between gap-2">
                  <div className="text-xs font-semibold text-[var(--md-primary)]">
                    পর্যালোচনা করে অনুমোদন ও সংরক্ষণ করুন:
                  </div>
                  <button
                    type="button"
                    onClick={() =>
                      requestSyllabusAiDraft(
                        selectedSubject,
                        chapterHint.trim() || selectedChapter.titleBn,
                        true,
                      )
                    }
                    className="text-xs font-semibold text-[var(--md-secondary)] hover:underline cursor-pointer"
                  >
                    নতুন করে আনুন
                  </button>
                </div>
                {safeDrafts.map((draft) => (
                  <label
                    key={draft.id}
                    className="flex cursor-pointer items-start gap-2 rounded-xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-2.5"
                  >
                    <input
                      type="checkbox"
                      checked={Boolean(draft.isSelected)}
                      onChange={() => toggleDraftItemSelection(selectedSubject.id, draft.id)}
                      className="mt-1 h-4 w-4 accent-[var(--md-primary)]"
                    />
                    <div className="min-w-0 flex-1 text-xs">
                      <div className="font-bold text-[var(--md-on-surface)]">{draft.titleBn}</div>
                      {draft.subtopicsText && (
                        <div className="text-[var(--md-on-surface-variant)]">
                          {draft.subtopicsText}
                        </div>
                      )}
                    </div>
                  </label>
                ))}
                <div className="flex justify-end gap-2">
                  <button
                    type="button"
                    onClick={clearSyllabusAiDraft}
                    className="rounded-xl border border-[var(--md-outline)] px-3 py-1.5 text-xs font-semibold text-[var(--md-on-surface-variant)] cursor-pointer"
                  >
                    বাতিল
                  </button>
                  <button
                    type="button"
                    disabled={!safeDrafts.some((d) => d.isSelected)}
                    onClick={() =>
                      approveAndSaveSyllabusDrafts(selectedSubject.id, selectedChapter.id)
                    }
                    className="inline-flex items-center gap-1 rounded-xl bg-[var(--md-primary)] px-3.5 py-1.5 text-xs font-semibold text-[var(--md-on-primary)] disabled:opacity-40 cursor-pointer"
                  >
                    <Check className="h-3.5 w-3.5" />
                    <span>অনুমোদন ও সংরক্ষণ</span>
                  </button>
                </div>
              </div>
              );
            })()}
          </div>
        </section>
      )}

      {/* Verification Filter */}
      <div className="flex gap-2">
        {(
          [
            { key: 'ALL', label: 'সবগুলো' },
            { key: 'VERIFIED', label: 'যাচাইকৃত' },
            { key: 'UNVERIFIED', label: 'অযাচাইকৃত' },
          ] as const
        ).map((f) => (
          <button
            key={f.key}
            type="button"
            onClick={() => setVerificationFilter(f.key)}
            className={`rounded-xl border px-3 py-1.5 text-xs font-semibold cursor-pointer ${
              verificationFilter === f.key
                ? 'border-[var(--md-primary)] bg-[var(--md-primary-container)] text-[var(--md-on-primary-container)]'
                : 'border-[var(--md-outline)] text-[var(--md-on-surface-variant)]'
            }`}
          >
            {f.label}
          </button>
        ))}
      </div>

      {/* Topics List */}
      {chapterTopics.length === 0 ? (
        <EmptyStateCard
          icon={BookOpen}
          title="এই ফিল্টারে কোনো টপিক নেই"
          subtitle="নতুন যাচাইকৃত টপিক যোগ করুন অথবা ফিল্টার পরিবর্তন করুন।"
        />
      ) : (
        <div className="space-y-2.5">
          {chapterTopics.map((topic) => (
            <div
              key={topic.id}
              className="flex items-start justify-between gap-3 rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-3.5"
            >
              <div className="min-w-0 flex-1 space-y-1">
                <div className="text-sm font-bold text-[var(--md-on-surface)]">{topic.titleBn}</div>
                {topic.subtopicsText && (
                  <p className="text-xs text-[var(--md-on-surface-variant)]">
                    {topic.subtopicsText}
                  </p>
                )}
                <div className="flex flex-wrap items-center gap-2 pt-0.5">
                  <VerificationBadge status={topic.verificationStatus} />
                  {topic.verificationStatus !== 'USER_VERIFIED' && (
                    <button
                      type="button"
                      onClick={() => markTopicVerified(topic.id, true)}
                      className="inline-flex items-center gap-1 text-xs font-semibold text-[var(--md-primary)] hover:underline cursor-pointer"
                    >
                      <BadgeCheck className="h-3.5 w-3.5" />
                      <span>যাচাইকৃত হিসেবে সংরক্ষণ</span>
                    </button>
                  )}
                </div>
              </div>
              <button
                type="button"
                aria-label="টপিক মুছুন"
                onClick={() => deleteTopic(topic.id)}
                className="rounded-full p-1.5 text-[var(--md-error)] hover:bg-[var(--md-error-container)]/40 cursor-pointer"
              >
                <Trash2 className="h-4 w-4" />
              </button>
            </div>
          ))}
        </div>
      )}

      {showAddTopicModal && selectedChapter && (
        <ManualTopicModal
          onDismiss={() => setShowAddTopicModal(false)}
          onSave={(title, subtopics) => {
            addVerifiedTopic(selectedChapter.id, title, subtopics);
            setShowAddTopicModal(false);
          }}
        />
      )}

      <StudyInfoDialog
        open={showInfoDialog}
        title="সিলেবাস যাচাইকরণ নির্দেশিকা"
        items={[
          [
            'নমুনা বনাম যাচাইকৃত',
            'অ্যাপে দেওয়া প্রাথমিক তালিকাটি অনুশীলনের নমুনা হিসেবে আছে। আপনি NCTB সিলেবাস মিলিয়ে প্রতিটি টপিক যাচাইকৃত করতে পারেন।',
          ],
          [
            'AI খসড়া',
            'AI শুধুমাত্র খসড়া প্রস্তাব করে — আপনি যাচাই ও টিক চিহ্ন দিয়ে অনুমোদন করলেই কেবল তা সংরক্ষিত হয়।',
          ],
        ]}
        onDismiss={() => setShowInfoDialog(false)}
      />
    </div>
  );
}

function ManualTopicModal({
  onDismiss,
  onSave,
}: {
  onDismiss: () => void;
  onSave: (title: string, subtopics: string) => void;
}) {
  const [title, setTitle] = useState('');
  const [subtopics, setSubtopics] = useState('');

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4 backdrop-blur-xs"
      onClick={onDismiss}
    >
      <div
        className="w-full max-w-md space-y-3 rounded-3xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-5 shadow-xl"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-center justify-between">
          <h3 className="text-base font-bold text-[var(--md-on-surface)]">
            যাচাইকৃত টপিক যোগ করুন
          </h3>
          <button
            type="button"
            onClick={onDismiss}
            className="rounded-full p-1 text-[var(--md-on-surface-variant)] cursor-pointer"
          >
            <X className="h-5 w-5" />
          </button>
        </div>
        <input
          type="text"
          value={title}
          onChange={(e) => setTitle(e.target.value)}
          placeholder="টপিকের শিরোনাম"
          className="w-full rounded-xl border border-[var(--md-outline)] bg-[var(--md-background)] px-3.5 py-2.5 text-sm text-[var(--md-on-surface)] outline-none focus:border-[var(--md-primary)]"
        />
        <textarea
          rows={3}
          value={subtopics}
          onChange={(e) => setSubtopics(e.target.value)}
          placeholder="উপ-টপিকসমূহ (ঐচ্ছিক)"
          className="w-full rounded-xl border border-[var(--md-outline)] bg-[var(--md-background)] px-3.5 py-2.5 text-sm text-[var(--md-on-surface)] outline-none focus:border-[var(--md-primary)]"
        />
        <div className="flex justify-end gap-2">
          <button
            type="button"
            onClick={onDismiss}
            className="rounded-xl px-4 py-2 text-xs font-semibold text-[var(--md-on-surface-variant)] cursor-pointer"
          >
            বাতিল
          </button>
          <button
            type="button"
            disabled={!title.trim()}
            onClick={() => onSave(title, subtopics)}
            className="rounded-xl bg-[var(--md-primary)] px-4 py-2 text-xs font-semibold text-[var(--md-on-primary)] disabled:opacity-40 cursor-pointer"
          >
            সংরক্ষণ করুন
          </button>
        </div>
      </div>
    </div>
  );
}
