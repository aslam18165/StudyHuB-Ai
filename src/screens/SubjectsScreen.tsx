import React, { useMemo, useState } from 'react';
import {
  BookOpen,
  ChevronRight,
  ListChecks,
  Plus,
  Search,
  X,
} from 'lucide-react';
import {
  AddSubjectDialog,
  EmptyStateCard,
  InfoIconButton,
  LabeledProgressBar,
  PaperBadge,
  StudyInfoDialog,
} from '../components/StudyComponents';
import { useStudyHub } from '../context/StudyHubContext';
import { SubjectWithStats } from '../types/study';
import { toBanglaDigits } from '../utils/guidanceEngine';

const FILTERS = ['সবগুলো', '১ম পত্র', '২য় পত্র', 'ব্যবসায় শিক্ষা', 'আবশ্যিক'];

export function SubjectsScreen() {
  const { subjectsWithStats, addSubject, pushRoute } = useStudyHub();

  const [selectedFilter, setSelectedFilter] = useState('সবগুলো');
  const [searchQuery, setSearchQuery] = useState('');
  const [showAddDialog, setShowAddDialog] = useState(false);
  const [showInfoDialog, setShowInfoDialog] = useState(false);

  const filtered = useMemo(() => {
    const query = searchQuery.trim().toLowerCase();
    return subjectsWithStats.filter((stat) => {
      const matchesFilter =
        selectedFilter === 'সবগুলো' ||
        stat.subject.paperLabel === selectedFilter ||
        stat.subject.category === selectedFilter;
      const matchesQuery =
        !query ||
        stat.subject.nameBn.toLowerCase().includes(query) ||
        stat.subject.paperLabel.toLowerCase().includes(query);
      return matchesFilter && matchesQuery;
    });
  }, [subjectsWithStats, selectedFilter, searchQuery]);

  return (
    <div className="relative mx-auto w-full max-w-4xl space-y-4 px-4 pt-3 pb-28 md:px-6 md:pb-12">
      {/* Header */}
      <header className="flex items-start justify-between gap-2 pt-1">
        <div>
          <h1 className="text-xl font-bold text-[var(--md-on-surface)]">বিষয়সমূহ</h1>
          <p className="text-xs text-[var(--md-on-surface-variant)]">
            মোট {toBanglaDigits(subjectsWithStats.length)}টি বিষয় স্থানীয়ভাবে সংরক্ষিত
          </p>
        </div>
        <div className="flex items-center gap-1">
          <button
            type="button"
            onClick={() => pushRoute({ name: 'GLOBAL_SEARCH' })}
            aria-label="অনুসন্ধান"
            className="inline-flex h-10 w-10 items-center justify-center rounded-full text-[var(--md-on-surface)] hover:bg-[var(--md-surface-variant)] cursor-pointer"
          >
            <Search className="h-5 w-5" />
          </button>
          <button
            type="button"
            data-testid="subjects_manage_button"
            onClick={() => pushRoute({ name: 'MY_SUBJECTS' })}
            className="inline-flex items-center gap-1 rounded-xl px-2.5 py-1.5 text-xs font-semibold text-[var(--md-primary)] hover:bg-[var(--md-primary-container)]/40 cursor-pointer"
          >
            <ListChecks className="h-4 w-4" />
            <span>ব্যবস্থাপনা</span>
          </button>
          <InfoIconButton onClick={() => setShowInfoDialog(true)} label="বিষয়সমূহ তথ্য" />
        </div>
      </header>

      {/* Filter Chips */}
      <div className="flex gap-2 overflow-x-auto pb-1">
        {FILTERS.map((filter) => {
          const active = selectedFilter === filter;
          return (
            <button
              key={filter}
              type="button"
              onClick={() => setSelectedFilter(filter)}
              className={`shrink-0 rounded-xl border px-3 py-1.5 text-xs font-semibold transition cursor-pointer ${
                active
                  ? 'border-[var(--md-primary)] bg-[var(--md-primary-container)] text-[var(--md-on-primary-container)]'
                  : 'border-[var(--md-outline)] bg-transparent text-[var(--md-on-surface-variant)] hover:bg-[var(--md-surface-variant)]/40'
              }`}
            >
              {filter}
            </button>
          );
        })}
      </div>

      {/* Search Bar */}
      <div className="relative">
        <Search className="pointer-events-none absolute top-1/2 left-3.5 h-4 w-4 -translate-y-1/2 text-[var(--md-on-surface-variant)]" />
        <input
          type="text"
          value={searchQuery}
          onChange={(e) => setSearchQuery(e.target.value)}
          data-testid="subjects_search_input"
          placeholder="বিষয় খুঁজুন..."
          className="w-full rounded-2xl border border-[var(--md-outline)] bg-[var(--md-surface)] py-2.5 pr-9 pl-10 text-sm text-[var(--md-on-surface)] outline-none focus:border-[var(--md-primary)]"
        />
        {searchQuery && (
          <button
            type="button"
            onClick={() => setSearchQuery('')}
            aria-label="অনুসন্ধান মুছুন"
            className="absolute top-1/2 right-2.5 -translate-y-1/2 rounded-full p-1 text-[var(--md-on-surface-variant)] hover:bg-[var(--md-surface-variant)] cursor-pointer"
          >
            <X className="h-4 w-4" />
          </button>
        )}
      </div>

      {/* Subject Cards List */}
      {filtered.length === 0 ? (
        <EmptyStateCard
          icon={BookOpen}
          title="কোনো বিষয় পাওয়া যায়নি"
          subtitle="ফিল্টার পরিবর্তন করুন অথবা নিচের '+' বোতাম দিয়ে নতুন বিষয় যোগ করুন।"
        />
      ) : (
        <div className="grid grid-cols-1 gap-3 md:grid-cols-2">
          {filtered.map((item) => (
            <SubjectProgressCard
              key={item.subject.id}
              item={item}
              onClick={() => pushRoute({ name: 'SUBJECT_DETAILS', subjectId: item.subject.id })}
            />
          ))}
        </div>
      )}

      {/* Floating Add Button */}
      <button
        type="button"
        data-testid="subjects_add_fab"
        onClick={() => setShowAddDialog(true)}
        className="fixed right-5 bottom-24 z-20 inline-flex items-center gap-2 rounded-2xl bg-[var(--md-primary)] px-4 py-3.5 text-sm font-semibold text-[var(--md-on-primary)] shadow-lg transition hover:opacity-95 md:right-8 md:bottom-8 cursor-pointer"
      >
        <Plus className="h-5 w-5" />
        <span>নতুন বিষয়</span>
      </button>

      <AddSubjectDialog
        open={showAddDialog}
        onDismiss={() => setShowAddDialog(false)}
        onConfirm={(name, paper, category, code) => {
          addSubject(name, paper, category, code);
          setShowAddDialog(false);
        }}
      />

      <StudyInfoDialog
        open={showInfoDialog}
        title="বিষয়সমূহ ও অগ্রগতি তথ্য"
        items={[
          [
            'HSC ব্যবসায় শিক্ষা ও আবশ্যিক বিষয়',
            '১ম পত্র, ২য় পত্র এবং আবশ্যিক বিষয়সমূহ আলাদা ব্যাজ ও ফিল্টারে সাজানো থাকে।',
          ],
          [
            'নতুন বিষয় যোগ',
            "নিচের 'নতুন বিষয়' বোতামে ক্লিক করে আপনার পছন্দমতো অতিরিক্ত বা ঐচ্ছিক বিষয় যোগ করতে পারবেন।",
          ],
          [
            'নমুনা বনাম যাচাইকৃত',
            'অ্যাপের প্রাথমিক বিষয়গুলোর অধ্যায়গুলো নমুনা হিসেবে দেওয়া আছে। আপনি প্রতিটি অধ্যায়ে প্রবেশ করে সেগুলো যাচাইকৃত হিসেবে সংরক্ষণ করতে পারেন।',
          ],
        ]}
        onDismiss={() => setShowInfoDialog(false)}
      />
    </div>
  );
}

