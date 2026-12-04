import React, { useMemo, useState } from 'react';
import {
  Bookmark,
  CheckCircle2,
  Download,
  Edit3,
  HelpCircle,
  Layers,
  Share2,
} from 'lucide-react';
import {
  EmptyStateCard,
  InfoIconButton,
  LabeledProgressBar,
  PaperBadge,
  StudyInfoDialog,
  SubjectAnalyticsCard,
} from '../components/StudyComponents';
import { useStudyHub } from '../context/StudyHubContext';
import { downloadTextFile } from '../utils/backupExport';
import { toBanglaDigits } from '../utils/guidanceEngine';

export function StudyMaterialsScreen() {
  const {
    subjects,
    chapters,
    topics,
    flashcards,
    practiceQuestions,
    subjectsWithStats,
    summaryStats,
    backupFeedbackState,
    exportNotesText,
    notifyBackupSuccess,
    notifyBackupError,
    clearBackupFeedback,
    pushRoute,
  } = useStudyHub();

  const [selectedTab, setSelectedTab] = useState<0 | 1 | 2>(0);
  const [showInfoDialog, setShowInfoDialog] = useState(false);

  const subjectMap = useMemo(
    () => new Map(subjects.map((s) => [s.id, s])),
    [subjects],
  );
  const chapterMap = useMemo(
    () => new Map(chapters.map((c) => [c.id, c])),
    [chapters],
  );

  const notedChapters = useMemo(
    () => chapters.filter((c) => c.noteText.trim().length > 0),
    [chapters],
  );
  const bookmarkedChapters = useMemo(
    () => chapters.filter((c) => c.isBookmarked),
    [chapters],
  );
  const bookmarkedTopics = useMemo(
    () => topics.filter((t) => t.isBookmarked),
    [topics],
  );

  const boardFocusTotal = useMemo(
    () => chapters.filter((c) => c.priorityLevel === 'BOARD_FOCUS').length,
    [chapters],
  );
  const boardFocusCompleted = useMemo(
    () => chapters.filter((c) => c.priorityLevel === 'BOARD_FOCUS' && c.isCompleted).length,
    [chapters],
  );
  const flashcardsMastered = useMemo(
    () => flashcards.filter((f) => f.masteryLevel >= 2).length,
    [flashcards],
  );
  const revisionQueueCount = useMemo(
    () =>
      practiceQuestions.filter((q) => q.needsRevision).length +
      flashcards.filter((f) => f.masteryLevel < 2).length,
    [practiceQuestions, flashcards],
  );

  const handleExportTxt = () => {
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
        await navigator.share({
          title: 'StudyHub HSC নোটসমূহ',
          text: txt,
        });
        return;
      } catch (err) {
        if (err instanceof DOMException && err.name === 'AbortError') return;
      }
    }
    try {
      await navigator.clipboard.writeText(txt);
      notifyBackupSuccess('নোটসমূহ ক্লিপবোর্ডে কপি করা হয়েছে।');
    } catch {
      handleExportTxt();
    }
  };

  return (
    <div className="mx-auto w-full max-w-4xl space-y-4 px-4 pt-3 pb-28 md:px-6 md:pb-10">
      {/* Header */}
      <header className="flex items-start justify-between gap-2 pt-1">
        <div>
          <h1 className="text-xl font-bold text-[var(--md-on-surface)]">সংগ্রহ ও অগ্রগতি</h1>
          <p className="text-xs text-[var(--md-on-surface-variant)]">
            সংরক্ষিত নোট, বুকমার্ক, ফ্ল্যাশকার্ড এবং বিষয়ভিত্তিক অগ্রগতি
          </p>
        </div>
        <div className="flex items-center gap-1">
          <button
            type="button"
            onClick={() => pushRoute({ name: 'SYLLABUS', initialSubjectId: null })}
            className="rounded-xl px-2.5 py-1.5 text-xs font-semibold text-[var(--md-primary)] hover:bg-[var(--md-primary-container)]/40 cursor-pointer"
          >
            সিলেবাস
          </button>
          <InfoIconButton onClick={() => setShowInfoDialog(true)} label="সংগ্রহ তথ্য" />
        </div>
      </header>

      {/* Summary Banner Card */}
      <section className="space-y-3 rounded-3xl bg-[var(--md-secondary-container)]/75 p-4 text-[var(--md-on-surface)]">
        <div className="flex flex-wrap items-center justify-between gap-2 text-xs font-bold text-[var(--md-on-secondary-container)]">
          <span>মোট নোট: {toBanglaDigits(summaryStats.savedNotesCount)}টি</span>
          <span>বুকমার্ক: {toBanglaDigits(summaryStats.bookmarkedCount)}টি</span>
          <span>যাচাইকৃত: {toBanglaDigits(summaryStats.verifiedItemsCount)}টি</span>
        </div>
        <LabeledProgressBar
          progress={summaryStats.overallProgressFraction}
          percent={summaryStats.overallPercent}
          label="সর্বমোট সিলেবাস অগ্রগতি"
        />
      </section>

      {/* Revision Quiz Card */}
      <button
        type="button"
        data-testid="materials_revision_quiz_button"
        onClick={() => pushRoute({ name: 'REVISION_QUIZ' })}
        className="flex w-full items-center gap-3 rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-tertiary-container)]/50 p-3.5 text-left transition hover:border-[var(--md-primary)]/50 cursor-pointer"
      >
        <HelpCircle className="h-5 w-5 shrink-0 text-[var(--md-primary)]" />
        <div className="min-w-0 flex-1">
          <div className="text-sm font-bold text-[var(--md-on-surface)]">অধ্যায়ভিত্তিক কুইজ ও রিভিশন</div>
          <div className="text-xs text-[var(--md-on-surface-variant)]">
            {practiceQuestions.length > 0
              ? `মোট ${toBanglaDigits(practiceQuestions.length)}টি সংরক্ষিত প্রশ্ন ও ${toBanglaDigits(revisionQueueCount)}টি রিভিশন আইটেম`
              : 'অধ্যায়ের সংরক্ষিত প্রশ্ন, ভুল MCQ, বুকমার্ক ও ফ্ল্যাশকার্ড চর্চা করুন'}
          </div>
        </div>
        <span className="text-xs font-bold text-[var(--md-primary)]">খুলুন</span>
      </button>

      {/* Tabs */}
      <div className="grid grid-cols-3 rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-1">
        {[
          { idx: 0 as const, label: 'নোটসমূহ' },
          { idx: 1 as const, label: 'বুকমার্ক' },
          { idx: 2 as const, label: 'অগ্রগতি' },
        ].map((tab) => {
          const active = selectedTab === tab.idx;
          return (
            <button
              key={tab.idx}
              type="button"
              onClick={() => setSelectedTab(tab.idx)}
              className={`rounded-xl py-2 text-xs font-semibold transition cursor-pointer ${
                active
                  ? 'bg-[var(--md-primary-container)] text-[var(--md-on-primary-container)]'
                  : 'text-[var(--md-on-surface-variant)] hover:bg-[var(--md-surface-variant)]/40'
              }`}
            >
              {tab.label}
            </button>
          );
        })}
      </div>

      {/* Tab Content */}
      {selectedTab === 0 && (
        <div className="space-y-3">
          <div className="flex flex-wrap gap-2">
            <button
              type="button"
              data-testid="export_notes_txt_button"
              onClick={handleExportTxt}
              className="inline-flex flex-1 items-center justify-center gap-1.5 rounded-xl border border-[var(--md-outline)] bg-[var(--md-surface)] px-3 py-2 text-xs font-semibold text-[var(--md-primary)] hover:bg-[var(--md-surface-variant)]/40 cursor-pointer"
            >
              <Download className="h-4 w-4" />
              <span>টেক্সট (.txt) ডাউনলোড</span>
            </button>
            <button
              type="button"
              data-testid="share_notes_button"
              onClick={handleShareNotes}
              className="inline-flex flex-1 items-center justify-center gap-1.5 rounded-xl bg-[var(--md-primary-container)] px-3 py-2 text-xs font-semibold text-[var(--md-on-primary-container)] hover:opacity-90 cursor-pointer"
            >
              <Share2 className="h-4 w-4" />
              <span>নোট শেয়ার / কপি করুন</span>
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

          {notedChapters.length === 0 ? (
            <EmptyStateCard
              icon={Edit3}
              title="এখনো কোনো নোট সংরক্ষিত নেই"
              subtitle="যেকোনো অধ্যায়ের বিবরণ পাতায় গিয়ে অফলাইনে বা AI-এর সাহায্যে নোট সংরক্ষণ করুন।"
            />
          ) : (
            <div className="space-y-2.5">
              {notedChapters.map((chapter) => {
                const subject = subjectMap.get(chapter.subjectId);
                return (
                  <button
                    key={chapter.id}
                    type="button"
                    onClick={() => pushRoute({ name: 'CHAPTER_DETAILS', chapterId: chapter.id })}
                    className="w-full rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-3.5 text-left transition hover:border-[var(--md-primary)]/50 cursor-pointer"
                  >
                    <div className="text-xs font-semibold text-[var(--md-primary)]">
                      {subject ? `${subject.nameBn} (${subject.paperLabel})` : 'বিষয়'}
                    </div>
                    <div className="mt-0.5 text-sm font-bold text-[var(--md-on-surface)]">
                      অধ্যায় {toBanglaDigits(chapter.chapterNumber)}: {chapter.titleBn}
                    </div>
                    <p className="mt-1.5 line-clamp-4 whitespace-pre-line text-xs leading-relaxed text-[var(--md-on-surface-variant)]">
                      {chapter.noteText}
                    </p>
                  </button>
                );
              })}
            </div>
          )}
        </div>
      )}

      {selectedTab === 1 && (
        <div className="space-y-3">
          {bookmarkedChapters.length === 0 && bookmarkedTopics.length === 0 ? (
            <EmptyStateCard
              icon={Bookmark}
              title="কোনো বুকমার্ক নেই"
              subtitle="গুরুত্বপূর্ণ অধ্যায় বা টপিক বুকমার্ক করলে দ্রুত রিভিশনের জন্য এখানে দেখাবে।"
            />
          ) : (
            <div className="space-y-3">
              {bookmarkedChapters.length > 0 && (
                <div className="space-y-2">
                  <h3 className="text-xs font-bold text-[var(--md-primary)]">
                    বুকমার্ক করা অধ্যায়সমূহ ({toBanglaDigits(bookmarkedChapters.length)}টি)
                  </h3>
                  {bookmarkedChapters.map((chapter) => {
                    const subject = subjectMap.get(chapter.subjectId);
                    return (
                      <button
                        key={chapter.id}
                        type="button"
                        onClick={() => pushRoute({ name: 'CHAPTER_DETAILS', chapterId: chapter.id })}
                        className="flex w-full items-center gap-3 rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-3.5 text-left transition hover:border-[var(--md-primary)]/50 cursor-pointer"
                      >
                        <Bookmark className="h-5 w-5 shrink-0 fill-current text-[var(--md-primary)]" />
                        <div className="min-w-0 flex-1">
                          <div className="text-xs text-[var(--md-primary)]">
                            {subject ? `${subject.nameBn} (${subject.paperLabel})` : ''}
                          </div>
                          <div className="text-sm font-bold text-[var(--md-on-surface)]">
                            অধ্যায় {toBanglaDigits(chapter.chapterNumber)}: {chapter.titleBn}
                          </div>
                        </div>
                      </button>
                    );
                  })}
                </div>
              )}

              {bookmarkedTopics.length > 0 && (
                <div className="space-y-2">
                  <h3 className="text-xs font-bold text-[var(--md-primary)]">
                    বুকমার্ক করা টপিকসমূহ ({toBanglaDigits(bookmarkedTopics.length)}টি)
                  </h3>
                  {bookmarkedTopics.map((topic) => {
                    const parentChapter = chapterMap.get(topic.chapterId);
                    const subject = parentChapter
                      ? subjectMap.get(parentChapter.subjectId)
                      : undefined;
                    return (
                      <button
                        key={topic.id}
                        type="button"
                        onClick={() => {
                          if (parentChapter) {
                            pushRoute({ name: 'CHAPTER_DETAILS', chapterId: parentChapter.id });
                          }
                        }}
                        className="flex w-full items-start gap-3 rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-3.5 text-left transition hover:border-[var(--md-primary)]/50 cursor-pointer"
                      >
                        <Bookmark className="mt-0.5 h-4 w-4 shrink-0 fill-current text-[var(--md-secondary)]" />
                        <div className="min-w-0 flex-1">
                          <div className="text-xs text-[var(--md-on-surface-variant)]">
                            {subject?.nameBn ?? ''} • অধ্যায়{' '}
                            {toBanglaDigits(parentChapter?.chapterNumber ?? 0)}
                          </div>
                          <div className="text-sm font-semibold text-[var(--md-on-surface)]">
                            {topic.titleBn}
                          </div>
                          {topic.subtopicsText && (
                            <div className="text-xs text-[var(--md-on-surface-variant)]">
                              {topic.subtopicsText}
                            </div>
                          )}
                        </div>
                      </button>
                    );
                  })}
                </div>
              )}
            </div>
          )}
        </div>
      )}

      {selectedTab === 2 && (
        <div className="space-y-3">
          <SubjectAnalyticsCard
            subjectsWithStats={subjectsWithStats}
            boardFocusCompleted={boardFocusCompleted}
            boardFocusTotal={boardFocusTotal}
            flashcardsMastered={flashcardsMastered}
            flashcardsTotal={flashcards.length}
            revisionQueueCount={revisionQueueCount}
          />

          <div className="grid grid-cols-1 gap-2.5 md:grid-cols-2">
            {subjectsWithStats.map((stat) => (
              <button
                key={stat.subject.id}
                type="button"
                onClick={() => pushRoute({ name: 'SUBJECT_DETAILS', subjectId: stat.subject.id })}
                className="w-full space-y-2 rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-3.5 text-left transition hover:border-[var(--md-primary)]/50 cursor-pointer"
              >
                <div className="flex items-center justify-between gap-2">
                  <span className="truncate text-sm font-bold text-[var(--md-on-surface)]">
                    {stat.subject.nameBn}
                  </span>
                  <PaperBadge label={stat.subject.paperLabel} />
                </div>
                <LabeledProgressBar
                  progress={stat.progressFraction}
                  percent={stat.progressPercent}
                  label={`অধ্যায় ${toBanglaDigits(stat.completedChapters)}/${toBanglaDigits(stat.totalChapters)} • যাচাইকৃত ${toBanglaDigits(stat.verifiedChapters)}`}
                />
              </button>
            ))}
          </div>
        </div>
      )}

      <StudyInfoDialog
        open={showInfoDialog}
        title="সংগ্রহ ও রিভিশন তথ্য"
        items={[
          [
            'নোটসমূহ ও এক্সপোর্ট',
            'অধ্যায়ের ভেতরে লেখা সব নোট এখানে একত্রে থাকে। .txt হিসেবে ডাউনলোড বা শেয়ার/কপি করে নিতে পারবেন।',
          ],
          [
            'বুকমার্ক',
            'জরুরি রিভিশনের জন্য অধ্যায় ও টপিক বুকমার্ক করলে এই ট্যাবে সরাসরি পাওয়া যাবে।',
          ],
          [
            'অগ্রগতি চার্ট',
            'বোর্ড ফোকাস অধ্যায়, ফ্ল্যাশকার্ড আয়ত্ত এবং প্রতিটি বিষয়ের শতকরা অগ্রগতি বিশ্লেষণ এখানে দেখা যায়।',
          ],
        ]}
        onDismiss={() => setShowInfoDialog(false)}
      />
    </div>
  );
}
