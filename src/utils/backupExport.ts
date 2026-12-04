import {
  ChapterEntity,
  ChapterPriority,
  FlashcardEntity,
  PracticeQuestionEntity,
  QuestionType,
  StudyActivityDayEntity,
  SubjectEntity,
  SyllabusTopicEntity,
  VerificationStatus,
} from '../types/study';
import { toBanglaDigits } from './guidanceEngine';

export interface BackupChapterNode {
  chapter: Omit<ChapterEntity, 'id' | 'subjectId'>;
  topics: Array<Omit<SyllabusTopicEntity, 'id' | 'chapterId'>>;
  flashcards: Array<Omit<FlashcardEntity, 'id' | 'chapterId'>>;
  practiceQuestions: Array<Omit<PracticeQuestionEntity, 'id' | 'chapterId'>>;
}

export interface BackupSubjectNode {
  subject: Omit<SubjectEntity, 'id'>;
  chapters: BackupChapterNode[];
}

export interface BackupPayload {
  schemaVersion: number;
  exportedAt: number;
  subjects: BackupSubjectNode[];
  activityDays: StudyActivityDayEntity[];
}

const BACKUP_FORMAT_TAG = 'STUDYHUB_HSC_OFFLINE_BACKUP';
const BACKUP_SCHEMA_VERSION = 3;

export function serializeToJson(params: {
  subjects: SubjectEntity[];
  chapters: ChapterEntity[];
  topics: SyllabusTopicEntity[];
  flashcards: FlashcardEntity[];
  practiceQuestions: PracticeQuestionEntity[];
  activityDays: StudyActivityDayEntity[];
  exportedAt?: number;
}): string {
  const {
    subjects,
    chapters,
    topics,
    flashcards,
    practiceQuestions,
    activityDays,
    exportedAt = Date.now(),
  } = params;

  const chaptersBySubject = new Map<number, ChapterEntity[]>();
  for (const ch of chapters) {
    const list = chaptersBySubject.get(ch.subjectId) ?? [];
    list.push(ch);
    chaptersBySubject.set(ch.subjectId, list);
  }

  const topicsByChapter = new Map<number, SyllabusTopicEntity[]>();
  for (const t of topics) {
    const list = topicsByChapter.get(t.chapterId) ?? [];
    list.push(t);
    topicsByChapter.set(t.chapterId, list);
  }

  const cardsByChapter = new Map<number, FlashcardEntity[]>();
  for (const c of flashcards) {
    const list = cardsByChapter.get(c.chapterId) ?? [];
    list.push(c);
    cardsByChapter.set(c.chapterId, list);
  }

  const questionsByChapter = new Map<number, PracticeQuestionEntity[]>();
  for (const q of practiceQuestions) {
    const list = questionsByChapter.get(q.chapterId) ?? [];
    list.push(q);
    questionsByChapter.set(q.chapterId, list);
  }

  const root = {
    app: BACKUP_FORMAT_TAG,
    schemaVersion: BACKUP_SCHEMA_VERSION,
    exportedAt,
    subjects: subjects.map((subject) => ({
      nameBn: subject.nameBn,
      paperLabel: subject.paperLabel,
      category: subject.category,
      codeLabel: subject.codeLabel,
      displayOrder: subject.displayOrder,
      isStarterTemplate: subject.isStarterTemplate,
      chapters: (chaptersBySubject.get(subject.id) ?? []).map((ch) => ({
        chapterNumber: ch.chapterNumber,
        titleBn: ch.titleBn,
        summaryBn: ch.summaryBn,
        isCompleted: ch.isCompleted,
        isBookmarked: ch.isBookmarked,
        noteText: ch.noteText,
        noteUpdatedAt: ch.noteUpdatedAt,
        verificationStatus: ch.verificationStatus,
        orderIndex: ch.orderIndex,
        priorityLevel: ch.priorityLevel,
        topics: (topicsByChapter.get(ch.id) ?? []).map((top) => ({
          titleBn: top.titleBn,
          subtopicsText: top.subtopicsText,
          isCompleted: top.isCompleted,
          isBookmarked: top.isBookmarked,
          verificationStatus: top.verificationStatus,
          orderIndex: top.orderIndex,
        })),
        flashcards: (cardsByChapter.get(ch.id) ?? []).map((fc) => ({
          frontText: fc.frontText,
          backText: fc.backText,
          masteryLevel: fc.masteryLevel,
          verificationStatus: fc.verificationStatus,
          updatedAt: fc.updatedAt,
        })),
        practiceQuestions: (questionsByChapter.get(ch.id) ?? []).map((pq) => ({
          questionType: pq.questionType,
          promptText: pq.promptText,
          optionA: pq.optionA,
          optionB: pq.optionB,
          optionC: pq.optionC,
          optionD: pq.optionD,
          correctAnswer: pq.correctAnswer,
          explanationText: pq.explanationText,
          verificationStatus: pq.verificationStatus,
          createdAt: pq.createdAt,
          isBookmarked: pq.isBookmarked,
          needsRevision: pq.needsRevision,
        })),
      })),
    })),
    activityDays: activityDays.map((day) => ({
      dateKey: day.dateKey,
      completedCount: day.completedCount,
      updatedAt: day.updatedAt,
    })),
  };

  return JSON.stringify(root, null, 2);
}

