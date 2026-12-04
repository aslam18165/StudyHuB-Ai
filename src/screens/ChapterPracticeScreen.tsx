import React, { useMemo, useState } from 'react';
import {
  Bookmark,
  Check,
  ChevronDown,
  ChevronUp,
  CreditCard,
  HelpCircle,
  Loader2,
  Plus,
  Sparkles,
  Trash2,
  X,
} from 'lucide-react';
import {
  BackNavigationButton,
  EmptyStateCard,
  InfoIconButton,
  PaperBadge,
  StudyInfoDialog,
} from '../components/StudyComponents';
import { useStudyHub } from '../context/StudyHubContext';
import { FlashcardEntity, PracticeQuestionEntity, QuestionType } from '../types/study';
import { toBanglaDigits } from '../utils/guidanceEngine';

export function ChapterPracticeScreen({ chapterId }: { chapterId: number }) {
  const {
    aiModeStatus,
    flashcardDraftState,
    practiceDraftState,
    getChapterDetails,
    getFlashcardsForChapter,
    getPracticeQuestionsForChapter,
    addFlashcard,
    updateFlashcardMastery,
    deleteFlashcard,
    addPracticeQuestion,
    togglePracticeQuestionBookmark,
    markPracticeQuestionNeedsRevision,
    deletePracticeQuestion,
    requestFlashcardDrafts,
    toggleFlashcardDraftSelection,
    approveFlashcardDrafts,
    clearFlashcardDrafts,
    requestPracticeDrafts,
    togglePracticeDraftSelection,
    approvePracticeDrafts,
    clearPracticeDrafts,
    authActionBusy,
    authError,
    clearAuthError,
    signInWithGoogle,
    goBack,
    pushRoute,
  } = useStudyHub();

  const details = getChapterDetails(chapterId);
  const flashcards = getFlashcardsForChapter(chapterId);
  const questions = getPracticeQuestionsForChapter(chapterId);

  const [selectedMode, setSelectedMode] = useState<'FLASHCARDS' | 'QUESTIONS'>('FLASHCARDS');
  const [questionFilter, setQuestionFilter] = useState<'ALL' | 'MCQ' | 'CQ'>('ALL');
  const [showAddFlashcardModal, setShowAddFlashcardModal] = useState(false);
  const [showAddQuestionModal, setShowAddQuestionModal] = useState(false);
  const [showInfoDialog, setShowInfoDialog] = useState(false);

  const scopedFlashcardDraft =
    flashcardDraftState.targetId === chapterId
      ? flashcardDraftState.state
      : { status: 'idle' as const };
  const scopedPracticeDraft =
    practiceDraftState.targetId === chapterId
      ? practiceDraftState.state
      : { status: 'idle' as const };

  const filteredQuestions = useMemo(() => {
    if (questionFilter === 'ALL') return questions;
    return questions.filter((q) => q.questionType === questionFilter);
  }, [questions, questionFilter]);

  if (!details) {
    return (
      <div className="mx-auto w-full max-w-3xl space-y-4 px-4 pt-3">
        <div className="flex items-center gap-2">
          <BackNavigationButton onClick={goBack} />
          <h1 className="text-lg font-bold text-[var(--md-on-surface)]">অনুশীলন ও ফ্ল্যাশকার্ড</h1>
        </div>
        <EmptyStateCard
          icon={HelpCircle}
          title="অধ্যায় পাওয়া যায়নি"
          subtitle="অনুগ্রহ করে পূর্ববর্তী পাতায় ফিরে যান।"
        />
      </div>
    );
  }

  const { chapter, subject } = details;
  const masteredCount = flashcards.filter((f) => f.masteryLevel >= 2).length;

  return (
    <div className="mx-auto w-full max-w-4xl space-y-4 px-4 pt-3 pb-16 md:px-6">
      <header className="flex items-center justify-between gap-2 pt-1">
        <div className="flex min-w-0 items-center gap-2">
          <BackNavigationButton onClick={goBack} />
          <div className="min-w-0">
            <div className="flex items-center gap-2">
              <span className="truncate text-xs font-semibold text-[var(--md-primary)]">
                {subject.nameBn}
              </span>
              <PaperBadge label={subject.paperLabel} />
            </div>
            <h1 className="truncate text-lg font-bold text-[var(--md-on-surface)]">
              অধ্যায় {toBanglaDigits(chapter.chapterNumber)}: {chapter.titleBn}
            </h1>
          </div>
        </div>
        <InfoIconButton onClick={() => setShowInfoDialog(true)} label="অনুশীলন নির্দেশিকা" />
      </header>

      {/* Mode Switch */}
      <div className="grid grid-cols-2 gap-2">
        <button
          type="button"
          data-testid="practice_tab_flashcards"
          onClick={() => setSelectedMode('FLASHCARDS')}
          className={`inline-flex items-center justify-center gap-1.5 rounded-xl border py-2.5 text-xs font-semibold cursor-pointer ${
            selectedMode === 'FLASHCARDS'
              ? 'border-[var(--md-primary)] bg-[var(--md-primary-container)] text-[var(--md-on-primary-container)]'
              : 'border-[var(--md-outline)] text-[var(--md-on-surface-variant)]'
          }`}
        >
          <CreditCard className="h-4 w-4" />
          <span>ফ্ল্যাশকার্ড ({toBanglaDigits(flashcards.length)})</span>
        </button>
        <button
          type="button"
          data-testid="practice_tab_questions"
          onClick={() => setSelectedMode('QUESTIONS')}
          className={`inline-flex items-center justify-center gap-1.5 rounded-xl border py-2.5 text-xs font-semibold cursor-pointer ${
            selectedMode === 'QUESTIONS'
              ? 'border-[var(--md-primary)] bg-[var(--md-primary-container)] text-[var(--md-on-primary-container)]'
              : 'border-[var(--md-outline)] text-[var(--md-on-surface-variant)]'
          }`}
        >
          <HelpCircle className="h-4 w-4" />
          <span>CQ ও MCQ ({toBanglaDigits(questions.length)})</span>
        </button>
      </div>

      {selectedMode === 'FLASHCARDS' ? (
        <div className="space-y-3">
          {/* Flashcard Controls */}
          <div className="flex flex-wrap items-center justify-between gap-2 rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-3.5">
            <div className="text-xs font-semibold text-[var(--md-on-surface)]">
              আয়ত্ত: {toBanglaDigits(masteredCount)}/{toBanglaDigits(flashcards.length)}টি কার্ড
            </div>
            <div className="flex flex-wrap gap-2">
              <button
                type="button"
                data-testid="add_flashcard_button"
                onClick={() => setShowAddFlashcardModal(true)}
                className="inline-flex items-center gap-1 rounded-xl bg-[var(--md-primary-container)] px-3 py-1.5 text-xs font-semibold text-[var(--md-on-primary-container)] cursor-pointer"
              >
                <Plus className="h-3.5 w-3.5" />
                <span>নতুন কার্ড</span>
              </button>
              {aiModeStatus.isAiActive ? (
                <button
                  type="button"
                  disabled={scopedFlashcardDraft.status === 'loading'}
                  onClick={() => requestFlashcardDrafts(details, false)}
                  className="inline-flex items-center gap-1 rounded-xl bg-[var(--md-primary)] px-3 py-1.5 text-xs font-semibold text-[var(--md-on-primary)] disabled:opacity-50 cursor-pointer"
                >
                  <Sparkles className="h-3.5 w-3.5" />
                  <span>AI কার্ড</span>
                </button>
              ) : !aiModeStatus.preferOfflineMode && !aiModeStatus.isSignedIn ? (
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
                  className="rounded-xl border border-[var(--md-outline)] px-3 py-1.5 text-xs font-semibold text-[var(--md-primary)] cursor-pointer"
                >
                  AI মোড
                </button>
              )}
            </div>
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

          {scopedFlashcardDraft.status === 'loading' && (
            <div className="flex items-center gap-2 rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-3.5 text-xs text-[var(--md-on-surface-variant)]">
              <Loader2 className="h-4 w-4 animate-spin text-[var(--md-primary)]" />
              <span>AI ফ্ল্যাশকার্ড খসড়া তৈরি হচ্ছে...</span>
            </div>
          )}

          {scopedFlashcardDraft.status === 'error' && (
            <p className="rounded-xl bg-[var(--md-error-container)] px-3 py-2 text-xs text-[var(--md-error)]">
              {scopedFlashcardDraft.message}
            </p>
          )}

          {scopedFlashcardDraft.status === 'success' && (() => {
            const safeFlashDrafts = Array.isArray(scopedFlashcardDraft.data)
              ? scopedFlashcardDraft.data
              : [];
            return (
            <div className="space-y-2.5 rounded-2xl border border-[var(--md-primary)]/40 bg-[var(--md-primary-container)]/35 p-3.5">
            <div className="flex items-center justify-between gap-2">
                <div className="text-xs font-bold text-[var(--md-primary)]">
                  AI ফ্ল্যাশকার্ড খসড়া (পছন্দমতো অনুমোদন করুন)
                </div>
                <button
                  type="button"
                  onClick={() => requestFlashcardDrafts(details, true)}
                  className="text-xs font-semibold text-[var(--md-secondary)] hover:underline cursor-pointer"
                >
                  নতুন করে আনুন
                </button>
              </div>
              {safeFlashDrafts.map((draft) => (
                <label
                  key={draft.id}
                  className="flex cursor-pointer items-start gap-2.5 rounded-xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-2.5"
                >
                  <input
                    type="checkbox"
                    checked={Boolean(draft.isSelected)}
                    onChange={() => toggleFlashcardDraftSelection(chapterId, draft.id)}
                    className="mt-1 h-4 w-4 accent-[var(--md-primary)]"
                  />
                  <div className="min-w-0 flex-1 space-y-0.5 text-xs">
                    <div className="font-bold text-[var(--md-on-surface)]">{draft.frontText}</div>
                    <div className="text-[var(--md-on-surface-variant)]">{draft.backText}</div>
                  </div>
                </label>
              ))}
              <div className="flex justify-end gap-2">
                <button
                  type="button"
                  onClick={clearFlashcardDrafts}
                  className="rounded-xl border border-[var(--md-outline)] px-3 py-1.5 text-xs font-semibold text-[var(--md-on-surface-variant)] cursor-pointer"
                >
                  বাতিল
                </button>
                <button
                  type="button"
                  disabled={!safeFlashDrafts.some((d) => d.isSelected)}
                  onClick={() => approveFlashcardDrafts(chapterId)}
                  className="inline-flex items-center gap-1 rounded-xl bg-[var(--md-primary)] px-3.5 py-1.5 text-xs font-semibold text-[var(--md-on-primary)] disabled:opacity-40 cursor-pointer"
                >
                  <Check className="h-3.5 w-3.5" />
                  <span>অনুমোদন ও সংরক্ষণ</span>
                </button>
              </div>
            </div>
            );
          })()}

          {flashcards.length === 0 ? (
            <EmptyStateCard
              icon={CreditCard}
              title="এখনো কোনো ফ্ল্যাশকার্ড নেই"
              subtitle="নিজে নতুন ফ্ল্যাশকার্ড যোগ করুন অথবা AI দিয়ে খসড়া তৈরি করুন।"
            />
          ) : (
            <div className="space-y-3">
              {flashcards.map((card) => (
                <InteractiveFlashcardCard
                  key={card.id}
                  card={card}
                  onUpdateMastery={(level) => updateFlashcardMastery(card.id, level)}
                  onDelete={() => deleteFlashcard(card.id)}
                />
              ))}
            </div>
          )}
        </div>
      ) : (
        <div className="space-y-3">
          {/* Practice Questions Controls */}
          <div className="flex flex-wrap items-center justify-between gap-2 rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-3.5">
            <div className="flex gap-1.5">
              {(['ALL', 'MCQ', 'CQ'] as const).map((f) => (
                <button
                  key={f}
                  type="button"
                  onClick={() => setQuestionFilter(f)}
                  className={`rounded-xl border px-2.5 py-1 text-xs font-semibold cursor-pointer ${
                    questionFilter === f
                      ? 'border-[var(--md-primary)] bg-[var(--md-primary-container)] text-[var(--md-on-primary-container)]'
                      : 'border-[var(--md-outline)] text-[var(--md-on-surface-variant)]'
                  }`}
                >
                  {f === 'ALL' ? 'সবগুলো' : f}
                </button>
              ))}
            </div>

            <div className="flex flex-wrap gap-1.5">
              <button
                type="button"
                data-testid="add_practice_question_button"
                onClick={() => setShowAddQuestionModal(true)}
                className="inline-flex items-center gap-1 rounded-xl bg-[var(--md-primary-container)] px-3 py-1.5 text-xs font-semibold text-[var(--md-on-primary-container)] cursor-pointer"
              >
                <Plus className="h-3.5 w-3.5" />
                <span>প্রশ্ন যোগ</span>
              </button>
              {questions.length > 0 && (
                <button
                  type="button"
                  data-testid="launch_chapter_quiz_button"
                  onClick={() =>
                    pushRoute({
                      name: 'REVISION_QUIZ',
                      initialSubjectId: subject.id,
                      initialChapterId: chapter.id,
                    })
                  }
                  className="inline-flex items-center gap-1 rounded-xl border border-[var(--md-primary)] px-2.5 py-1.5 text-xs font-semibold text-[var(--md-primary)] cursor-pointer"
                >
                  <HelpCircle className="h-3.5 w-3.5" />
                  <span>কুইজ দিন</span>
                </button>
              )}
              {aiModeStatus.isAiActive ? (
                <>
                  <button
                    type="button"
                    disabled={scopedPracticeDraft.status === 'loading'}
                    onClick={() => requestPracticeDrafts(details, 'MCQ', false)}
                    className="inline-flex items-center gap-1 rounded-xl bg-[var(--md-primary)] px-2.5 py-1.5 text-xs font-semibold text-[var(--md-on-primary)] disabled:opacity-50 cursor-pointer"
                  >
                    <Sparkles className="h-3.5 w-3.5" />
                    <span>AI MCQ</span>
                  </button>
                  <button
                    type="button"
                    disabled={scopedPracticeDraft.status === 'loading'}
                    onClick={() => requestPracticeDrafts(details, 'CQ', false)}
                    className="inline-flex items-center gap-1 rounded-xl border border-[var(--md-primary)] px-2.5 py-1.5 text-xs font-semibold text-[var(--md-primary)] disabled:opacity-50 cursor-pointer"
                  >
                    <Sparkles className="h-3.5 w-3.5" />
                    <span>AI CQ</span>
                  </button>
                </>
              ) : !aiModeStatus.preferOfflineMode && !aiModeStatus.isSignedIn ? (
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
                  className="rounded-xl border border-[var(--md-outline)] px-2.5 py-1.5 text-xs font-semibold text-[var(--md-primary)] cursor-pointer"
                >
                  AI মোড
                </button>
              )}
            </div>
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

          {scopedPracticeDraft.status === 'loading' && (
            <div className="flex items-center gap-2 rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-3.5 text-xs text-[var(--md-on-surface-variant)]">
              <Loader2 className="h-4 w-4 animate-spin text-[var(--md-primary)]" />
              <span>AI প্রশ্ন খসড়া তৈরি হচ্ছে...</span>
            </div>
          )}

          {scopedPracticeDraft.status === 'error' && (
            <p className="rounded-xl bg-[var(--md-error-container)] px-3 py-2 text-xs text-[var(--md-error)]">
              {scopedPracticeDraft.message}
            </p>
          )}

          {scopedPracticeDraft.status === 'success' && (() => {
            const safePracticeDrafts = Array.isArray(scopedPracticeDraft.data)
              ? scopedPracticeDraft.data
              : [];
            return (
            <div className="space-y-2.5 rounded-2xl border border-[var(--md-primary)]/40 bg-[var(--md-primary-container)]/35 p-3.5">
              <div className="flex items-center justify-between gap-2">
                <div className="text-xs font-bold text-[var(--md-primary)]">
                  AI প্রশ্ন খসড়া (টিক দিয়ে সংরক্ষণ করুন)
                </div>
                <button
                  type="button"
                  onClick={() =>
                    requestPracticeDrafts(
                      details,
                      safePracticeDrafts[0]?.questionType ?? 'MCQ',
                      true,
                    )
                  }
                  className="text-xs font-semibold text-[var(--md-secondary)] hover:underline cursor-pointer"
                >
                  নতুন করে আনুন
                </button>
              </div>
              {safePracticeDrafts.map((draft) => (
                <label
                  key={draft.id}
                  className="flex cursor-pointer items-start gap-2.5 rounded-xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-3"
                >
                  <input
                    type="checkbox"
                    checked={Boolean(draft.isSelected)}
                    onChange={() => togglePracticeDraftSelection(chapterId, draft.id)}
                    className="mt-1 h-4 w-4 accent-[var(--md-primary)]"
                  />
                  <div className="min-w-0 flex-1 space-y-1 text-xs">
                    <span className="inline-block rounded-md bg-[var(--md-secondary-container)] px-1.5 py-0.5 text-[10px] font-bold text-[var(--md-on-secondary-container)]">
                      {draft.questionType}
                    </span>
                    <div className="whitespace-pre-line font-semibold text-[var(--md-on-surface)]">
                      {draft.promptText}
                    </div>
                    {draft.questionType === 'MCQ' && (
                      <div className="text-[11px] text-[var(--md-on-surface-variant)]">
                        সঠিক উত্তর: {draft.correctAnswer}
                      </div>
                    )}
                  </div>
                </label>
              ))}
              <div className="flex justify-end gap-2">
                <button
                  type="button"
                  onClick={clearPracticeDrafts}
                  className="rounded-xl border border-[var(--md-outline)] px-3 py-1.5 text-xs font-semibold text-[var(--md-on-surface-variant)] cursor-pointer"
                >
                  বাতিল
                </button>
                <button
                  type="button"
                  disabled={!safePracticeDrafts.some((d) => d.isSelected)}
                  onClick={() => approvePracticeDrafts(chapterId)}
                  className="inline-flex items-center gap-1 rounded-xl bg-[var(--md-primary)] px-3.5 py-1.5 text-xs font-semibold text-[var(--md-on-primary)] disabled:opacity-40 cursor-pointer"
                >
                  <Check className="h-3.5 w-3.5" />
                  <span>অনুমোদন ও সংরক্ষণ</span>
                </button>
              </div>
            </div>
            );
          })()}

          {filteredQuestions.length === 0 ? (
            <EmptyStateCard
              icon={HelpCircle}
              title="কোনো প্রশ্ন সংরক্ষিত নেই"
              subtitle="নিজে MCQ বা CQ প্রশ্ন যোগ করুন অথবা AI দিয়ে অনুশীলনের খসড়া তৈরি করুন।"
            />
          ) : (
            <div className="space-y-3">
              {filteredQuestions.map((q) =>
                q.questionType === 'MCQ' ? (
                  <McqPracticeCard
                    key={q.id}
                    question={q}
                    onToggleBookmark={() => togglePracticeQuestionBookmark(q.id, !q.isBookmarked)}
                    onAnswerEvaluated={(isCorrect) =>
                      markPracticeQuestionNeedsRevision(q.id, !isCorrect, true)
                    }
                    onDelete={() => deletePracticeQuestion(q.id)}
                  />
                ) : (
                  <CqPracticeCard
                    key={q.id}
                    question={q}
                    onToggleBookmark={() => togglePracticeQuestionBookmark(q.id, !q.isBookmarked)}
                    onDelete={() => deletePracticeQuestion(q.id)}
                  />
                ),
              )}
            </div>
          )}
        </div>
      )}

      {/* Add Flashcard Modal */}
      {showAddFlashcardModal && (
        <AddFlashcardModal
          onDismiss={() => setShowAddFlashcardModal(false)}
          onAdd={(front, back) => {
            addFlashcard(chapterId, front, back);
            setShowAddFlashcardModal(false);
          }}
        />
      )}

      {/* Add Question Modal */}
      {showAddQuestionModal && (
        <AddPracticeQuestionModal
          onDismiss={() => setShowAddQuestionModal(false)}
          onAdd={(payload) => {
            addPracticeQuestion({ chapterId, ...payload });
            setShowAddQuestionModal(false);
          }}
        />
      )}

      <StudyInfoDialog
        open={showInfoDialog}
        title="ফ্ল্যাশকার্ড ও অনুশীলন তথ্য"
        items={[
          [
            'ফ্ল্যাশকার্ড',
            'কার্ডে ক্লিক করে উত্তর দেখুন এবং আপনার আয়ত্ত অনুযায়ী “মনে আছে” বা “পুনরায় দেখব” চিহ্নিত করুন।',
          ],
          [
            'MCQ মূল্যায়ন',
            'ভুল উত্তর দেওয়া MCQ প্রশ্নগুলো স্বয়ংক্রিয়ভাবে রিভিশন কুইজ সারিতে যুক্ত হয়।',
          ],
          [
            'CQ অনুশীলন',
            'সৃজনশীল উদ্দীপক পড়ার পর নিচে “উত্তর ও সমাধান নির্দেশিকা” খুলে যাচাই করতে পারবেন।',
          ],
        ]}
        onDismiss={() => setShowInfoDialog(false)}
      />
    </div>
  );
}

