import { getApp, getApps, initializeApp } from 'firebase/app';
import {
  Auth,
  getAuth,
  GoogleAuthProvider,
  onAuthStateChanged,
  signInWithPopup,
  signOut,
  User,
} from 'firebase/auth';
import firebaseConfig from '../../firebase-applet-config.json';
import { AuthUserSummary } from '../types/study';

const app = getApps().length ? getApp() : initializeApp(firebaseConfig);
export const auth: Auth = getAuth(app);

export function toAuthUserSummary(user: User | null): AuthUserSummary | null {
  if (!user) return null;
  return {
    uid: user.uid,
    displayName: user.displayName,
    email: user.email,
    photoURL: user.photoURL,
  };
}

export function subscribeAuthState(
  callback: (user: AuthUserSummary | null) => void,
): () => void {
  return onAuthStateChanged(auth, (firebaseUser) => {
    callback(toAuthUserSummary(firebaseUser));
  });
}

export async function signInWithGooglePopup(): Promise<AuthUserSummary> {
  const provider = new GoogleAuthProvider();
  provider.setCustomParameters({ prompt: 'select_account' });
  try {
    const result = await signInWithPopup(auth, provider);
    const summary = toAuthUserSummary(result.user);
    if (!summary) {
      throw new Error('অ্যাকাউন্টের তথ্য পাওয়া যায়নি।');
    }
    return summary;
  } catch (err) {
    const code = (err as { code?: string })?.code ?? '';
    if (code === 'auth/popup-closed-by-user' || code === 'auth/cancelled-popup-request') {
      throw new Error('সাইন-ইন পপআপ বন্ধ করা হয়েছে।');
    }
    if (code === 'auth/popup-blocked') {
      throw new Error('ব্রাউজার পপআপ ব্লক করেছে। অনুগ্রহ করে পপআপ অনুমতি দিয়ে আবার চেষ্টা করুন।');
    }
    if (code === 'auth/unauthorized-domain') {
      const host = typeof window !== 'undefined' ? window.location.hostname : '';
      throw new Error(
        `এই ডোমেইন (${host}) Firebase Authentication-এ অনুমোদিত নয়। Firebase Console > Authentication > Settings > Authorized domains-এ ডোমেইনটি যোগ করুন।`,
      );
    }
    if (code === 'auth/operation-not-allowed') {
      throw new Error('Firebase Console-এ Google Sign-In প্রোভাইডার চালু নেই।');
    }
    if (code === 'auth/network-request-failed') {
      throw new Error('ইন্টারনেট সংযোগ পরীক্ষা করে আবার সাইন-ইন চেষ্টা করুন।');
    }
    throw new Error(
      err instanceof Error && err.message
        ? err.message
        : 'Google সাইন-ইন সম্পন্ন করা যায়নি। আবার চেষ্টা করুন।',
    );
  }
}

export async function signOutFromGoogle(): Promise<void> {
  await signOut(auth);
}

export async function getFreshFirebaseIdToken(): Promise<string | null> {
  const currentUser = auth.currentUser;
  if (!currentUser) return null;
  return currentUser.getIdToken();
}
