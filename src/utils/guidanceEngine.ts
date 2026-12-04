import {
  ChapterEntity,
  DAILY_INTENSITY_META,
  DailyIntensity,
  DailyRecommendationItem,
  DailyStudyGuidance,
  FocusProblemItem,
  StreakDayUi,
  StudyActivityDayEntity,
  StudyStreakSummary,
  SubjectEntity,
  SyllabusTopicEntity,
} from '../types/study';

export function toBanglaDigits(value: number | string): string {
  const banglaDigits = ['০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯'];
  return String(value)
    .split('')
    .map((ch) => (ch >= '0' && ch <= '9' ? banglaDigits[ch.charCodeAt(0) - 48] : ch))
    .join('');
}

export function todayDateKey(nowMs: number = Date.now()): string {
  const d = new Date(nowMs);
  const year = d.getFullYear();
  const month = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}

function dayOfWeekShortBn(dayIndex: number): string {
  switch (dayIndex) {
    case 0:
      return 'রবি';
    case 1:
      return 'সোম';
    case 2:
      return 'মঙ্গল';
    case 3:
      return 'বুধ';
    case 4:
      return 'বৃহঃ';
    case 5:
      return 'শুক্র';
    case 6:
      return 'শনি';
    default:
      return '';
  }
}

export function computeDailyGuidance(
  subjects: SubjectEntity[],
  chapters: ChapterEntity[],
  topics: SyllabusTopicEntity[],
  intensity: DailyIntensity,
  targetDays: number | null = null,
): DailyStudyGuidance {
  if (subjects.length === 0 || chapters.length === 0) {
    return {
      intensity,
      targetDays,
      headlineBn: 'আজ নতুন বিষয় বা অধ্যায় যোগ করুন',
      summaryBn: 'আপনার সিলেবাস থেকে অধ্যায় যোগ করলে অফলাইনেই দৈনিক পড়ার পরিকল্পনা তৈরি হবে।',
      dailyPaceNoteBn: '',
      recommendedChapterCount: 0,
      recommendedTopicCount: 0,
      recommendations: [],
      isAllCompleted: false,
    };
  }

  const subjectMap = new Map<number, SubjectEntity>();
  for (const s of subjects) subjectMap.set(s.id, s);

  const topicsByChapter = new Map<number, SyllabusTopicEntity[]>();
  for (const t of topics) {
    const arr = topicsByChapter.get(t.chapterId) ?? [];
    arr.push(t);
    topicsByChapter.set(t.chapterId, arr);
  }

  const subjectCompletionRatio = new Map<number, number>();
  for (const subject of subjects) {
    const subChapters = chapters.filter((c) => c.subjectId === subject.id);
    const ratio =
      subChapters.length === 0
        ? 1
        : subChapters.filter((c) => c.isCompleted).length / subChapters.length;
    subjectCompletionRatio.set(subject.id, ratio);
  }

  const incompleteChapters = chapters.filter((c) => !c.isCompleted);

  if (incompleteChapters.length === 0) {
    return {
      intensity,
      targetDays,
      headlineBn: 'সব নির্ধারিত অধ্যায় সম্পন্ন হয়েছে!',
      summaryBn: 'আজ বুকমার্ক করা অধ্যায় ও নোটগুলো রিভিশন দিন অথবা সিলেবাস সেকশন থেকে নতুন অধ্যায় যোগ করুন।',
      dailyPaceNoteBn:
        targetDays !== null
          ? `আপনার ${toBanglaDigits(targetDays)} দিনের লক্ষ্যমাত্রার সব অধ্যায় ইতিমধ্যে সম্পন্ন।`
          : '',
      recommendedChapterCount: 0,
      recommendedTopicCount: 0,
      recommendations: [],
      isAllCompleted: true,
    };
  }

  const totalRemainingChapters = incompleteChapters.length;
  const totalRemainingTopics = incompleteChapters.reduce((sum, ch) => {
    const chTopics = topicsByChapter.get(ch.id) ?? [];
    return sum + chTopics.filter((t) => !t.isCompleted).length;
  }, 0);

  let effectiveChapterQuota: number;
  let effectiveTopicQuota: number;
  let paceNote = '';

  if (targetDays !== null && targetDays > 0) {
    const maxCh = Math.min(totalRemainingChapters, 8);
    effectiveChapterQuota = Math.max(1, Math.min(maxCh, Math.ceil(totalRemainingChapters / targetDays)));
    if (totalRemainingTopics > 0) {
      const maxTop = Math.min(totalRemainingTopics, 15);
      effectiveTopicQuota = Math.max(1, Math.min(maxTop, Math.ceil(totalRemainingTopics / targetDays)));
    } else {
      effectiveTopicQuota = 0;
    }
    const topicPart =
      totalRemainingTopics > 0 ? ` (${toBanglaDigits(totalRemainingTopics)}টি টপিক)` : '';
    paceNote = `${toBanglaDigits(targetDays)} দিনে বাকি ${toBanglaDigits(totalRemainingChapters)}টি অধ্যায়${topicPart} শেষ করতে প্রতিদিন অন্তত ${toBanglaDigits(effectiveChapterQuota)}টি অধ্যায় পড়া প্রয়োজন।`;
  } else {
    const meta = DAILY_INTENSITY_META[intensity];
    effectiveChapterQuota = meta.chapterQuota;
    effectiveTopicQuota = meta.topicQuota;
  }

  const priorityRank = (priority: ChapterEntity['priorityLevel']): number => {
    if (priority === 'BOARD_FOCUS') return 2;
    if (priority === 'IMPORTANT') return 1;
    return 0;
  };

  const prioritized = [...incompleteChapters].sort((a, b) => {
    const aTopics = topicsByChapter.get(a.id) ?? [];
    const bTopics = topicsByChapter.get(b.id) ?? [];
    const aPartial = aTopics.some((t) => t.isCompleted) && aTopics.some((t) => !t.isCompleted) ? 1 : 0;
    const bPartial = bTopics.some((t) => t.isCompleted) && bTopics.some((t) => !t.isCompleted) ? 1 : 0;
    if (bPartial !== aPartial) return bPartial - aPartial;

    const pDiff = priorityRank(b.priorityLevel) - priorityRank(a.priorityLevel);
    if (pDiff !== 0) return pDiff;

    const bmDiff = (b.isBookmarked ? 1 : 0) - (a.isBookmarked ? 1 : 0);
    if (bmDiff !== 0) return bmDiff;

    const ratioA = subjectCompletionRatio.get(a.subjectId) ?? 1;
    const ratioB = subjectCompletionRatio.get(b.subjectId) ?? 1;
    if (ratioA !== ratioB) return ratioA - ratioB;

    const catA = subjectMap.get(a.subjectId)?.category === 'ব্যবসায় শিক্ষা' ? 0 : 1;
    const catB = subjectMap.get(b.subjectId)?.category === 'ব্যবসায় শিক্ষা' ? 0 : 1;
    if (catA !== catB) return catA - catB;

    if (a.orderIndex !== b.orderIndex) return a.orderIndex - b.orderIndex;
    return a.chapterNumber - b.chapterNumber;
  });

  const picked: ChapterEntity[] = [];
  const usedSubjectIds = new Set<number>();

  for (const ch of prioritized) {
    if (picked.length >= effectiveChapterQuota) break;
    if (!usedSubjectIds.has(ch.subjectId)) {
      picked.push(ch);
      usedSubjectIds.add(ch.subjectId);
    }
  }
  if (picked.length < effectiveChapterQuota) {
    for (const ch of prioritized) {
      if (picked.length >= effectiveChapterQuota) break;
      if (!picked.some((p) => p.id === ch.id)) {
        picked.push(ch);
      }
    }
  }

  let remainingTopicBudget = effectiveTopicQuota;
  const maxPerChapter =
    picked.length <= 1
      ? effectiveTopicQuota
      : Math.max(2, Math.ceil(effectiveTopicQuota / picked.length));

  const recommendations: DailyRecommendationItem[] = picked.map((ch) => {
    const sub = subjectMap.get(ch.subjectId);
    const chTopics = topicsByChapter.get(ch.id) ?? [];
    const pendingTopics = chTopics.filter((t) => !t.isCompleted);
    const takeCount =
      remainingTopicBudget > 0 && pendingTopics.length > 0
        ? Math.min(maxPerChapter, remainingTopicBudget, pendingTopics.length)
        : 0;
    const allocatedTopics = pendingTopics.slice(0, takeCount);
    remainingTopicBudget -= allocatedTopics.length;

    let reason = 'ধারাবাহিক সিলেবাস অগ্রগতির জন্য প্রস্তাবিত';
    if (chTopics.some((t) => t.isCompleted) && pendingTopics.length > 0) {
      reason = 'আংশিক পড়া শুরু হয়েছে — আজই শেষ করার জন্য উপযুক্ত';
    } else if (ch.priorityLevel === 'BOARD_FOCUS') {
      reason = 'বোর্ড ফোকাস অধ্যায় — পরীক্ষার জন্য সর্বোচ্চ গুরুত্ব দিন';
    } else if (ch.isBookmarked) {
      reason = 'আপনি এটি বুকমার্ক করেছেন — অগ্রাধিকার তালিকায় রয়েছে';
    } else if (ch.priorityLevel === 'IMPORTANT') {
      reason = 'গুরুত্বপূর্ণ চিহ্নিত অধ্যায় — নিয়মিত অনুশীলন করুন';
    } else if (targetDays !== null) {
      reason = `${toBanglaDigits(targetDays)} দিনের লক্ষ্যমাত্রা পূরণে আজকের অংশ`;
    } else if ((subjectCompletionRatio.get(ch.subjectId) ?? 0) < 0.25) {
      reason = 'এই বিষয়ে অগ্রগতি কম থাকায় আজ পড়া জরুরি';
    }

    return {
      subjectId: ch.subjectId,
      subjectNameBn: sub?.nameBn ?? 'বিষয়',
      paperLabel: sub?.paperLabel ?? '',
      chapterId: ch.id,
      chapterNumber: ch.chapterNumber,
      chapterTitleBn: ch.titleBn,
      pendingTopicTitles: allocatedTopics.map((t) => t.titleBn),
      reasonBn: reason,
      isBookmarked: ch.isBookmarked,
      priorityLevel: ch.priorityLevel,
    };
  });

  const topicTargetCount = Math.min(
    effectiveTopicQuota,
    recommendations.reduce((sum, item) => sum + item.pendingTopicTitles.length, 0),
  );

  let headline: string;
  if (targetDays !== null && topicTargetCount > 0) {
    headline = `লক্ষ্য ${toBanglaDigits(targetDays)} দিন: আজ ${toBanglaDigits(picked.length)}টি অধ্যায় (${toBanglaDigits(topicTargetCount)}টি টপিক)`;
  } else if (targetDays !== null) {
    headline = `লক্ষ্য ${toBanglaDigits(targetDays)} দিন: আজ ${toBanglaDigits(picked.length)}টি অধ্যায় পড়ুন`;
  } else if (topicTargetCount > 0) {
    headline = `আজ ${toBanglaDigits(picked.length)}টি অধ্যায় (${toBanglaDigits(topicTargetCount)}টি মূল টপিক) পড়ুন`;
  } else {
    headline = `আজ ${toBanglaDigits(picked.length)}টি অধ্যায় পড়ুন`;
  }

  const summary =
    targetDays !== null
      ? paceNote
      : `মোট ${toBanglaDigits(totalRemainingChapters)}টি অধ্যায় ও ${toBanglaDigits(totalRemainingTopics)}টি টপিক বাকি আছে। ${DAILY_INTENSITY_META[intensity].labelBn} অনুযায়ী নিচের অংশগুলো আজ সম্পন্ন করুন।`;

  return {
    intensity,
    targetDays,
    headlineBn: headline,
    summaryBn: summary,
    dailyPaceNoteBn: paceNote,
    recommendedChapterCount: picked.length,
    recommendedTopicCount: topicTargetCount,
    recommendations,
    isAllCompleted: false,
  };
}

