import {
  ChapterDraftItem,
  FlashcardDraftItem,
  PracticeQuestionDraftItem,
  QuestionType,
  SyllabusDraftItem,
} from '../types/study';
import { getFreshFirebaseIdToken } from './firebaseAuth';

async function postJson<T>(url: string, body: unknown): Promise<T> {
  const idToken = await getFreshFirebaseIdToken();
  if (!idToken) {
    throw new Error('AI ব্যবহার করতে অনুগ্রহ করে আপনার Google অ্যাকাউন্ট দিয়ে সাইন-ইন করুন।');
  }

  const res = await fetch(url, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${idToken}`,
    },
    body: JSON.stringify(body),
  });

  const parsed = await res.json().catch(() => null);
  const data =
    parsed && typeof parsed === 'object' ? (parsed as Record<string, unknown>) : null;

  if (!res.ok) {
    throw new Error(
      data && typeof data.error === 'string' && data.error.trim().length > 0
        ? data.error
        : `সার্ভার ত্রুটি (${res.status})`,
    );
  }

  if (!data) {
    throw new Error('সার্ভার থেকে সঠিক তথ্য পাওয়া যায়নি। অনুগ্রহ করে আবার চেষ্টা করুন।');
  }

  return data as T;
}

function asArray(val: unknown): unknown[] {
  return Array.isArray(val) ? val : [];
}

function asNonEmptyString(val: unknown): string {
  return typeof val === 'string' ? val.trim() : String(val ?? '').trim();
}

export async function fetchServerAiStatus(): Promise<{ aiConfigured: boolean }> {
  try {
    const res = await fetch('/api/ai/status');
    if (!res.ok) return { aiConfigured: false };
    const data = (await res.json()) as { aiConfigured?: boolean };
    return { aiConfigured: Boolean(data?.aiConfigured) };
  } catch {
    return { aiConfigured: false };
  }
}

export async function pingServerAi(): Promise<string> {
  const data = await postJson<{ message?: unknown }>('/api/ai/ping', {});
  const message = asNonEmptyString(data?.message);
  if (!message) {
    throw new Error('AI সংযোগের উত্তর পাওয়া যায়নি।');
  }
  return message;
}

export async function generateDailyAiInsight(localProgressSummary: string): Promise<string> {
  const data = await postJson<{ text?: unknown }>('/api/ai/daily-insight', {
    localProgressSummary,
  });
  const text = asNonEmptyString(data?.text);
  if (!text) {
    throw new Error('AI পরামর্শ তৈরি করা যায়নি।');
  }
  return text;
}

export async function generateChapterStudyDraft(params: {
  subjectName: string;
  paperLabel: string;
  chapterTitle: string;
  existingTopics: string[];
}): Promise<string> {
  const data = await postJson<{ text?: unknown }>('/api/ai/chapter-draft', params);
  const text = asNonEmptyString(data?.text);
  if (!text) {
    throw new Error('AI অধ্যায় নোট তৈরি করা যায়নি।');
  }
  return text;
}

export async function generateSyllabusDraft(params: {
  subjectName: string;
  paperLabel: string;
  chapterHint: string;
}): Promise<SyllabusDraftItem[]> {
  const data = await postJson<{ items?: unknown }>('/api/ai/syllabus-draft', params);
  const rawItems = asArray(data?.items);
  if (rawItems.length === 0) {
    throw new Error('AI থেকে কোনো সিলেবাস টপিক খসড়া পাওয়া যায়নি। আবার চেষ্টা করুন।');
  }

  const stamp = Date.now();
  const mapped: SyllabusDraftItem[] = [];
  rawItems.forEach((raw, idx) => {
    if (!raw || typeof raw !== 'object') return;
    const item = raw as Record<string, unknown>;
    const titleBn = asNonEmptyString(item.titleBn);
    if (!titleBn) return;
    mapped.push({
      id: `ai_syl_${stamp}_${idx}`,
      titleBn,
      subtopicsText: asNonEmptyString(item.subtopicsText),
      isSelected: true,
      isFromAi: true,
    });
  });

  if (mapped.length === 0) {
    throw new Error('AI থেকে বৈধ সিলেবাস টপিক পাওয়া যায়নি। আবার চেষ্টা করুন।');
  }
  return mapped;
}

export async function generateChapterSuggestions(params: {
  subjectName: string;
  paperLabel: string;
  existingChapterTitles: string[];
  hint: string;
}): Promise<ChapterDraftItem[]> {
  const data = await postJson<{ items?: unknown }>('/api/ai/chapter-suggestions', params);
  const rawItems = asArray(data?.items);
  if (rawItems.length === 0) {
    throw new Error('নতুন কোনো অনুপস্থিত অধ্যায় পাওয়া যায়নি। আবার চেষ্টা করুন।');
  }

  const stamp = Date.now();
  const mapped: ChapterDraftItem[] = [];
  rawItems.forEach((raw, idx) => {
    if (!raw || typeof raw !== 'object') return;
    const item = raw as Record<string, unknown>;
    const titleBn = asNonEmptyString(item.titleBn);
    if (!titleBn) return;
    const parsedNum = Number(item.chapterNumber);
    mapped.push({
      id: `ai_ch_${stamp}_${idx}`,
      chapterNumber: Number.isFinite(parsedNum) && parsedNum > 0 ? Math.floor(parsedNum) : idx + 1,
      titleBn,
      summaryBn: asNonEmptyString(item.summaryBn),
      isSelected: true,
    });
  });

  if (mapped.length === 0) {
    throw new Error('নতুন কোনো বৈধ অধ্যায়ের সাজেশন পাওয়া যায়নি। আবার চেষ্টা করুন।');
  }
  return mapped;
}

export async function generateFlashcardDrafts(params: {
  subjectName: string;
  paperLabel: string;
  chapterTitle: string;
  existingTopics: string[];
}): Promise<FlashcardDraftItem[]> {
  const data = await postJson<{ items?: unknown }>('/api/ai/flashcards', params);
  const rawItems = asArray(data?.items);
  if (rawItems.length === 0) {
    throw new Error('কোনো AI ফ্ল্যাশকার্ড পাওয়া যায়নি। আবার চেষ্টা করুন।');
  }

  const stamp = Date.now();
  const mapped: FlashcardDraftItem[] = [];
  rawItems.forEach((raw, idx) => {
    if (!raw || typeof raw !== 'object') return;
    const item = raw as Record<string, unknown>;
    const frontText = asNonEmptyString(item.frontText);
    const backText = asNonEmptyString(item.backText);
    if (!frontText || !backText) return;
    mapped.push({
      id: `ai_fc_${stamp}_${idx}`,
      frontText,
      backText,
      isSelected: true,
    });
  });

  if (mapped.length === 0) {
    throw new Error('বৈধ AI ফ্ল্যাশকার্ড পাওয়া যায়নি। আবার চেষ্টা করুন।');
  }
  return mapped;
}

export async function generatePracticeQuestionDrafts(params: {
  subjectName: string;
  paperLabel: string;
  chapterTitle: string;
  questionType: QuestionType;
  existingTopics: string[];
}): Promise<PracticeQuestionDraftItem[]> {
  const data = await postJson<{ items?: unknown }>('/api/ai/practice-questions', params);
  const rawItems = asArray(data?.items);
  if (rawItems.length === 0) {
    throw new Error('কোনো AI অনুশীলন প্রশ্ন পাওয়া যায়নি। আবার চেষ্টা করুন।');
  }

  const stamp = Date.now();
  const mapped: PracticeQuestionDraftItem[] = [];
  rawItems.forEach((raw, idx) => {
    if (!raw || typeof raw !== 'object') return;
    const item = raw as Record<string, unknown>;
    const promptText = asNonEmptyString(item.promptText);
    if (!promptText) return;
    mapped.push({
      id: `ai_pq_${stamp}_${idx}`,
      questionType: item.questionType === 'CQ' ? 'CQ' : 'MCQ',
      promptText,
      optionA: asNonEmptyString(item.optionA),
      optionB: asNonEmptyString(item.optionB),
      optionC: asNonEmptyString(item.optionC),
      optionD: asNonEmptyString(item.optionD),
      correctAnswer: asNonEmptyString(item.correctAnswer),
      explanationText: asNonEmptyString(item.explanationText),
      isSelected: true,
    });
  });

  if (mapped.length === 0) {
    throw new Error('বৈধ AI অনুশীলন প্রশ্ন পাওয়া যায়নি। আবার চেষ্টা করুন।');
  }
  return mapped;
}
