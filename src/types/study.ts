export type ThemeMode = 'SYSTEM' | 'LIGHT' | 'DARK';

export type ThemeColorPreset =
  | 'DYNAMIC'
  | 'INDIGO'
  | 'EMERALD'
  | 'PURPLE'
  | 'TEAL'
  | 'AMBER';

export type DailyIntensity = 'LIGHT' | 'BALANCED' | 'INTENSIVE';

export type VerificationStatus =
  | 'USER_VERIFIED'
  | 'STARTER_UNVERIFIED'
  | 'AI_APPROVED';

export type ChapterPriority = 'NORMAL' | 'IMPORTANT' | 'BOARD_FOCUS';

export type QuestionType = 'MCQ' | 'CQ';

export type FocusProblemType =
  | 'PARTIAL_CHAPTER'
  | 'BOOKMARKED_PRIORITY'
  | 'NO_TOPICS'
  | 'UNVERIFIED_SYLLABUS';

export interface SubjectEntity {
  id: number;
  nameBn: string;
  paperLabel: string; // "১ম পত্র", "২য় পত্র", "আবশ্যিক"
  category: string; // "ব্যবসায় শিক্ষা", "আবশ্যিক"
  codeLabel: string; // e.g. "নমুনা-২৫৩"
  displayOrder: number;
  isStarterTemplate: boolean;
}

export interface ChapterEntity {
  id: number;
  subjectId: number;
  chapterNumber: number;
  titleBn: string;
  summaryBn: string;
  isCompleted: boolean;
  isBookmarked: boolean;
  noteText: string;
  noteUpdatedAt: number;
  verificationStatus: VerificationStatus;
  orderIndex: number;
  priorityLevel: ChapterPriority;
}

export interface SyllabusTopicEntity {
  id: number;
  chapterId: number;
  titleBn: string;
  subtopicsText: string;
  isCompleted: boolean;
  isBookmarked: boolean;
  verificationStatus: VerificationStatus;
  orderIndex: number;
}

export interface FlashcardEntity {
  id: number;
  chapterId: number;
  frontText: string;
  backText: string;
  masteryLevel: number; // 0 = নতুন/কঠিন, 1 = চর্চিত, 2 = আয়ত্ত
  verificationStatus: VerificationStatus;
  updatedAt: number;
}

export interface PracticeQuestionEntity {
  id: number;
  chapterId: number;
  questionType: QuestionType;
  promptText: string;
  optionA: string;
  optionB: string;
  optionC: string;
  optionD: string;
  correctAnswer: string;
  explanationText: string;
  verificationStatus: VerificationStatus;
  createdAt: number;
  isBookmarked: boolean;
  needsRevision: boolean;
}

export interface StudyActivityDayEntity {
  dateKey: string; // YYYY-MM-DD
  completedCount: number;
  updatedAt: number;
}

export interface SubjectWithStats {
  subject: SubjectEntity;
  totalChapters: number;
  completedChapters: number;
  totalTopics: number;
  completedTopics: number;
  bookmarkedChapters: number;
  notesCount: number;
  verifiedChapters: number;
  progressFraction: number;
  progressPercent: number;
}

export interface ChapterWithDetails {
  chapter: ChapterEntity;
  subject: SubjectEntity;
  topics: SyllabusTopicEntity[];
  completedTopicCount: number;
  totalTopicCount: number;
}

export interface FocusProblemItem {
  id: string;
  type: FocusProblemType;
  subjectId: number;
  subjectNameBn: string;
  paperLabel: string;
  chapterId: number;
  chapterNumber: number;
  chapterTitleBn: string;
  detailBn: string;
}

export interface DailyRecommendationItem {
  subjectId: number;
  subjectNameBn: string;
  paperLabel: string;
  chapterId: number;
  chapterNumber: number;
  chapterTitleBn: string;
  pendingTopicTitles: string[];
  reasonBn: string;
  isBookmarked: boolean;
  priorityLevel: ChapterPriority;
}

export interface DailyStudyGuidance {
  intensity: DailyIntensity;
  targetDays: number | null;
  headlineBn: string;
  summaryBn: string;
  dailyPaceNoteBn: string;
  recommendedChapterCount: number;
  recommendedTopicCount: number;
  recommendations: DailyRecommendationItem[];
  isAllCompleted: boolean;
}

export interface SyllabusDraftItem {
  id: string;
  titleBn: string;
  subtopicsText: string;
  isSelected: boolean;
  isFromAi: boolean;
}

export interface ChapterDraftItem {
  id: string;
  chapterNumber: number;
  titleBn: string;
  summaryBn: string;
  isSelected: boolean;
}