function SubjectProgressCard({
  item,
  onClick,
}: {
  item: SubjectWithStats;
  onClick: () => void;
}) {
  return (
    <button
      type="button"
      onClick={onClick}
      data-testid={`subject_card_${item.subject.id}`}
      className="flex w-full flex-col gap-2.5 rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-4 text-left transition hover:border-[var(--md-primary)]/60 cursor-pointer"
    >
      <div className="flex items-start justify-between gap-2">
        <div className="min-w-0 flex-1 space-y-1">
          <h3 className="truncate text-base font-bold text-[var(--md-on-surface)]">
            {item.subject.nameBn}
          </h3>
          <div className="flex flex-wrap items-center gap-2">
            <PaperBadge label={item.subject.paperLabel} />
            <span className="text-xs text-[var(--md-on-surface-variant)]">
              {item.subject.category} • {item.subject.codeLabel}
            </span>
          </div>
        </div>
        <ChevronRight className="mt-1 h-5 w-5 shrink-0 text-[var(--md-on-surface-variant)]" />
      </div>

      <LabeledProgressBar
        progress={item.progressFraction}
        percent={item.progressPercent}
        label={`অধ্যায়: ${toBanglaDigits(item.completedChapters)}/${toBanglaDigits(item.totalChapters)} • টপিক: ${toBanglaDigits(item.completedTopics)}/${toBanglaDigits(item.totalTopics)}`}
      />

      {(item.notesCount > 0 || item.bookmarkedChapters > 0) && (
        <div className="flex flex-wrap gap-3 text-xs text-[var(--md-primary)]">
          {item.notesCount > 0 && <span>নোট: {toBanglaDigits(item.notesCount)}টি</span>}
          {item.bookmarkedChapters > 0 && (
            <span>বুকমার্ক: {toBanglaDigits(item.bookmarkedChapters)}টি</span>
          )}
        </div>
      )}
    </button>
  );
}