function InteractiveFlashcardCard({
  card,
  onUpdateMastery,
  onDelete,
}: {
  card: FlashcardEntity;
  onUpdateMastery: (level: number) => void;
  onDelete: () => void;
}) {
  const [flipped, setFlipped] = useState(false);

  const masteryBadge =
    card.masteryLevel >= 2
      ? { label: 'আয়ত্ত', bg: 'var(--md-verified-bg)', fg: 'var(--md-verified-fg)' }
      : card.masteryLevel === 1
        ? { label: 'পুনরায় দেখব', bg: 'var(--md-unverified-bg)', fg: 'var(--md-unverified-fg)' }
        : { label: 'নতুন', bg: 'var(--md-surface-variant)', fg: 'var(--md-on-surface-variant)' };

  return (
    <div className="space-y-3 rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-4">
      <div className="flex items-center justify-between gap-2">
        <span
          className="rounded-lg px-2 py-0.5 text-[11px] font-semibold"
          style={{ backgroundColor: masteryBadge.bg, color: masteryBadge.fg }}
        >
          {masteryBadge.label}
        </span>
        <button
          type="button"
          onClick={onDelete}
          aria-label="কার্ড মুছুন"
          className="rounded-full p-1 text-[var(--md-error)] hover:bg-[var(--md-error-container)]/40 cursor-pointer"
        >
          <Trash2 className="h-4 w-4" />
        </button>
      </div>

      <button
        type="button"
        onClick={() => setFlipped((f) => !f)}
        className="w-full rounded-xl bg-[var(--md-surface-variant)]/55 p-4 text-left transition hover:bg-[var(--md-surface-variant)] cursor-pointer"
      >
        <div className="mb-1 text-[11px] font-semibold text-[var(--md-primary)]">
          {flipped ? 'উত্তর (ফিরে যেতে ট্যাপ করুন)' : 'প্রশ্ন (উত্তর দেখতে ট্যাপ করুন)'}
        </div>
        <div className="whitespace-pre-line text-sm font-medium leading-relaxed text-[var(--md-on-surface)]">
          {flipped ? card.backText : card.frontText}
        </div>
      </button>

      <div className="flex gap-2">
        <button
          type="button"
          onClick={() => onUpdateMastery(1)}
          className="flex-1 rounded-xl border border-[var(--md-outline)] py-1.5 text-xs font-semibold text-[var(--md-on-surface-variant)] hover:bg-[var(--md-surface-variant)]/40 cursor-pointer"
        >
          পুনরায় দেখব
        </button>
        <button
          type="button"
          onClick={() => onUpdateMastery(2)}
          className="flex-1 rounded-xl bg-[var(--md-primary-container)] py-1.5 text-xs font-semibold text-[var(--md-on-primary-container)] hover:opacity-90 cursor-pointer"
        >
          মনে আছে
        </button>
      </div>
    </div>
  );
}