export interface FlashcardDraftItem {
  id: string;
  frontText: string;
  backText: string;
  isSelected: boolean;
}

export interface PracticeQuestionDraftItem {
  id: string;
  questionType: QuestionType;
  promptText: string;
  optionA: string;
  optionB: string;
  optionC: string;
  optionD: string;
  correctAnswer: string;
  explanationText: string;
  isSelected: boolean;
}

export interface StreakDayUi {
  dateKey: string;
  dayShortBn: string;
  isActive: boolean;
  isToday: boolean;
  activityCount: number;
}

export interface StudyStreakSummary {
  currentStreakDays: number;
  activeThisWeekCount: number;
  weekDays: StreakDayUi[];
}

export interface StudySummaryStats {
  totalSubjects: number;
  totalChapters: number;
  completedChapters: number;
  totalTopics: number;
  completedTopics: number;
  verifiedItemsCount: number;
  unverifiedItemsCount: number;
  savedNotesCount: number;
  bookmarkedCount: number;
  overallProgressFraction: number;
  overallPercent: number;
}

export interface AuthUserSummary {
  uid: string;
  displayName: string | null;
  email: string | null;
  photoURL: string | null;
}

export interface AiModeStatus {
  serverAiConfigured: boolean;
  preferOfflineMode: boolean;
  isSignedIn: boolean;
  authLoading: boolean;
  isAiActive: boolean;
  activeProviderLabel: string;
}

export type AiTaskState<T> =
  | { status: 'idle' }
  | { status: 'loading' }
  | { status: 'success'; data: T }
  | { status: 'error'; message: string };

export interface ScopedAiState<T> {
  targetId: number;
  state: AiTaskState<T>;
}

export type AppRoute =
  | { name: 'HOME' }
  | { name: 'SUBJECTS' }
  | { name: 'STUDY_MATERIALS' }
  | { name: 'SETTINGS' }
  | { name: 'GLOBAL_SEARCH' }
  | {
      name: 'REVISION_QUIZ';
      initialSubjectId?: number | null;
      initialChapterId?: number | null;
    }
  | { name: 'MY_SUBJECTS' }
  | { name: 'AI_SETTINGS' }
  | { name: 'SUBJECT_DETAILS'; subjectId: number }
  | { name: 'CHAPTER_DETAILS'; chapterId: number }
  | { name: 'CHAPTER_PRACTICE'; chapterId: number }
  | { name: 'SYLLABUS'; initialSubjectId: number | null };

export const THEME_MODE_LABELS: Record<ThemeMode, string> = {
  SYSTEM: 'সিস্টেম',
  LIGHT: 'লাইট',
  DARK: 'ডার্ক',
};

export const THEME_COLOR_PRESET_LABELS: Record<ThemeColorPreset, string> = {
  DYNAMIC: 'ডাইনামিক',
  INDIGO: 'ইন্ডিগো',
  EMERALD: 'এমেরাল্ড',
  PURPLE: 'পার্পল',
  TEAL: 'টিল',
  AMBER: 'অ্যাম্বার',
};

export const DAILY_INTENSITY_META: Record<
  DailyIntensity,
  {
    labelBn: string;
    chapterQuota: number;
    topicQuota: number;
    descriptionBn: string;
  }
> = {
  LIGHT: {
    labelBn: 'হালকা লক্ষ্য',
    chapterQuota: 1,
    topicQuota: 2,
    descriptionBn: 'দিনে ১টি অধ্যায় বা ২টি মূল টপিক',
  },
  BALANCED: {
    labelBn: 'স্বাভাবিক লক্ষ্য',
    chapterQuota: 2,
    topicQuota: 4,
    descriptionBn: 'দিনে ২টি অধ্যায় বা ৪টি মূল টপিক',
  },
  INTENSIVE: {
    labelBn: 'নিবিড় প্রস্তুতি',
    chapterQuota: 3,
    topicQuota: 6,
    descriptionBn: 'দিনে ৩টি অধ্যায় বা ৬টি মূল টপিক',
  },
};

export const FOCUS_PROBLEM_LABELS: Record<FocusProblemType, string> = {
  PARTIAL_CHAPTER: 'চলমান অসমাপ্ত অধ্যায়',
  BOOKMARKED_PRIORITY: 'গুরুত্বপূর্ণ / বুকমার্ক',
  NO_TOPICS: 'টপিক যোগ বাকি',
  UNVERIFIED_SYLLABUS: 'সিলেবাস যাচাই বাকি',
};
