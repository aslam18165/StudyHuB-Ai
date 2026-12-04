import express, { NextFunction, Request, Response } from 'express';
import fs from 'fs';
import path from 'path';
import { fileURLToPath } from 'url';
import { GenerateContentParameters, GenerateContentResponse, GoogleGenAI, Type } from '@google/genai';
import { getApp, getApps, initializeApp } from 'firebase-admin/app';
import { getAuth } from 'firebase-admin/auth';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

try {
  const envPath = path.resolve(__dirname, '.env');
  if (fs.existsSync(envPath) && typeof process.loadEnvFile === 'function') {
    process.loadEnvFile(envPath);
  }
} catch {
  // Ignore optional .env load issues
}

const PORT = 3000;
const PRIMARY_MODEL_ID = 'gemini-4-hydrogen';
const FALLBACK_MODEL_ID = 'gemini-3.1-flash-lite';

interface FirebaseAppletConfig {
  projectId?: string;
}

function loadFirebaseProjectId(): string | null {
  try {
    const cfgPath = path.resolve(__dirname, 'firebase-applet-config.json');
    if (!fs.existsSync(cfgPath)) return null;
    const parsed = JSON.parse(fs.readFileSync(cfgPath, 'utf8')) as FirebaseAppletConfig;
    const pid = parsed.projectId?.trim();
    if (!pid || pid === 'remixed-project-id') return null;
    return pid;
  } catch {
    return null;
  }
}

const firebaseProjectId = loadFirebaseProjectId();
const adminApp = firebaseProjectId
  ? getApps().length
    ? getApp()
    : initializeApp({ projectId: firebaseProjectId })
  : null;

interface AuthedRequest extends Request {
  userUid?: string;
}

// Per-user sliding window rate limiter (prevents rapid bursts from hitting upstream limits)
const USER_WINDOW_MS = 60_000;
const USER_MAX_REQUESTS_PER_WINDOW = 20;
const userRequestTimestamps = new Map<string, number[]>();

function isRateLimited(uid: string): boolean {
  const now = Date.now();
  const recent = (userRequestTimestamps.get(uid) ?? []).filter(
    (ts) => now - ts < USER_WINDOW_MS,
  );
  if (recent.length >= USER_MAX_REQUESTS_PER_WINDOW) {
    userRequestTimestamps.set(uid, recent);
    return true;
  }
  recent.push(now);
  userRequestTimestamps.set(uid, recent);
  return false;
}

async function requireFirebaseAuth(
  req: AuthedRequest,
  res: Response,
  next: NextFunction,
): Promise<void> {
  if (!adminApp) {
    res.status(503).json({
      error: 'Firebase Authentication সার্ভারে কনফিগার করা নেই। অনুগ্রহ করে পরে চেষ্টা করুন।',
    });
    return;
  }

  const authHeader = req.headers.authorization;
  if (!authHeader || !authHeader.startsWith('Bearer ')) {
    res.status(401).json({
      error: 'AI ব্যবহার করতে অনুগ্রহ করে আপনার Google অ্যাকাউন্ট দিয়ে সাইন-ইন করুন।',
    });
    return;
  }

  const token = authHeader.slice('Bearer '.length).trim();
  if (!token) {
    res.status(401).json({
      error: 'বৈধ সাইন-ইন টোকেন পাওয়া যায়নি। অনুগ্রহ করে আবার সাইন-ইন করুন।',
    });
    return;
  }

  try {
    const decoded = await getAuth(adminApp).verifyIdToken(token);
    if (isRateLimited(decoded.uid)) {
      res.status(429).json({
        error: 'অনুরোধের সীমা অতিক্রম করেছে। অনুগ্রহ করে ১ মিনিট পর আবার চেষ্টা করুন।',
      });
      return;
    }
    req.userUid = decoded.uid;
    next();
  } catch {
    res.status(401).json({
      error: 'সাইন-ইন মেয়াদ শেষ হয়েছে বা টোকেন সঠিক নয়। অনুগ্রহ করে আবার সাইন-ইন করুন।',
    });
  }
}