function McqPracticeCard({
  question,
  onToggleBookmark,
  onAnswerEvaluated,
  onDelete,
}: {
  question: PracticeQuestionEntity;
  onToggleBookmark: () => void;
  onAnswerEvaluated: (isCorrect: boolean) => void;
  onDelete: () => void;
}) {
  const [selectedOption, setSelectedOption] = useState<string | null>(null);
  const options: Array<[string, string]> = (
    [
      ['A', String(question.optionA ?? '')],
      ['B', String(question.optionB ?? '')],
      ['C', String(question.optionC ?? '')],
      ['D', String(question.optionD ?? '')],
    ] as Array<[string, string]>
  ).filter(([, val]) => val.trim().length > 0);

  return (
    <div className="space-y-2.5 rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-4">
      <div className="flex items-center justify-between gap-2">
        <span className="rounded-lg bg-[var(--md-primary-container)] px-2 py-0.5 text-[11px] font-bold text-[var(--md-on-primary-container)]">
          MCQ {question.needsRevision ? '• রিভিশন দরকার' : ''}
        </span>
        <div className="flex items-center gap-1">
          <button
            type="button"
            onClick={onToggleBookmark}
            aria-label="বুকমার্ক"
            className="rounded-full p-1 text-[var(--md-primary)] hover:bg-[var(--md-surface-variant)] cursor-pointer"
          >
            <Bookmark
              className={`h-4 w-4 ${question.isBookmarked ? 'fill-current' : 'text-[var(--md-outline)]'}`}
            />
          </button>
          <button
            type="button"
            onClick={onDelete}
            aria-label="প্রশ্ন মুছুন"
            className="rounded-full p-1 text-[var(--md-error)] hover:bg-[var(--md-error-container)]/40 cursor-pointer"
          >
            <Trash2 className="h-4 w-4" />
          </button>
        </div>
      </div>

      <div className="text-sm font-semibold leading-relaxed text-[var(--md-on-surface)]">
        {question.promptText}
      </div>

      <div className="space-y-1.5">
        {options.map(([key, label]) => {
          const isSelected = selectedOption === key;
          const isCorrect = question.correctAnswer.toUpperCase() === key;
          let styleClass =
            'border-[var(--md-outline)] text-[var(--md-on-surface)] hover:bg-[var(--md-surface-variant)]/40';
          if (selectedOption !== null) {
            if (isCorrect) {
              styleClass =
                'border-emerald-600 bg-emerald-500/15 text-emerald-700 dark:text-emerald-300 font-semibold';
            } else if (isSelected) {
              styleClass =
                'border-[var(--md-error)] bg-[var(--md-error-container)] text-[var(--md-error)] font-semibold';
            }
          }
          return (
            <button
              key={key}
              type="button"
              onClick={() => {
                setSelectedOption(key);
                onAnswerEvaluated(key === question.correctAnswer.toUpperCase());
              }}
              className={`flex w-full items-center gap-2 rounded-xl border px-3 py-2 text-left text-xs transition cursor-pointer ${styleClass}`}
            >
              <span className="font-bold">{key}.</span>
              <span>{label}</span>
            </button>
          );
        })}
      </div>

      {selectedOption !== null && question.explanationText && (
        <div className="rounded-xl bg-[var(--md-surface-variant)]/65 p-3 text-xs leading-relaxed text-[var(--md-on-surface)]">
          <span className="font-bold text-[var(--md-primary)]">ব্যাখ্যা: </span>
          {question.explanationText}
        </div>
      )}
    </div>
  );
}

