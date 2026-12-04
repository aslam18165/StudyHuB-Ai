import React, { useEffect, useState } from 'react';
import { AlertTriangle, RotateCcw, Trash2 } from 'lucide-react';
import {
  DesktopNavRail,
  FloatingCapsuleNavigationBar,
  TopTabKey,
} from './components/StudyComponents';
import { StudyHubProvider, useStudyHub } from './context/StudyHubContext';
import { AiModeSettingsScreen } from './screens/AiModeSettingsScreen';
import { ChapterDetailsScreen } from './screens/ChapterDetailsScreen';
import { ChapterPracticeScreen } from './screens/ChapterPracticeScreen';
import { GlobalSearchScreen } from './screens/GlobalSearchScreen';
import { HomeScreen } from './screens/HomeScreen';
import { MySubjectsScreen } from './screens/MySubjectsScreen';
import { RevisionQuizScreen } from './screens/RevisionQuizScreen';
import { SettingsScreen } from './screens/SettingsScreen';
import { StudyMaterialsScreen } from './screens/StudyMaterialsScreen';
import { SubjectDetailsScreen } from './screens/SubjectDetailsScreen';
import { SubjectsScreen } from './screens/SubjectsScreen';
import { SyllabusScreen } from './screens/SyllabusScreen';
import { clearAllAiCache } from './utils/aiCache';

interface ErrorBoundaryState {
  hasError: boolean;
  errorMessage: string;
  confirmReset: boolean;
}

class AppErrorBoundary extends React.Component<
  { children: React.ReactNode },
  ErrorBoundaryState
> {
  constructor(props: { children: React.ReactNode }) {
    super(props);
    this.state = {
      hasError: false,
      errorMessage: '',
      confirmReset: false,
    };
  }

  static getDerivedStateFromError(error: Error): Partial<ErrorBoundaryState> {
    return {
      hasError: true,
      errorMessage: error?.message || 'অপ্রত্যাশিত ত্রুটি হয়েছে।',
    };
  }

  componentDidCatch(): void {
    // Automatically clear potentially corrupted AI cache entries on crash
    clearAllAiCache();
  }

  private handleRetry = () => {
    this.setState({ hasError: false, errorMessage: '', confirmReset: false });
    if (typeof window !== 'undefined') {
      window.location.reload();
    }
  };

  private handleFullReset = () => {
    try {
      clearAllAiCache();
      localStorage.removeItem('studyhub_hsc_db_v3');
      localStorage.removeItem('studyhub_hsc_prefs_v1');
    } catch {
      // Ignore storage errors
    }
    this.setState({ hasError: false, errorMessage: '', confirmReset: false });
    if (typeof window !== 'undefined') {
      window.location.reload();
    }
  };

  render() {
    if (!this.state.hasError) {
      return this.props.children;
    }

    return (
      <div className="flex min-h-screen w-full items-center justify-center bg-[var(--md-background)] px-4 py-8 text-[var(--md-on-background)]">
        <div className="w-full max-w-md space-y-4 rounded-3xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-6 shadow-xl">
          <div className="flex items-center gap-3">
            <div className="flex h-11 w-11 shrink-0 items-center justify-center rounded-2xl bg-[var(--md-error-container)] text-[var(--md-error)]">
              <AlertTriangle className="h-6 w-6" />
            </div>
            <div>
              <h1 className="text-base font-bold text-[var(--md-on-surface)]">
                অ্যাপটি প্রদর্শনে সাময়িক সমস্যা হয়েছে
              </h1>
              <p className="text-xs text-[var(--md-on-surface-variant)]">
                ত্রুটিযুক্ত ক্যাশ স্বয়ংক্রিয়ভাবে পরিষ্কার করা হয়েছে
              </p>
            </div>
          </div>

          <p className="text-xs leading-relaxed text-[var(--md-on-surface-variant)]">
            অসঙ্গত ডেটা বা ক্যাশের কারণে স্ক্রিনটি লোড হতে পারেনি। প্রথমে “আবার চেষ্টা করুন” চাপুন;
            সমস্যা থেকে গেলে অ্যাপ রিসেট করতে পারবেন।
          </p>

          {this.state.errorMessage && (
            <div className="rounded-xl bg-[var(--md-surface-variant)]/65 px-3 py-2 text-[11px] text-[var(--md-on-surface-variant)] break-words">
              {this.state.errorMessage}
            </div>
          )}

          {!this.state.confirmReset ? (
            <div className="flex flex-col gap-2 sm:flex-row">
              <button
                type="button"
                onClick={this.handleRetry}
                className="inline-flex flex-1 items-center justify-center gap-1.5 rounded-xl bg-[var(--md-primary)] px-4 py-2.5 text-xs font-semibold text-[var(--md-on-primary)] cursor-pointer"
              >
                <RotateCcw className="h-4 w-4" />
                <span>আবার চেষ্টা করুন</span>
              </button>
              <button
                type="button"
                onClick={() => this.setState({ confirmReset: true })}
                className="inline-flex flex-1 items-center justify-center gap-1.5 rounded-xl border border-[var(--md-error)] px-4 py-2.5 text-xs font-semibold text-[var(--md-error)] cursor-pointer"
              >
                <Trash2 className="h-4 w-4" />
                <span>অ্যাপ রিসেট করুন</span>
              </button>
            </div>
          ) : (
            <div className="space-y-2 rounded-2xl border border-[var(--md-error)]/40 bg-[var(--md-error-container)]/35 p-3">
              <p className="text-xs font-medium text-[var(--md-on-surface)]">
                রিসেট করলে লোকাল নোট ও কাস্টম অধ্যায় মুছে ডিফল্ট সিলেবাস চালু হবে। নিশ্চিত?
              </p>
              <div className="flex gap-2">
                <button
                  type="button"
                  onClick={() => this.setState({ confirmReset: false })}
                  className="flex-1 rounded-xl border border-[var(--md-outline)] py-2 text-xs font-semibold text-[var(--md-on-surface-variant)] cursor-pointer"
                >
                  বাতিল
                </button>
                <button
                  type="button"
                  onClick={this.handleFullReset}
                  className="flex-1 rounded-xl bg-[var(--md-error)] py-2 text-xs font-semibold text-white cursor-pointer"
                >
                  হ্যাঁ, রিসেট করুন
                </button>
              </div>
            </div>
          )}
        </div>
      </div>
    );
  }
}