function resolveGeminiApiKey(): string {
  const existing = process.env.GEMINI_API_KEY?.trim();
  if (existing) return existing;
  try {
    const envPath = path.resolve(__dirname, '.env');
    if (fs.existsSync(envPath) && typeof process.loadEnvFile === 'function') {
      process.loadEnvFile(envPath);
    }
  } catch {
    // Ignore optional .env reload issues
  }
  return process.env.GEMINI_API_KEY?.trim() ?? '';
}

function getGeminiClient(): GoogleGenAI {
  const apiKey = resolveGeminiApiKey();
  if (!apiKey) {
    throw new Error(
      'সার্ভারে Gemini API কী কনফিগার করা নেই। Settings > Secrets প্যানেলে GEMINI_API_KEY যোগ করুন অথবা অফলাইন মোড ব্যবহার করুন।',
    );
  }
  return new GoogleGenAI({
    apiKey,
    httpOptions: {
      headers: {
        'User-Agent': 'aistudio-build',
      },
    },
  });
}

function sleep(ms: number): Promise<void> {
  return new Promise((resolve) => setTimeout(resolve, ms));
}

function isRetryableOrFallbackError(err: unknown): boolean {
  const raw = err instanceof Error ? err.message : String(err);
  const status = (err as { status?: number; code?: number })?.status ??
    (err as { status?: number; code?: number })?.code;
  if (status === 503 || status === 429 || status === 500 || status === 502 || status === 404) {
    return true;
  }
  const lower = raw.toLowerCase();
  return (
    lower.includes('503') ||
    lower.includes('unavailable') ||
    lower.includes('high demand') ||
    lower.includes('overloaded') ||
    lower.includes('429') ||
    lower.includes('resource_exhausted') ||
    lower.includes('404') ||
    lower.includes('not_found') ||
    lower.includes('econnreset') ||
    lower.includes('etimedout')
  );
}

async function generateWithRetryAndFallback(
  ai: GoogleGenAI,
  buildParams: (model: string) => GenerateContentParameters,
): Promise<{ response: GenerateContentResponse; modelUsed: string }> {
  const plan: Array<{ model: string; delayBeforeMs: number }> = [
    { model: PRIMARY_MODEL_ID, delayBeforeMs: 0 },
    { model: PRIMARY_MODEL_ID, delayBeforeMs: 900 + Math.floor(Math.random() * 300) },
    { model: FALLBACK_MODEL_ID, delayBeforeMs: 1200 + Math.floor(Math.random() * 400) },
  ];

  let lastError: unknown;
  for (const step of plan) {
    if (step.delayBeforeMs > 0) {
      await sleep(step.delayBeforeMs);
    }
    try {
      const response = await ai.models.generateContent(buildParams(step.model));
      return { response, modelUsed: step.model };
    } catch (err) {
      lastError = err;
      if (!isRetryableOrFallbackError(err)) {
        throw err;
      }
    }
  }
  throw lastError;
}

function mapGeminiError(err: unknown): { status: number; message: string } {
  const msg = err instanceof Error ? err.message : String(err);
  if (msg.includes('GEMINI_API_KEY')) {
    return { status: 503, message: msg };
  }
  if (
    msg.includes('503') ||
    msg.toLowerCase().includes('unavailable') ||
    msg.toLowerCase().includes('high demand') ||
    msg.toLowerCase().includes('overloaded')
  ) {
    return {
      status: 503,
      message:
        'এই মুহূর্তে Gemini সার্ভারে অতিরিক্ত চাপ (503) রয়েছে। অনুগ্রহ করে কিছুক্ষণ পর আবার চেষ্টা করুন।',
    };
  }
  if (
    msg.includes('403') ||
    msg.includes('PERMISSION_DENIED') ||
    msg.includes('API_KEY_INVALID') ||
    msg.includes('400')
  ) {
    return {
      status: 400,
      message: 'Gemini API কী যাচাই করা যায়নি। Settings > Secrets প্যানেলে আপনার API কী পরীক্ষা করুন।',
    };
  }
  if (msg.includes('429') || msg.includes('RESOURCE_EXHAUSTED')) {
    return {
      status: 429,
      message: 'অনুরোধের সীমা অতিক্রম করেছে (429)। অনুগ্রহ করে কিছুক্ষণ পর আবার চেষ্টা করুন।',
    };
  }
  if (msg.includes('404') || msg.includes('NOT_FOUND')) {
    return {
      status: 404,
      message: 'নির্বাচিত Gemini মডেল পাওয়া যায়নি।',
    };
  }
  return {
    status: 500,
    message: msg || 'AI অনুরোধ প্রক্রিয়ায় ত্রুটি হয়েছে। অনুগ্রহ করে আবার চেষ্টা করুন।',
  };
}

