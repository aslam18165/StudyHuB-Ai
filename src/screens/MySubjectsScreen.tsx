import React, { useMemo, useState } from 'react';
import { BookOpen, Plus, Search, Trash2, X } from 'lucide-react';
import {
  AddSubjectDialog,
  BackNavigationButton,
  EmptyStateCard,
  InfoIconButton,
  PaperBadge,
  StudyInfoDialog,
} from '../components/StudyComponents';
import { useStudyHub } from '../context/StudyHubContext';
import { SubjectWithStats } from '../types/study';
import { toBanglaDigits } from '../utils/guidanceEngine';

const FILTERS = ['সবগুলো', '১ম পত্র', '২য় পত্র', 'ব্যবসায় শিক্ষা', 'আবশ্যিক'];

export function MySubjectsScreen() {
  const { subjectsWithStats, addSubject, deleteSubject, pushRoute, goBack } = useStudyHub();

  const [selectedFilter, setSelectedFilter] = useState('সবগুলো');
  const [query, setQuery] = useState('');
  const [showAddDialog, setShowAddDialog] = useState(false);
  const [showInfoDialog, setShowInfoDialog] = useState(false);
  const [subjectPendingDelete, setSubjectPendingDelete] = useState<SubjectWithStats | null>(null);

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return subjectsWithStats.filter((stat) => {
      const matchesFilter =
        selectedFilter === 'সবগুলো' ||
        stat.subject.paperLabel === selectedFilter ||
        stat.subject.category === selectedFilter;
      const matchesQuery =
        !q ||
        stat.subject.nameBn.toLowerCase().includes(q) ||
        stat.subject.codeLabel.toLowerCase().includes(q);
      return matchesFilter && matchesQuery;
    });
  }, [subjectsWithStats, selectedFilter, query]);

  return (
    <div className="relative mx-auto w-full max-w-4xl space-y-4 px-4 pt-3 pb-24 md:px-6">
      <header className="flex items-center justify-between gap-2 pt-1">
        <div className="flex items-center gap-2">
          <BackNavigationButton onClick={goBack} />
          <div>
            <h1 className="text-lg font-bold text-[var(--md-on-surface)]">আমার বিষয়সমূহ</h1>
            <p className="text-xs text-[var(--md-on-surface-variant)]">
              মোট {toBanglaDigits(subjectsWithStats.length)}টি বিষয় ব্যবস্থাপনা করুন
            </p>
          </div>
        </div>
        <InfoIconButton onClick={() => setShowInfoDialog(true)} label="বিষয় ব্যবস্থাপনা তথ্য" />
      </header>

      <div className="flex gap-2 overflow-x-auto pb-1">
        {FILTERS.map((f) => (
          <button
            key={f}
            type="button"
            onClick={() => setSelectedFilter(f)}
            className={`shrink-0 rounded-xl border px-3 py-1.5 text-xs font-semibold cursor-pointer ${
              selectedFilter === f
                ? 'border-[var(--md-primary)] bg-[var(--md-primary-container)] text-[var(--md-on-primary-container)]'
                : 'border-[var(--md-outline)] text-[var(--md-on-surface-variant)]'
            }`}
          >
            {f}
          </button>
        ))}
      </div>

      <div className="relative">
        <Search className="pointer-events-none absolute top-1/2 left-3.5 h-4 w-4 -translate-y-1/2 text-[var(--md-on-surface-variant)]" />
        <input
          type="text"
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          placeholder="বিষয় বা কোড দিয়ে খুঁজুন..."
          className="w-full rounded-2xl border border-[var(--md-outline)] bg-[var(--md-surface)] py-2.5 pr-9 pl-10 text-sm text-[var(--md-on-surface)] outline-none focus:border-[var(--md-primary)]"
        />
        {query && (
          <button
            type="button"
            onClick={() => setQuery('')}
            className="absolute top-1/2 right-2.5 -translate-y-1/2 rounded-full p-1 text-[var(--md-on-surface-variant)] cursor-pointer"
          >
            <X className="h-4 w-4" />
          </button>
        )}
      </div>

      {filtered.length === 0 ? (
        <EmptyStateCard
          icon={BookOpen}
          title="কোনো বিষয় পাওয়া যায়নি"
          subtitle="নতুন বিষয় যোগ করতে নিচের '+' বোতামে ক্লিক করুন।"
        />
      ) : (
        <div className="space-y-2.5">
          {filtered.map((stat) => (
            <div
              key={stat.subject.id}
              onClick={() => pushRoute({ name: 'SUBJECT_DETAILS', subjectId: stat.subject.id })}
              className="flex cursor-pointer items-center justify-between gap-3 rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-4 transition hover:border-[var(--md-primary)]/50"
            >
              <div className="min-w-0 flex-1 space-y-1">
                <div className="truncate text-sm font-bold text-[var(--md-on-surface)]">
                  {stat.subject.nameBn}
                </div>
                <div className="flex flex-wrap items-center gap-2">
                  <PaperBadge label={stat.subject.paperLabel} />
                  <span className="text-xs text-[var(--md-on-surface-variant)]">
                    {stat.subject.category} • অধ্যায় {toBanglaDigits(stat.completedChapters)}/
                    {toBanglaDigits(stat.totalChapters)}
                  </span>
                </div>
              </div>

              <button
                type="button"
                aria-label="বিষয় মুছুন"
                onClick={(e) => {
                  e.stopPropagation();
                  setSubjectPendingDelete(stat);
                }}
                className="rounded-full p-2 text-[var(--md-error)] hover:bg-[var(--md-error-container)]/40 cursor-pointer"
              >
                <Trash2 className="h-4 w-4" />
              </button>
            </div>
          ))}
        </div>
      )}

      <button
        type="button"
        onClick={() => setShowAddDialog(true)}
        className="fixed right-5 bottom-6 z-20 inline-flex items-center gap-2 rounded-2xl bg-[var(--md-primary)] px-4 py-3.5 text-sm font-semibold text-[var(--md-on-primary)] shadow-lg md:right-8 md:bottom-8 cursor-pointer"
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

      {subjectPendingDelete && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4 backdrop-blur-xs"
          onClick={() => setSubjectPendingDelete(null)}
        >
          <div
            className="w-full max-w-sm rounded-3xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-5 shadow-xl"
            onClick={(e) => e.stopPropagation()}
          >
            <h3 className="text-base font-bold text-[var(--md-on-surface)]">বিষয়টি মুছে ফেলবেন?</h3>
            <p className="mt-2 text-xs text-[var(--md-on-surface-variant)]">
              “{subjectPendingDelete.subject.nameBn} ({subjectPendingDelete.subject.paperLabel})” এবং এর সকল অধ্যায়, টপিক, নোট ও প্রশ্ন মুছে যাবে।
            </p>
            <div className="mt-4 flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setSubjectPendingDelete(null)}
                className="rounded-xl px-3.5 py-2 text-xs font-semibold text-[var(--md-on-surface-variant)] cursor-pointer"
              >
                বাতিল
              </button>
              <button
                type="button"
                onClick={() => {
                  deleteSubject(subjectPendingDelete.subject.id);
                  setSubjectPendingDelete(null);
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
        title="আমার বিষয়সমূহ নির্দেশিকা"
        items={[
          ['বিষয় যোগ ও মুছা', 'যেকোনো নতুন বা ঐচ্ছিক বিষয় যোগ করতে বা অপ্রয়োজনীয় বিষয় সরাতে পারেন।'],
          ['সম্পূর্ণ অফলাইন', 'সব বিষয় ও অধ্যায়ের পরিবর্তন সরাসরি স্থানীয়ভাবে সংরক্ষিত হয়।'],
        ]}
        onDismiss={() => setShowInfoDialog(false)}
      />
    </div>
  );
}