function CqPracticeCard({
  question,
  onToggleBookmark,
  onDelete,
}: {
  question: PracticeQuestionEntity;
  onToggleBookmark: () => void;
  onDelete: () => void;
}) {
  const [expanded, setExpanded] = useState(false);

  return (
    <div className="space-y-2.5 rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-4">
      <div className="flex items-center justify-between gap-2">
        <span className="rounded-lg bg-[var(--md-tertiary-container)] px-2 py-0.5 text-[11px] font-bold text-[var(--md-on-tertiary-container)]">
          সৃজনশীল (CQ)
        </span>
        <div className="flex items-center gap-1">
          <button
            type="button"
            onClick={onToggleBookmark}
            aria-label="বুকমার্ক"
            className="rounded-full p-1 text-[var(--md-primary)] hover:bg-[var(--md-surface-variant)] cursor-pointer"
          >
            <Bookmark
              className={`h-4 w-4 ${question.isBookmarked ? 'fill-current' : 'text-[var(--md-outline)]'}`}
            />
          </button>
          <button
            type="button"
            onClick={onDelete}
            aria-label="প্রশ্ন মুছুন"
            className="rounded-full p-1 text-[var(--md-error)] hover:bg-[var(--md-error-container)]/40 cursor-pointer"
          >
            <Trash2 className="h-4 w-4" />
          </button>
        </div>
      </div>

      <div className="whitespace-pre-line text-sm leading-relaxed text-[var(--md-on-surface)]">
        {question.promptText}
      </div>

      {question.explanationText && (
        <div>
          <button
            type="button"
            onClick={() => setExpanded((e) => !e)}
            className="inline-flex items-center gap-1 text-xs font-semibold text-[var(--md-primary)] cursor-pointer"
          >
            <span>{expanded ? 'সমাধান নির্দেশিকা লুকান' : 'উত্তর ও সমাধান নির্দেশিকা দেখুন'}</span>
            {expanded ? <ChevronUp className="h-4 w-4" /> : <ChevronDown className="h-4 w-4" />}
          </button>
          {expanded && (
            <div className="mt-2 whitespace-pre-line rounded-xl bg-[var(--md-surface-variant)]/65 p-3 text-xs leading-relaxed text-[var(--md-on-surface)]">
              {question.explanationText}
            </div>
          )}
        </div>
      )}
    </div>
  );
}