function cleanInputText(val: unknown, maxLen = 500): string {
  return typeof val === 'string' ? val.trim().slice(0, maxLen) : '';
}

function cleanStringArray(val: unknown, maxItems = 25, maxItemLen = 180): string[] {
  if (!Array.isArray(val)) return [];
  return val
    .filter((x): x is string => typeof x === 'string')
    .map((x) => x.trim().slice(0, maxItemLen))
    .filter((x) => x.length > 0)
    .slice(0, maxItems);
}

function parseGeminiJsonArray<T>(rawText: string | undefined): T[] {
  let cleaned = (rawText ?? '').trim();
  if (!cleaned) return [];
  cleaned = cleaned.replace(/^```(?:json)?\s*/i, '').replace(/\s*```$/i, '').trim();
  try {
    const parsed = JSON.parse(cleaned) as unknown;
    if (Array.isArray(parsed)) return parsed as T[];
    if (parsed && typeof parsed === 'object') {
      const obj = parsed as Record<string, unknown>;
      for (const val of Object.values(obj)) {
        if (Array.isArray(val)) return val as T[];
      }
    }
  } catch {
    const startIdx = cleaned.indexOf('[');
    const endIdx = cleaned.lastIndexOf(']');
    if (startIdx >= 0 && endIdx > startIdx) {
      try {
        const sliced = JSON.parse(cleaned.slice(startIdx, endIdx + 1)) as unknown;
        if (Array.isArray(sliced)) return sliced as T[];
      } catch {
        return [];
      }
    }
  }
  return [];
}