export function computeFocusProblems(
  subjects: SubjectEntity[],
  chapters: ChapterEntity[],
  topics: SyllabusTopicEntity[],
  limit = 8,
): FocusProblemItem[] {
  if (subjects.length === 0 || chapters.length === 0) return [];

  const subjectMap = new Map<number, SubjectEntity>();
  for (const s of subjects) subjectMap.set(s.id, s);

  const topicsByChapter = new Map<number, SyllabusTopicEntity[]>();
  for (const t of topics) {
    const arr = topicsByChapter.get(t.chapterId) ?? [];
    arr.push(t);
    topicsByChapter.set(t.chapterId, arr);
  }

  const results: FocusProblemItem[] = [];
  const seenChapterIds = new Set<number>();

  // 1) Partially completed chapters
  for (const ch of chapters) {
    if (ch.isCompleted) continue;
    const chTopics = topicsByChapter.get(ch.id) ?? [];
    const doneCount = chTopics.filter((t) => t.isCompleted).length;
    const pendingCount = chTopics.length - doneCount;
    if (doneCount > 0 && pendingCount > 0) {
      const sub = subjectMap.get(ch.subjectId);
      if (!sub) continue;
      results.push({
        id: `partial_${ch.id}`,
        type: 'PARTIAL_CHAPTER',
        subjectId: sub.id,
        subjectNameBn: sub.nameBn,
        paperLabel: sub.paperLabel,
        chapterId: ch.id,
        chapterNumber: ch.chapterNumber,
        chapterTitleBn: ch.titleBn,
        detailBn: `${toBanglaDigits(doneCount)}টি টপিক শেষ, আর ${toBanglaDigits(pendingCount)}টি বাকি`,
      });
      seenChapterIds.add(ch.id);
    }
  }

  // 2) Bookmarked incomplete chapters
  for (const ch of chapters) {
    if (ch.isCompleted || !ch.isBookmarked || seenChapterIds.has(ch.id)) continue;
    const sub = subjectMap.get(ch.subjectId);
    if (!sub) continue;
    const noteHint =
      ch.noteText.trim().length === 0 ? 'রিভিশন ও নোট যোগ করুন' : 'বুকমার্ক করা — দ্রুত রিভিশন দিন';
    results.push({
      id: `bookmark_${ch.id}`,
      type: 'BOOKMARKED_PRIORITY',
      subjectId: sub.id,
      subjectNameBn: sub.nameBn,
      paperLabel: sub.paperLabel,
      chapterId: ch.id,
      chapterNumber: ch.chapterNumber,
      chapterTitleBn: ch.titleBn,
      detailBn: noteHint,
    });
    seenChapterIds.add(ch.id);
  }

  // 3) Incomplete chapters with 0 topics
  for (const ch of chapters) {
    if (ch.isCompleted || seenChapterIds.has(ch.id)) continue;
    const chTopics = topicsByChapter.get(ch.id) ?? [];
    if (chTopics.length === 0) {
      const sub = subjectMap.get(ch.subjectId);
      if (!sub) continue;
      results.push({
        id: `notopic_${ch.id}`,
        type: 'NO_TOPICS',
        subjectId: sub.id,
        subjectNameBn: sub.nameBn,
        paperLabel: sub.paperLabel,
        chapterId: ch.id,
        chapterNumber: ch.chapterNumber,
        chapterTitleBn: ch.titleBn,
        detailBn: 'এই অধ্যায়ে এখনো কোনো টপিক যোগ করা হয়নি',
      });
      seenChapterIds.add(ch.id);
    }
  }

  // 4) Unverified chapters
  for (const ch of chapters) {
    if (ch.verificationStatus === 'USER_VERIFIED' || seenChapterIds.has(ch.id)) continue;
    const sub = subjectMap.get(ch.subjectId);
    if (!sub) continue;
    results.push({
      id: `unverified_${ch.id}`,
      type: 'UNVERIFIED_SYLLABUS',
      subjectId: sub.id,
      subjectNameBn: sub.nameBn,
      paperLabel: sub.paperLabel,
      chapterId: ch.id,
      chapterNumber: ch.chapterNumber,
      chapterTitleBn: ch.titleBn,
      detailBn: 'আপনার NCTB বইয়ের সাথে মিলিয়ে যাচাই বাকি',
    });
    seenChapterIds.add(ch.id);
  }

  return results.slice(0, limit);
}