function AddFlashcardModal({
  onDismiss,
  onAdd,
}: {
  onDismiss: () => void;
  onAdd: (front: string, back: string) => void;
}) {
  const [front, setFront] = useState('');
  const [back, setBack] = useState('');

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
          <h3 className="text-base font-bold text-[var(--md-on-surface)]">নতুন ফ্ল্যাশকার্ড</h3>
          <button
            type="button"
            onClick={onDismiss}
            className="rounded-full p-1 text-[var(--md-on-surface-variant)] hover:bg-[var(--md-surface-variant)] cursor-pointer"
          >
            <X className="h-5 w-5" />
          </button>
        </div>
        <textarea
          rows={2}
          value={front}
          onChange={(e) => setFront(e.target.value)}
          data-testid="flashcard_front_input"
          placeholder="সামনের অংশ (প্রশ্ন বা সূত্র)..."
          className="w-full rounded-xl border border-[var(--md-outline)] bg-[var(--md-background)] p-3 text-sm text-[var(--md-on-surface)] outline-none focus:border-[var(--md-primary)]"
        />
        <textarea
          rows={3}
          value={back}
          onChange={(e) => setBack(e.target.value)}
          data-testid="flashcard_back_input"
          placeholder="পিছনের অংশ (উত্তর বা ব্যাখ্যা)..."
          className="w-full rounded-xl border border-[var(--md-outline)] bg-[var(--md-background)] p-3 text-sm text-[var(--md-on-surface)] outline-none focus:border-[var(--md-primary)]"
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
            data-testid="confirm_add_flashcard_button"
            disabled={!front.trim() || !back.trim()}
            onClick={() => onAdd(front, back)}
            className="rounded-xl bg-[var(--md-primary)] px-4 py-2 text-xs font-semibold text-[var(--md-on-primary)] disabled:opacity-40 cursor-pointer"
          >
            সংরক্ষণ করুন
          </button>
        </div>
      </div>
    </div>
  );
}

