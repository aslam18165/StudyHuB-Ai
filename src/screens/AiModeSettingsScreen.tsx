import React, { useState } from 'react';
import {
  CheckCircle2,
  CloudOff,
  Database,
  Loader2,
  LogIn,
  LogOut,
  RefreshCw,
  ShieldCheck,
  Sparkles,
  Trash2,
  UserCircle2,
  Wifi,
} from 'lucide-react';
import {
  BackNavigationButton,
  InfoIconButton,
  ModeStatusPill,
  StudyInfoDialog,
} from '../components/StudyComponents';
import { useStudyHub } from '../context/StudyHubContext';
import { toBanglaDigits } from '../utils/guidanceEngine';

export function AiModeSettingsScreen() {
  const {
    preferOfflineMode,
    authUser,
    authLoading,
    authActionBusy,
    authError,
    cachedAiCount,
    aiModeStatus,
    aiPingState,
    signInWithGoogle,
    signOutAccount,
    clearAuthError,
    clearMyAiCache,
    setOnlineMode,
    setOfflineMode,
    refreshServerAiStatus,
    testServerAiConnection,
    resetAiPingState,
    goBack,
  } = useStudyHub();

  const [showInfoDialog, setShowInfoDialog] = useState(false);

  const safePhotoUrl =
    authUser?.photoURL && authUser.photoURL.startsWith('https://')
      ? authUser.photoURL
      : null;

  return (
    <div className="mx-auto w-full max-w-3xl space-y-4 px-4 pt-3 pb-16 md:px-6">
      <header className="flex items-center justify-between gap-2 pt-1">
        <div className="flex items-center gap-2">
          <BackNavigationButton onClick={goBack} />
          <div>
            <h1 className="text-lg font-bold text-[var(--md-on-surface)]">
              AI অ্যাকাউন্ট ও অফলাইন মোড
            </h1>
            <p className="text-xs text-[var(--md-on-surface-variant)]">
              Google অ্যাকাউন্ট লগইন, Gemini সংযোগ এবং লোকাল ক্যাশ নিয়ন্ত্রণ
            </p>
          </div>
        </div>
        <InfoIconButton onClick={() => setShowInfoDialog(true)} label="AI ও অ্যাকাউন্ট তথ্য" />
      </header>

      {/* Google Account Sign-In Card */}
      <section className="space-y-3 rounded-3xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-4">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div className="flex items-center gap-2">
            <UserCircle2 className="h-5 w-5 text-[var(--md-primary)]" />
            <span className="text-sm font-bold text-[var(--md-on-surface)]">
              AI ব্যবহারের জন্য অ্যাকাউন্ট লগইন
            </span>
          </div>
          <ModeStatusPill
            isAiReady={aiModeStatus.isAiActive}
            preferOffline={aiModeStatus.preferOfflineMode}
            isSignedIn={aiModeStatus.isSignedIn}
            providerLabel={aiModeStatus.activeProviderLabel}
          />
        </div>

        {authLoading ? (
          <div className="flex items-center gap-2 py-2 text-xs text-[var(--md-on-surface-variant)]">
            <Loader2 className="h-4 w-4 animate-spin text-[var(--md-primary)]" />
            <span>অ্যাকাউন্টের অবস্থা যাচাই করা হচ্ছে...</span>
          </div>
        ) : authUser ? (
          <div className="space-y-3">
            <div className="flex items-center justify-between gap-3 rounded-2xl bg-[var(--md-primary-container)]/50 p-3">
              <div className="flex min-w-0 items-center gap-3">
                {safePhotoUrl ? (
                  <img
                    src={safePhotoUrl}
                    alt={authUser.displayName ?? 'ব্যবহারকারী'}
                    referrerPolicy="no-referrer"
                    className="h-10 w-10 shrink-0 rounded-full object-cover border border-[var(--md-outline-variant)]"
                  />
                ) : (
                  <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-[var(--md-primary)] text-[var(--md-on-primary)]">
                    <UserCircle2 className="h-6 w-6" />
                  </div>
                )}
                <div className="min-w-0">
                  <div className="truncate text-sm font-bold text-[var(--md-on-surface)]">
                    {authUser.displayName ?? 'Google ব্যবহারকারী'}
                  </div>
                  {authUser.email && (
                    <div className="truncate text-xs text-[var(--md-on-surface-variant)]">
                      {authUser.email}
                    </div>
                  )}
                </div>
              </div>

              <button
                type="button"
                data-testid="google_sign_out_button"
                disabled={authActionBusy}
                onClick={() => void signOutAccount()}
                className="inline-flex shrink-0 items-center gap-1.5 rounded-xl border border-[var(--md-outline)] bg-[var(--md-surface)] px-3 py-1.5 text-xs font-semibold text-[var(--md-on-surface)] hover:bg-[var(--md-surface-variant)] disabled:opacity-50 cursor-pointer"
              >
                <LogOut className="h-3.5 w-3.5" />
                <span>সাইন-আউট</span>
              </button>
            </div>

            <div className="flex flex-wrap items-center justify-between gap-2 rounded-xl bg-[var(--md-surface-variant)]/55 px-3 py-2 text-xs text-[var(--md-on-surface)]">
              <div className="flex items-center gap-2">
                <Database className="h-4 w-4 shrink-0 text-[var(--md-primary)]" />
                <span>
                  লোকাল AI ক্যাশ: {toBanglaDigits(cachedAiCount)}টি উত্তর সংরক্ষিত (পুনরায় API কল বাঁচাতে)
                </span>
              </div>
              {cachedAiCount > 0 && (
                <button
                  type="button"
                  onClick={clearMyAiCache}
                  className="inline-flex items-center gap-1 font-semibold text-[var(--md-error)] hover:underline cursor-pointer"
                >
                  <Trash2 className="h-3.5 w-3.5" />
                  <span>ক্যাশ মুছুন</span>
                </button>
              )}
            </div>
          </div>
        ) : (
          <div className="space-y-3">
            <p className="text-xs leading-relaxed text-[var(--md-on-surface-variant)]">
              AI নোট খসড়া, ফ্ল্যাশকার্ড, MCQ/CQ প্রশ্ন ও পড়ার পরামর্শ ব্যবহার করতে আপনার Google অ্যাকাউন্ট দিয়ে সাইন-ইন করুন। সাইন-ইন ছাড়াও অ্যাপের সব অফলাইন পড়াশোনা, নোট ও ব্যাকআপ ফিচার সম্পূর্ণ সচল থাকবে।
            </p>
            <button
              type="button"
              data-testid="google_sign_in_button"
              disabled={authActionBusy}
              onClick={() => void signInWithGoogle()}
              className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-[var(--md-primary)] px-4 py-2.5 text-xs font-semibold text-[var(--md-on-primary)] disabled:opacity-50 cursor-pointer"
            >
              {authActionBusy ? (
                <>
                  <Loader2 className="h-4 w-4 animate-spin" />
                  <span>সাইন-ইন হচ্ছে...</span>
                </>
              ) : (
                <>
                  <LogIn className="h-4 w-4" />
                  <span>Google দিয়ে সাইন-ইন করুন</span>
                </>
              )}
            </button>
          </div>
        )}

        {authError && (
          <div className="flex items-center justify-between gap-2 rounded-xl bg-[var(--md-error-container)] px-3 py-2 text-xs text-[var(--md-error)]">
            <span>{authError}</span>
            <button
              type="button"
              onClick={clearAuthError}
              className="shrink-0 font-bold underline cursor-pointer"
            >
              বন্ধ
            </button>
          </div>
        )}
      </section>

      {/* Current AI Status Card */}
      <section className="space-y-2.5 rounded-3xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-4">
        <div className="flex items-center gap-2">
          {aiModeStatus.isAiActive ? (
            <Sparkles className="h-5 w-5 text-[var(--md-primary)]" />
          ) : (
            <CloudOff className="h-5 w-5 text-[var(--md-on-surface-variant)]" />
          )}
          <span className="text-sm font-bold text-[var(--md-on-surface)]">বর্তমান অবস্থা ও সুরক্ষা</span>
        </div>

        <p className="text-xs leading-relaxed text-[var(--md-on-surface-variant)]">
          {aiModeStatus.isAiActive
            ? 'আপনার Google অ্যাকাউন্ট যাচাইকৃত এবং Gemini AI সার্ভার প্রস্তুত। সাময়িক ৫০৩ (High Demand) চাপ এড়াতে সার্ভার স্বয়ংক্রিয় রিট্রাই ও Gemini Flash Lite ফলব্যাক ব্যবহার করবে এবং সফল উত্তর লোকালি ক্যাশ করে রাখবে।'
            : aiModeStatus.preferOfflineMode
              ? 'সম্পূর্ণ অফলাইন মোড চালু আছে। আপনার সকল বিষয়, অধ্যায়, নোট, ফ্ল্যাশকার্ড এবং রিভিশন কুইজ কোনো ইন্টারনেট ছাড়াই কাজ করবে।'
              : !aiModeStatus.isSignedIn
                ? 'AI ফিচার চালু করতে উপরে Google অ্যাকাউন্ট দিয়ে সাইন-ইন করুন। তবে সব স্থানীয় অধ্যয়ন ফিচার অফলাইনে সচল আছে।'
                : 'সার্ভারে Gemini AI কী অনুপস্থিত থাকায় অ্যাপটি নিরাপদ অফলাইন মোডে চলছে।'}
        </p>

        <div className="flex items-center justify-between gap-2 rounded-xl bg-[var(--md-surface-variant)]/55 px-3 py-2 text-xs text-[var(--md-on-surface)]">
          <div className="flex items-center gap-2">
            <ShieldCheck className="h-4 w-4 shrink-0 text-[var(--md-primary)]" />
            <span>
              সার্ভার AI অবস্থা:{' '}
              {aiModeStatus.serverAiConfigured ? 'কনফিগার করা আছে' : 'অনুপস্থিত (অফলাইন প্রস্তুত)'}
            </span>
          </div>
          <button
            type="button"
            onClick={() => {
              resetAiPingState();
              void refreshServerAiStatus();
            }}
            className="inline-flex shrink-0 items-center gap-1 font-semibold text-[var(--md-primary)] hover:underline cursor-pointer"
          >
            <RefreshCw className="h-3.5 w-3.5" />
            <span>যাচাই</span>
          </button>
        </div>
      </section>

      {/* Mutually Exclusive Online & Offline Mode Switches */}
      <section className="divide-y divide-[var(--md-outline-variant)] overflow-hidden rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)]">
        <div className="flex items-center justify-between gap-3 p-4">
          <div className="min-w-0 flex-1">
            <div className="flex items-center gap-2">
              <span className="text-sm font-semibold text-[var(--md-on-surface)]">
                অনলাইন মোড (AI সক্রিয়)
              </span>
              {!preferOfflineMode && !aiModeStatus.isSignedIn && (
                <span className="text-[11px] font-semibold text-[var(--md-secondary)]">
                  · সাইন-ইন প্রয়োজন
                </span>
              )}
            </div>
            <div className="text-xs text-[var(--md-on-surface-variant)]">
              চালু রাখলে Google সাইন-ইন ও Gemini AI সক্রিয় থাকবে এবং অফলাইন মোড স্বয়ংক্রিয়ভাবে বন্ধ হবে
            </div>
          </div>
          <button
            type="button"
            role="switch"
            aria-checked={!preferOfflineMode}
            disabled={authActionBusy}
            data-testid="ai_settings_online_switch"
            onClick={() => {
              void setOnlineMode(preferOfflineMode);
            }}
            className={`relative inline-flex h-6 w-11 shrink-0 items-center rounded-full transition disabled:opacity-50 cursor-pointer ${
              !preferOfflineMode ? 'bg-[var(--md-primary)]' : 'bg-[var(--md-outline)]/60'
            }`}
          >
            <span
              className={`inline-block h-4 w-4 transform rounded-full bg-white transition ${
                !preferOfflineMode ? 'translate-x-6' : 'translate-x-1'
              }`}
            />
          </button>
        </div>

        <div className="flex items-center justify-between gap-3 p-4">
          <div className="min-w-0 flex-1">
            <div className="text-sm font-semibold text-[var(--md-on-surface)]">
              অফলাইন মোড (লোকাল ব্যবহার)
            </div>
            <div className="text-xs text-[var(--md-on-surface-variant)]">
              চালু রাখলে কোনো AI রিকোয়েস্ট পাঠানো হবে না এবং অনলাইন মোড স্বয়ংক্রিয়ভাবে বন্ধ হবে
            </div>
          </div>
          <button
            type="button"
            role="switch"
            aria-checked={preferOfflineMode}
            disabled={authActionBusy}
            data-testid="ai_settings_offline_switch"
            onClick={() => {
              void setOfflineMode(!preferOfflineMode);
            }}
            className={`relative inline-flex h-6 w-11 shrink-0 items-center rounded-full transition disabled:opacity-50 cursor-pointer ${
              preferOfflineMode ? 'bg-[var(--md-primary)]' : 'bg-[var(--md-outline)]/60'
            }`}
          >
            <span
              className={`inline-block h-4 w-4 transform rounded-full bg-white transition ${
                preferOfflineMode ? 'translate-x-6' : 'translate-x-1'
              }`}
            />
          </button>
        </div>
      </section>

      {/* Server Connectivity Check */}
      <section className="space-y-3 rounded-2xl border border-[var(--md-outline-variant)] bg-[var(--md-surface)] p-4">
        <div className="flex items-center gap-2">
          <Wifi className="h-4 w-4 text-[var(--md-primary)]" />
          <h2 className="text-sm font-bold text-[var(--md-on-surface)]">সার্ভার AI সংযোগ পরীক্ষা</h2>
        </div>

        <p className="text-xs text-[var(--md-on-surface-variant)]">
          সাইন-ইন থাকা অবস্থায় সার্ভারের সাথে Gemini সংযোগ কার্যকর আছে কি না তা যাচাই করুন।
        </p>

        <div className="flex flex-wrap gap-2">
          <button
            type="button"
            data-testid="test_server_ai_button"
            disabled={aiPingState.status === 'loading' || authActionBusy}
            onClick={() => {
              if (!aiModeStatus.isSignedIn) {
                void signInWithGoogle();
              } else {
                testServerAiConnection();
              }
            }}
            className="inline-flex flex-1 items-center justify-center gap-1.5 rounded-xl bg-[var(--md-primary)] px-4 py-2.5 text-xs font-semibold text-[var(--md-on-primary)] disabled:opacity-50 cursor-pointer"
          >
            {aiPingState.status === 'loading' || authActionBusy ? (
              <>
                <Loader2 className="h-4 w-4 animate-spin" />
                <span>{authActionBusy ? 'সাইন-ইন হচ্ছে...' : 'পরীক্ষা চলছে...'}</span>
              </>
            ) : (
              <>
                <RefreshCw className="h-4 w-4" />
                <span>
                  {aiModeStatus.isSignedIn ? 'সংযোগ পরীক্ষা করুন' : 'Google সাইন-ইন করে পরীক্ষা করুন'}
                </span>
              </>
            )}
          </button>

          {!preferOfflineMode && (
            <button
              type="button"
              onClick={() => {
                void setOfflineMode(true);
              }}
              className="rounded-xl border border-[var(--md-outline)] px-3.5 py-2.5 text-xs font-semibold text-[var(--md-on-surface)] hover:bg-[var(--md-surface-variant)]/40 cursor-pointer"
            >
              অফলাইন মোডে ফিরে যান
            </button>
          )}
        </div>

        {aiPingState.status === 'success' && (
          <div className="flex items-center gap-2 rounded-xl bg-[var(--md-verified-bg)] px-3 py-2.5 text-xs font-medium text-[var(--md-verified-fg)]">
            <CheckCircle2 className="h-4 w-4 shrink-0" />
            <span>{aiPingState.data}</span>
          </div>
        )}

        {aiPingState.status === 'error' && (
          <div className="rounded-xl bg-[var(--md-error-container)] px-3 py-2.5 text-xs font-medium text-[var(--md-error)]">
            {aiPingState.message}
          </div>
        )}
      </section>

      <StudyInfoDialog
        open={showInfoDialog}
        title="AI অ্যাকাউন্ট ও ৫০৩ সুরক্ষা তথ্য"
        items={[
          [
            'Google অ্যাকাউন্ট যাচাইকরণ',
            'Firebase Authentication ব্যবহার করে কেবল সাইন-ইন করা শিক্ষার্থীরাই সার্ভার AI ব্যবহার করতে পারেন।',
          ],
          [
            '৫০৩ (High Demand) মোকাবিলা',
            'প্রাথমিক মডেলে চাপ থাকলে সার্ভার স্বয়ংক্রিয়ভাবে রিট্রাই এবং বিকল্প মডেলে (Gemini Flash Lite) চেষ্টা করে। সফল উত্তর লোকালি ক্যাশ থাকায় একই অধ্যায়ে বারবার API কল লাগে না।',
          ],
          [
            'অফলাইন-ফার্স্ট নকশা',
            'সব অধ্যায়, টপিক, নোট, ফ্ল্যাশকার্ড এবং ব্যাকআপ ফিচার সম্পূর্ণ স্থানীয়ভাবে ও অফলাইনে কাজ করে।',
          ],
        ]}
        onDismiss={() => setShowInfoDialog(false)}
      />
    </div>
  );
}
