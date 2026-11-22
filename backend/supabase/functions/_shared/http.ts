export type ErrorCode = "UNAUTHORIZED" | "FORBIDDEN" | "NOT_FOUND" | "VALIDATION_FAILED" | "CONFLICT" | "INTERNAL";

const statusFor: Record<ErrorCode, number> = {
  UNAUTHORIZED: 401,
  FORBIDDEN: 403,
  NOT_FOUND: 404,
  VALIDATION_FAILED: 422,
  CONFLICT: 409,
  INTERNAL: 500,
};

export class ApiError extends Error {
  constructor(readonly code: ErrorCode, message: string, readonly field: string | null = null) {
    super(message);
  }
}

export const notFound = (message = "Not found.") => new ApiError("NOT_FOUND", message);

export const invalid = (field: string | null, message: string) => new ApiError("VALIDATION_FAILED", message, field);

export function json(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { "Content-Type": "application/json; charset=utf-8" },
  });
}

function errorResponse(error: ApiError): Response {
  return json({ code: error.code, message: error.message, field: error.field }, statusFor[error.code]);
}

export function routeSegments(req: Request, functionName: string): string[] {
  const segments = new URL(req.url).pathname.split("/").filter((it) => it.length > 0);
  const start = segments.indexOf(functionName);
  return start === -1 ? segments : segments.slice(start + 1);
}

export async function readJson(req: Request): Promise<Record<string, unknown>> {
  try {
    const body = await req.json();
    if (body === null || typeof body !== "object" || Array.isArray(body)) {
      throw invalid(null, "The body must be a JSON object.");
    }
    return body as Record<string, unknown>;
  } catch (error) {
    if (error instanceof ApiError) {
      throw error;
    }
    throw invalid(null, "The body must be valid JSON.");
  }
}

export function serve(handler: (req: Request) => Promise<Response>) {
  Deno.serve(async (req) => {
    try {
      return await handler(req);
    } catch (error) {
      if (error instanceof ApiError) {
        return errorResponse(error);
      }
      console.error(error);
      return errorResponse(new ApiError("INTERNAL", "Something went wrong."));
    }
  });
}
