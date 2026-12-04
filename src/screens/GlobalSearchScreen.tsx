import React, { useMemo, useState } from 'react';
import { BookOpen, Search, X } from 'lucide-react';
import { BackNavigationButton, EmptyStateCard } from '../components/StudyComponents';
import { useStudyHub } from '../context/StudyHubContext';
import { toBanglaDigits } from '../utils/guidanceEngine';

type SearchCategory = 'ALL' | 'CHAPTERS' | 'TOPICS' | 'FLASHCARDS' | 'QUESTIONS';

export function GlobalSearchScreen() {
  const { subjects, chapters, topics, flashcards, practiceQuestions, pushRoute, goBack } =
    useStudyHub();

  const [query, setQuery] = useState('');
  const [selectedCategory, setSelectedCategory] = useState<SearchCategory>('ALL');

  const subjectMap = useMemo(() => new Map(subjects.map((s) => [s.id, s])), [subjects]);
  const chapterMap = useMemo(() => new Map(chapters.map((c) => [c.id, c])), [chapters]);

  const trimmed = query.trim().toLowerCase();

  const matchedChapters = useMemo(() => {
    if (!trimmed) return [];
    return chapters
      .filter(
        (c) =>
          c.titleBn.toLowerCase().includes(trimmed) ||
          c.summaryBn.toLowerCase().includes(trimmed) ||
          c.noteText.toLowerCase().includes(trimmed),
      )
      .slice(0, 20);
  }, [chapters, trimmed]);

  const matchedTopics = useMemo(() => {
    if (!trimmed) return [];
    return topics
      .filter(
        (t) =>
          t.titleBn.toLowerCase().includes(trimmed) ||
          t.subtopicsText.toLowerCase().includes(trimmed),
      )
      .slice(0, 20);
  }, [topics, trimmed]);

  const matchedFlashcards = useMemo(() => {
    if (!trimmed) return [];
    return flashcards
      .filter(
        (f) =>
          f.frontText.toLowerCase().includes(trimmed) ||
          f.backText.toLowerCase().includes(trimmed),
      )
      .slice(0, 15);
  }, [flashcards, trimmed]);

  const matchedQuestions = useMemo(() => {
    if (!trimmed) return [];
    return practiceQuestions
      .filter(
        (q) =>
          q.promptText.toLowerCase().includes(trimmed) ||
          q.explanationText.toLowerCase().includes(trimmed),
      )
      .slice(0, 15);
  }, [practiceQuestions, trimmed]);

  const showChapters =
    (selectedCategory === 'ALL' || selectedCategory === 'CHAPTERS') && matchedChapters.length > 0;
  const showTopics =
    (selectedCategory === 'ALL' || selectedCategory === 'TOPICS') && matchedTopics.length > 0;
  const showFlashcards =
    (selectedCategory === 'ALL' || selectedCategory === 'FLASHCARDS') &&
    matchedFlashcards.length > 0;
  const showQuestions =
    (selectedCategory === 'ALL' || selectedCategory === 'QUESTIONS') &&
    matchedQuestions.length > 0;

  const hasAny = showChapters || showTopics || showFlashcards || showQuestions;

  return (
    <div className="mx-auto w-full max-w-4xl space-y-4 px-4 pt-3 pb-16 md:px-6">
      <header className="flex items-center gap-2 pt-1">
        <BackNavigationButton onClick={goBack} />
        <div>
          <h1 className="text-lg font-bold text-[var(--md-on-surface)]">সর্বজনীন অনুসন্ধান</h1>
          <p className="text-xs text-[var(--md-on-surface-variant)]">
            অধ্যায়, নোট, টপিক, ফ্ল্যাশকার্ড ও প্রশ্ন জুড়ে খুঁজুন
          </p>
        </div>
      </header>

      <div className="relative">
        <Search className="pointer-events-none absolute top-1/2 left-3.5 h-4 w-4 -translate-y-1/2 text-[var(--md-on-surface-variant)]" />
        <input
          type="text"
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          data-testid="global_search_input"
          autoFocus
          placeholder="কী খুঁজতে চান? (যেমন: জাবেদা, অংশীদারি, ব্যবস্থাপনা)"
          className="w-full rounded-2xl border border-[var(--md-outline)] bg-[var(--md-surface)] py-3 pr-9 pl-10 text-sm text-[var(--md-on-surface)] outline-none focus:border-[var(--md-primary)]"
        />
        {query && (
          <button
            type="button"
            onClick={() => setQuery('')}
            className="absolute top-1/2 right-2.5 -translate-y-1/2 rounded-full p-1 text-[var(--md-on-surface-variant)] hover:bg-[var(--md-surface-variant)] cursor-pointer"
          >
            <X className="h-4 w-4" />
          </button>
        )}
      </div>

      <div className="flex gap-2 overflow-x-auto pb-1">
        {(
          [
            { key: 'ALL', label: 'সবগুলো' },
            { key: 'CHAPTERS', label: 'অধ্যায় ও নোট' },
            { key: 'TOPICS', label: 'টপিক' },
            { key: 'FLASHCARDS', label: 'ফ্ল্যাশকার্ড' },
            { key: 'QUESTIONS', label: 'প্রশ্ন' },
          ] as const
        ).map((c) => (
          <button
            key={c.key}
            type="button"
            onClick={() => setSelectedCategory(c.key)}
            className={`shrink-0 rounded-xl border px-3 py-1.5 text-xs font-semibold cursor-pointer ${
              selectedCategory === c.key
                ? 'border-[var(--md-primary)] bg-[var(--md-primary-container)] text-[var(--md-on-primary-container)]'
                : 'border-[var(--md-outline)] text-[var(--md-on-surface-variant)]'
            }`}
          >
            {c.label}
          </button>
        ))}
      </div>

      {!trimmed ? (
        <EmptyStateCard
          icon={Search}
          title="অনুসন্ধান শুরু করুন"
          subtitle="যেকোনো অধ্যায়, টপিক, ফ্ল্যাশকার্ড বা নোটের শব্দ লিখলে তাৎক্ষণিক ফলাফল দেখাবে।"
        />
      ) : !hasAny ? (
        <EmptyStateCard
          icon={BookOpen}
          title="কোনো ফলাফল পাওয়া যায়নি"
          subtitle={`“${query}” এর জন্য কোনো অধ্যায়, টপিক বা নোট পাওয়া যায়নি।`}
        />
      ) : (
        <div className="space-y-4">
          {showChapters && (
            <section className="space-y-2">
              <h2 className="text-xs font-bold text-[var(--md-primary)]">
                অধ্যায় ও নোট ({toBanglaDigits(matchedChapters.length)})
              </h2>
              {matchedChapters.map((ch) => {
                const sub = subjectMap.get(ch.subjectId);
                return (
                  <button
                    key={ch.id}
                    type="button"
                    onClick={() => pushRoute({ name: 'CHAPTER_DETAILS', chapterId: ch.id })}
                    className="w-full rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-3.5 text-left transition hover:border-[var(--md-primary)]/50 cursor-pointer"
                  >
                    <div className="text-xs text-[var(--md-primary)]">
                      {sub ? `${sub.nameBn} (${sub.paperLabel})` : ''}
                    </div>
                    <div className="text-sm font-bold text-[var(--md-on-surface)]">
                      অধ্যায় {toBanglaDigits(ch.chapterNumber)}: {ch.titleBn}
                    </div>
                    {ch.noteText && (
                      <div className="mt-1 line-clamp-2 text-xs text-[var(--md-on-surface-variant)]">
                        নোট: {ch.noteText}
                      </div>
                    )}
                  </button>
                );
              })}
            </section>
          )}

          {showTopics && (
            <section className="space-y-2">
              <h2 className="text-xs font-bold text-[var(--md-primary)]">
                টপিক ({toBanglaDigits(matchedTopics.length)})
              </h2>
              {matchedTopics.map((topic) => {
                const ch = chapterMap.get(topic.chapterId);
                const sub = ch ? subjectMap.get(ch.subjectId) : undefined;
                return (
                  <button
                    key={topic.id}
                    type="button"
                    onClick={() => {
                      if (ch) pushRoute({ name: 'CHAPTER_DETAILS', chapterId: ch.id });
                    }}
                    className="w-full rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-3.5 text-left transition hover:border-[var(--md-primary)]/50 cursor-pointer"
                  >
                    <div className="text-xs text-[var(--md-on-surface-variant)]">
                      {sub?.nameBn ?? ''} • অধ্যায় {toBanglaDigits(ch?.chapterNumber ?? 0)}
                    </div>
                    <div className="text-sm font-semibold text-[var(--md-on-surface)]">
                      {topic.titleBn}
                    </div>
                  </button>
                );
              })}
            </section>
          )}

          {showFlashcards && (
            <section className="space-y-2">
              <h2 className="text-xs font-bold text-[var(--md-primary)]">
                ফ্ল্যাশকার্ড ({toBanglaDigits(matchedFlashcards.length)})
              </h2>
              {matchedFlashcards.map((fc) => {
                const ch = chapterMap.get(fc.chapterId);
                return (
                  <button
                    key={fc.id}
                    type="button"
                    onClick={() => {
                      if (ch) pushRoute({ name: 'CHAPTER_PRACTICE', chapterId: ch.id });
                    }}
                    className="w-full rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-3.5 text-left transition hover:border-[var(--md-primary)]/50 cursor-pointer"
                  >
                    <div className="text-xs text-[var(--md-primary)]">
                      {ch ? `অধ্যায় ${toBanglaDigits(ch.chapterNumber)}: ${ch.titleBn}` : ''}
                    </div>
                    <div className="text-sm font-semibold text-[var(--md-on-surface)]">
                      {fc.frontText}
                    </div>
                  </button>
                );
              })}
            </section>
          )}

          {showQuestions && (
            <section className="space-y-2">
              <h2 className="text-xs font-bold text-[var(--md-primary)]">
                অনুশীলন প্রশ্ন ({toBanglaDigits(matchedQuestions.length)})
              </h2>
              {matchedQuestions.map((q) => {
                const ch = chapterMap.get(q.chapterId);
                return (
                  <button
                    key={q.id}
                    type="button"
                    onClick={() => {
                      if (ch) pushRoute({ name: 'CHAPTER_PRACTICE', chapterId: ch.id });
                    }}
                    className="w-full rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-3.5 text-left transition hover:border-[var(--md-primary)]/50 cursor-pointer"
                  >
                    <div className="text-xs text-[var(--md-primary)]">
                      {q.questionType} • {ch ? ch.titleBn : ''}
                    </div>
                    <div className="line-clamp-2 text-sm font-medium text-[var(--md-on-surface)]">
                      {q.promptText}
                    </div>
                  </button>
                );
              })}
            </section>
          )}
        </div>
      )}
    </div>
  );
}
