import React, { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState } from 'react';
import { buildSeededDatabase, StudyDatabaseState } from '../data/starterCurriculum';
import * as aiClient from '../services/aiClient';
import {
  signInWithGooglePopup,
  signOutFromGoogle,
  subscribeAuthState,
} from '../services/firebaseAuth';
import {
  AiModeStatus,
  AiTaskState,
  AppRoute,
  AuthUserSummary,
  ChapterDraftItem,
  ChapterEntity,
  ChapterPriority,
  ChapterWithDetails,
  DailyIntensity,
  DailyStudyGuidance,
  FlashcardDraftItem,
  FlashcardEntity,
  FocusProblemItem,
  PracticeQuestionDraftItem,
  PracticeQuestionEntity,
  QuestionType,
  ScopedAiState,
  StudyActivityDayEntity,
  StudyStreakSummary,
  StudySummaryStats,
  SubjectEntity,
  SubjectWithStats,
  SyllabusDraftItem,
  SyllabusTopicEntity,
  ThemeColorPreset,
  ThemeMode,
  VerificationStatus,
} from '../types/study';
import {
  clearCachedAiValuesForUser,
  countCachedAiValuesForUser,
  getCachedAiArray,
  getCachedAiValue,
  setCachedAiValue,
} from '../utils/aiCache';
import { buildFormattedNotesText, parseBackupJson, serializeToJson } from '../utils/backupExport';
import {
  computeDailyGuidance,
  computeFocusProblems,
  computeStudyStreak,
  todayDateKey,
  toBanglaDigits,
} from '../utils/guidanceEngine';

const DB_STORAGE_KEY = 'studyhub_hsc_db_v3';
const PREFS_STORAGE_KEY = 'studyhub_hsc_prefs_v1';

interface PreferencesState {
  themeMode: ThemeMode;
  themeColorPreset: ThemeColorPreset;
  dailyIntensity: DailyIntensity;
  targetDays: number | null;
  preferOfflineMode: boolean;
}

const DEFAULT_PREFERENCES: PreferencesState = {
  themeMode: 'SYSTEM',
  themeColorPreset: 'DYNAMIC',
  dailyIntensity: 'BALANCED',
  targetDays: null,
  preferOfflineMode: false,
};

function asSafeString(val: unknown, fallback = ''): string {
  return typeof val === 'string' ? val : val == null ? fallback : String(val);
}

function asSafeNumber(val: unknown, fallback: number): number {
  const num = Number(val);
  return Number.isFinite(num) ? num : fallback;
}

function loadInitialDb(): StudyDatabaseState {
  try {
    const raw = localStorage.getItem(DB_STORAGE_KEY);
    if (raw) {
      const parsed = JSON.parse(raw) as Partial<StudyDatabaseState>;
      if (
        parsed &&
        typeof parsed === 'object' &&
        Array.isArray(parsed.subjects) &&
        Array.isArray(parsed.chapters) &&
        Array.isArray(parsed.topics) &&
        parsed.nextIds &&
        typeof parsed.nextIds === 'object'
      ) {
        const subjects: SubjectEntity[] = parsed.subjects
          .filter((s): s is SubjectEntity => Boolean(s) && typeof s === 'object')
          .map((s, idx) => ({
            id: Math.max(1, asSafeNumber(s.id, idx + 1)),
            nameBn: asSafeString(s.nameBn, 'বিষয়'),
            paperLabel: asSafeString(s.paperLabel, 'আবশ্যিক'),
            category: asSafeString(s.category, 'ব্যবসায় শিক্ষা'),
            codeLabel: asSafeString(s.codeLabel),
            displayOrder: asSafeNumber(s.displayOrder, idx + 1),
            isStarterTemplate: Boolean(s.isStarterTemplate),
          }));

        const chapters: ChapterEntity[] = parsed.chapters
          .filter((c): c is ChapterEntity => Boolean(c) && typeof c === 'object')
          .map((c, idx) => ({
            id: Math.max(1, asSafeNumber(c.id, idx + 1)),
            subjectId: asSafeNumber(c.subjectId, 1),
            chapterNumber: Math.max(1, asSafeNumber(c.chapterNumber, idx + 1)),
            titleBn: asSafeString(c.titleBn, 'অধ্যায়'),
            summaryBn: asSafeString(c.summaryBn),
            isCompleted: Boolean(c.isCompleted),
            isBookmarked: Boolean(c.isBookmarked),
            noteText: asSafeString(c.noteText),
            noteUpdatedAt: asSafeNumber(c.noteUpdatedAt, 0),
            verificationStatus:
              c.verificationStatus === 'USER_VERIFIED' ||
              c.verificationStatus === 'AI_APPROVED' ||
              c.verificationStatus === 'STARTER_UNVERIFIED'
                ? c.verificationStatus
                : 'STARTER_UNVERIFIED',
            orderIndex: asSafeNumber(c.orderIndex, idx + 1),
            priorityLevel:
              c.priorityLevel === 'IMPORTANT' ||
              c.priorityLevel === 'BOARD_FOCUS' ||
              c.priorityLevel === 'NORMAL'
                ? c.priorityLevel
                : 'NORMAL',
          }));

        const topics: SyllabusTopicEntity[] = parsed.topics
          .filter((t): t is SyllabusTopicEntity => Boolean(t) && typeof t === 'object')
          .map((t, idx) => ({
            id: Math.max(1, asSafeNumber(t.id, idx + 1)),
            chapterId: asSafeNumber(t.chapterId, 1),
            titleBn: asSafeString(t.titleBn, 'টপিক'),
            subtopicsText: asSafeString(t.subtopicsText),
            isCompleted: Boolean(t.isCompleted),
            isBookmarked: Boolean(t.isBookmarked),
            verificationStatus:
              t.verificationStatus === 'USER_VERIFIED' ||
              t.verificationStatus === 'AI_APPROVED' ||
              t.verificationStatus === 'STARTER_UNVERIFIED'
                ? t.verificationStatus
                : 'STARTER_UNVERIFIED',
            orderIndex: asSafeNumber(t.orderIndex, idx + 1),
          }));

        const flashcards: FlashcardEntity[] = Array.isArray(parsed.flashcards)
          ? parsed.flashcards
              .filter((f): f is FlashcardEntity => Boolean(f) && typeof f === 'object')
              .map((f, idx) => ({
                id: Math.max(1, asSafeNumber(f.id, idx + 1)),
                chapterId: asSafeNumber(f.chapterId, 1),
                frontText: asSafeString(f.frontText),
                backText: asSafeString(f.backText),
                masteryLevel: asSafeNumber(f.masteryLevel, 0),
                verificationStatus:
                  f.verificationStatus === 'USER_VERIFIED' ||
                  f.verificationStatus === 'AI_APPROVED' ||
                  f.verificationStatus === 'STARTER_UNVERIFIED'
                    ? f.verificationStatus
                    : 'USER_VERIFIED',
                updatedAt: asSafeNumber(f.updatedAt, 0),
              }))
          : [];

        const practiceQuestions: PracticeQuestionEntity[] = Array.isArray(parsed.practiceQuestions)
          ? parsed.practiceQuestions
              .filter((q): q is PracticeQuestionEntity => Boolean(q) && typeof q === 'object')
              .map((q, idx) => ({
                id: Math.max(1, asSafeNumber(q.id, idx + 1)),
                chapterId: asSafeNumber(q.chapterId, 1),
                questionType: q.questionType === 'CQ' ? 'CQ' : 'MCQ',
                promptText: asSafeString(q.promptText),
                optionA: asSafeString(q.optionA),
                optionB: asSafeString(q.optionB),
                optionC: asSafeString(q.optionC),
                optionD: asSafeString(q.optionD),
                correctAnswer: asSafeString(q.correctAnswer, 'A'),
                explanationText: asSafeString(q.explanationText),
                verificationStatus:
                  q.verificationStatus === 'USER_VERIFIED' ||
                  q.verificationStatus === 'AI_APPROVED' ||
                  q.verificationStatus === 'STARTER_UNVERIFIED'
                    ? q.verificationStatus
                    : 'USER_VERIFIED',
                createdAt: asSafeNumber(q.createdAt, 0),
                isBookmarked: Boolean(q.isBookmarked),
                needsRevision: Boolean(q.needsRevision),
              }))
          : [];

        const activityDays: StudyActivityDayEntity[] = Array.isArray(parsed.activityDays)
          ? parsed.activityDays
              .filter(
                (d): d is StudyActivityDayEntity =>
                  Boolean(d) && typeof d === 'object' && typeof d.dateKey === 'string',
              )
              .map((d) => ({
                dateKey: d.dateKey,
                completedCount: Math.max(1, asSafeNumber(d.completedCount, 1)),
                updatedAt: asSafeNumber(d.updatedAt, 0),
              }))
          : [];

        return {
          subjects,
          chapters,
          topics,
          flashcards,
          practiceQuestions,
          activityDays,
          nextIds: {
            subject: Math.max(
              asSafeNumber(parsed.nextIds.subject, subjects.length + 1),
              subjects.reduce((m, s) => Math.max(m, s.id), 0) + 1,
            ),
            chapter: Math.max(
              asSafeNumber(parsed.nextIds.chapter, chapters.length + 1),
              chapters.reduce((m, c) => Math.max(m, c.id), 0) + 1,
            ),
            topic: Math.max(
              asSafeNumber(parsed.nextIds.topic, topics.length + 1),
              topics.reduce((m, t) => Math.max(m, t.id), 0) + 1,
            ),
            flashcard: Math.max(
              asSafeNumber(parsed.nextIds.flashcard, flashcards.length + 1),
              flashcards.reduce((m, f) => Math.max(m, f.id), 0) + 1,
            ),
            question: Math.max(
              asSafeNumber(parsed.nextIds.question, practiceQuestions.length + 1),
              practiceQuestions.reduce((m, q) => Math.max(m, q.id), 0) + 1,
            ),
          },
        };
      }
    }
  } catch {
    // Fallback to seeded starter database
  }
  return buildSeededDatabase();
}

