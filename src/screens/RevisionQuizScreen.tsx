import React, { useEffect, useMemo, useState } from 'react';
import {
  ArrowLeft,
  ArrowRight,
  Award,
  Bookmark,
  Check,
  CheckCircle2,
  ChevronDown,
  ChevronUp,
  HelpCircle,
  Plus,
  RotateCcw,
  XCircle,
} from 'lucide-react';
import { BackNavigationButton, EmptyStateCard } from '../components/StudyComponents';
import { useStudyHub } from '../context/StudyHubContext';
import { PracticeQuestionEntity } from '../types/study';
import { toBanglaDigits } from '../utils/guidanceEngine';

type QuizTab = 'QUIZ' | 'WRONG' | 'BOOKMARKED' | 'CARDS';

interface QuizAnswerRecord {
  selectedOption?: string;
  isCorrect: boolean;
}

export function RevisionQuizScreen({
  initialSubjectId = null,
  initialChapterId = null,
}: {
  initialSubjectId?: number | null;
  initialChapterId?: number | null;
}) {
  const {
    subjects,
    chapters,
    flashcards,
    practiceQuestions,
    updateFlashcardMastery,
    togglePracticeQuestionBookmark,
    markPracticeQuestionNeedsRevision,
    pushRoute,
    goBack,
  } = useStudyHub();

  const safeSubjects = Array.isArray(subjects) ? subjects : [];
  const safeChapters = Array.isArray(chapters) ? chapters : [];
  const safeFlashcards = Array.isArray(flashcards) ? flashcards : [];
  const safeQuestions = Array.isArray(practiceQuestions) ? practiceQuestions : [];

  const subjectMap = useMemo(
    () => new Map(safeSubjects.map((s) => [s.id, s])),
    [safeSubjects],
  );
  const chapterMap = useMemo(
    () => new Map(safeChapters.map((c) => [c.id, c])),
    [safeChapters],
  );

  // Derive initial subject from initialChapterId if provided
  const resolvedInitialSubjectId = useMemo(() => {
    if (initialChapterId) {
      const ch = safeChapters.find((c) => c.id === initialChapterId);
      if (ch) return ch.subjectId;
    }
    return initialSubjectId ?? null;
  }, [initialChapterId, initialSubjectId, safeChapters]);

  const [tab, setTab] = useState<QuizTab>('QUIZ');
  const [selectedSubjectId, setSelectedSubjectId] = useState<number | 'ALL'>(
    resolvedInitialSubjectId ?? 'ALL',
  );
  const [selectedChapterId, setSelectedChapterId] = useState<number | 'ALL'>(
    initialChapterId ?? 'ALL',
  );
  const [questionTypeFilter, setQuestionTypeFilter] = useState<'ALL' | 'MCQ' | 'CQ'>('ALL');
  const [currentIndex, setCurrentIndex] = useState(0);
  const [quizAnswers, setQuizAnswers] = useState<Record<number, QuizAnswerRecord>>({});
  const [showSummary, setShowSummary] = useState(false);

  const subjectChapters = useMemo(() => {
    const list =
      selectedSubjectId === 'ALL'
        ? safeChapters
        : safeChapters.filter((c) => c.subjectId === selectedSubjectId);
    return [...list].sort((a, b) => a.orderIndex - b.orderIndex || a.chapterNumber - b.chapterNumber);
  }, [safeChapters, selectedSubjectId]);

  // Keep selectedChapterId valid when subject changes
  useEffect(() => {
    if (selectedChapterId !== 'ALL') {
      const existsInScope = subjectChapters.some((c) => c.id === selectedChapterId);
      if (!existsInScope) {
        setSelectedChapterId('ALL');
      }
    }
  }, [subjectChapters, selectedChapterId]);

  const questionCountBySubject = useMemo(() => {
    const counts = new Map<number, number>();
    for (const q of safeQuestions) {
      const ch = chapterMap.get(q.chapterId);
      if (!ch) continue;
      counts.set(ch.subjectId, (counts.get(ch.subjectId) ?? 0) + 1);
    }
    return counts;
  }, [safeQuestions, chapterMap]);

  const questionCountByChapter = useMemo(() => {
    const counts = new Map<number, number>();
    for (const q of safeQuestions) {
      counts.set(q.chapterId, (counts.get(q.chapterId) ?? 0) + 1);
    }
    return counts;
  }, [safeQuestions]);

  const filteredQuizQuestions = useMemo(() => {
    return safeQuestions.filter((q) => {
      if (selectedChapterId !== 'ALL') {
        if (q.chapterId !== selectedChapterId) return false;
      } else if (selectedSubjectId !== 'ALL') {
        const ch = chapterMap.get(q.chapterId);
        if (!ch || ch.subjectId !== selectedSubjectId) return false;
      }
      if (questionTypeFilter !== 'ALL' && q.questionType !== questionTypeFilter) {
        return false;
      }
      return true;
    });
  }, [safeQuestions, selectedChapterId, selectedSubjectId, questionTypeFilter, chapterMap]);

  // Reset active session state cleanly when filter scope changes
  useEffect(() => {
    setCurrentIndex(0);
    setQuizAnswers({});
    setShowSummary(false);
  }, [selectedSubjectId, selectedChapterId, questionTypeFilter]);

  useEffect(() => {
    if (currentIndex >= filteredQuizQuestions.length && filteredQuizQuestions.length > 0) {
      setCurrentIndex(filteredQuizQuestions.length - 1);
    }
  }, [currentIndex, filteredQuizQuestions.length]);

  const wrongMcqs = useMemo(
    () => safeQuestions.filter((q) => q.needsRevision),
    [safeQuestions],
  );
  const bookmarkedQuestions = useMemo(
    () => safeQuestions.filter((q) => q.isBookmarked),
    [safeQuestions],
  );
  const reviewCards = useMemo(
    () => safeFlashcards.filter((f) => f.masteryLevel < 2),
    [safeFlashcards],
  );

  const chapterSubtitle = (chapterId: number) => {
    const ch = chapterMap.get(chapterId);
    const sub = ch ? subjectMap.get(ch.subjectId) : undefined;
    if (!ch) return '';
    return `${sub?.nameBn ?? ''} • অধ্যায় ${toBanglaDigits(ch.chapterNumber)}: ${ch.titleBn}`;
  };

  const activeQuestion = filteredQuizQuestions[currentIndex] ?? null;
  const answeredCount = filteredQuizQuestions.filter((q) => Boolean(quizAnswers[q.id])).length;
  const correctCount = filteredQuizQuestions.filter((q) => quizAnswers[q.id]?.isCorrect).length;

  const handleRecordQuizAnswer = (
    question: PracticeQuestionEntity,
    isCorrect: boolean,
    selectedOption?: string,
  ) => {
    setQuizAnswers((prev) => ({
      ...prev,
      [question.id]: { selectedOption, isCorrect },
    }));
    markPracticeQuestionNeedsRevision(question.id, !isCorrect, true);
  };

  const handleRestartQuiz = () => {
    setQuizAnswers({});
    setCurrentIndex(0);
    setShowSummary(false);
  };

  const handleOpenAddQuestionsForScope = () => {
    if (selectedChapterId !== 'ALL') {
      pushRoute({ name: 'CHAPTER_PRACTICE', chapterId: selectedChapterId });
      return;
    }
    if (selectedSubjectId !== 'ALL') {
      if (subjectChapters.length > 0) {
        pushRoute({ name: 'CHAPTER_PRACTICE', chapterId: subjectChapters[0].id });
      } else {
        pushRoute({ name: 'SUBJECT_DETAILS', subjectId: selectedSubjectId });
      }
      return;
    }
    if (safeChapters.length > 0) {
      pushRoute({ name: 'CHAPTER_PRACTICE', chapterId: safeChapters[0].id });
      return;
    }
    pushRoute({ name: 'SUBJECTS' });
  };

  return (
    <div className="mx-auto w-full max-w-4xl space-y-4 px-4 pt-3 pb-16 md:px-6">
      <header className="flex items-center gap-2 pt-1">
        <BackNavigationButton onClick={goBack} />
        <div>
          <h1 className="text-lg font-bold text-[var(--md-on-surface)]">
            অধ্যায়ভিত্তিক কুইজ ও রিভিশন
          </h1>
          <p className="text-xs text-[var(--md-on-surface-variant)]">
            অধ্যায়ে সংরক্ষিত প্রশ্ন দিয়ে কুইজ দিন এবং ভুল প্রশ্ন ও ফ্ল্যাশকার্ড রিভিশন করুন
          </p>
        </div>
      </header>

      {/* Summary Banner */}
      <section className="grid grid-cols-4 gap-2 rounded-2xl bg-[var(--md-tertiary-container)]/60 p-3 text-center">
        <div>
          <div className="text-base font-bold text-[var(--md-on-tertiary-container)]">
            {toBanglaDigits(safeQuestions.length)}টি
          </div>
          <div className="text-[11px] text-[var(--md-on-surface-variant)]">সংরক্ষিত প্রশ্ন</div>
        </div>
        <div>
          <div className="text-base font-bold text-[var(--md-on-tertiary-container)]">
            {toBanglaDigits(wrongMcqs.length)}টি
          </div>
          <div className="text-[11px] text-[var(--md-on-surface-variant)]">ভুল / রিভিশন</div>
        </div>
        <div>
          <div className="text-base font-bold text-[var(--md-on-tertiary-container)]">
            {toBanglaDigits(bookmarkedQuestions.length)}টি
          </div>
          <div className="text-[11px] text-[var(--md-on-surface-variant)]">বুকমার্ক</div>
        </div>
        <div>
          <div className="text-base font-bold text-[var(--md-on-tertiary-container)]">
            {toBanglaDigits(reviewCards.length)}টি
          </div>
          <div className="text-[11px] text-[var(--md-on-surface-variant)]">ফ্ল্যাশকার্ড</div>
        </div>
      </section>

      {/* Tabs */}
      <div className="grid grid-cols-2 gap-1 rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-1 sm:grid-cols-4">
        {[
          { key: 'QUIZ' as const, label: `কুইজ (${toBanglaDigits(safeQuestions.length)})` },
          { key: 'WRONG' as const, label: `ভুল প্রশ্ন (${toBanglaDigits(wrongMcqs.length)})` },
          {
            key: 'BOOKMARKED' as const,
            label: `বুকমার্ক (${toBanglaDigits(bookmarkedQuestions.length)})`,
          },
          { key: 'CARDS' as const, label: `কার্ড (${toBanglaDigits(reviewCards.length)})` },
        ].map((t) => (
          <button
            key={t.key}
            type="button"
            data-testid={`quiz_tab_${t.key.toLowerCase()}`}
            onClick={() => setTab(t.key)}
            className={`rounded-xl py-2 text-xs font-semibold transition cursor-pointer ${
              tab === t.key
                ? 'bg-[var(--md-primary-container)] text-[var(--md-on-primary-container)]'
                : 'text-[var(--md-on-surface-variant)] hover:bg-[var(--md-surface-variant)]/40'
            }`}
          >
            {t.label}
          </button>
        ))}
      </div>

      {/* Tab 0: Chapter-Based Saved Questions Quiz */}
      {tab === 'QUIZ' && (
        <div className="space-y-3.5">
          {/* Subject, Chapter & Type Selector */}
          <section className="space-y-2.5 rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-3">
            <div className="grid grid-cols-2 gap-2.5">
              <div
                data-testid="quiz_subject_box"
                className="quiz-edge-select-box rounded-2xl"
              >
                <label
                  htmlFor="quiz-subject-select"
                  className="pointer-events-none absolute left-3 top-1.5 text-[10px] font-bold tracking-tight text-[var(--md-primary)] whitespace-nowrap"
                >
                  বিষয়
                </label>
                <select
                  id="quiz-subject-select"
                  value={selectedSubjectId === 'ALL' ? 'ALL' : String(selectedSubjectId)}
                  onChange={(e) => {
                    const val = e.target.value;
                    setSelectedSubjectId(val === 'ALL' ? 'ALL' : Number(val));
                    setSelectedChapterId('ALL');
                  }}
                  className="w-full min-h-[48px] appearance-none rounded-2xl bg-transparent pl-3 pr-7 pt-4.5 pb-1 text-xs font-semibold text-[var(--md-on-surface)] outline-none truncate cursor-pointer [&>option]:bg-[var(--md-surface)] [&>option]:text-[var(--md-on-surface)]"
                >
                  <option value="ALL">
                    সব বিষয় ({toBanglaDigits(safeQuestions.length)}টি)
                  </option>
                  {safeSubjects.map((sub) => (
                    <option key={sub.id} value={sub.id}>
                      {sub.nameBn} ({sub.paperLabel}) —{' '}
                      {toBanglaDigits(questionCountBySubject.get(sub.id) ?? 0)}টি
                    </option>
                  ))}
                </select>
                <ChevronDown className="pointer-events-none absolute right-2.5 top-1/2 h-4 w-4 -translate-y-1/2 text-[var(--md-primary)]" />
              </div>

              <div
                data-testid="quiz_chapter_box"
                className="quiz-edge-select-box rounded-2xl"
              >
                <label
                  htmlFor="quiz-chapter-select"
                  className="pointer-events-none absolute left-3 top-1.5 text-[10px] font-bold tracking-tight text-[var(--md-primary)] whitespace-nowrap"
                >
                  অধ্যায়
                </label>
                <select
                  id="quiz-chapter-select"
                  value={selectedChapterId === 'ALL' ? 'ALL' : String(selectedChapterId)}
                  onChange={(e) => {
                    const val = e.target.value;
                    setSelectedChapterId(val === 'ALL' ? 'ALL' : Number(val));
                  }}
                  className="w-full min-h-[48px] appearance-none rounded-2xl bg-transparent pl-3 pr-7 pt-4.5 pb-1 text-xs font-semibold text-[var(--md-on-surface)] outline-none truncate cursor-pointer [&>option]:bg-[var(--md-surface)] [&>option]:text-[var(--md-on-surface)]"
                >
                  <option value="ALL">
                    সব অধ্যায় (
                    {toBanglaDigits(
                      selectedSubjectId === 'ALL'
                        ? safeQuestions.length
                        : questionCountBySubject.get(selectedSubjectId) ?? 0,
                    )}
                    টি)
                  </option>
                  {subjectChapters.map((ch) => {
                    const sub = subjectMap.get(ch.subjectId);
                    const qCount = questionCountByChapter.get(ch.id) ?? 0;
                    const prefix =
                      selectedSubjectId === 'ALL' && sub ? `${sub.nameBn} • ` : '';
                    return (
                      <option key={ch.id} value={ch.id}>
                        {prefix}অধ্যায় {toBanglaDigits(ch.chapterNumber)}: {ch.titleBn} (
                        {toBanglaDigits(qCount)}টি)
                      </option>
                    );
                  })}
                </select>
                <ChevronDown className="pointer-events-none absolute right-2.5 top-1/2 h-4 w-4 -translate-y-1/2 text-[var(--md-primary)]" />
              </div>
            </div>

            <div className="flex flex-wrap items-center justify-between gap-2">
              <div className="flex gap-1.5">
                {(['ALL', 'MCQ', 'CQ'] as const).map((typeKey) => (
                  <button
                    key={typeKey}
                    type="button"
                    onClick={() => setQuestionTypeFilter(typeKey)}
                    className={`rounded-xl border px-3 py-1 text-xs font-semibold cursor-pointer ${
                      questionTypeFilter === typeKey
                        ? 'border-[var(--md-primary)] bg-[var(--md-primary-container)] text-[var(--md-on-primary-container)]'
                        : 'border-[var(--md-outline)] text-[var(--md-on-surface-variant)]'
                    }`}
                  >
                    {typeKey === 'ALL' ? 'সব ধরন' : typeKey}
                  </button>
                ))}
              </div>
              <div className="text-xs font-medium text-[var(--md-on-surface-variant)]">
                উপলব্ধ প্রশ্ন: {toBanglaDigits(filteredQuizQuestions.length)}টি
              </div>
            </div>
          </section>

          {/* Quiz Body */}
          {filteredQuizQuestions.length === 0 ? (
            <div className="space-y-3 rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-6 text-center">
              <div className="mx-auto flex h-12 w-12 items-center justify-center rounded-full bg-[var(--md-surface-variant)] text-[var(--md-on-surface-variant)]">
                <HelpCircle className="h-6 w-6" />
              </div>
              <div className="space-y-1">
                <h2 className="text-sm font-bold text-[var(--md-on-surface)]">
                  {safeQuestions.length === 0
                    ? 'এখনো কোনো অধ্যায়ে প্রশ্ন সংরক্ষিত নেই'
                    : 'নির্বাচিত অধ্যায় বা ফিল্টারে কোনো প্রশ্ন নেই'}
                </h2>
                <p className="text-xs leading-relaxed text-[var(--md-on-surface-variant)]">
                  শুধুমাত্র অধ্যায়ের ভেতরে সংরক্ষিত MCQ ও CQ প্রশ্ন দিয়ে এখানে কুইজ নেওয়া হয়।
                  {selectedChapterId !== 'ALL'
                    ? ' এই অধ্যায়ে অনুশীলন প্রশ্ন যোগ করে কুইজ শুরু করুন।'
                    : ' যেকোনো অধ্যায়ের অনুশীলন পাতা থেকে নিজে অথবা AI দিয়ে প্রশ্ন যোগ করুন।'}
                </p>
              </div>
              <div className="flex flex-wrap justify-center gap-2 pt-1">
                <button
                  type="button"
                  data-testid="quiz_add_chapter_questions_button"
                  onClick={handleOpenAddQuestionsForScope}
                  className="inline-flex items-center gap-1.5 rounded-xl bg-[var(--md-primary)] px-4 py-2 text-xs font-semibold text-[var(--md-on-primary)] cursor-pointer"
                >
                  <Plus className="h-4 w-4" />
                  <span>
                    {selectedChapterId !== 'ALL' ? 'এই অধ্যায়ে প্রশ্ন যোগ করুন' : 'অধ্যায়ে প্রশ্ন যোগ করুন'}
                  </span>
                </button>
                {safeQuestions.length > 0 && (
                  <button
                    type="button"
                    onClick={() => {
                      setSelectedSubjectId('ALL');
                      setSelectedChapterId('ALL');
                      setQuestionTypeFilter('ALL');
                    }}
                    className="rounded-xl border border-[var(--md-outline)] px-4 py-2 text-xs font-semibold text-[var(--md-primary)] cursor-pointer"
                  >
                    সব সংরক্ষিত প্রশ্ন দেখুন
                  </button>
                )}
              </div>
            </div>
          ) : showSummary ? (
            <section className="space-y-4 rounded-3xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-6 text-center">
              <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-full bg-[var(--md-primary-container)] text-[var(--md-primary)]">
                <Award className="h-7 w-7" />
              </div>
              <div className="space-y-1">
                <h2 className="text-lg font-bold text-[var(--md-on-surface)]">কুইজ সম্পন্ন!</h2>
                <p className="text-xs text-[var(--md-on-surface-variant)]">
                  মোট {toBanglaDigits(filteredQuizQuestions.length)}টি প্রশ্নের মধ্যে{' '}
                  {toBanglaDigits(answeredCount)}টির উত্তর দিয়েছেন
                </p>
              </div>
              <div className="mx-auto grid max-w-sm grid-cols-3 gap-2 rounded-2xl bg-[var(--md-surface-variant)]/55 p-3">
                <div>
                  <div className="text-base font-bold text-emerald-600 dark:text-emerald-400">
                    {toBanglaDigits(correctCount)}
                  </div>
                  <div className="text-[11px] text-[var(--md-on-surface-variant)]">সঠিক</div>
                </div>
                <div>
                  <div className="text-base font-bold text-[var(--md-error)]">
                    {toBanglaDigits(Math.max(0, answeredCount - correctCount))}
                  </div>
                  <div className="text-[11px] text-[var(--md-on-surface-variant)]">ভুল / রিভিশন</div>
                </div>
                <div>
                  <div className="text-base font-bold text-[var(--md-primary)]">
                    {toBanglaDigits(
                      filteredQuizQuestions.length > 0
                        ? Math.round((correctCount / filteredQuizQuestions.length) * 100)
                        : 0,
                    )}
                    %
                  </div>
                  <div className="text-[11px] text-[var(--md-on-surface-variant)]">স্কোর</div>
                </div>
              </div>
              <div className="flex flex-wrap justify-center gap-2 pt-1">
                <button
                  type="button"
                  onClick={handleRestartQuiz}
                  className="inline-flex items-center gap-1.5 rounded-xl bg-[var(--md-primary)] px-4 py-2 text-xs font-semibold text-[var(--md-on-primary)] cursor-pointer"
                >
                  <RotateCcw className="h-3.5 w-3.5" />
                  <span>আবার কুইজ দিন</span>
                </button>
                {wrongMcqs.length > 0 && (
                  <button
                    type="button"
                    onClick={() => setTab('WRONG')}
                    className="rounded-xl border border-[var(--md-outline)] px-4 py-2 text-xs font-semibold text-[var(--md-primary)] cursor-pointer"
                  >
                    ভুল প্রশ্ন দেখুন ({toBanglaDigits(wrongMcqs.length)})
                  </button>
                )}
              </div>
            </section>
          ) : activeQuestion ? (
            <div className="space-y-3">
              {/* Progress Bar & Question Stepper */}
              <div className="space-y-2 rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-3.5">
                <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
                  <span className="font-bold text-[var(--md-on-surface)]">
                    প্রশ্ন {toBanglaDigits(currentIndex + 1)} /{' '}
                    {toBanglaDigits(filteredQuizQuestions.length)}
                  </span>
                  <span className="font-semibold text-[var(--md-primary)]">
                    সঠিক: {toBanglaDigits(correctCount)} / {toBanglaDigits(answeredCount)}
                  </span>
                </div>
                <div className="h-2 w-full overflow-hidden rounded-full bg-[var(--md-surface-variant)]">
                  <div
                    className="h-full rounded-full bg-[var(--md-primary)] transition-all"
                    style={{
                      width: `${Math.round(
                        ((currentIndex + 1) / Math.max(1, filteredQuizQuestions.length)) * 100,
                      )}%`,
                    }}
                  />
                </div>
                {filteredQuizQuestions.length > 1 && (
                  <div className="flex flex-wrap gap-1.5 pt-1">
                    {filteredQuizQuestions.map((q, idx) => {
                      const ans = quizAnswers[q.id];
                      const isCurrent = idx === currentIndex;
                      let pillClass =
                        'border-[var(--md-outline-variant)] text-[var(--md-on-surface-variant)]';
                      if (ans) {
                        pillClass = ans.isCorrect
                          ? 'border-emerald-600 bg-emerald-500/15 text-emerald-700 dark:text-emerald-300'
                          : 'border-[var(--md-error)] bg-[var(--md-error-container)] text-[var(--md-error)]';
                      }
                      if (isCurrent) {
                        pillClass = `${pillClass} ring-2 ring-[var(--md-primary)] font-bold`;
                      }
                      return (
                        <button
                          key={q.id}
                          type="button"
                          onClick={() => setCurrentIndex(idx)}
                          className={`min-w-[28px] rounded-lg border px-2 py-0.5 text-[11px] cursor-pointer ${pillClass}`}
                        >
                          {toBanglaDigits(idx + 1)}
                        </button>
                      );
                    })}
                  </div>
                )}
              </div>

              <ChapterQuizQuestionCard
                key={activeQuestion.id}
                question={activeQuestion}
                subtitle={chapterSubtitle(activeQuestion.chapterId)}
                answerRecord={quizAnswers[activeQuestion.id]}
                onToggleBookmark={() =>
                  togglePracticeQuestionBookmark(activeQuestion.id, !activeQuestion.isBookmarked)
                }
                onOpenChapter={() =>
                  pushRoute({ name: 'CHAPTER_PRACTICE', chapterId: activeQuestion.chapterId })
                }
                onAnswer={(isCorrect, selectedOption) =>
                  handleRecordQuizAnswer(activeQuestion, isCorrect, selectedOption)
                }
              />

              {/* Next / Prev Controls */}
              <div className="flex items-center justify-between gap-2">
                <button
                  type="button"
                  disabled={currentIndex === 0}
                  onClick={() => setCurrentIndex((i) => Math.max(0, i - 1))}
                  className="inline-flex items-center gap-1 rounded-xl border border-[var(--md-outline)] px-3.5 py-2 text-xs font-semibold text-[var(--md-on-surface)] disabled:opacity-40 cursor-pointer"
                >
                  <ArrowLeft className="h-3.5 w-3.5" />
                  <span>পূর্ববর্তী</span>
                </button>

                <button
                  type="button"
                  onClick={handleRestartQuiz}
                  className="inline-flex items-center gap-1 rounded-xl px-3 py-2 text-xs font-semibold text-[var(--md-on-surface-variant)] hover:bg-[var(--md-surface-variant)]/40 cursor-pointer"
                >
                  <RotateCcw className="h-3.5 w-3.5" />
                  <span>পুনরায় শুরু</span>
                </button>

                {currentIndex < filteredQuizQuestions.length - 1 ? (
                  <button
                    type="button"
                    onClick={() =>
                      setCurrentIndex((i) => Math.min(filteredQuizQuestions.length - 1, i + 1))
                    }
                    className="inline-flex items-center gap-1 rounded-xl bg-[var(--md-primary)] px-4 py-2 text-xs font-semibold text-[var(--md-on-primary)] cursor-pointer"
                  >
                    <span>পরবর্তী</span>
                    <ArrowRight className="h-3.5 w-3.5" />
                  </button>
                ) : (
                  <button
                    type="button"
                    onClick={() => setShowSummary(true)}
                    className="inline-flex items-center gap-1 rounded-xl bg-[var(--md-primary)] px-4 py-2 text-xs font-semibold text-[var(--md-on-primary)] cursor-pointer"
                  >
                    <Check className="h-3.5 w-3.5" />
                    <span>ফলাফল দেখুন</span>
                  </button>
                )}
              </div>
            </div>
          ) : null}
        </div>
      )}

      {/* Tab 1: Wrong / Needs Revision Questions */}
      {tab === 'WRONG' && (
        <div className="space-y-3">
          {wrongMcqs.length === 0 ? (
            <EmptyStateCard
              icon={HelpCircle}
              title="ভুল হওয়া কোনো প্রশ্ন নেই"
              subtitle="অধ্যায়ভিত্তিক কুইজ বা অনুশীলন পাতায় অনুশীলন করার সময় যেসব প্রশ্নে ভুল হবে তা এখানে আসবে।"
            />
          ) : (
            wrongMcqs.map((q) => (
              <RevisionMcqCard
                key={q.id}
                question={q}
                subtitle={chapterSubtitle(q.chapterId)}
                onResolved={() => markPracticeQuestionNeedsRevision(q.id, false, true)}
                onOpenChapter={() => pushRoute({ name: 'CHAPTER_PRACTICE', chapterId: q.chapterId })}
              />
            ))
          )}
        </div>
      )}

      {/* Tab 2: Bookmarked Questions */}
      {tab === 'BOOKMARKED' && (
        <div className="space-y-3">
          {bookmarkedQuestions.length === 0 ? (
            <EmptyStateCard
              icon={HelpCircle}
              title="কোনো বুকমার্ক প্রশ্ন নেই"
              subtitle="অধ্যায়ের MCQ বা CQ প্রশ্ন বুকমার্ক করলে দ্রুত রিভিশনের জন্য এখানে পাবেন।"
            />
          ) : (
            bookmarkedQuestions.map((q) => (
              <div
                key={q.id}
                className="space-y-2 rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-4"
              >
                <div className="flex items-center justify-between gap-2">
                  <span className="text-xs font-semibold text-[var(--md-primary)]">
                    {chapterSubtitle(q.chapterId)}
                  </span>
                  <span className="rounded-md bg-[var(--md-secondary-container)] px-2 py-0.5 text-[10px] font-bold text-[var(--md-on-secondary-container)]">
                    {q.questionType}
                  </span>
                </div>
                <div className="whitespace-pre-line text-sm font-medium text-[var(--md-on-surface)]">
                  {q.promptText}
                </div>
                {q.explanationText && (
                  <div className="rounded-xl bg-[var(--md-surface-variant)]/55 p-2.5 text-xs text-[var(--md-on-surface-variant)]">
                    {q.explanationText}
                  </div>
                )}
                <button
                  type="button"
                  onClick={() => pushRoute({ name: 'CHAPTER_PRACTICE', chapterId: q.chapterId })}
                  className="text-xs font-semibold text-[var(--md-primary)] hover:underline cursor-pointer"
                >
                  অধ্যায়ের অনুশীলনে খুলুন
                </button>
              </div>
            ))
          )}
        </div>
      )}

      {/* Tab 3: Review Flashcards */}
      {tab === 'CARDS' && (
        <div className="space-y-3">
          {reviewCards.length === 0 ? (
            <EmptyStateCard
              icon={HelpCircle}
              title="পুনরায় দেখার কার্ড নেই"
              subtitle="সব ফ্ল্যাশকার্ড আয়ত্ত করা হয়েছে অথবা এখনো কার্ড যোগ করা হয়নি।"
            />
          ) : (
            reviewCards.map((card) => (
              <div
                key={card.id}
                className="space-y-2.5 rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-4"
              >
                <div className="text-xs font-semibold text-[var(--md-primary)]">
                  {chapterSubtitle(card.chapterId)}
                </div>
                <div className="text-sm font-bold text-[var(--md-on-surface)]">
                  {card.frontText}
                </div>
                <div className="rounded-xl bg-[var(--md-surface-variant)]/55 p-3 text-xs text-[var(--md-on-surface)]">
                  {card.backText}
                </div>
                <div className="flex justify-end gap-2">
                  <button
                    type="button"
                    onClick={() => updateFlashcardMastery(card.id, 1)}
                    className="rounded-xl border border-[var(--md-outline)] px-3 py-1.5 text-xs font-semibold text-[var(--md-on-surface-variant)] cursor-pointer"
                  >
                    পরে দেখব
                  </button>
                  <button
                    type="button"
                    onClick={() => updateFlashcardMastery(card.id, 2)}
                    className="inline-flex items-center gap-1 rounded-xl bg-[var(--md-primary-container)] px-3 py-1.5 text-xs font-semibold text-[var(--md-on-primary-container)] cursor-pointer"
                  >
                    <Check className="h-3.5 w-3.5" />
                    <span>আয়ত্ত হয়েছে</span>
                  </button>
                </div>
              </div>
            ))
          )}
        </div>
      )}
    </div>
  );
}

