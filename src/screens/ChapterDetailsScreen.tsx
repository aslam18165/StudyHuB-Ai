import React, { useEffect, useState } from 'react';
import {
  BadgeCheck,
  BookOpen,
  Bookmark,
  Check,
  CheckCircle2,
  Circle,
  Loader2,
  Plus,
  HelpCircle,
  Save,
  Sparkles,
  Trash2,
} from 'lucide-react';
import { ChapterTopicModal } from '../components/ChapterTopicModal';
import {
  BackNavigationButton,
  ChapterPrioritySelectorRow,
  EmptyStateCard,
  InfoIconButton,
  PaperBadge,
  StudyInfoDialog,
  VerificationBadge,
} from '../components/StudyComponents';
import { useStudyHub } from '../context/StudyHubContext';
import { toBanglaDigits } from '../utils/guidanceEngine';

export function ChapterDetailsScreen({ chapterId }: { chapterId: number }) {
  const {
    topics: allTopics,
    aiModeStatus,
    chapterAiDraftState,
    chapterSuggestionState,
    getChapterDetails,
    getChaptersForSubject,
    getFlashcardsForChapter,
    getPracticeQuestionsForChapter,
    toggleChapterCompleted,
    toggleChapterBookmarked,
    setChapterPriority,
    saveChapterNote,
    markChapterVerified,
    deleteChapter,
    addChapter,
    addVerifiedTopic,
    toggleTopicCompleted,
    toggleTopicBookmarked,
    markTopicVerified,
    deleteTopic,
    requestChapterAiNoteDraft,
    clearChapterAiDraft,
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

  const details = getChapterDetails(chapterId);
  const [noteText, setNoteText] = useState(details?.chapter.noteText ?? '');
  const [noteSavedBanner, setNoteSavedBanner] = useState(false);
  const [editableAiDraft, setEditableAiDraft] = useState('');
  const [showTopicModal, setShowTopicModal] = useState(false);
  const [showInfoDialog, setShowInfoDialog] = useState(false);
  const [showDeleteConfirm, setShowDeleteConfirm] = useState(false);

  useEffect(() => {
    setNoteText(details?.chapter.noteText ?? '');
  }, [chapterId, details?.chapter.noteText]);

  const scopedDraftState =
    chapterAiDraftState.targetId === chapterId
      ? chapterAiDraftState.state
      : { status: 'idle' as const };

  useEffect(() => {
    if (scopedDraftState.status === 'success') {
      setEditableAiDraft(scopedDraftState.data);
    }
  }, [scopedDraftState]);

  if (!details) {
    return (
      <div className="mx-auto w-full max-w-3xl space-y-4 px-4 pt-3">
        <div className="flex items-center gap-2">
          <BackNavigationButton onClick={goBack} />
          <h1 className="text-lg font-bold text-[var(--md-on-surface)]">অধ্যায়ের বিবরণ</h1>
        </div>
        <EmptyStateCard
          icon={BookOpen}
          title="অধ্যায়টি পাওয়া যায়নি"
          subtitle="সম্ভবত অধ্যায়টি মুছে ফেলা হয়েছে।"
        />
      </div>
    );
  }

  const { chapter, subject, topics, completedTopicCount, totalTopicCount } = details;
  const subjectChapters = getChaptersForSubject(subject.id);
  const flashcardsCount = getFlashcardsForChapter(chapter.id).length;
  const practiceCount = getPracticeQuestionsForChapter(chapter.id).length;
  const scopedSuggestionState =
    chapterSuggestionState.targetId === subject.id
      ? chapterSuggestionState.state
      : { status: 'idle' as const };

  const handleSaveOfflineNote = () => {
    saveChapterNote(chapter.id, noteText);
    setNoteSavedBanner(true);
    window.setTimeout(() => setNoteSavedBanner(false), 2500);
  };

  const handleApproveAiDraft = () => {
    const clean = editableAiDraft.trim();
    if (!clean) return;
    const merged = noteText.trim() ? `${noteText.trim()}\n\n${clean}` : clean;
    setNoteText(merged);
    saveChapterNote(chapter.id, merged);
    clearChapterAiDraft();
    setNoteSavedBanner(true);
    window.setTimeout(() => setNoteSavedBanner(false), 2500);
  };

  return (
    <div className="mx-auto w-full max-w-4xl space-y-4 px-4 pt-3 pb-16 md:px-6">
      {/* Top Bar */}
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

        <div className="flex shrink-0 items-center gap-1">
          <button
            type="button"
            data-testid="chapter_bookmark_button"
            aria-label="বুকমার্ক"
            onClick={() => toggleChapterBookmarked(chapter.id, !chapter.isBookmarked)}
            className="inline-flex h-9 w-9 items-center justify-center rounded-full text-[var(--md-primary)] hover:bg-[var(--md-surface-variant)] cursor-pointer"
          >
            <Bookmark
              className={`h-5 w-5 ${chapter.isBookmarked ? 'fill-current' : 'text-[var(--md-on-surface-variant)]'}`}
            />
          </button>
          <button
            type="button"
            aria-label="অধ্যায় মুছুন"
            onClick={() => setShowDeleteConfirm(true)}
            className="inline-flex h-9 w-9 items-center justify-center rounded-full text-[var(--md-error)] hover:bg-[var(--md-error-container)]/40 cursor-pointer"
          >
            <Trash2 className="h-5 w-5" />
          </button>
          <InfoIconButton onClick={() => setShowInfoDialog(true)} label="অধ্যায় বিবরণ তথ্য" />
        </div>
      </header>

      {/* Status, Verification & Priority Card */}
      <section className="space-y-3 rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-4">
        {chapter.summaryBn && (
          <p className="text-xs leading-relaxed text-[var(--md-on-surface-variant)]">
            {chapter.summaryBn}
          </p>
        )}

        <div className="flex flex-wrap items-center justify-between gap-2">
          <VerificationBadge status={chapter.verificationStatus} />
          {chapter.verificationStatus !== 'USER_VERIFIED' && (
            <button
              type="button"
              data-testid="verify_chapter_button"
              onClick={() => markChapterVerified(chapter.id, true)}
              className="inline-flex items-center gap-1 rounded-xl px-2.5 py-1 text-xs font-semibold text-[var(--md-primary)] hover:bg-[var(--md-primary-container)]/40 cursor-pointer"
            >
              <BadgeCheck className="h-3.5 w-3.5" />
              <span>যাচাইকৃত হিসেবে সংরক্ষণ</span>
            </button>
          )}
        </div>

        <div className="flex flex-wrap gap-2">
          <button
            type="button"
            data-testid="toggle_chapter_complete_chip"
            onClick={() => toggleChapterCompleted(chapter.id, !chapter.isCompleted)}
            className={`inline-flex flex-1 items-center justify-center gap-1.5 rounded-xl border px-3 py-2 text-xs font-semibold transition cursor-pointer ${
              chapter.isCompleted
                ? 'border-[var(--md-primary)] bg-[var(--md-primary-container)] text-[var(--md-on-primary-container)]'
                : 'border-[var(--md-outline)] text-[var(--md-on-surface)] hover:bg-[var(--md-surface-variant)]/40'
            }`}
          >
            {chapter.isCompleted ? (
              <CheckCircle2 className="h-4 w-4" />
            ) : (
              <Circle className="h-4 w-4" />
            )}
            <span>{chapter.isCompleted ? 'অধ্যায় সম্পন্ন' : 'সম্পন্ন চিহ্নিত করুন'}</span>
          </button>

          <button
            type="button"
            onClick={() => toggleChapterBookmarked(chapter.id, !chapter.isBookmarked)}
            className={`inline-flex items-center justify-center gap-1.5 rounded-xl border px-3 py-2 text-xs font-semibold transition cursor-pointer ${
              chapter.isBookmarked
                ? 'border-[var(--md-primary)] bg-[var(--md-primary-container)] text-[var(--md-on-primary-container)]'
                : 'border-[var(--md-outline)] text-[var(--md-on-surface)] hover:bg-[var(--md-surface-variant)]/40'
            }`}
          >
            <Bookmark className={`h-4 w-4 ${chapter.isBookmarked ? 'fill-current' : ''}`} />
            <span>{chapter.isBookmarked ? 'বুকমার্ক করা' : 'বুকমার্ক'}</span>
          </button>
        </div>

        <div className="border-t border-[var(--md-outline-variant)] pt-3">
          <ChapterPrioritySelectorRow
            selectedPriority={chapter.priorityLevel}
            onSelect={(level) => setChapterPriority(chapter.id, level)}
          />
        </div>
      </section>

      {/* Practice & Flashcards Card */}
      <section className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-tertiary-container)]/50 p-4">
        <div className="flex min-w-0 items-center gap-3">
          <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-[var(--md-tertiary-container)] text-[var(--md-on-tertiary-container)]">
            <HelpCircle className="h-5 w-5" />
          </div>
          <div>
            <div className="text-sm font-bold text-[var(--md-on-surface)]">
              ফ্ল্যাশকার্ড ও অনুশীলন (CQ / MCQ)
            </div>
            <div className="text-xs text-[var(--md-on-surface-variant)]">
              ফ্ল্যাশকার্ড: {toBanglaDigits(flashcardsCount)}টি • প্রশ্ন:{' '}
              {toBanglaDigits(practiceCount)}টি
            </div>
          </div>
        </div>
        <button
          type="button"
          data-testid="open_chapter_practice_button"
          onClick={() => pushRoute({ name: 'CHAPTER_PRACTICE', chapterId: chapter.id })}
          className="rounded-xl bg-[var(--md-primary)] px-4 py-2 text-xs font-semibold text-[var(--md-on-primary)] cursor-pointer"
        >
          চর্চা শুরু করুন
        </button>
      </section>

      {/* Topics & Subtopics */}
      <section className="space-y-2.5">
        <div className="flex items-center justify-between gap-2">
          <div>
            <h2 className="text-base font-bold text-[var(--md-on-surface)]">টপিক ও উপ-টপিক</h2>
            <p className="text-xs text-[var(--md-on-surface-variant)]">
              সম্পন্ন: {toBanglaDigits(completedTopicCount)}/{toBanglaDigits(totalTopicCount)}
            </p>
          </div>
          <button
            type="button"
            data-testid="open_topic_modal_button"
            onClick={() => setShowTopicModal(true)}
            className="inline-flex items-center gap-1 rounded-xl bg-[var(--md-primary-container)] px-3 py-1.5 text-xs font-semibold text-[var(--md-on-primary-container)] cursor-pointer"
          >
            <Plus className="h-4 w-4" />
            <span>টপিক / অধ্যায় যোগ</span>
          </button>
        </div>

        {topics.length === 0 ? (
          <EmptyStateCard
            icon={BookOpen}
            title="কোনো টপিক যোগ করা হয়নি"
            subtitle="উপরের 'টপিক / অধ্যায় যোগ' বোতামে ক্লিক করে এই অধ্যায়ের মূল টপিকসমূহ লিখুন।"
          />
        ) : (
          <div className="space-y-2">
            {topics.map((topic) => (
              <div
                key={topic.id}
                data-testid={`topic_row_${topic.id}`}
                className="flex items-start gap-3 rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-3.5"
              >
                <button
                  type="button"
                  onClick={() => toggleTopicCompleted(topic.id, !topic.isCompleted)}
                  aria-label="টপিক সম্পন্ন"
                  className="mt-0.5 shrink-0 text-[var(--md-primary)] cursor-pointer"
                >
                  {topic.isCompleted ? (
                    <CheckCircle2 className="h-5 w-5" />
                  ) : (
                    <Circle className="h-5 w-5 text-[var(--md-outline)]" />
                  )}
                </button>
                <div className="min-w-0 flex-1 space-y-1">
                  <div
                    className={`text-sm font-semibold ${
                      topic.isCompleted
                        ? 'line-through text-[var(--md-on-surface-variant)]'
                        : 'text-[var(--md-on-surface)]'
                    }`}
                  >
                    {topic.titleBn}
                  </div>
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
                        className="text-[11px] font-semibold text-[var(--md-primary)] hover:underline cursor-pointer"
                      >
                        যাচাই করুন
                      </button>
                    )}
                  </div>
                </div>
                <div className="flex shrink-0 items-center gap-1">
                  <button
                    type="button"
                    aria-label="টপিক বুকমার্ক"
                    onClick={() => toggleTopicBookmarked(topic.id, !topic.isBookmarked)}
                    className="rounded-full p-1 text-[var(--md-primary)] hover:bg-[var(--md-surface-variant)] cursor-pointer"
                  >
                    <Bookmark
                      className={`h-4 w-4 ${topic.isBookmarked ? 'fill-current' : 'text-[var(--md-outline)]'}`}
                    />
                  </button>
                  <button
                    type="button"
                    aria-label="টপিক মুছুন"
                    onClick={() => deleteTopic(topic.id)}
                    className="rounded-full p-1 text-[var(--md-error)] hover:bg-[var(--md-error-container)]/40 cursor-pointer"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
              </div>
            ))}
          </div>
        )}
      </section>

      {/* Offline Notes Card */}
      <section className="space-y-2.5 rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-4">
        <div className="flex items-center justify-between gap-2">
          <h2 className="text-base font-bold text-[var(--md-on-surface)]">অফলাইন অধ্যয়ন নোট</h2>
          {chapter.noteUpdatedAt > 0 && (
            <span className="text-[11px] text-[var(--md-on-surface-variant)]">
              হালনাগাদ: {new Date(chapter.noteUpdatedAt).toLocaleDateString('bn-BD')}
            </span>
          )}
        </div>
        <textarea
          rows={5}
          value={noteText}
          onChange={(e) => setNoteText(e.target.value)}
          data-testid="chapter_note_textarea"
          placeholder="এই অধ্যায়ের গুরুত্বপূর্ণ সংজ্ঞা, সূত্র, জাবেদা বা মনে রাখার পয়েন্ট লিখুন..."
          className="w-full rounded-xl border border-[var(--md-outline)] bg-[var(--md-background)] p-3 text-sm leading-relaxed text-[var(--md-on-surface)] outline-none focus:border-[var(--md-primary)]"
        />
        <div className="flex items-center justify-between gap-2">
          {noteSavedBanner ? (
            <span className="text-xs font-semibold text-[var(--md-primary)]">
              নোট সংরক্ষিত হয়েছে!
            </span>
          ) : (
            <span className="text-xs text-[var(--md-on-surface-variant)]">
              সম্পূর্ণ অফলাইনে সংরক্ষিত হয়
            </span>
          )}
          <button
            type="button"
            data-testid="save_chapter_note_button"
            onClick={handleSaveOfflineNote}
            className="inline-flex items-center gap-1.5 rounded-xl bg-[var(--md-primary)] px-4 py-2 text-xs font-semibold text-[var(--md-on-primary)] cursor-pointer"
          >
            <Save className="h-4 w-4" />
            <span>নোট সংরক্ষণ করুন</span>
          </button>
        </div>
      </section>

      {/* AI Explanation & Note Draft Card */}
      <section className="space-y-3 rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface-variant)]/40 p-4">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div className="flex items-center gap-2">
            <Sparkles className="h-4 w-4 text-[var(--md-primary)]" />
            <h3 className="text-sm font-bold text-[var(--md-on-surface)]">
              AI ব্যাখ্যা ও নোট খসড়া
            </h3>
          </div>
          {aiModeStatus.isAiActive ? (
            <button
              type="button"
              disabled={scopedDraftState.status === 'loading'}
              onClick={() => requestChapterAiNoteDraft(details, false)}
              className="rounded-xl bg-[var(--md-primary)] px-3 py-1.5 text-xs font-semibold text-[var(--md-on-primary)] disabled:opacity-50 cursor-pointer"
            >
              {scopedDraftState.status === 'loading' ? 'খসড়া তৈরি হচ্ছে...' : 'AI খসড়া তৈরি করুন'}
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
              className="rounded-xl px-2.5 py-1 text-xs font-semibold text-[var(--md-primary)] hover:bg-[var(--md-primary-container)]/40 cursor-pointer"
            >
              AI ও অফলাইন মোড দেখুন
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

        {scopedDraftState.status === 'idle' && (
          <p className="text-xs text-[var(--md-on-surface-variant)]">
            {aiModeStatus.isAiActive
              ? 'চাইলে এই অধ্যায়ের মূল ধারণা ও পরীক্ষার টিপসের খসড়া তৈরি করে আপনার নোটে যুক্ত করতে পারেন।'
              : !aiModeStatus.preferOfflineMode && !aiModeStatus.isSignedIn
                ? 'AI নোট খসড়া তৈরি করতে আপনার Google অ্যাকাউন্ট দিয়ে সাইন-ইন করুন। তবে উপরে অফলাইনে যেকোনো নোট লিখতে পারবেন।'
                : aiModeStatus.preferOfflineMode
                  ? 'বর্তমানে অফলাইন মোড চলছে। উপরে নিজে নোট লিখতে পারেন অথবা সেটিংস থেকে AI মোড সক্রিয় করতে পারেন।'
                  : 'সার্ভারে GEMINI_API_KEY সেট করা নেই। AI নোট খসড়া চালু করতে Settings > Secrets প্যানেলে GEMINI_API_KEY যোগ করুন।'}
          </p>
        )}

        {scopedDraftState.status === 'loading' && (
          <div className="flex items-center gap-2 text-xs text-[var(--md-on-surface-variant)]">
            <Loader2 className="h-4 w-4 animate-spin text-[var(--md-primary)]" />
            <span>অধ্যায়ের নোট খসড়া তৈরি করা হচ্ছে...</span>
          </div>
        )}

        {scopedDraftState.status === 'error' && (
          <p className="text-xs text-[var(--md-error)]">{scopedDraftState.message}</p>
        )}

        {scopedDraftState.status === 'success' && (
          <div className="space-y-2.5">
            <div className="flex items-center justify-between gap-2">
              <p className="text-xs font-semibold text-[var(--md-primary)]">
                খসড়া পর্যালোচনা ও সম্পাদনা করে অনুমোদন দিন:
              </p>
              <button
                type="button"
                onClick={() => requestChapterAiNoteDraft(details, true)}
                className="text-xs font-semibold text-[var(--md-secondary)] hover:underline cursor-pointer"
              >
                নতুন করে আনুন
              </button>
            </div>
            <textarea
              rows={6}
              value={editableAiDraft}
              onChange={(e) => setEditableAiDraft(e.target.value)}
              className="w-full rounded-xl border border-[var(--md-outline)] bg-[var(--md-surface)] p-3 text-xs leading-relaxed text-[var(--md-on-surface)] outline-none focus:border-[var(--md-primary)]"
            />
            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={clearChapterAiDraft}
                className="rounded-xl border border-[var(--md-outline)] px-3 py-1.5 text-xs font-semibold text-[var(--md-on-surface-variant)] cursor-pointer"
              >
                বাতিল
              </button>
              <button
                type="button"
                onClick={handleApproveAiDraft}
                className="inline-flex items-center gap-1 rounded-xl bg-[var(--md-primary)] px-3.5 py-1.5 text-xs font-semibold text-[var(--md-on-primary)] cursor-pointer"
              >
                <Check className="h-3.5 w-3.5" />
                <span>নোটে যুক্ত করুন</span>
              </button>
            </div>
          </div>
        )}
      </section>

      <ChapterTopicModal
        open={showTopicModal}
        subject={subject}
        currentChapter={chapter}
        subjectChapters={subjectChapters}
        allTopics={allTopics}
        isAiAvailable={aiModeStatus.isAiActive}
        preferOfflineMode={aiModeStatus.preferOfflineMode}
        isSignedIn={aiModeStatus.isSignedIn}
        authActionBusy={authActionBusy}
        authError={authError}
        chapterSuggestionState={scopedSuggestionState}
        onDismiss={() => setShowTopicModal(false)}
        onSaveTopicManual={(title, subtopics) => {
          addVerifiedTopic(chapter.id, title, subtopics);
          setShowTopicModal(false);
        }}
        onSaveChapterManual={(num, title, summary) => {
          addChapter(subject.id, num, title, summary, 'USER_VERIFIED');
          setShowTopicModal(false);
        }}
        onRequestMissingChaptersAi={(hint, forceRefresh = false) =>
          requestChapterSuggestions(subject, subjectChapters, hint, forceRefresh)
        }
        onToggleChapterDraftSelection={(draftId) =>
          toggleChapterDraftSelection(subject.id, draftId)
        }
        onApproveSelectedChapters={() => {
          approveAndSaveChapterDrafts(subject.id);
          setShowTopicModal(false);
        }}
        onClearChapterDrafts={clearChapterSuggestions}
        onSignInWithGoogle={() => {
          void signInWithGoogle();
        }}
        onClearAuthError={clearAuthError}
        onOpenAiSettings={() => {
          setShowTopicModal(false);
          pushRoute({ name: 'AI_SETTINGS' });
        }}
      />

      {showDeleteConfirm && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4 backdrop-blur-xs"
          onClick={() => setShowDeleteConfirm(false)}
        >
          <div
            className="w-full max-w-sm rounded-3xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-5 shadow-xl"
            onClick={(e) => e.stopPropagation()}
          >
            <h3 className="text-base font-bold text-[var(--md-on-surface)]">
              অধ্যায়টি মুছে ফেলবেন?
            </h3>
            <p className="mt-2 text-xs text-[var(--md-on-surface-variant)]">
              এই অধ্যায় এবং এর সকল টপিক, নোট, ফ্ল্যাশকার্ড ও প্রশ্ন স্থায়ীভাবে মুছে যাবে।
            </p>
            <div className="mt-4 flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setShowDeleteConfirm(false)}
                className="rounded-xl px-3.5 py-2 text-xs font-semibold text-[var(--md-on-surface-variant)] hover:bg-[var(--md-surface-variant)] cursor-pointer"
              >
                বাতিল
              </button>
              <button
                type="button"
                onClick={() => {
                  deleteChapter(chapter.id);
                  setShowDeleteConfirm(false);
                  goBack();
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
        title="অধ্যায় বিবরণ নির্দেশিকা"
        items={[
          [
            'টপিক ভিত্তিক অগ্রগতি',
            'সবগুলো টপিক সম্পন্ন চিহ্নিত করলে মূল অধ্যায়টি স্বয়ংক্রিয়ভাবে সম্পন্ন হয়ে যায়।',
          ],
          [
            'নোট ও খসড়া যাচাই',
            'অফলাইন নোট সরাসরি সংরক্ষণ করা যায়। AI দিয়ে খসড়া আনলে তা সম্পাদনা ও অনুমোদনের পরই সংরক্ষিত হয়।',
          ],
          [
            'ফ্ল্যাশকার্ড ও CQ/MCQ',
            'সক্রিয় পুনরুদ্ধার ও পরীক্ষার প্রস্তুতির জন্য অধ্যায়ভিত্তিক অনুশীলন মোড ব্যবহার করুন।',
          ],
        ]}
        onDismiss={() => setShowInfoDialog(false)}
      />
    </div>
  );
}