function asVerificationStatus(val: unknown, fallback: VerificationStatus): VerificationStatus {
  if (val === 'USER_VERIFIED' || val === 'STARTER_UNVERIFIED' || val === 'AI_APPROVED') {
    return val;
  }
  return fallback;
}

function asChapterPriority(val: unknown): ChapterPriority {
  if (val === 'NORMAL' || val === 'IMPORTANT' || val === 'BOARD_FOCUS') {
    return val;
  }
  return 'NORMAL';
}

function asQuestionType(val: unknown): QuestionType {
  return val === 'CQ' ? 'CQ' : 'MCQ';
}

export function parseBackupJson(rawJson: string): BackupPayload {
  let root: Record<string, unknown>;
  try {
    root = JSON.parse(rawJson.trim()) as Record<string, unknown>;
  } catch {
    throw new Error('ব্যাকআপ JSON ফাইলটি পড়া যায়নি। অনুগ্রহ করে বৈধ JSON ফাইল নির্বাচন করুন।');
  }

  if (root.app !== BACKUP_FORMAT_TAG) {
    throw new Error('এটি StudyHub-এর বৈধ ব্যাকআপ ফাইল নয়।');
  }

  const schemaVersion = typeof root.schemaVersion === 'number' ? root.schemaVersion : 1;
  const exportedAt = typeof root.exportedAt === 'number' ? root.exportedAt : 0;

  if (!Array.isArray(root.subjects)) {
    throw new Error('ব্যাকআপ ফাইলে কোনো বিষয়ের তথ্য পাওয়া যায়নি।');
  }

  const subjectNodes: BackupSubjectNode[] = [];

  root.subjects.forEach((rawSub, i) => {
    if (!rawSub || typeof rawSub !== 'object') return;
    const subObj = rawSub as Record<string, unknown>;
    const nameBn = String(subObj.nameBn ?? '').trim();
    if (!nameBn) return;

    const rawChapters = Array.isArray(subObj.chapters) ? subObj.chapters : [];
    const chapterNodes: BackupChapterNode[] = [];

    rawChapters.forEach((rawCh, c) => {
      if (!rawCh || typeof rawCh !== 'object') return;
      const chObj = rawCh as Record<string, unknown>;
      const titleBn = String(chObj.titleBn ?? '').trim();
      if (!titleBn) return;

      const rawTopics = Array.isArray(chObj.topics) ? chObj.topics : [];
      const topicsList: BackupChapterNode['topics'] = [];
      rawTopics.forEach((rawT, t) => {
        if (!rawT || typeof rawT !== 'object') return;
        const tObj = rawT as Record<string, unknown>;
        const tTitle = String(tObj.titleBn ?? '').trim();
        if (!tTitle) return;
        topicsList.push({
          titleBn: tTitle,
          subtopicsText: String(tObj.subtopicsText ?? ''),
          isCompleted: Boolean(tObj.isCompleted),
          isBookmarked: Boolean(tObj.isBookmarked),
          verificationStatus: asVerificationStatus(tObj.verificationStatus, 'STARTER_UNVERIFIED'),
          orderIndex: typeof tObj.orderIndex === 'number' ? tObj.orderIndex : t + 1,
        });
      });

      const rawCards = Array.isArray(chObj.flashcards) ? chObj.flashcards : [];
      const cardsList: BackupChapterNode['flashcards'] = [];
      rawCards.forEach((rawF) => {
        if (!rawF || typeof rawF !== 'object') return;
        const fObj = rawF as Record<string, unknown>;
        const frontText = String(fObj.frontText ?? '').trim();
        const backText = String(fObj.backText ?? '').trim();
        if (!frontText || !backText) return;
        cardsList.push({
          frontText,
          backText,
          masteryLevel: typeof fObj.masteryLevel === 'number' ? fObj.masteryLevel : 0,
          verificationStatus: asVerificationStatus(fObj.verificationStatus, 'USER_VERIFIED'),
          updatedAt: typeof fObj.updatedAt === 'number' ? fObj.updatedAt : 0,
        });
      });

      const rawPqs = Array.isArray(chObj.practiceQuestions) ? chObj.practiceQuestions : [];
      const pqList: BackupChapterNode['practiceQuestions'] = [];
      rawPqs.forEach((rawP) => {
        if (!rawP || typeof rawP !== 'object') return;
        const pObj = rawP as Record<string, unknown>;
        const promptText = String(pObj.promptText ?? '').trim();
        if (!promptText) return;
        pqList.push({
          questionType: asQuestionType(pObj.questionType),
          promptText,
          optionA: String(pObj.optionA ?? ''),
          optionB: String(pObj.optionB ?? ''),
          optionC: String(pObj.optionC ?? ''),
          optionD: String(pObj.optionD ?? ''),
          correctAnswer: String(pObj.correctAnswer ?? ''),
          explanationText: String(pObj.explanationText ?? ''),
          verificationStatus: asVerificationStatus(pObj.verificationStatus, 'USER_VERIFIED'),
          createdAt: typeof pObj.createdAt === 'number' ? pObj.createdAt : 0,
          isBookmarked: Boolean(pObj.isBookmarked),
          needsRevision: Boolean(pObj.needsRevision),
        });
      });

      chapterNodes.push({
        chapter: {
          chapterNumber: Math.max(1, typeof chObj.chapterNumber === 'number' ? chObj.chapterNumber : c + 1),
          titleBn,
          summaryBn: String(chObj.summaryBn ?? ''),
          isCompleted: Boolean(chObj.isCompleted),
          isBookmarked: Boolean(chObj.isBookmarked),
          noteText: String(chObj.noteText ?? ''),
          noteUpdatedAt: typeof chObj.noteUpdatedAt === 'number' ? chObj.noteUpdatedAt : 0,
          verificationStatus: asVerificationStatus(chObj.verificationStatus, 'STARTER_UNVERIFIED'),
          orderIndex: typeof chObj.orderIndex === 'number' ? chObj.orderIndex : c + 1,
          priorityLevel: asChapterPriority(chObj.priorityLevel),
        },
        topics: topicsList,
        flashcards: cardsList,
        practiceQuestions: pqList,
      });
    });

    subjectNodes.push({
      subject: {
        nameBn,
        paperLabel: String(subObj.paperLabel ?? 'আবশ্যিক'),
        category: String(subObj.category ?? 'ব্যবসায় শিক্ষা'),
        codeLabel: String(subObj.codeLabel ?? 'কাস্টম'),
        displayOrder: typeof subObj.displayOrder === 'number' ? subObj.displayOrder : i + 1,
        isStarterTemplate: Boolean(subObj.isStarterTemplate),
      },
      chapters: chapterNodes,
    });
  });

  if (subjectNodes.length === 0) {
    throw new Error('ব্যাকআপ ফাইলে পুনরুদ্ধারযোগ্য কোনো বিষয় নেই।');
  }

  const rawActivities = Array.isArray(root.activityDays) ? root.activityDays : [];
  const activityDays: StudyActivityDayEntity[] = [];
  rawActivities.forEach((rawA) => {
    if (!rawA || typeof rawA !== 'object') return;
    const aObj = rawA as Record<string, unknown>;
    const dateKey = String(aObj.dateKey ?? '').trim();
    if (!dateKey) return;
    activityDays.push({
      dateKey,
      completedCount: Math.max(1, typeof aObj.completedCount === 'number' ? aObj.completedCount : 1),
      updatedAt: typeof aObj.updatedAt === 'number' ? aObj.updatedAt : 0,
    });
  });

  return {
    schemaVersion,
    exportedAt,
    subjects: subjectNodes,
    activityDays,
  };
}