function ChapterQuizQuestionCard({
  question,
  subtitle,
  answerRecord,
  onToggleBookmark,
  onOpenChapter,
  onAnswer,
}: {
  question: PracticeQuestionEntity;
  subtitle: string;
  answerRecord?: QuizAnswerRecord;
  onToggleBookmark: () => void;
  onOpenChapter: () => void;
  onAnswer: (isCorrect: boolean, selectedOption?: string) => void;
}) {
  const [cqExpanded, setCqExpanded] = useState(false);

  const options: Array<[string, string]> = (
    [
      ['A', String(question.optionA ?? '')],
      ['B', String(question.optionB ?? '')],
      ['C', String(question.optionC ?? '')],
      ['D', String(question.optionD ?? '')],
    ] as Array<[string, string]>
  ).filter(([, val]) => val.trim().length > 0);

  const normalizedCorrect = String(question.correctAnswer ?? '').trim().toUpperCase();
  const isMcq = question.questionType === 'MCQ' && options.length > 0;

  return (
    <div className="space-y-3 rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-4">
      <div className="flex items-center justify-between gap-2">
        <span className="truncate text-xs font-semibold text-[var(--md-primary)]">{subtitle}</span>
        <div className="flex shrink-0 items-center gap-1.5">
          <span className="rounded-md bg-[var(--md-secondary-container)] px-2 py-0.5 text-[10px] font-bold text-[var(--md-on-secondary-container)]">
            {question.questionType}
          </span>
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
            onClick={onOpenChapter}
            className="text-[11px] font-semibold text-[var(--md-secondary)] hover:underline cursor-pointer"
          >
            অধ্যায়
          </button>
        </div>
      </div>

      <div className="whitespace-pre-line text-sm font-semibold leading-relaxed text-[var(--md-on-surface)]">
        {question.promptText}
      </div>

      {isMcq ? (
        <div className="space-y-2">
          {options.map(([key, label]) => {
            const isSelected = answerRecord?.selectedOption === key;
            const isCorrectOption = normalizedCorrect === key;
            let cls =
              'border-[var(--md-outline)] text-[var(--md-on-surface)] hover:bg-[var(--md-surface-variant)]/40';
            if (answerRecord) {
              if (isCorrectOption) {
                cls =
                  'border-emerald-600 bg-emerald-500/15 text-emerald-700 dark:text-emerald-300 font-semibold';
              } else if (isSelected) {
                cls =
                  'border-[var(--md-error)] bg-[var(--md-error-container)] text-[var(--md-error)] font-semibold';
              }
            }
            return (
              <button
                key={key}
                type="button"
                onClick={() => onAnswer(isCorrectOption, key)}
                className={`flex w-full items-center justify-between gap-2 rounded-xl border px-3 py-2.5 text-left text-xs transition cursor-pointer ${cls}`}
              >
                <div className="flex items-center gap-2">
                  <span className="font-bold">{key}.</span>
                  <span>{label}</span>
                </div>
                {answerRecord && isCorrectOption && (
                  <CheckCircle2 className="h-4 w-4 shrink-0 text-emerald-600 dark:text-emerald-400" />
                )}
                {answerRecord && isSelected && !isCorrectOption && (
                  <XCircle className="h-4 w-4 shrink-0 text-[var(--md-error)]" />
                )}
              </button>
            );
          })}
        </div>
      ) : (
        <div className="space-y-2.5">
          {question.explanationText && (
            <div>
              <button
                type="button"
                onClick={() => setCqExpanded((v) => !v)}
                className="inline-flex items-center gap-1 text-xs font-semibold text-[var(--md-primary)] cursor-pointer"
              >
                <span>
                  {cqExpanded ? 'সমাধান নির্দেশিকা লুকান' : 'উত্তর ও সমাধান নির্দেশিকা দেখুন'}
                </span>
                {cqExpanded ? (
                  <ChevronUp className="h-4 w-4" />
                ) : (
                  <ChevronDown className="h-4 w-4" />
                )}
              </button>
              {cqExpanded && (
                <div className="mt-2 whitespace-pre-line rounded-xl bg-[var(--md-surface-variant)]/60 p-3 text-xs leading-relaxed text-[var(--md-on-surface)]">
                  {question.explanationText}
                </div>
              )}
            </div>
          )}

          <div className="flex flex-wrap gap-2">
            <button
              type="button"
              onClick={() => onAnswer(false)}
              className={`flex-1 rounded-xl border px-3 py-2 text-xs font-semibold cursor-pointer ${
                answerRecord && !answerRecord.isCorrect
                  ? 'border-[var(--md-error)] bg-[var(--md-error-container)] text-[var(--md-error)]'
                  : 'border-[var(--md-outline)] text-[var(--md-on-surface-variant)]'
              }`}
            >
              পুনরায় অনুশীলন দরকার
            </button>
            <button
              type="button"
              onClick={() => onAnswer(true)}
              className={`inline-flex flex-1 items-center justify-center gap-1 rounded-xl border px-3 py-2 text-xs font-semibold cursor-pointer ${
                answerRecord?.isCorrect
                  ? 'border-emerald-600 bg-emerald-500/15 text-emerald-700 dark:text-emerald-300'
                  : 'border-[var(--md-primary)] bg-[var(--md-primary-container)] text-[var(--md-on-primary-container)]'
              }`}
            >
              <Check className="h-3.5 w-3.5" />
              <span>সঠিক পারি</span>
            </button>
          </div>
        </div>
      )}

      {isMcq && answerRecord && question.explanationText && (
        <div className="rounded-xl bg-[var(--md-surface-variant)]/65 p-3 text-xs leading-relaxed text-[var(--md-on-surface)]">
          <span className="font-bold text-[var(--md-primary)]">ব্যাখ্যা: </span>
          {question.explanationText}
        </div>
      )}
    </div>
  );
}