function AddPracticeQuestionModal({
  onDismiss,
  onAdd,
}: {
  onDismiss: () => void;
  onAdd: (payload: {
    questionType: QuestionType;
    promptText: string;
    optionA: string;
    optionB: string;
    optionC: string;
    optionD: string;
    correctAnswer: string;
    explanationText: string;
  }) => void;
}) {
  const [questionType, setQuestionType] = useState<QuestionType>('MCQ');
  const [promptText, setPromptText] = useState('');
  const [optionA, setOptionA] = useState('');
  const [optionB, setOptionB] = useState('');
  const [optionC, setOptionC] = useState('');
  const [optionD, setOptionD] = useState('');
  const [correctAnswer, setCorrectAnswer] = useState('A');
  const [explanationText, setExplanationText] = useState('');

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4 backdrop-blur-xs"
      onClick={onDismiss}
    >
      <div
        className="max-h-[90vh] w-full max-w-md space-y-3 overflow-y-auto rounded-3xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-5 shadow-xl"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-center justify-between">
          <h3 className="text-base font-bold text-[var(--md-on-surface)]">নতুন প্রশ্ন যোগ</h3>
          <button
            type="button"
            onClick={onDismiss}
            className="rounded-full p-1 text-[var(--md-on-surface-variant)] hover:bg-[var(--md-surface-variant)] cursor-pointer"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <div className="grid grid-cols-2 gap-2">
          {(['MCQ', 'CQ'] as QuestionType[]).map((t) => (
            <button
              key={t}
              type="button"
              onClick={() => setQuestionType(t)}
              className={`rounded-xl border py-2 text-xs font-semibold cursor-pointer ${
                questionType === t
                  ? 'border-[var(--md-primary)] bg-[var(--md-primary-container)] text-[var(--md-on-primary-container)]'
                  : 'border-[var(--md-outline)] text-[var(--md-on-surface-variant)]'
              }`}
            >
              {t === 'MCQ' ? 'বহুনির্বাচনি (MCQ)' : 'সৃজনশীল (CQ)'}
            </button>
          ))}
        </div>

        <textarea
          rows={3}
          value={promptText}
          onChange={(e) => setPromptText(e.target.value)}
          data-testid="practice_prompt_input"
          placeholder={questionType === 'MCQ' ? 'প্রশ্ন লিখুন...' : 'উদ্দীপক ও ক, খ, গ, ঘ প্রশ্ন লিখুন...'}
          className="w-full rounded-xl border border-[var(--md-outline)] bg-[var(--md-background)] p-3 text-sm text-[var(--md-on-surface)] outline-none focus:border-[var(--md-primary)]"
        />

        {questionType === 'MCQ' && (
          <div className="space-y-2">
            <input
              type="text"
              value={optionA}
              onChange={(e) => setOptionA(e.target.value)}
              placeholder="বিকল্প A"
              className="w-full rounded-xl border border-[var(--md-outline)] bg-[var(--md-background)] px-3 py-2 text-xs text-[var(--md-on-surface)] outline-none"
            />
            <input
              type="text"
              value={optionB}
              onChange={(e) => setOptionB(e.target.value)}
              placeholder="বিকল্প B"
              className="w-full rounded-xl border border-[var(--md-outline)] bg-[var(--md-background)] px-3 py-2 text-xs text-[var(--md-on-surface)] outline-none"
            />
            <input
              type="text"
              value={optionC}
              onChange={(e) => setOptionC(e.target.value)}
              placeholder="বিকল্প C"
              className="w-full rounded-xl border border-[var(--md-outline)] bg-[var(--md-background)] px-3 py-2 text-xs text-[var(--md-on-surface)] outline-none"
            />
            <input
              type="text"
              value={optionD}
              onChange={(e) => setOptionD(e.target.value)}
              placeholder="বিকল্প D"
              className="w-full rounded-xl border border-[var(--md-outline)] bg-[var(--md-background)] px-3 py-2 text-xs text-[var(--md-on-surface)] outline-none"
            />
            <div className="flex items-center gap-2 pt-1">
              <span className="text-xs font-medium text-[var(--md-on-surface-variant)]">
                সঠিক উত্তর:
              </span>
              {(['A', 'B', 'C', 'D'] as const).map((ans) => (
                <button
                  key={ans}
                  type="button"
                  onClick={() => setCorrectAnswer(ans)}
                  className={`rounded-lg border px-2.5 py-1 text-xs font-bold cursor-pointer ${
                    correctAnswer === ans
                      ? 'border-[var(--md-primary)] bg-[var(--md-primary-container)] text-[var(--md-on-primary-container)]'
                      : 'border-[var(--md-outline)] text-[var(--md-on-surface-variant)]'
                  }`}
                >
                  {ans}
                </button>
              ))}
            </div>
          </div>
        )}

        <textarea
          rows={2}
          value={explanationText}
          onChange={(e) => setExplanationText(e.target.value)}
          placeholder="ব্যাখ্যা বা সমাধান নির্দেশিকা (ঐচ্ছিক)..."
          className="w-full rounded-xl border border-[var(--md-outline)] bg-[var(--md-background)] p-3 text-xs text-[var(--md-on-surface)] outline-none focus:border-[var(--md-primary)]"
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
            disabled={!promptText.trim()}
            onClick={() =>
              onAdd({
                questionType,
                promptText,
                optionA,
                optionB,
                optionC,
                optionD,
                correctAnswer,
                explanationText,
              })
            }
            className="rounded-xl bg-[var(--md-primary)] px-4 py-2 text-xs font-semibold text-[var(--md-on-primary)] disabled:opacity-40 cursor-pointer"
          >
            সংরক্ষণ করুন
          </button>
        </div>
      </div>
    </div>
  );
}
