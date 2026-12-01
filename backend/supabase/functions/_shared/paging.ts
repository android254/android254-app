import { invalid } from "./http.ts";

export type Page = { limit: number; offset: number };

export function readPage(params: URLSearchParams, maxLimit: number, defaultLimit = 20): Page {
  return { limit: pageSize(params.get("limit"), maxLimit, defaultLimit), offset: pageOffset(params.get("cursor")) };
}

export function nextCursor(page: Page, fetched: number): string | null {
  return fetched > page.limit ? btoa(String(page.offset + page.limit)) : null;
}

function pageSize(value: string | null, maxLimit: number, defaultLimit: number): number {
  if (value === null) {
    return defaultLimit;
  }
  const limit = Number(value);
  if (!Number.isInteger(limit) || limit < 1 || limit > maxLimit) {
    throw invalid("limit", `limit must be between 1 and ${maxLimit}.`);
  }
  return limit;
}

function pageOffset(cursor: string | null): number {
  if (cursor === null || cursor.length === 0) {
    return 0;
  }
  const offset = decodeCursor(cursor);
  if (offset === null) {
    throw invalid("cursor", "The cursor is not valid.");
  }
  return offset;
}

function decodeCursor(cursor: string): number | null {
  try {
    const offset = Number(atob(cursor));
    return Number.isInteger(offset) && offset >= 0 ? offset : null;
  } catch {
    return null;
  }
}