function ThemeSynchronizer() {
  const { themeMode, themeColorPreset } = useStudyHub();
  const [systemPrefersDark, setSystemPrefersDark] = useState<boolean>(() => {
    if (typeof window !== 'undefined' && window.matchMedia) {
      return window.matchMedia('(prefers-color-scheme: dark)').matches;
    }
    return false;
  });

  useEffect(() => {
    if (typeof window === 'undefined' || !window.matchMedia) return;
    const media = window.matchMedia('(prefers-color-scheme: dark)');
    const listener = (e: MediaQueryListEvent) => setSystemPrefersDark(e.matches);
    media.addEventListener('change', listener);
    return () => media.removeEventListener('change', listener);
  }, []);

  useEffect(() => {
    const root = document.documentElement;
    const isDark =
      themeMode === 'DARK' || (themeMode === 'SYSTEM' && systemPrefersDark);
    root.classList.toggle('dark', isDark);
    root.setAttribute('data-color-preset', themeColorPreset);
  }, [themeMode, themeColorPreset, systemPrefersDark]);

  return null;
}

function StudyHubShell() {
  const { currentRoute, navigateTopLevel } = useStudyHub();

  const topTab: TopTabKey | null =
    currentRoute.name === 'HOME' ||
    currentRoute.name === 'SUBJECTS' ||
    currentRoute.name === 'STUDY_MATERIALS' ||
    currentRoute.name === 'SETTINGS'
      ? currentRoute.name
      : null;

  const renderRoute = () => {
    switch (currentRoute.name) {
      case 'HOME':
        return <HomeScreen />;
      case 'SUBJECTS':
        return <SubjectsScreen />;
      case 'STUDY_MATERIALS':
        return <StudyMaterialsScreen />;
      case 'SETTINGS':
        return <SettingsScreen />;
      case 'GLOBAL_SEARCH':
        return <GlobalSearchScreen />;
      case 'REVISION_QUIZ':
        return (
          <RevisionQuizScreen
            initialSubjectId={currentRoute.initialSubjectId ?? null}
            initialChapterId={currentRoute.initialChapterId ?? null}
          />
        );
      case 'MY_SUBJECTS':
        return <MySubjectsScreen />;
      case 'AI_SETTINGS':
        return <AiModeSettingsScreen />;
      case 'SUBJECT_DETAILS':
        return <SubjectDetailsScreen subjectId={currentRoute.subjectId} />;
      case 'CHAPTER_DETAILS':
        return <ChapterDetailsScreen chapterId={currentRoute.chapterId} />;
      case 'CHAPTER_PRACTICE':
        return <ChapterPracticeScreen chapterId={currentRoute.chapterId} />;
      case 'SYLLABUS':
        return <SyllabusScreen initialSubjectId={currentRoute.initialSubjectId} />;
    }
  };

  return (
    <div className="flex min-h-screen w-full bg-[var(--md-background)] text-[var(--md-on-background)]">
      {topTab && <DesktopNavRail currentTab={topTab} onSelectTab={navigateTopLevel} />}
      <main className="min-w-0 flex-1">{renderRoute()}</main>
      {topTab && (
        <FloatingCapsuleNavigationBar currentTab={topTab} onSelectTab={navigateTopLevel} />
      )}
    </div>
  );
}

export default function App() {
  return (
    <AppErrorBoundary>
      <StudyHubProvider>
        <ThemeSynchronizer />
        <StudyHubShell />
      </StudyHubProvider>
    </AppErrorBoundary>
  );
}
