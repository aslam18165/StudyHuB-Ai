const AI_CACHE_STORAGE_KEY = 'studyhub_ai_cache_v1';
const MAX_CACHE_ENTRIES = 80;
const CACHE_TTL_MS = 7 * 24 * 60 * 60 * 1000; // 7 days

interface CacheRecord {
  key: string;
  uid: string;
  cachedAt: number;
  value: unknown;
}

function readCacheStore(): CacheRecord[] {
  try {
    const raw = localStorage.getItem(AI_CACHE_STORAGE_KEY);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    if (!Array.isArray(parsed)) {
      localStorage.removeItem(AI_CACHE_STORAGE_KEY);
      return [];
    }
    const now = Date.now();
    return parsed.filter(
      (item): item is CacheRecord =>
        Boolean(item) &&
        typeof item === 'object' &&
        typeof item.key === 'string' &&
        typeof item.uid === 'string' &&
        typeof item.cachedAt === 'number' &&
        item.value !== undefined &&
        item.value !== null &&
        now - item.cachedAt <= CACHE_TTL_MS,
    );
  } catch {
    try {
      localStorage.removeItem(AI_CACHE_STORAGE_KEY);
    } catch {
      // Ignore storage errors
    }
    return [];
  }
}

function writeCacheStore(records: CacheRecord[]): void {
  try {
    const trimmed = [...records]
      .sort((a, b) => b.cachedAt - a.cachedAt)
      .slice(0, MAX_CACHE_ENTRIES);
    localStorage.setItem(AI_CACHE_STORAGE_KEY, JSON.stringify(trimmed));
  } catch {
    // Ignore localStorage quota errors
  }
}

function stableHash(input: string): string {
  let hash = 5381;
  for (let i = 0; i < input.length; i += 1) {
    hash = ((hash << 5) + hash + input.charCodeAt(i)) | 0;
  }
  return Math.abs(hash).toString(36);
}

function buildCacheKey(uid: string, taskType: string, context: string): string {
  return `${uid}:${taskType}:${stableHash(context.trim())}`;
}

export function getCachedAiValue<T>(
  uid: string | undefined,
  taskType: string,
  context: string,
): T | null {
  if (!uid) return null;
  const key = buildCacheKey(uid, taskType, context);
  const store = readCacheStore();
  const match = store.find((r) => r.key === key);
  return match ? (match.value as T) : null;
}

export function getCachedAiArray<T>(
  uid: string | undefined,
  taskType: string,
  context: string,
  isValidItem?: (item: unknown) => item is T,
): T[] | null {
  if (!uid) return null;
  const key = buildCacheKey(uid, taskType, context);
  const store = readCacheStore();
  const match = store.find((r) => r.key === key);
  if (!match) return null;

  if (!Array.isArray(match.value)) {
    // Auto-evict corrupted non-array cache record
    writeCacheStore(store.filter((r) => r.key !== key));
    return null;
  }

  const validItems = isValidItem
    ? match.value.filter((item): item is T => isValidItem(item))
    : (match.value as T[]);

  if (validItems.length === 0) {
    writeCacheStore(store.filter((r) => r.key !== key));
    return null;
  }

  return validItems;
}

export function setCachedAiValue<T>(
  uid: string | undefined,
  taskType: string,
  context: string,
  value: T,
): void {
  if (!uid) return;
  if (value === undefined || value === null) return;
  if (Array.isArray(value) && value.length === 0) return;

  const key = buildCacheKey(uid, taskType, context);
  const store = readCacheStore().filter((r) => r.key !== key);
  store.unshift({
    key,
    uid,
    cachedAt: Date.now(),
    value,
  });
  writeCacheStore(store);
}

export function clearCachedAiValuesForUser(uid: string | undefined): void {
  if (!uid) return;
  const store = readCacheStore().filter((r) => r.uid !== uid);
  writeCacheStore(store);
}

export function clearAllAiCache(): void {
  try {
    localStorage.removeItem(AI_CACHE_STORAGE_KEY);
  } catch {
    // Ignore storage errors
  }
}

export function countCachedAiValuesForUser(uid: string | undefined): number {
  if (!uid) return 0;
  return readCacheStore().filter((r) => r.uid === uid).length;
}