function RevisionMcqCard({
  question,
  subtitle,
  onResolved,
  onOpenChapter,
}: {
  question: PracticeQuestionEntity;
  subtitle: string;
  onResolved: () => void;
  onOpenChapter: () => void;
}) {
  const [selected, setSelected] = useState<string | null>(null);
  const options: Array<[string, string]> = (
    [
      ['A', String(question.optionA ?? '')],
      ['B', String(question.optionB ?? '')],
      ['C', String(question.optionC ?? '')],
      ['D', String(question.optionD ?? '')],
    ] as Array<[string, string]>
  ).filter(([, val]) => val.trim().length > 0);
  const normalizedCorrect = String(question.correctAnswer ?? '').trim().toUpperCase();

  return (
    <div className="space-y-2.5 rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-4">
      <div className="flex items-center justify-between gap-2">
        <span className="truncate text-xs font-semibold text-[var(--md-primary)]">{subtitle}</span>
        <button
          type="button"
          onClick={onOpenChapter}
          className="shrink-0 text-[11px] font-semibold text-[var(--md-secondary)] hover:underline cursor-pointer"
        >
          অধ্যায় খুলুন
        </button>
      </div>
      <div className="whitespace-pre-line text-sm font-semibold text-[var(--md-on-surface)]">
        {question.promptText}
      </div>
      {options.length > 0 && (
        <div className="space-y-1.5">
          {options.map(([key, label]) => {
            const isCorrect = normalizedCorrect === key;
            const isSel = selected === key;
            let cls = 'border-[var(--md-outline)] text-[var(--md-on-surface)]';
            if (selected !== null) {
              if (isCorrect) cls = 'border-emerald-600 bg-emerald-500/15 font-semibold';
              else if (isSel) cls = 'border-[var(--md-error)] bg-[var(--md-error-container)]';
            }
            return (
              <button
                key={key}
                type="button"
                onClick={() => setSelected(key)}
                className={`flex w-full items-center gap-2 rounded-xl border px-3 py-2 text-left text-xs cursor-pointer ${cls}`}
              >
                <span className="font-bold">{key}.</span>
                <span>{label}</span>
              </button>
            );
          })}
        </div>
      )}
      {(selected !== null || options.length === 0) && question.explanationText && (
        <div className="rounded-xl bg-[var(--md-surface-variant)]/55 p-2.5 text-xs text-[var(--md-on-surface-variant)]">
          {question.explanationText}
        </div>
      )}
      <div className="flex justify-end">
        <button
          type="button"
          onClick={onResolved}
          className="inline-flex items-center gap-1 rounded-xl bg-[var(--md-primary-container)] px-3 py-1.5 text-xs font-semibold text-[var(--md-on-primary-container)] cursor-pointer"
        >
          <Check className="h-3.5 w-3.5" />
          <span>আয়ত্ত হয়েছে</span>
        </button>
      </div>
    </div>
  );
}