async function startServer() {
  const app = express();
  app.use(express.json({ limit: '1mb' }));

  // Check server-side Gemini availability
  app.get('/api/ai/status', (_req: Request, res: Response) => {
    const aiConfigured = Boolean(resolveGeminiApiKey());
    res.json({ aiConfigured });
  });

  // Test Gemini connectivity (Authenticated)
  app.post('/api/ai/ping', requireFirebaseAuth, async (_req: AuthedRequest, res: Response) => {
    try {
      const ai = getGeminiClient();
      const { response, modelUsed } = await generateWithRetryAndFallback(ai, (model) => ({
        model,
        contents: 'Reply with OK',
      }));
      const text = (response.text ?? '').trim();
      if (!text) {
        res.status(502).json({ error: 'Gemini থেকে খালি উত্তর পাওয়া গেছে।' });
        return;
      }
      res.json({ message: `সংযোগ সফল! Google Gemini (${modelUsed}) কার্যকর রয়েছে।` });
    } catch (err) {
      const mapped = mapGeminiError(err);
      res.status(mapped.status).json({ error: mapped.message });
    }
  });

  // Daily study strategy insight (Authenticated)
  app.post(
    '/api/ai/daily-insight',
    requireFirebaseAuth,
    async (req: AuthedRequest, res: Response) => {
      try {
        const localProgressSummary = cleanInputText(
          (req.body as { localProgressSummary?: unknown })?.localProgressSummary,
          2500,
        );
        if (!localProgressSummary) {
          res.status(400).json({ error: 'পড়াশোনার সারাংশ তথ্য পাওয়া যায়নি।' });
          return;
        }

        const ai = getGeminiClient();
        const prompt = `বাংলাদেশের একজন HSC ব্যবসায় শিক্ষা শিক্ষার্থীর আজকের পড়াশোনার অবস্থা নিচে দেওয়া হলো:
${localProgressSummary}

এই তথ্যের ভিত্তিতে ৩-৪টি সংক্ষিপ্ত, বাস্তবসম্মত বাংলা পরামর্শ দিন—আজ কীভাবে অধ্যায়গুলো ভাগ করে পড়লে ভালো হবে। কোনো স্টাডি টাইমার বা পমোডোরো ঘড়ির পরামর্শ দেবেন না, শুধু বিষয়ভিত্তিক পড়া ও রিভিশনের কৌশল দিন।`;

        const { response } = await generateWithRetryAndFallback(ai, (model) => ({
          model,
          contents: prompt,
          config: {
            systemInstruction:
              'You are a helpful academic study assistant for HSC Business Studies students in Bangladesh. Respond concisely in natural Bengali.',
          },
        }));
        const text = (response.text ?? '').trim();
        if (!text) {
          res.status(502).json({ error: 'AI থেকে কোনো উত্তর পাওয়া যায়নি।' });
          return;
        }
        res.json({ text });
      } catch (err) {
        const mapped = mapGeminiError(err);
        res.status(mapped.status).json({ error: mapped.message });
      }
    },
  );

  // Chapter explanation & note draft (Authenticated)
  app.post(
    '/api/ai/chapter-draft',
    requireFirebaseAuth,
    async (req: AuthedRequest, res: Response) => {
      try {
        const body = req.body as Record<string, unknown>;
        const subjectName = cleanInputText(body?.subjectName, 160);
        const paperLabel = cleanInputText(body?.paperLabel, 80);
        const chapterTitle = cleanInputText(body?.chapterTitle, 200);
        const existingTopics = cleanStringArray(body?.existingTopics);

        const topicContext =
          existingTopics.length > 0 ? existingTopics.join(', ') : 'কোনো টপিক তালিকাভুক্ত নেই';

        const ai = getGeminiClient();
        const prompt = `আপনি বাংলাদেশের HSC (ব্যবসায় শিক্ষা / একাদশ-দ্বাদশ শ্রেণি) শিক্ষার্থীদের জন্য সহজ বাংলায় নোট তৈরিতে সাহায্য করছেন।
বিষয়: ${subjectName} (${paperLabel})
অধ্যায়: ${chapterTitle}
উল্লিখিত টপিক: ${topicContext}

অনুগ্রহ করে নিচের কাঠামো অনুযায়ী সংক্ষিপ্ত ও পরীক্ষার উপযোগী অধ্যয়ন নোট বাংলায় লিখুন:
১. মূল ধারণা (২-৩ বাক্যে)
২. গুরুত্বপূর্ণ পয়েন্ট ও সূত্র/নীতি (বুলেট আকারে ৪-৫টি)
৩. সৃজনশীল পরীক্ষার জন্য কৌশল বা মনে রাখার টিপস (২টি)

সতর্কতা: কোনো অনুমাননির্ভর অপ্রমাণিত বোর্ড নির্দেশনা বা ভুয়া তথ্য দেবেন না।`;

        const { response } = await generateWithRetryAndFallback(ai, (model) => ({
          model,
          contents: prompt,
        }));
        const text = (response.text ?? '').trim();
        if (!text) {
          res.status(502).json({ error: 'AI নোট খসড়া তৈরি করা যায়নি।' });
          return;
        }
        res.json({ text });
      } catch (err) {
        const mapped = mapGeminiError(err);
        res.status(mapped.status).json({ error: mapped.message });
      }
    },
  );

  // Syllabus topic draft review (Authenticated)
  app.post(
    '/api/ai/syllabus-draft',
    requireFirebaseAuth,
    async (req: AuthedRequest, res: Response) => {
      try {
        const body = req.body as Record<string, unknown>;
        const subjectName = cleanInputText(body?.subjectName, 160);
        const paperLabel = cleanInputText(body?.paperLabel, 80);
        const chapterHint = cleanInputText(body?.chapterHint, 250);

        const ai = getGeminiClient();
        const prompt = `Bangladesh HSC level subject: ${subjectName} (${paperLabel}).
Chapter / Area requested: ${chapterHint}.
Provide 3 to 5 concise study topics and subtopics in natural Bengali for student review.
IMPORTANT: Never invent fake official NCTB circular numbers or claim guaranteed board syllabus status.`;

        const { response } = await generateWithRetryAndFallback(ai, (model) => ({
          model,
          contents: prompt,
          config: {
            responseMimeType: 'application/json',
            responseSchema: {
              type: Type.ARRAY,
              items: {
                type: Type.OBJECT,
                properties: {
                  titleBn: { type: Type.STRING },
                  subtopicsText: { type: Type.STRING },
                },
                required: ['titleBn', 'subtopicsText'],
              },
            },
          },
        }));

        const parsed = parseGeminiJsonArray<{
          titleBn?: string;
          subtopicsText?: string;
        }>(response.text);
        const items = parsed
          .filter((x) => x.titleBn && x.titleBn.trim().length > 0)
          .map((x) => ({
            titleBn: x.titleBn!.trim(),
            subtopicsText: (x.subtopicsText ?? '').trim(),
          }));

        if (items.length === 0) {
          res.status(502).json({ error: 'কোনো খসড়া টপিক তৈরি হয়নি।' });
          return;
        }
        res.json({ items });
      } catch (err) {
        const mapped = mapGeminiError(err);
        res.status(mapped.status).json({ error: mapped.message });
      }
    },
  );

  // Missing chapter suggestions (Authenticated)
  app.post(
    '/api/ai/chapter-suggestions',
    requireFirebaseAuth,
    async (req: AuthedRequest, res: Response) => {
      try {
        const body = req.body as Record<string, unknown>;
        const subjectName = cleanInputText(body?.subjectName, 160);
        const paperLabel = cleanInputText(body?.paperLabel, 80);
        const existingList = cleanStringArray(body?.existingChapterTitles, 30, 180);
        const hint = cleanInputText(body?.hint, 250);

        const existingText = existingList.length > 0 ? existingList.join('; ') : 'None yet';
        const extraHint =
          hint.length > 0 ? hint : 'Suggest next logical chapters for HSC preparation';

        const normalizedExisting = new Set(
          existingList.map((raw) => {
            const idx = raw.indexOf('. ');
            return (idx >= 0 ? raw.slice(idx + 2) : raw).trim().toLowerCase();
          }),
        );

        const ai = getGeminiClient();
        const prompt = `Bangladesh HSC level subject: ${subjectName} (${paperLabel}).
Already added chapters (do NOT repeat these): ${existingText}.
Student focus/hint: ${extraHint}.
Suggest 3 to 5 missing study chapters in natural Bengali for student review.
IMPORTANT: Never invent fake official NCTB circular numbers or claim guaranteed board syllabus status.`;

        const { response } = await generateWithRetryAndFallback(ai, (model) => ({
          model,
          contents: prompt,
          config: {
            responseMimeType: 'application/json',
            responseSchema: {
              type: Type.ARRAY,
              items: {
                type: Type.OBJECT,
                properties: {
                  chapterNumber: { type: Type.INTEGER },
                  titleBn: { type: Type.STRING },
                  summaryBn: { type: Type.STRING },
                },
                required: ['chapterNumber', 'titleBn', 'summaryBn'],
              },
            },
          },
        }));

        const parsed = parseGeminiJsonArray<{
          chapterNumber?: number;
          titleBn?: string;
          summaryBn?: string;
        }>(response.text);

        const items = parsed
          .filter((x) => {
            const title = (x.titleBn ?? '').trim();
            return title.length > 0 && !normalizedExisting.has(title.toLowerCase());
          })
          .map((x, idx) => ({
            chapterNumber: Math.max(1, Number(x.chapterNumber) || idx + 1),
            titleBn: x.titleBn!.trim(),
            summaryBn: (x.summaryBn ?? '').trim(),
          }));

        if (items.length === 0) {
          res.status(502).json({ error: 'নতুন কোনো অনুপস্থিত অধ্যায় পাওয়া যায়নি।' });
          return;
        }
        res.json({ items });
      } catch (err) {
        const mapped = mapGeminiError(err);
        res.status(mapped.status).json({ error: mapped.message });
      }
    },
  );

  // Flashcard drafts (Authenticated)
  app.post(
    '/api/ai/flashcards',
    requireFirebaseAuth,
    async (req: AuthedRequest, res: Response) => {
      try {
        const body = req.body as Record<string, unknown>;
        const subjectName = cleanInputText(body?.subjectName, 160);
        const paperLabel = cleanInputText(body?.paperLabel, 80);
        const chapterTitle = cleanInputText(body?.chapterTitle, 200);
        const existingTopics = cleanStringArray(body?.existingTopics);

        const topicsContext =
          existingTopics.length > 0 ? existingTopics.join(', ') : 'সাধারণ বিষয়বস্তু';

        const ai = getGeminiClient();
        const prompt = `Bangladesh HSC student studying: ${subjectName} (${paperLabel}) - Chapter: ${chapterTitle}.
Topics: ${topicsContext}.
Create 4 concise Bengali active-recall study flashcards (definition, formula, key difference, or principle).
IMPORTANT: Never invent fake official NCTB circular numbers or claim guaranteed board exam questions.`;

        const { response } = await generateWithRetryAndFallback(ai, (model) => ({
          model,
          contents: prompt,
          config: {
            responseMimeType: 'application/json',
            responseSchema: {
              type: Type.ARRAY,
              items: {
                type: Type.OBJECT,
                properties: {
                  frontText: { type: Type.STRING },
                  backText: { type: Type.STRING },
                },
                required: ['frontText', 'backText'],
              },
            },
          },
        }));

        const parsed = parseGeminiJsonArray<{
          frontText?: string;
          backText?: string;
        }>(response.text);
        const items = parsed
          .filter((x) => x.frontText?.trim() && x.backText?.trim())
          .map((x) => ({
            frontText: x.frontText!.trim(),
            backText: x.backText!.trim(),
          }));

        if (items.length === 0) {
          res.status(502).json({ error: 'কোনো খসড়া ফ্ল্যাশকার্ড তৈরি হয়নি।' });
          return;
        }
        res.json({ items });
      } catch (err) {
        const mapped = mapGeminiError(err);
        res.status(mapped.status).json({ error: mapped.message });
      }
    },
  );

  // Practice questions (MCQ / CQ) drafts (Authenticated)
  app.post(
    '/api/ai/practice-questions',
    requireFirebaseAuth,
    async (req: AuthedRequest, res: Response) => {
      try {
        const body = req.body as Record<string, unknown>;
        const subjectName = cleanInputText(body?.subjectName, 160);
        const paperLabel = cleanInputText(body?.paperLabel, 80);
        const chapterTitle = cleanInputText(body?.chapterTitle, 200);
        const type = body?.questionType === 'CQ' ? 'CQ' : 'MCQ';
        const existingTopics = cleanStringArray(body?.existingTopics);

        const topicsContext =
          existingTopics.length > 0 ? existingTopics.join(', ') : chapterTitle;

        const prompt =
          type === 'CQ'
            ? `Bangladesh HSC practice Creative Question (সৃজনশীল প্রশ্ন - CQ) for ${subjectName} (${paperLabel}), Chapter: ${chapterTitle}.
Topics: ${topicsContext}.
Create 2 HSC-style Bengali CQ items (উদ্দীপক ও ক, খ, গ, ঘ প্রশ্ন + সংক্ষিপ্ত মূল সমাধান নির্দেশিকা) for practice review.
Put the full উদ্দীপক + ক, খ, গ, ঘ in promptText, and put the solution outline in explanationText.
IMPORTANT: Do NOT invent fake official NCTB board year citations.`
            : `Bangladesh HSC practice MCQ for ${subjectName} (${paperLabel}), Chapter: ${chapterTitle}.
Topics: ${topicsContext}.
Create 4 clear Bengali multiple-choice questions for practice review.
Note: correctAnswer MUST be strictly one of "A", "B", "C", or "D".
IMPORTANT: Do NOT invent fake official NCTB board year citations.`;

        const ai = getGeminiClient();
        const { response } = await generateWithRetryAndFallback(ai, (model) => ({
          model,
          contents: prompt,
          config: {
            responseMimeType: 'application/json',
            responseSchema: {
              type: Type.ARRAY,
              items: {
                type: Type.OBJECT,
                properties: {
                  promptText: { type: Type.STRING },
                  optionA: { type: Type.STRING },
                  optionB: { type: Type.STRING },
                  optionC: { type: Type.STRING },
                  optionD: { type: Type.STRING },
                  correctAnswer: { type: Type.STRING },
                  explanationText: { type: Type.STRING },
                },
                required: [
                  'promptText',
                  'optionA',
                  'optionB',
                  'optionC',
                  'optionD',
                  'correctAnswer',
                  'explanationText',
                ],
              },
            },
          },
        }));

        const parsed = parseGeminiJsonArray<{
          promptText?: string;
          optionA?: string;
          optionB?: string;
          optionC?: string;
          optionD?: string;
          correctAnswer?: string;
          explanationText?: string;
        }>(response.text);

        const items = parsed
          .filter((x) => x.promptText && x.promptText.trim().length > 0)
          .map((x) => {
            const rawAns = (x.correctAnswer ?? '').trim();
            let normalizedAns = rawAns;
            if (type === 'MCQ') {
              const upper = rawAns.toUpperCase();
              if (upper.startsWith('A') || rawAns.startsWith('ক')) normalizedAns = 'A';
              else if (upper.startsWith('B') || rawAns.startsWith('খ')) normalizedAns = 'B';
              else if (upper.startsWith('C') || rawAns.startsWith('গ')) normalizedAns = 'C';
              else if (upper.startsWith('D') || rawAns.startsWith('ঘ')) normalizedAns = 'D';
              else normalizedAns = 'A';
            }
            return {
              questionType: type,
              promptText: x.promptText!.trim(),
              optionA: (x.optionA ?? '').trim(),
              optionB: (x.optionB ?? '').trim(),
              optionC: (x.optionC ?? '').trim(),
              optionD: (x.optionD ?? '').trim(),
              correctAnswer: normalizedAns,
              explanationText: (x.explanationText ?? '').trim(),
            };
          });

        if (items.length === 0) {
          res.status(502).json({ error: 'কোনো খসড়া প্রশ্ন তৈরি হয়নি।' });
          return;
        }
        res.json({ items });
      } catch (err) {
        const mapped = mapGeminiError(err);
        res.status(mapped.status).json({ error: mapped.message });
      }
    },
  );

  if (process.env.NODE_ENV !== 'production') {
    const { createServer: createViteServer } = await import('vite');
    const vite = await createViteServer({
      server: { middlewareMode: true, hmr: false },
      appType: 'spa',
    });
    app.use(vite.middlewares);
  } else {
    const distPath = path.resolve(__dirname, 'dist');
    app.use(express.static(distPath));
    app.get('*', (_req: Request, res: Response) => {
      res.sendFile(path.join(distPath, 'index.html'));
    });
  }

  app.listen(PORT, '0.0.0.0', () => {
    console.log(`StudyHub server listening on http://0.0.0.0:${PORT}`);
  });
}

startServer().catch((err) => {
  console.error('Failed to start StudyHub server:', err);
  process.exit(1);
});