export function buildFormattedNotesText(params: {
  subjects: SubjectEntity[];
  chapters: ChapterEntity[];
  flashcards: FlashcardEntity[];
}): string {
  const { subjects, chapters, flashcards } = params;
  const subjectMap = new Map<number, SubjectEntity>();
  for (const s of subjects) subjectMap.set(s.id, s);

  const flashcardsByChapter = new Map<number, FlashcardEntity[]>();
  for (const f of flashcards) {
    const list = flashcardsByChapter.get(f.chapterId) ?? [];
    list.push(f);
    flashcardsByChapter.set(f.chapterId, list);
  }

  const dateStr = new Date().toLocaleString('bn-BD', {
    dateStyle: 'medium',
    timeStyle: 'short',
  });

  const lines: string[] = [
    '# StudyHub — HSC অফলাইন নোট ও ফ্ল্যাশকার্ড সংগ্রহ',
    `তৈরির সময়: ${dateStr}`,
    '============================================',
    '',
  ];

  const relevantChapters = chapters.filter(
    (ch) => ch.noteText.trim().length > 0 || (flashcardsByChapter.get(ch.id)?.length ?? 0) > 0,
  );

  if (relevantChapters.length === 0) {
    lines.push('এখনো কোনো অধ্যায়ে নোট বা ফ্ল্যাশকার্ড সংরক্ষিত হয়নি।');
    return lines.join('\n');
  }

  relevantChapters.forEach((ch) => {
    const sub = subjectMap.get(ch.subjectId);
    const subHeader = sub ? `${sub.nameBn} (${sub.paperLabel})` : 'বিষয়';
    lines.push(`## ${subHeader} — অধ্যায় ${toBanglaDigits(ch.chapterNumber)}: ${ch.titleBn}`);
    if (ch.priorityLevel === 'BOARD_FOCUS') {
      lines.push('গুরুত্ব: [বোর্ড ফোকাস]');
    } else if (ch.priorityLevel === 'IMPORTANT') {
      lines.push('গুরুত্ব: [গুরুত্বপূর্ণ]');
    }

    if (ch.noteText.trim().length > 0) {
      lines.push('### নোট:');
      lines.push(ch.noteText.trim());
      lines.push('');
    }

    const cards = flashcardsByChapter.get(ch.id) ?? [];
    if (cards.length > 0) {
      lines.push(`### ফ্ল্যাশকার্ড (${toBanglaDigits(cards.length)}টি):`);
      cards.forEach((fc, idx) => {
        lines.push(`${toBanglaDigits(idx + 1)}. প্রশ্ন: ${fc.frontText}`);
        lines.push(`   উত্তর: ${fc.backText}`);
      });
      lines.push('');
    }
    lines.push('--------------------------------------------');
  });

  return lines.join('\n');
}

export function downloadTextFile(filename: string, content: string, mimeType: string) {
  const blob = new Blob([content], { type: `${mimeType};charset=utf-8` });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}