function loadInitialPreferences(): PreferencesState {
  try {
    const raw = localStorage.getItem(PREFS_STORAGE_KEY);
    if (raw) {
      const parsed = JSON.parse(raw) as Partial<PreferencesState>;
      return {
        themeMode:
          parsed.themeMode === 'LIGHT' || parsed.themeMode === 'DARK' || parsed.themeMode === 'SYSTEM'
            ? parsed.themeMode
            : 'SYSTEM',
        themeColorPreset:
          parsed.themeColorPreset === 'DYNAMIC' ||
          parsed.themeColorPreset === 'INDIGO' ||
          parsed.themeColorPreset === 'EMERALD' ||
          parsed.themeColorPreset === 'PURPLE' ||
          parsed.themeColorPreset === 'TEAL' ||
          parsed.themeColorPreset === 'AMBER'
            ? parsed.themeColorPreset
            : 'DYNAMIC',
        dailyIntensity:
          parsed.dailyIntensity === 'LIGHT' ||
          parsed.dailyIntensity === 'BALANCED' ||
          parsed.dailyIntensity === 'INTENSIVE'
            ? parsed.dailyIntensity
            : 'BALANCED',
        targetDays:
          typeof parsed.targetDays === 'number' && parsed.targetDays > 0 ? parsed.targetDays : null,
        preferOfflineMode: Boolean(parsed.preferOfflineMode),
      };
    }
  } catch {
    // Fallback to defaults
  }
  return DEFAULT_PREFERENCES;
}

function recordTodayInActivityList(
  days: StudyActivityDayEntity[],
  nowMs: number = Date.now(),
): StudyActivityDayEntity[] {
  const key = todayDateKey(nowMs);
  const existing = days.find((d) => d.dateKey === key);
  if (!existing) {
    return [{ dateKey: key, completedCount: 1, updatedAt: nowMs }, ...days];
  }
  return days.map((d) =>
    d.dateKey === key ? { ...d, completedCount: d.completedCount + 1, updatedAt: nowMs } : d,
  );
}

interface StudyHubContextValue {
  // Navigation
  currentRoute: AppRoute;
  canGoBack: boolean;
  navigateTopLevel: (tab: 'HOME' | 'SUBJECTS' | 'STUDY_MATERIALS' | 'SETTINGS') => void;
  pushRoute: (route: AppRoute) => void;
  goBack: () => void;

  // Preferences, Auth & Theme
  themeMode: ThemeMode;
  themeColorPreset: ThemeColorPreset;
  dailyIntensity: DailyIntensity;
  targetDays: number | null;
  preferOfflineMode: boolean;
  authUser: AuthUserSummary | null;
  authLoading: boolean;
  authActionBusy: boolean;
  authError: string | null;
  cachedAiCount: number;
  aiModeStatus: AiModeStatus;
  signInWithGoogle: () => Promise<boolean>;
  signOutAccount: () => Promise<void>;
  clearAuthError: () => void;
  clearMyAiCache: () => void;
  cycleThemeMode: () => void;
  setThemeMode: (mode: ThemeMode) => void;
  setThemeColorPreset: (preset: ThemeColorPreset) => void;
  setDailyIntensity: (intensity: DailyIntensity) => void;
  setTargetDays: (days: number | null) => void;
  setPreferOfflineMode: (enabled: boolean) => void;
  setOnlineMode: (enabled: boolean) => Promise<void>;
  setOfflineMode: (enabled: boolean) => Promise<void>;

  // Entities & Derived Data
  subjects: SubjectEntity[];
  chapters: ChapterEntity[];
  topics: SyllabusTopicEntity[];
  flashcards: FlashcardEntity[];
  practiceQuestions: PracticeQuestionEntity[];
  subjectsWithStats: SubjectWithStats[];
  summaryStats: StudySummaryStats;
  dailyStudyGuidance: DailyStudyGuidance;
  focusProblems: FocusProblemItem[];
  studyStreakSummary: StudyStreakSummary;
  getSubjectById: (subjectId: number) => SubjectEntity | undefined;
  getChaptersForSubject: (subjectId: number) => ChapterEntity[];
  getChapterDetails: (chapterId: number) => ChapterWithDetails | undefined;
  getFlashcardsForChapter: (chapterId: number) => FlashcardEntity[];
  getPracticeQuestionsForChapter: (chapterId: number) => PracticeQuestionEntity[];

  // CRUD & Cascade Actions
  addSubject: (nameBn: string, paperLabel: string, category: string, codeLabel: string) => void;
  deleteSubject: (subjectId: number) => void;
  addChapter: (
    subjectId: number,
    chapterNumber: number,
    titleBn: string,
    summaryBn: string,
    verificationStatus?: VerificationStatus,
  ) => void;
  toggleChapterCompleted: (chapterId: number, isCompleted: boolean) => void;
  toggleChapterBookmarked: (chapterId: number, isBookmarked: boolean) => void;
  setChapterPriority: (chapterId: number, priorityLevel: ChapterPriority) => void;
  saveChapterNote: (chapterId: number, noteText: string) => void;
  markChapterVerified: (chapterId: number, verified: boolean) => void;
  deleteChapter: (chapterId: number) => void;
  addVerifiedTopic: (chapterId: number, titleBn: string, subtopicsText: string) => void;
  toggleTopicCompleted: (topicId: number, isCompleted: boolean) => void;
  toggleTopicBookmarked: (topicId: number, isBookmarked: boolean) => void;
  markTopicVerified: (topicId: number, verified: boolean) => void;
  deleteTopic: (topicId: number) => void;
  addFlashcard: (chapterId: number, frontText: string, backText: string) => void;
  updateFlashcardMastery: (flashcardId: number, masteryLevel: number) => void;
  deleteFlashcard: (flashcardId: number) => void;
  addPracticeQuestion: (params: {
    chapterId: number;
    questionType: QuestionType;
    promptText: string;
    optionA: string;
    optionB: string;
    optionC: string;
    optionD: string;
    correctAnswer: string;
    explanationText: string;
  }) => void;
  togglePracticeQuestionBookmark: (questionId: number, isBookmarked: boolean) => void;
  markPracticeQuestionNeedsRevision: (
    questionId: number,
    needsRevision: boolean,
    recordActivity?: boolean,
  ) => void;
  deletePracticeQuestion: (questionId: number) => void;
  recordStudyActivityToday: () => void;

  // Backup & Export
  backupFeedbackState: AiTaskState<string>;
  exportBackupJson: () => string;
  exportNotesText: () => string;
  importBackupJson: (rawJson: string) => void;
  notifyBackupSuccess: (message: string) => void;
  notifyBackupError: (message: string) => void;
  clearBackupFeedback: () => void;
  resetStarterCurriculum: () => void;

  // Server-Side AI Task States & Actions
  aiPingState: AiTaskState<string>;
  dailyAiInsightState: AiTaskState<string>;
  chapterAiDraftState: ScopedAiState<string>;
  syllabusAiDraftState: ScopedAiState<SyllabusDraftItem[]>;
  chapterSuggestionState: ScopedAiState<ChapterDraftItem[]>;
  flashcardDraftState: ScopedAiState<FlashcardDraftItem[]>;
  practiceDraftState: ScopedAiState<PracticeQuestionDraftItem[]>;
  isRefreshingApp: boolean;
  refreshApp: (fullReload?: boolean) => Promise<void>;
  refreshServerAiStatus: () => Promise<void>;
  testServerAiConnection: () => void;
  resetAiPingState: () => void;
  requestDailyAiInsight: (forceRefresh?: boolean) => void;
  dismissDailyAiInsight: () => void;
  requestChapterAiNoteDraft: (details: ChapterWithDetails, forceRefresh?: boolean) => void;
  clearChapterAiDraft: () => void;
  requestSyllabusAiDraft: (subject: SubjectEntity, chapterHint: string, forceRefresh?: boolean) => void;
  toggleDraftItemSelection: (subjectId: number, draftId: string) => void;
  approveAndSaveSyllabusDrafts: (subjectId: number, chapterId: number) => void;
  clearSyllabusAiDraft: () => void;
  requestChapterSuggestions: (
    subject: SubjectEntity,
    existingChapters: ChapterEntity[],
    hint: string,
    forceRefresh?: boolean,
  ) => void;
  toggleChapterDraftSelection: (subjectId: number, draftId: string) => void;
  approveAndSaveChapterDrafts: (subjectId: number) => void;
  clearChapterSuggestions: () => void;
  requestFlashcardDrafts: (details: ChapterWithDetails, forceRefresh?: boolean) => void;
  toggleFlashcardDraftSelection: (chapterId: number, draftId: string) => void;
  approveFlashcardDrafts: (chapterId: number) => void;
  clearFlashcardDrafts: () => void;
  requestPracticeDrafts: (
    details: ChapterWithDetails,
    questionType: QuestionType,
    forceRefresh?: boolean,
  ) => void;
  togglePracticeDraftSelection: (chapterId: number, draftId: string) => void;
  approvePracticeDrafts: (chapterId: number) => void;
  clearPracticeDrafts: () => void;
}

const StudyHubContext = createContext<StudyHubContextValue | null>(null);