export function computeStudyStreak(
  activityDays: StudyActivityDayEntity[],
  nowMs: number = Date.now(),
): StudyStreakSummary {
  const dayMap = new Map<string, StudyActivityDayEntity>();
  for (const day of activityDays) {
    dayMap.set(day.dateKey, day);
  }

  const todayKey = todayDateKey(nowMs);
  const weekDays: StreakDayUi[] = [];

  for (let daysAgo = 6; daysAgo >= 0; daysAgo--) {
    const d = new Date(nowMs);
    d.setDate(d.getDate() - daysAgo);
    const key = todayDateKey(d.getTime());
    const count = dayMap.get(key)?.completedCount ?? 0;
    weekDays.push({
      dateKey: key,
      dayShortBn: dayOfWeekShortBn(d.getDay()),
      isActive: count > 0,
      isToday: key === todayKey,
      activityCount: count,
    });
  }

  const checkDate = new Date(nowMs);
  if ((dayMap.get(todayKey)?.completedCount ?? 0) === 0) {
    checkDate.setDate(checkDate.getDate() - 1);
  }

  let streak = 0;
  for (let safety = 0; safety < 1000; safety++) {
    const key = todayDateKey(checkDate.getTime());
    if ((dayMap.get(key)?.completedCount ?? 0) > 0) {
      streak++;
      checkDate.setDate(checkDate.getDate() - 1);
    } else {
      break;
    }
  }

  return {
    currentStreakDays: streak,
    activeThisWeekCount: weekDays.filter((d) => d.isActive).length,
    weekDays,
  };
}