export function StudyHubProvider({ children }: { children: React.ReactNode }) {
  const [db, setDb] = useState<StudyDatabaseState>(loadInitialDb);
  const [prefs, setPrefs] = useState<PreferencesState>(loadInitialPreferences);
  const [navStack, setNavStack] = useState<AppRoute[]>([{ name: 'HOME' }]);
  const [serverAiConfigured, setServerAiConfigured] = useState<boolean>(false);
  const [authUser, setAuthUser] = useState<AuthUserSummary | null>(null);
  const [authLoading, setAuthLoading] = useState<boolean>(true);
  const [authActionBusy, setAuthActionBusy] = useState<boolean>(false);
  const [authError, setAuthError] = useState<string | null>(null);
  const [cachedAiCount, setCachedAiCount] = useState<number>(0);
  const [isRefreshingApp, setIsRefreshingApp] = useState<boolean>(false);

  // Scoped & task AI states
  const [aiPingState, setAiPingState] = useState<AiTaskState<string>>({ status: 'idle' });
  const [dailyAiInsightState, setDailyAiInsightState] = useState<AiTaskState<string>>({ status: 'idle' });
  const [chapterAiDraftState, setChapterAiDraftState] = useState<ScopedAiState<string>>({
    targetId: -1,
    state: { status: 'idle' },
  });
  const [syllabusAiDraftState, setSyllabusAiDraftState] = useState<ScopedAiState<SyllabusDraftItem[]>>({
    targetId: -1,
    state: { status: 'idle' },
  });
  const [chapterSuggestionState, setChapterSuggestionState] = useState<ScopedAiState<ChapterDraftItem[]>>({
    targetId: -1,
    state: { status: 'idle' },
  });
  const [flashcardDraftState, setFlashcardDraftState] = useState<ScopedAiState<FlashcardDraftItem[]>>({
    targetId: -1,
    state: { status: 'idle' },
  });
  const [practiceDraftState, setPracticeDraftState] = useState<ScopedAiState<PracticeQuestionDraftItem[]>>({
    targetId: -1,
    state: { status: 'idle' },
  });
  const [backupFeedbackState, setBackupFeedbackState] = useState<AiTaskState<string>>({ status: 'idle' });

  // Refs to prevent stale AI response overwrites if target changes
  const activeTargetRefs = useRef({
    chapterDraft: -1,
    syllabusDraft: -1,
    chapterSuggestion: -1,
    flashcardDraft: -1,
    practiceDraft: -1,
  });

  // Persist DB & Prefs to localStorage
  useEffect(() => {
    try {
      localStorage.setItem(DB_STORAGE_KEY, JSON.stringify(db));
    } catch {
      // Ignore quota issues
    }
  }, [db]);

  useEffect(() => {
    try {
      localStorage.setItem(PREFS_STORAGE_KEY, JSON.stringify(prefs));
    } catch {
      // Ignore quota issues
    }
  }, [prefs]);

  const refreshServerAiStatus = useCallback(async () => {
    const { aiConfigured } = await aiClient.fetchServerAiStatus();
    setServerAiConfigured(aiConfigured);
  }, []);

  const refreshApp = useCallback(
    async (fullReload = true) => {
      setIsRefreshingApp(true);
      try {
        try {
          localStorage.setItem(DB_STORAGE_KEY, JSON.stringify(db));
          localStorage.setItem(PREFS_STORAGE_KEY, JSON.stringify(prefs));
        } catch {
          // Ignore storage quota issues
        }
        setAuthError(null);
        setAiPingState({ status: 'idle' });
        setDailyAiInsightState({ status: 'idle' });
        setBackupFeedbackState({ status: 'idle' });
        await refreshServerAiStatus();
        if (fullReload && typeof window !== 'undefined') {
          window.setTimeout(() => {
            window.location.reload();
          }, 180);
          return;
        }
      } finally {
        if (!fullReload) {
          setIsRefreshingApp(false);
        }
      }
    },
    [db, prefs, refreshServerAiStatus],
  );

  useEffect(() => {
    void refreshServerAiStatus();
  }, [refreshServerAiStatus]);

  useEffect(() => {
    const unsubscribe = subscribeAuthState((user) => {
      setAuthUser(user);
      setAuthLoading(false);
      setCachedAiCount(countCachedAiValuesForUser(user?.uid));
    });
    return unsubscribe;
  }, []);

  // Navigation
  const currentRoute = navStack[navStack.length - 1] ?? { name: 'HOME' };
  const canGoBack = navStack.length > 1;

  const navigateTopLevel = useCallback(
    (tab: 'HOME' | 'SUBJECTS' | 'STUDY_MATERIALS' | 'SETTINGS') => {
      setNavStack([{ name: tab }]);
    },
    [],
  );

  const pushRoute = useCallback((route: AppRoute) => {
    setNavStack((prev) => {
      const top = prev[prev.length - 1];
      if (top && JSON.stringify(top) === JSON.stringify(route)) return prev;
      return [...prev, route];
    });
  }, []);

  const goBack = useCallback(() => {
    setNavStack((prev) => (prev.length > 1 ? prev.slice(0, -1) : prev));
  }, []);

  // Preferences
  const cycleThemeMode = useCallback(() => {
    setPrefs((prev) => {
      const next: ThemeMode =
        prev.themeMode === 'SYSTEM' ? 'LIGHT' : prev.themeMode === 'LIGHT' ? 'DARK' : 'SYSTEM';
      return { ...prev, themeMode: next };
    });
  }, []);

  const setThemeMode = useCallback((themeMode: ThemeMode) => {
    setPrefs((prev) => ({ ...prev, themeMode }));
  }, []);

  const setThemeColorPreset = useCallback((themeColorPreset: ThemeColorPreset) => {
    setPrefs((prev) => ({ ...prev, themeColorPreset }));
  }, []);

  const setDailyIntensity = useCallback((dailyIntensity: DailyIntensity) => {
    setPrefs((prev) => ({ ...prev, dailyIntensity }));
  }, []);

  const setTargetDays = useCallback((targetDays: number | null) => {
    setPrefs((prev) => ({ ...prev, targetDays }));
  }, []);

  const setPreferOfflineMode = useCallback((preferOfflineMode: boolean) => {
    setPrefs((prev) => ({ ...prev, preferOfflineMode }));
  }, []);

  const signInWithGoogle = useCallback(async (): Promise<boolean> => {
    setAuthActionBusy(true);
    setAuthError(null);
    try {
      const user = await signInWithGooglePopup();
      setAuthUser(user);
      setCachedAiCount(countCachedAiValuesForUser(user.uid));
      setAiPingState({ status: 'idle' });
      void refreshServerAiStatus();
      return true;
    } catch (err) {
      setAuthError(
        err instanceof Error ? err.message : 'Google সাইন-ইন সম্পন্ন করা যায়নি।',
      );
      return false;
    } finally {
      setAuthActionBusy(false);
    }
  }, [refreshServerAiStatus]);

  const setOnlineMode = useCallback(
    async (enabled: boolean): Promise<void> => {
      setAiPingState({ status: 'idle' });
      if (!enabled) {
        setPrefs((prev) => ({ ...prev, preferOfflineMode: true }));
        return;
      }

      setAuthError(null);
      setPrefs((prev) => ({ ...prev, preferOfflineMode: false }));
      void refreshServerAiStatus();
      if (!authUser) {
        await signInWithGoogle();
      }
    },
    [authUser, refreshServerAiStatus, signInWithGoogle],
  );

  const setOfflineMode = useCallback(
    async (enabled: boolean): Promise<void> => {
      await setOnlineMode(!enabled);
    },
    [setOnlineMode],
  );

  const signOutAccount = useCallback(async () => {
    setAuthActionBusy(true);
    setAuthError(null);
    try {
      await signOutFromGoogle();
      setAuthUser(null);
      setCachedAiCount(0);
      setAiPingState({ status: 'idle' });
      setDailyAiInsightState({ status: 'idle' });
      setChapterAiDraftState({ targetId: -1, state: { status: 'idle' } });
      setSyllabusAiDraftState({ targetId: -1, state: { status: 'idle' } });
      setChapterSuggestionState({ targetId: -1, state: { status: 'idle' } });
      setFlashcardDraftState({ targetId: -1, state: { status: 'idle' } });
      setPracticeDraftState({ targetId: -1, state: { status: 'idle' } });
    } finally {
      setAuthActionBusy(false);
    }
  }, []);

  const clearAuthError = useCallback(() => {
    setAuthError(null);
  }, []);

  const clearMyAiCache = useCallback(() => {
    clearCachedAiValuesForUser(authUser?.uid);
    setCachedAiCount(0);
  }, [authUser?.uid]);

  const aiModeStatus = useMemo<AiModeStatus>(() => {
    const isSignedIn = Boolean(authUser);
    const isAiActive = !prefs.preferOfflineMode && serverAiConfigured && isSignedIn;
    const activeProviderLabel = prefs.preferOfflineMode
      ? 'অফলাইন'
      : !isSignedIn
        ? 'লগইন প্রয়োজন'
        : serverAiConfigured
          ? 'Gemini AI'
          : 'AI নিষ্ক্রিয়';
    return {
      serverAiConfigured,
      preferOfflineMode: prefs.preferOfflineMode,
      isSignedIn,
      authLoading,
      isAiActive,
      activeProviderLabel,
    };
  }, [authUser, authLoading, prefs.preferOfflineMode, serverAiConfigured]);

  // Sorted canonical collections matching StudyDao queries
  const subjects = useMemo(
    () =>
      [...db.subjects].sort((a, b) => a.displayOrder - b.displayOrder || a.id - b.id),
    [db.subjects],
  );

  const chapters = useMemo(
    () =>
      [...db.chapters].sort(
        (a, b) => a.subjectId - b.subjectId || a.orderIndex - b.orderIndex || a.chapterNumber - b.chapterNumber,
      ),
    [db.chapters],
  );

  const topics = useMemo(
    () =>
      [...db.topics].sort(
        (a, b) => a.chapterId - b.chapterId || a.orderIndex - b.orderIndex || a.id - b.id,
      ),
    [db.topics],
  );

  const flashcards = useMemo(
    () =>
      [...db.flashcards].sort((a, b) => a.chapterId - b.chapterId || b.id - a.id),
    [db.flashcards],
  );

  const practiceQuestions = useMemo(
    () =>
      [...db.practiceQuestions].sort((a, b) => a.chapterId - b.chapterId || b.id - a.id),
    [db.practiceQuestions],
  );

  // Derived analytics
  const subjectsWithStats = useMemo<SubjectWithStats[]>(() => {
    const chaptersBySubject = new Map<number, ChapterEntity[]>();
    for (const ch of chapters) {
      const arr = chaptersBySubject.get(ch.subjectId) ?? [];
      arr.push(ch);
      chaptersBySubject.set(ch.subjectId, arr);
    }

    const topicsByChapter = new Map<number, SyllabusTopicEntity[]>();
    for (const top of topics) {
      const arr = topicsByChapter.get(top.chapterId) ?? [];
      arr.push(top);
      topicsByChapter.set(top.chapterId, arr);
    }

    return subjects.map((subject) => {
      const subChapters = chaptersBySubject.get(subject.id) ?? [];
      const subTopics = subChapters.flatMap((c) => topicsByChapter.get(c.id) ?? []);
      const totalChapters = subChapters.length;
      const completedChapters = subChapters.filter((c) => c.isCompleted).length;
      const totalTopics = subTopics.length;
      const completedTopics = subTopics.filter((t) => t.isCompleted).length;
      const progressFraction =
        totalTopics > 0
          ? completedTopics / totalTopics
          : totalChapters > 0
            ? completedChapters / totalChapters
            : 0;
      const progressPercent = Math.max(0, Math.min(100, Math.floor(progressFraction * 100)));
      return {
        subject,
        totalChapters,
        completedChapters,
        totalTopics,
        completedTopics,
        bookmarkedChapters: subChapters.filter((c) => c.isBookmarked).length,
        notesCount: subChapters.filter((c) => c.noteText.trim().length > 0).length,
        verifiedChapters: subChapters.filter((c) => c.verificationStatus === 'USER_VERIFIED').length,
        progressFraction,
        progressPercent,
      };
    });
  }, [subjects, chapters, topics]);

  const summaryStats = useMemo<StudySummaryStats>(() => {
    const totalChapters = chapters.length;
    const completedChapters = chapters.filter((c) => c.isCompleted).length;
    const totalTopics = topics.length;
    const completedTopics = topics.filter((t) => t.isCompleted).length;

    let overallProgressFraction = 0;
    if (totalChapters > 0 && totalTopics > 0) {
      overallProgressFraction = Math.max(
        0,
        Math.min(1, (completedChapters / totalChapters + completedTopics / totalTopics) / 2),
      );
    } else if (totalChapters > 0) {
      overallProgressFraction = completedChapters / totalChapters;
    }

    return {
      totalSubjects: subjects.length,
      totalChapters,
      completedChapters,
      totalTopics,
      completedTopics,
      verifiedItemsCount:
        chapters.filter((c) => c.verificationStatus === 'USER_VERIFIED').length +
        topics.filter((t) => t.verificationStatus === 'USER_VERIFIED').length,
      unverifiedItemsCount:
        chapters.filter((c) => c.verificationStatus !== 'USER_VERIFIED').length +
        topics.filter((t) => t.verificationStatus !== 'USER_VERIFIED').length,
      savedNotesCount: chapters.filter((c) => c.noteText.trim().length > 0).length,
      bookmarkedCount:
        chapters.filter((c) => c.isBookmarked).length + topics.filter((t) => t.isBookmarked).length,
      overallProgressFraction,
      overallPercent: Math.max(0, Math.min(100, Math.floor(overallProgressFraction * 100))),
    };
  }, [subjects, chapters, topics]);

  const dailyStudyGuidance = useMemo(
    () =>
      computeDailyGuidance(
        subjects,
        chapters,
        topics,
        prefs.dailyIntensity,
        prefs.targetDays,
      ),
    [subjects, chapters, topics, prefs.dailyIntensity, prefs.targetDays],
  );

  const focusProblems = useMemo(
    () => computeFocusProblems(subjects, chapters, topics),
    [subjects, chapters, topics],
  );

  const studyStreakSummary = useMemo(
    () => computeStudyStreak(db.activityDays),
    [db.activityDays],
  );

  // Lookups
  const getSubjectById = useCallback(
    (subjectId: number) => subjects.find((s) => s.id === subjectId),
    [subjects],
  );

  const getChaptersForSubject = useCallback(
    (subjectId: number) => chapters.filter((c) => c.subjectId === subjectId),
    [chapters],
  );

  const getChapterDetails = useCallback(
    (chapterId: number): ChapterWithDetails | undefined => {
      const chapter = chapters.find((c) => c.id === chapterId);
      if (!chapter) return undefined;
      const subject = subjects.find((s) => s.id === chapter.subjectId);
      if (!subject) return undefined;
      const chTopics = topics.filter((t) => t.chapterId === chapterId);
      return {
        chapter,
        subject,
        topics: chTopics,
        completedTopicCount: chTopics.filter((t) => t.isCompleted).length,
        totalTopicCount: chTopics.length,
      };
    },
    [chapters, subjects, topics],
  );

  const getFlashcardsForChapter = useCallback(
    (chapterId: number) =>
      flashcards.filter((f) => f.chapterId === chapterId).sort((a, b) => b.id - a.id),
    [flashcards],
  );

  const getPracticeQuestionsForChapter = useCallback(
    (chapterId: number) =>
      practiceQuestions.filter((q) => q.chapterId === chapterId).sort((a, b) => b.id - a.id),
    [practiceQuestions],
  );

  // Mutations with exact StudyDao cascade rules
  const addSubject = useCallback(
    (nameBn: string, paperLabel: string, category: string, codeLabel: string) => {
      const cleanName = nameBn.trim();
      if (!cleanName) return;
      setDb((prev) => {
        const id = prev.nextIds.subject;
        const newSubject: SubjectEntity = {
          id,
          nameBn: cleanName,
          paperLabel: paperLabel.trim() || 'আবশ্যিক',
          category: category.trim() || 'ব্যবসায় শিক্ষা',
          codeLabel: codeLabel.trim() || 'কাস্টম',
          displayOrder: 99,
          isStarterTemplate: false,
        };
        return {
          ...prev,
          subjects: [...prev.subjects, newSubject],
          nextIds: { ...prev.nextIds, subject: id + 1 },
        };
      });
    },
    [],
  );

  const deleteSubject = useCallback((subjectId: number) => {
    setDb((prev) => {
      const removedChapterIds = new Set(
        prev.chapters.filter((c) => c.subjectId === subjectId).map((c) => c.id),
      );
      return {
        ...prev,
        subjects: prev.subjects.filter((s) => s.id !== subjectId),
        chapters: prev.chapters.filter((c) => c.subjectId !== subjectId),
        topics: prev.topics.filter((t) => !removedChapterIds.has(t.chapterId)),
        flashcards: prev.flashcards.filter((f) => !removedChapterIds.has(f.chapterId)),
        practiceQuestions: prev.practiceQuestions.filter(
          (q) => !removedChapterIds.has(q.chapterId),
        ),
      };
    });
    if (activeTargetRefs.current.syllabusDraft === subjectId) {
      activeTargetRefs.current.syllabusDraft = -1;
      setSyllabusAiDraftState({ targetId: -1, state: { status: 'idle' } });
    }
    if (activeTargetRefs.current.chapterSuggestion === subjectId) {
      activeTargetRefs.current.chapterSuggestion = -1;
      setChapterSuggestionState({ targetId: -1, state: { status: 'idle' } });
    }
  }, []);

  const addChapter = useCallback(
    (
      subjectId: number,
      chapterNumber: number,
      titleBn: string,
      summaryBn: string,
      verificationStatus: VerificationStatus = 'USER_VERIFIED',
    ) => {
      const cleanTitle = titleBn.trim();
      if (!cleanTitle) return;
      setDb((prev) => {
        const id = prev.nextIds.chapter;
        const maxOrder = prev.chapters
          .filter((c) => c.subjectId === subjectId)
          .reduce((m, c) => Math.max(m, c.orderIndex), 0);
        const newChapter: ChapterEntity = {
          id,
          subjectId,
          chapterNumber: Math.max(1, chapterNumber),
          titleBn: cleanTitle,
          summaryBn: summaryBn.trim(),
          isCompleted: false,
          isBookmarked: false,
          noteText: '',
          noteUpdatedAt: 0,
          verificationStatus,
          orderIndex: maxOrder + 1,
          priorityLevel: 'NORMAL',
        };
        return {
          ...prev,
          chapters: [...prev.chapters, newChapter],
          nextIds: { ...prev.nextIds, chapter: id + 1 },
        };
      });
    },
    [],
  );

  const toggleChapterCompleted = useCallback((chapterId: number, isCompleted: boolean) => {
    setDb((prev) => ({
      ...prev,
      chapters: prev.chapters.map((c) => (c.id === chapterId ? { ...c, isCompleted } : c)),
      topics: prev.topics.map((t) => (t.chapterId === chapterId ? { ...t, isCompleted } : t)),
      activityDays: isCompleted ? recordTodayInActivityList(prev.activityDays) : prev.activityDays,
    }));
  }, []);

  const toggleChapterBookmarked = useCallback((chapterId: number, isBookmarked: boolean) => {
    setDb((prev) => ({
      ...prev,
      chapters: prev.chapters.map((c) => (c.id === chapterId ? { ...c, isBookmarked } : c)),
    }));
  }, []);

  const setChapterPriority = useCallback((chapterId: number, priorityLevel: ChapterPriority) => {
    setDb((prev) => ({
      ...prev,
      chapters: prev.chapters.map((c) => (c.id === chapterId ? { ...c, priorityLevel } : c)),
    }));
  }, []);

  const saveChapterNote = useCallback((chapterId: number, noteText: string) => {
    const now = Date.now();
    setDb((prev) => ({
      ...prev,
      chapters: prev.chapters.map((c) =>
        c.id === chapterId ? { ...c, noteText: noteText.trim(), noteUpdatedAt: now } : c,
      ),
    }));
  }, []);

  const markChapterVerified = useCallback((chapterId: number, verified: boolean) => {
    const status: VerificationStatus = verified ? 'USER_VERIFIED' : 'STARTER_UNVERIFIED';
    setDb((prev) => ({
      ...prev,
      chapters: prev.chapters.map((c) =>
        c.id === chapterId ? { ...c, verificationStatus: status } : c,
      ),
    }));
  }, []);

  const deleteChapter = useCallback((chapterId: number) => {
    setDb((prev) => ({
      ...prev,
      chapters: prev.chapters.filter((c) => c.id !== chapterId),
      topics: prev.topics.filter((t) => t.chapterId !== chapterId),
      flashcards: prev.flashcards.filter((f) => f.chapterId !== chapterId),
      practiceQuestions: prev.practiceQuestions.filter((q) => q.chapterId !== chapterId),
    }));
    if (activeTargetRefs.current.chapterDraft === chapterId) {
      activeTargetRefs.current.chapterDraft = -1;
      setChapterAiDraftState({ targetId: -1, state: { status: 'idle' } });
    }
    if (activeTargetRefs.current.flashcardDraft === chapterId) {
      activeTargetRefs.current.flashcardDraft = -1;
      setFlashcardDraftState({ targetId: -1, state: { status: 'idle' } });
    }
    if (activeTargetRefs.current.practiceDraft === chapterId) {
      activeTargetRefs.current.practiceDraft = -1;
      setPracticeDraftState({ targetId: -1, state: { status: 'idle' } });
    }
  }, []);

  const addVerifiedTopic = useCallback((chapterId: number, titleBn: string, subtopicsText: string) => {
    const cleanTitle = titleBn.trim();
    if (!cleanTitle) return;
    setDb((prev) => {
      const id = prev.nextIds.topic;
      const maxOrder = prev.topics
        .filter((t) => t.chapterId === chapterId)
        .reduce((m, t) => Math.max(m, t.orderIndex), 0);
      const newTopic: SyllabusTopicEntity = {
        id,
        chapterId,
        titleBn: cleanTitle,
        subtopicsText: subtopicsText.trim(),
        isCompleted: false,
        isBookmarked: false,
        verificationStatus: 'USER_VERIFIED',
        orderIndex: maxOrder + 1,
      };
      return {
        ...prev,
        topics: [...prev.topics, newTopic],
        // Incomplete new topic un-completes the parent chapter
        chapters: prev.chapters.map((c) =>
          c.id === chapterId ? { ...c, isCompleted: false } : c,
        ),
        nextIds: { ...prev.nextIds, topic: id + 1 },
      };
    });
  }, []);

  const toggleTopicCompleted = useCallback((topicId: number, isCompleted: boolean) => {
    setDb((prev) => {
      const targetTopic = prev.topics.find((t) => t.id === topicId);
      if (!targetTopic) return prev;
      const nextTopics = prev.topics.map((t) => (t.id === topicId ? { ...t, isCompleted } : t));
      const chTopics = nextTopics.filter((t) => t.chapterId === targetTopic.chapterId);
      const allCompleted = chTopics.length > 0 && chTopics.every((t) => t.isCompleted);

      return {
        ...prev,
        topics: nextTopics,
        chapters: prev.chapters.map((c) =>
          c.id === targetTopic.chapterId ? { ...c, isCompleted: allCompleted } : c,
        ),
        activityDays: isCompleted ? recordTodayInActivityList(prev.activityDays) : prev.activityDays,
      };
    });
  }, []);

  const toggleTopicBookmarked = useCallback((topicId: number, isBookmarked: boolean) => {
    setDb((prev) => ({
      ...prev,
      topics: prev.topics.map((t) => (t.id === topicId ? { ...t, isBookmarked } : t)),
    }));
  }, []);

  const markTopicVerified = useCallback((topicId: number, verified: boolean) => {
    const status: VerificationStatus = verified ? 'USER_VERIFIED' : 'STARTER_UNVERIFIED';
    setDb((prev) => ({
      ...prev,
      topics: prev.topics.map((t) =>
        t.id === topicId ? { ...t, verificationStatus: status } : t,
      ),
    }));
  }, []);

  const deleteTopic = useCallback((topicId: number) => {
    setDb((prev) => {
      const targetTopic = prev.topics.find((t) => t.id === topicId);
      if (!targetTopic) return prev;
      const nextTopics = prev.topics.filter((t) => t.id !== topicId);
      const remainingInChapter = nextTopics.filter((t) => t.chapterId === targetTopic.chapterId);
      const nextChapters =
        remainingInChapter.length > 0
          ? prev.chapters.map((c) =>
              c.id === targetTopic.chapterId
                ? { ...c, isCompleted: remainingInChapter.every((t) => t.isCompleted) }
                : c,
            )
          : prev.chapters;
      return {
        ...prev,
        topics: nextTopics,
        chapters: nextChapters,
      };
    });
  }, []);

  const addFlashcard = useCallback((chapterId: number, frontText: string, backText: string) => {
    const cleanFront = frontText.trim();
    const cleanBack = backText.trim();
    if (!cleanFront || !cleanBack) return;
    const now = Date.now();
    setDb((prev) => {
      const id = prev.nextIds.flashcard;
      const newCard: FlashcardEntity = {
        id,
        chapterId,
        frontText: cleanFront,
        backText: cleanBack,
        masteryLevel: 0,
        verificationStatus: 'USER_VERIFIED',
        updatedAt: now,
      };
      return {
        ...prev,
        flashcards: [...prev.flashcards, newCard],
        nextIds: { ...prev.nextIds, flashcard: id + 1 },
      };
    });
  }, []);

  const updateFlashcardMastery = useCallback((flashcardId: number, masteryLevel: number) => {
    const now = Date.now();
    setDb((prev) => ({
      ...prev,
      flashcards: prev.flashcards.map((f) =>
        f.id === flashcardId ? { ...f, masteryLevel, updatedAt: now } : f,
      ),
      activityDays: recordTodayInActivityList(prev.activityDays, now),
    }));
  }, []);

  const deleteFlashcard = useCallback((flashcardId: number) => {
    setDb((prev) => ({
      ...prev,
      flashcards: prev.flashcards.filter((f) => f.id !== flashcardId),
    }));
  }, []);

  const addPracticeQuestion = useCallback(
    (params: {
      chapterId: number;
      questionType: QuestionType;
      promptText: string;
      optionA: string;
      optionB: string;
      optionC: string;
      optionD: string;
      correctAnswer: string;
      explanationText: string;
    }) => {
      const cleanPrompt = params.promptText.trim();
      if (!cleanPrompt) return;
      const now = Date.now();
      setDb((prev) => {
        const id = prev.nextIds.question;
        const newQ: PracticeQuestionEntity = {
          id,
          chapterId: params.chapterId,
          questionType: params.questionType,
          promptText: cleanPrompt,
          optionA: params.optionA.trim(),
          optionB: params.optionB.trim(),
          optionC: params.optionC.trim(),
          optionD: params.optionD.trim(),
          correctAnswer: params.correctAnswer.trim(),
          explanationText: params.explanationText.trim(),
          verificationStatus: 'USER_VERIFIED',
          createdAt: now,
          isBookmarked: false,
          needsRevision: false,
        };
        return {
          ...prev,
          practiceQuestions: [...prev.practiceQuestions, newQ],
          nextIds: { ...prev.nextIds, question: id + 1 },
        };
      });
    },
    [],
  );

  const togglePracticeQuestionBookmark = useCallback(
    (questionId: number, isBookmarked: boolean) => {
      setDb((prev) => ({
        ...prev,
        practiceQuestions: prev.practiceQuestions.map((q) =>
          q.id === questionId ? { ...q, isBookmarked } : q,
        ),
      }));
    },
    [],
  );

  const markPracticeQuestionNeedsRevision = useCallback(
    (questionId: number, needsRevision: boolean, recordActivity = true) => {
      setDb((prev) => ({
        ...prev,
        practiceQuestions: prev.practiceQuestions.map((q) =>
          q.id === questionId ? { ...q, needsRevision } : q,
        ),
        activityDays: recordActivity
          ? recordTodayInActivityList(prev.activityDays)
          : prev.activityDays,
      }));
    },
    [],
  );

  const deletePracticeQuestion = useCallback((questionId: number) => {
    setDb((prev) => ({
      ...prev,
      practiceQuestions: prev.practiceQuestions.filter((q) => q.id !== questionId),
    }));
  }, []);

  const recordStudyActivityToday = useCallback(() => {
    setDb((prev) => ({
      ...prev,
      activityDays: recordTodayInActivityList(prev.activityDays),
    }));
  }, []);

  // Backup & Export
  const exportBackupJson = useCallback(
    () =>
      serializeToJson({
        subjects: db.subjects,
        chapters: db.chapters,
        topics: db.topics,
        flashcards: db.flashcards,
        practiceQuestions: db.practiceQuestions,
        activityDays: db.activityDays,
      }),
    [db],
  );

  const exportNotesText = useCallback(
    () =>
      buildFormattedNotesText({
        subjects: db.subjects,
        chapters: db.chapters,
        flashcards: db.flashcards,
      }),
    [db.subjects, db.chapters, db.flashcards],
  );

  const importBackupJson = useCallback((rawJson: string) => {
    try {
      setBackupFeedbackState({ status: 'loading' });
      const payload = parseBackupJson(rawJson);

      const newSubjects: SubjectEntity[] = [];
      const newChapters: ChapterEntity[] = [];
      const newTopics: SyllabusTopicEntity[] = [];
      const newFlashcards: FlashcardEntity[] = [];
      const newPracticeQuestions: PracticeQuestionEntity[] = [];

      let nextSubId = 1;
      let nextChId = 1;
      let nextTopId = 1;
      let nextFcId = 1;
      let nextPqId = 1;

      payload.subjects.forEach((subNode) => {
        const sId = nextSubId++;
        newSubjects.push({ id: sId, ...subNode.subject });

        subNode.chapters.forEach((chNode) => {
          const cId = nextChId++;
          newChapters.push({ id: cId, subjectId: sId, ...chNode.chapter });

          chNode.topics.forEach((t) => {
            newTopics.push({ id: nextTopId++, chapterId: cId, ...t });
          });
          chNode.flashcards.forEach((fc) => {
            newFlashcards.push({ id: nextFcId++, chapterId: cId, ...fc });
          });
          chNode.practiceQuestions.forEach((pq) => {
            newPracticeQuestions.push({ id: nextPqId++, chapterId: cId, ...pq });
          });
        });
      });

      setDb({
        subjects: newSubjects,
        chapters: newChapters,
        topics: newTopics,
        flashcards: newFlashcards,
        practiceQuestions: newPracticeQuestions,
        activityDays: payload.activityDays,
        nextIds: {
          subject: nextSubId,
          chapter: nextChId,
          topic: nextTopId,
          flashcard: nextFcId,
          question: nextPqId,
        },
      });
      setBackupFeedbackState({
        status: 'success',
        data: `সফলভাবে ${toBanglaDigits(payload.subjects.length)}টি বিষয়ের অফলাইন ব্যাকআপ পুনরুদ্ধার হয়েছে।`,
      });
    } catch (err) {
      setBackupFeedbackState({
        status: 'error',
        message: err instanceof Error ? err.message : 'ব্যাকআপ পুনরুদ্ধার ব্যর্থ হয়েছে।',
      });
    }
  }, []);

  const notifyBackupSuccess = useCallback((message: string) => {
    setBackupFeedbackState({ status: 'success', data: message });
  }, []);

  const notifyBackupError = useCallback((message: string) => {
    setBackupFeedbackState({ status: 'error', message });
  }, []);

  const clearBackupFeedback = useCallback(() => {
    setBackupFeedbackState({ status: 'idle' });
  }, []);

  const resetStarterCurriculum = useCallback(() => {
    setDb(buildSeededDatabase());
    setBackupFeedbackState({
      status: 'success',
      data: 'প্রাথমিক নমুনা কারিকুলাম রিসেট করা হয়েছে।',
    });
  }, []);

  // AI Actions (Server-side Gemini)
  const testServerAiConnection = useCallback(() => {
    setAiPingState({ status: 'loading' });
    aiClient
      .pingServerAi()
      .then((msg) => {
        setServerAiConfigured(true);
        setAiPingState({ status: 'success', data: msg });
      })
      .catch((err) => {
        void refreshServerAiStatus();
        setAiPingState({
          status: 'error',
          message: err instanceof Error ? err.message : 'সংযোগ পরীক্ষা ব্যর্থ হয়েছে।',
        });
      });
  }, [refreshServerAiStatus]);

  const resetAiPingState = useCallback(() => {
    setAiPingState({ status: 'idle' });
  }, []);

  const aiInactiveErrorMessage = useCallback(
    (defaultOfflineNote: string): string => {
      if (prefs.preferOfflineMode) {
        return defaultOfflineNote;
      }
      if (!authUser) {
        return 'AI ব্যবহার করতে অনুগ্রহ করে আপনার Google অ্যাকাউন্ট দিয়ে সাইন-ইন করুন।';
      }
      return 'সার্ভারে Gemini AI কনফিগার করা নেই।';
    },
    [authUser, prefs.preferOfflineMode],
  );

  const requestDailyAiInsight = useCallback(
    (forceRefresh = false) => {
      if (!aiModeStatus.isAiActive || !authUser) {
        setDailyAiInsightState({
          status: 'error',
          message: aiInactiveErrorMessage('অফলাইন মোড চালু আছে। স্থানীয় অফলাইন গাইড অনুসরণ করুন।'),
        });
        return;
      }

      const lines = [
        dailyStudyGuidance.headlineBn,
        dailyStudyGuidance.summaryBn,
        ...dailyStudyGuidance.recommendations.map(
          (rec) => `- ${rec.subjectNameBn} (${rec.paperLabel}): অধ্যায় ${rec.chapterNumber} ${rec.chapterTitleBn}`,
        ),
      ];
      const summaryInput = lines.join('\n');
      const cacheContext = `${todayDateKey()}|${summaryInput}`;

      if (!forceRefresh) {
        const cached = getCachedAiValue<string>(authUser.uid, 'daily-insight', cacheContext);
        if (cached) {
          setDailyAiInsightState({ status: 'success', data: cached });
          return;
        }
      }

      setDailyAiInsightState({ status: 'loading' });
      aiClient
        .generateDailyAiInsight(summaryInput)
        .then((text) => {
          setCachedAiValue(authUser.uid, 'daily-insight', cacheContext, text);
          setCachedAiCount(countCachedAiValuesForUser(authUser.uid));
          setDailyAiInsightState({ status: 'success', data: text });
        })
        .catch((err) =>
          setDailyAiInsightState({
            status: 'error',
            message: err instanceof Error ? err.message : 'AI পরামর্শ আনা যায়নি।',
          }),
        );
    },
    [aiInactiveErrorMessage, aiModeStatus.isAiActive, authUser, dailyStudyGuidance],
  );

  const dismissDailyAiInsight = useCallback(() => {
    setDailyAiInsightState({ status: 'idle' });
  }, []);

  const requestChapterAiNoteDraft = useCallback(
    (details: ChapterWithDetails, forceRefresh = false) => {
      const targetId = details.chapter.id;
      activeTargetRefs.current.chapterDraft = targetId;

      if (!aiModeStatus.isAiActive || !authUser) {
        setChapterAiDraftState({
          targetId,
          state: {
            status: 'error',
            message: aiInactiveErrorMessage(
              'অফলাইন মোড চালু আছে। AI ব্যবহার করতে সেটিংস থেকে অফলাইন মোড বন্ধ করুন।',
            ),
          },
        });
        return;
      }

      const topicNames = details.topics.map((t) => t.titleBn);
      const cacheContext = `${details.subject.nameBn}|${details.chapter.id}|${details.chapter.titleBn}|${topicNames.join(',')}`;

      if (!forceRefresh) {
        const cached = getCachedAiValue<string>(authUser.uid, 'chapter-draft', cacheContext);
        if (cached) {
          setChapterAiDraftState({ targetId, state: { status: 'success', data: cached } });
          return;
        }
      }

      setChapterAiDraftState({ targetId, state: { status: 'loading' } });
      aiClient
        .generateChapterStudyDraft({
          subjectName: details.subject.nameBn,
          paperLabel: details.subject.paperLabel,
          chapterTitle: details.chapter.titleBn,
          existingTopics: topicNames,
        })
        .then((text) => {
          setCachedAiValue(authUser.uid, 'chapter-draft', cacheContext, text);
          setCachedAiCount(countCachedAiValuesForUser(authUser.uid));
          if (activeTargetRefs.current.chapterDraft === targetId) {
            setChapterAiDraftState({ targetId, state: { status: 'success', data: text } });
          }
        })
        .catch((err) => {
          if (activeTargetRefs.current.chapterDraft === targetId) {
            setChapterAiDraftState({
              targetId,
              state: {
                status: 'error',
                message: err instanceof Error ? err.message : 'AI নোট তৈরি করা যায়নি।',
              },
            });
          }
        });
    },
    [aiInactiveErrorMessage, aiModeStatus.isAiActive, authUser],
  );

  const clearChapterAiDraft = useCallback(() => {
    activeTargetRefs.current.chapterDraft = -1;
    setChapterAiDraftState({ targetId: -1, state: { status: 'idle' } });
  }, []);

  const requestSyllabusAiDraft = useCallback(
    (subject: SubjectEntity, chapterHint: string, forceRefresh = false) => {
      const targetId = subject.id;
      activeTargetRefs.current.syllabusDraft = targetId;

      if (!aiModeStatus.isAiActive || !authUser) {
        setSyllabusAiDraftState({
          targetId,
          state: {
            status: 'error',
            message: aiInactiveErrorMessage(
              'অফলাইন মোড চালু আছে। AI খসড়া তৈরি করতে সেটিংস থেকে অফলাইন মোড বন্ধ করুন।',
            ),
          },
        });
        return;
      }

      const cacheContext = `${subject.id}|${subject.nameBn}|${chapterHint}`;
      if (!forceRefresh) {
        const cached = getCachedAiArray<SyllabusDraftItem>(
          authUser.uid,
          'syllabus-draft',
          cacheContext,
          (item): item is SyllabusDraftItem =>
            Boolean(item) &&
            typeof item === 'object' &&
            typeof (item as SyllabusDraftItem).id === 'string' &&
            typeof (item as SyllabusDraftItem).titleBn === 'string',
        );
        if (cached && cached.length > 0) {
          setSyllabusAiDraftState({ targetId, state: { status: 'success', data: cached } });
          return;
        }
      }

      setSyllabusAiDraftState({ targetId, state: { status: 'loading' } });
      aiClient
        .generateSyllabusDraft({
          subjectName: subject.nameBn,
          paperLabel: subject.paperLabel,
          chapterHint,
        })
        .then((items) => {
          const safeItems = Array.isArray(items) ? items : [];
          if (safeItems.length === 0) {
            throw new Error('কোনো সিলেবাস টপিক খসড়া পাওয়া যায়নি।');
          }
          setCachedAiValue(authUser.uid, 'syllabus-draft', cacheContext, safeItems);
          setCachedAiCount(countCachedAiValuesForUser(authUser.uid));
          if (activeTargetRefs.current.syllabusDraft === targetId) {
            setSyllabusAiDraftState({ targetId, state: { status: 'success', data: safeItems } });
          }
        })
        .catch((err) => {
          if (activeTargetRefs.current.syllabusDraft === targetId) {
            setSyllabusAiDraftState({
              targetId,
              state: {
                status: 'error',
                message: err instanceof Error ? err.message : 'AI সিলেবাস খসড়া তৈরি হয়নি।',
              },
            });
          }
        });
    },
    [aiInactiveErrorMessage, aiModeStatus.isAiActive, authUser],
  );

  const toggleDraftItemSelection = useCallback((subjectId: number, draftId: string) => {
    setSyllabusAiDraftState((prev) => {
      if (
        prev.targetId !== subjectId ||
        prev.state.status !== 'success' ||
        !Array.isArray(prev.state.data)
      ) {
        return prev;
      }
      return {
        targetId: subjectId,
        state: {
          status: 'success',
          data: prev.state.data.map((d) =>
            d.id === draftId ? { ...d, isSelected: !d.isSelected } : d,
          ),
        },
      };
    });
  }, []);

  const approveAndSaveSyllabusDrafts = useCallback(
    (subjectId: number, chapterId: number) => {
      if (
        syllabusAiDraftState.targetId !== subjectId ||
        syllabusAiDraftState.state.status !== 'success' ||
        !Array.isArray(syllabusAiDraftState.state.data)
      ) {
        return;
      }
      const selected = syllabusAiDraftState.state.data.filter(
        (d) => d && d.isSelected && String(d.titleBn ?? '').trim().length > 0,
      );
      if (selected.length === 0) return;

      setDb((prev) => {
        let nextOrder =
          prev.topics
            .filter((t) => t.chapterId === chapterId)
            .reduce((m, t) => Math.max(m, t.orderIndex), 0) + 1;
        let nextTopId = prev.nextIds.topic;
        const createdTopics: SyllabusTopicEntity[] = selected.map((d) => ({
          id: nextTopId++,
          chapterId,
          titleBn: String(d.titleBn ?? '').trim(),
          subtopicsText: String(d.subtopicsText ?? '').trim(),
          isCompleted: false,
          isBookmarked: false,
          verificationStatus: d.isFromAi ? 'AI_APPROVED' : 'USER_VERIFIED',
          orderIndex: nextOrder++,
        }));
        return {
          ...prev,
          topics: [...prev.topics, ...createdTopics],
          chapters: prev.chapters.map((c) =>
            c.id === chapterId ? { ...c, isCompleted: false } : c,
          ),
          nextIds: { ...prev.nextIds, topic: nextTopId },
        };
      });

      activeTargetRefs.current.syllabusDraft = -1;
      setSyllabusAiDraftState({ targetId: -1, state: { status: 'idle' } });
    },
    [syllabusAiDraftState],
  );

  const clearSyllabusAiDraft = useCallback(() => {
    activeTargetRefs.current.syllabusDraft = -1;
    setSyllabusAiDraftState({ targetId: -1, state: { status: 'idle' } });
  }, []);

  const requestChapterSuggestions = useCallback(
    (
      subject: SubjectEntity,
      existingChapters: ChapterEntity[],
      hint: string,
      forceRefresh = false,
    ) => {
      const targetId = subject.id;
      activeTargetRefs.current.chapterSuggestion = targetId;

      if (!aiModeStatus.isAiActive || !authUser) {
        setChapterSuggestionState({
          targetId,
          state: {
            status: 'error',
            message: aiInactiveErrorMessage(
              'অফলাইন মোড চালু আছে। AI সাজেশন পেতে অফলাইন মোড বন্ধ করুন।',
            ),
          },
        });
        return;
      }

      const safeChapters = Array.isArray(existingChapters) ? existingChapters : [];
      const existingTitles = safeChapters.map((c) => `${c.chapterNumber}. ${c.titleBn}`);
      const cacheContext = `${subject.id}|${existingTitles.join(',')}|${hint}`;
      if (!forceRefresh) {
        const cached = getCachedAiArray<ChapterDraftItem>(
          authUser.uid,
          'chapter-suggestions',
          cacheContext,
          (item): item is ChapterDraftItem =>
            Boolean(item) &&
            typeof item === 'object' &&
            typeof (item as ChapterDraftItem).id === 'string' &&
            typeof (item as ChapterDraftItem).titleBn === 'string',
        );
        if (cached && cached.length > 0) {
          setChapterSuggestionState({ targetId, state: { status: 'success', data: cached } });
          return;
        }
      }

      setChapterSuggestionState({ targetId, state: { status: 'loading' } });
      aiClient
        .generateChapterSuggestions({
          subjectName: subject.nameBn,
          paperLabel: subject.paperLabel,
          existingChapterTitles: existingTitles,
          hint,
        })
        .then((items) => {
          const safeItems = Array.isArray(items) ? items : [];
          if (safeItems.length === 0) {
            throw new Error('নতুন কোনো অনুপস্থিত অধ্যায় পাওয়া যায়নি।');
          }
          setCachedAiValue(authUser.uid, 'chapter-suggestions', cacheContext, safeItems);
          setCachedAiCount(countCachedAiValuesForUser(authUser.uid));
          if (activeTargetRefs.current.chapterSuggestion === targetId) {
            setChapterSuggestionState({ targetId, state: { status: 'success', data: safeItems } });
          }
        })
        .catch((err) => {
          if (activeTargetRefs.current.chapterSuggestion === targetId) {
            setChapterSuggestionState({
              targetId,
              state: {
                status: 'error',
                message: err instanceof Error ? err.message : 'AI অধ্যায় সাজেশন তৈরি করা যায়নি।',
              },
            });
          }
        });
    },
    [aiInactiveErrorMessage, aiModeStatus.isAiActive, authUser],
  );

  const toggleChapterDraftSelection = useCallback((subjectId: number, draftId: string) => {
    setChapterSuggestionState((prev) => {
      if (
        prev.targetId !== subjectId ||
        prev.state.status !== 'success' ||
        !Array.isArray(prev.state.data)
      ) {
        return prev;
      }
      return {
        targetId: subjectId,
        state: {
          status: 'success',
          data: prev.state.data.map((d) =>
            d.id === draftId ? { ...d, isSelected: !d.isSelected } : d,
          ),
        },
      };
    });
  }, []);

  const approveAndSaveChapterDrafts = useCallback(
    (subjectId: number) => {
      if (
        chapterSuggestionState.targetId !== subjectId ||
        chapterSuggestionState.state.status !== 'success' ||
        !Array.isArray(chapterSuggestionState.state.data)
      ) {
        return;
      }
      const selected = chapterSuggestionState.state.data.filter(
        (d) => d && d.isSelected && String(d.titleBn ?? '').trim().length > 0,
      );
      if (selected.length === 0) return;

      setDb((prev) => {
        let nextOrder =
          prev.chapters
            .filter((c) => c.subjectId === subjectId)
            .reduce((m, c) => Math.max(m, c.orderIndex), 0) + 1;
        let nextChId = prev.nextIds.chapter;
        const createdChapters: ChapterEntity[] = selected.map((d, idx) => ({
          id: nextChId++,
          subjectId,
          chapterNumber: Math.max(1, Number(d.chapterNumber) || idx + 1),
          titleBn: String(d.titleBn ?? '').trim(),
          summaryBn: String(d.summaryBn ?? '').trim(),
          isCompleted: false,
          isBookmarked: false,
          noteText: '',
          noteUpdatedAt: 0,
          verificationStatus: 'AI_APPROVED',
          orderIndex: nextOrder++,
          priorityLevel: 'NORMAL',
        }));
        return {
          ...prev,
          chapters: [...prev.chapters, ...createdChapters],
          nextIds: { ...prev.nextIds, chapter: nextChId },
        };
      });

      activeTargetRefs.current.chapterSuggestion = -1;
      setChapterSuggestionState({ targetId: -1, state: { status: 'idle' } });
    },
    [chapterSuggestionState],
  );

  const clearChapterSuggestions = useCallback(() => {
    activeTargetRefs.current.chapterSuggestion = -1;
    setChapterSuggestionState({ targetId: -1, state: { status: 'idle' } });
  }, []);

  const requestFlashcardDrafts = useCallback(
    (details: ChapterWithDetails, forceRefresh = false) => {
      const targetId = details.chapter.id;
      activeTargetRefs.current.flashcardDraft = targetId;

      if (!aiModeStatus.isAiActive || !authUser) {
        setFlashcardDraftState({
          targetId,
          state: {
            status: 'error',
            message: aiInactiveErrorMessage(
              'অফলাইন মোড চালু আছে। AI ফ্ল্যাশকার্ড তৈরি করতে অফলাইন মোড বন্ধ করুন।',
            ),
          },
        });
        return;
      }

      const topicNames = Array.isArray(details.topics) ? details.topics.map((t) => t.titleBn) : [];
      const cacheContext = `${details.chapter.id}|${details.chapter.titleBn}|${topicNames.join(',')}`;
      if (!forceRefresh) {
        const cached = getCachedAiArray<FlashcardDraftItem>(
          authUser.uid,
          'flashcard-drafts',
          cacheContext,
          (item): item is FlashcardDraftItem =>
            Boolean(item) &&
            typeof item === 'object' &&
            typeof (item as FlashcardDraftItem).id === 'string' &&
            typeof (item as FlashcardDraftItem).frontText === 'string' &&
            typeof (item as FlashcardDraftItem).backText === 'string',
        );
        if (cached && cached.length > 0) {
          setFlashcardDraftState({ targetId, state: { status: 'success', data: cached } });
          return;
        }
      }

      setFlashcardDraftState({ targetId, state: { status: 'loading' } });
      aiClient
        .generateFlashcardDrafts({
          subjectName: details.subject.nameBn,
          paperLabel: details.subject.paperLabel,
          chapterTitle: details.chapter.titleBn,
          existingTopics: topicNames,
        })
        .then((items) => {
          const safeItems = Array.isArray(items) ? items : [];
          if (safeItems.length === 0) {
            throw new Error('AI ফ্ল্যাশকার্ড পাওয়া যায়নি।');
          }
          setCachedAiValue(authUser.uid, 'flashcard-drafts', cacheContext, safeItems);
          setCachedAiCount(countCachedAiValuesForUser(authUser.uid));
          if (activeTargetRefs.current.flashcardDraft === targetId) {
            setFlashcardDraftState({ targetId, state: { status: 'success', data: safeItems } });
          }
        })
        .catch((err) => {
          if (activeTargetRefs.current.flashcardDraft === targetId) {
            setFlashcardDraftState({
              targetId,
              state: {
                status: 'error',
                message: err instanceof Error ? err.message : 'AI ফ্ল্যাশকার্ড তৈরি হয়নি।',
              },
            });
          }
        });
    },
    [aiInactiveErrorMessage, aiModeStatus.isAiActive, authUser],
  );

  const toggleFlashcardDraftSelection = useCallback((chapterId: number, draftId: string) => {
    setFlashcardDraftState((prev) => {
      if (
        prev.targetId !== chapterId ||
        prev.state.status !== 'success' ||
        !Array.isArray(prev.state.data)
      ) {
        return prev;
      }
      return {
        targetId: chapterId,
        state: {
          status: 'success',
          data: prev.state.data.map((d) =>
            d.id === draftId ? { ...d, isSelected: !d.isSelected } : d,
          ),
        },
      };
    });
  }, []);

  const approveFlashcardDrafts = useCallback(
    (chapterId: number) => {
      if (
        flashcardDraftState.targetId !== chapterId ||
        flashcardDraftState.state.status !== 'success' ||
        !Array.isArray(flashcardDraftState.state.data)
      ) {
        return;
      }
      const selected = flashcardDraftState.state.data.filter(
        (d) =>
          d &&
          d.isSelected &&
          String(d.frontText ?? '').trim().length > 0 &&
          String(d.backText ?? '').trim().length > 0,
      );
      if (selected.length === 0) return;

      const now = Date.now();
      setDb((prev) => {
        let nextFcId = prev.nextIds.flashcard;
        const created: FlashcardEntity[] = selected.map((d) => ({
          id: nextFcId++,
          chapterId,
          frontText: String(d.frontText ?? '').trim(),
          backText: String(d.backText ?? '').trim(),
          masteryLevel: 0,
          verificationStatus: 'AI_APPROVED',
          updatedAt: now,
        }));
        return {
          ...prev,
          flashcards: [...prev.flashcards, ...created],
          nextIds: { ...prev.nextIds, flashcard: nextFcId },
        };
      });

      activeTargetRefs.current.flashcardDraft = -1;
      setFlashcardDraftState({ targetId: -1, state: { status: 'idle' } });
    },
    [flashcardDraftState],
  );

  const clearFlashcardDrafts = useCallback(() => {
    activeTargetRefs.current.flashcardDraft = -1;
    setFlashcardDraftState({ targetId: -1, state: { status: 'idle' } });
  }, []);

  const requestPracticeDrafts = useCallback(
    (details: ChapterWithDetails, questionType: QuestionType, forceRefresh = false) => {
      const targetId = details.chapter.id;
      activeTargetRefs.current.practiceDraft = targetId;

      if (!aiModeStatus.isAiActive || !authUser) {
        setPracticeDraftState({
          targetId,
          state: {
            status: 'error',
            message: aiInactiveErrorMessage(
              'অফলাইন মোড চালু আছে। AI প্রশ্ন তৈরি করতে অফলাইন মোড বন্ধ করুন।',
            ),
          },
        });
        return;
      }

      const topicNames = Array.isArray(details.topics) ? details.topics.map((t) => t.titleBn) : [];
      const cacheContext = `${details.chapter.id}|${questionType}|${details.chapter.titleBn}|${topicNames.join(',')}`;
      if (!forceRefresh) {
        const cached = getCachedAiArray<PracticeQuestionDraftItem>(
          authUser.uid,
          'practice-drafts',
          cacheContext,
          (item): item is PracticeQuestionDraftItem =>
            Boolean(item) &&
            typeof item === 'object' &&
            typeof (item as PracticeQuestionDraftItem).id === 'string' &&
            typeof (item as PracticeQuestionDraftItem).promptText === 'string',
        );
        if (cached && cached.length > 0) {
          setPracticeDraftState({ targetId, state: { status: 'success', data: cached } });
          return;
        }
      }

      setPracticeDraftState({ targetId, state: { status: 'loading' } });
      aiClient
        .generatePracticeQuestionDrafts({
          subjectName: details.subject.nameBn,
          paperLabel: details.subject.paperLabel,
          chapterTitle: details.chapter.titleBn,
          questionType,
          existingTopics: topicNames,
        })
        .then((items) => {
          const safeItems = Array.isArray(items) ? items : [];
          if (safeItems.length === 0) {
            throw new Error('AI প্রশ্ন তৈরি হয়নি।');
          }
          setCachedAiValue(authUser.uid, 'practice-drafts', cacheContext, safeItems);
          setCachedAiCount(countCachedAiValuesForUser(authUser.uid));
          if (activeTargetRefs.current.practiceDraft === targetId) {
            setPracticeDraftState({ targetId, state: { status: 'success', data: safeItems } });
          }
        })
        .catch((err) => {
          if (activeTargetRefs.current.practiceDraft === targetId) {
            setPracticeDraftState({
              targetId,
              state: {
                status: 'error',
                message: err instanceof Error ? err.message : 'AI প্রশ্ন তৈরি হয়নি।',
              },
            });
          }
        });
    },
    [aiInactiveErrorMessage, aiModeStatus.isAiActive, authUser],
  );

  const togglePracticeDraftSelection = useCallback((chapterId: number, draftId: string) => {
    setPracticeDraftState((prev) => {
      if (
        prev.targetId !== chapterId ||
        prev.state.status !== 'success' ||
        !Array.isArray(prev.state.data)
      ) {
        return prev;
      }
      return {
        targetId: chapterId,
        state: {
          status: 'success',
          data: prev.state.data.map((d) =>
            d.id === draftId ? { ...d, isSelected: !d.isSelected } : d,
          ),
        },
      };
    });
  }, []);

  const approvePracticeDrafts = useCallback(
    (chapterId: number) => {
      if (
        practiceDraftState.targetId !== chapterId ||
        practiceDraftState.state.status !== 'success' ||
        !Array.isArray(practiceDraftState.state.data)
      ) {
        return;
      }
      const selected = practiceDraftState.state.data.filter(
        (d) => d && d.isSelected && String(d.promptText ?? '').trim().length > 0,
      );
      if (selected.length === 0) return;

      const now = Date.now();
      setDb((prev) => {
        let nextPqId = prev.nextIds.question;
        const created: PracticeQuestionEntity[] = selected.map((d) => ({
          id: nextPqId++,
          chapterId,
          questionType: d.questionType === 'CQ' ? 'CQ' : 'MCQ',
          promptText: String(d.promptText ?? '').trim(),
          optionA: String(d.optionA ?? '').trim(),
          optionB: String(d.optionB ?? '').trim(),
          optionC: String(d.optionC ?? '').trim(),
          optionD: String(d.optionD ?? '').trim(),
          correctAnswer: String(d.correctAnswer ?? '').trim(),
          explanationText: String(d.explanationText ?? '').trim(),
          verificationStatus: 'AI_APPROVED',
          createdAt: now,
          isBookmarked: false,
          needsRevision: false,
        }));
        return {
          ...prev,
          practiceQuestions: [...prev.practiceQuestions, ...created],
          nextIds: { ...prev.nextIds, question: nextPqId },
        };
      });

      activeTargetRefs.current.practiceDraft = -1;
      setPracticeDraftState({ targetId: -1, state: { status: 'idle' } });
    },
    [practiceDraftState],
  );

  const clearPracticeDrafts = useCallback(() => {
    activeTargetRefs.current.practiceDraft = -1;
    setPracticeDraftState({ targetId: -1, state: { status: 'idle' } });
  }, []);

  const value: StudyHubContextValue = {
    currentRoute,
    canGoBack,
    navigateTopLevel,
    pushRoute,
    goBack,

    themeMode: prefs.themeMode,
    themeColorPreset: prefs.themeColorPreset,
    dailyIntensity: prefs.dailyIntensity,
    targetDays: prefs.targetDays,
    preferOfflineMode: prefs.preferOfflineMode,
    authUser,
    authLoading,
    authActionBusy,
    authError,
    cachedAiCount,
    aiModeStatus,
    signInWithGoogle,
    signOutAccount,
    clearAuthError,
    clearMyAiCache,
    cycleThemeMode,
    setThemeMode,
    setThemeColorPreset,
    setDailyIntensity,
    setTargetDays,
    setPreferOfflineMode,
    setOnlineMode,
    setOfflineMode,

    subjects,
    chapters,
    topics,
    flashcards,
    practiceQuestions,
    subjectsWithStats,
    summaryStats,
    dailyStudyGuidance,
    focusProblems,
    studyStreakSummary,
    getSubjectById,
    getChaptersForSubject,
    getChapterDetails,
    getFlashcardsForChapter,
    getPracticeQuestionsForChapter,

    addSubject,
    deleteSubject,
    addChapter,
    toggleChapterCompleted,
    toggleChapterBookmarked,
    setChapterPriority,
    saveChapterNote,
    markChapterVerified,
    deleteChapter,
    addVerifiedTopic,
    toggleTopicCompleted,
    toggleTopicBookmarked,
    markTopicVerified,
    deleteTopic,
    addFlashcard,
    updateFlashcardMastery,
    deleteFlashcard,
    addPracticeQuestion,
    togglePracticeQuestionBookmark,
    markPracticeQuestionNeedsRevision,
    deletePracticeQuestion,
    recordStudyActivityToday,

    backupFeedbackState,
    exportBackupJson,
    exportNotesText,
    importBackupJson,
    notifyBackupSuccess,
    notifyBackupError,
    clearBackupFeedback,
    resetStarterCurriculum,

    aiPingState,
    dailyAiInsightState,
    chapterAiDraftState,
    syllabusAiDraftState,
    chapterSuggestionState,
    flashcardDraftState,
    practiceDraftState,
    isRefreshingApp,
    refreshApp,
    refreshServerAiStatus,
    testServerAiConnection,
    resetAiPingState,
    requestDailyAiInsight,
    dismissDailyAiInsight,
    requestChapterAiNoteDraft,
    clearChapterAiDraft,
    requestSyllabusAiDraft,
    toggleDraftItemSelection,
    approveAndSaveSyllabusDrafts,
    clearSyllabusAiDraft,
    requestChapterSuggestions,
    toggleChapterDraftSelection,
    approveAndSaveChapterDrafts,
    clearChapterSuggestions,
    requestFlashcardDrafts,
    toggleFlashcardDraftSelection,
    approveFlashcardDrafts,
    clearFlashcardDrafts,
    requestPracticeDrafts,
    togglePracticeDraftSelection,
    approvePracticeDrafts,
    clearPracticeDrafts,
  };

  return <StudyHubContext.Provider value={value}>{children}</StudyHubContext.Provider>;
}

export function useStudyHub(): StudyHubContextValue {
  const ctx = useContext(StudyHubContext);
  if (!ctx) throw new Error('useStudyHub must be used within StudyHubProvider');
  return ctx;
}
