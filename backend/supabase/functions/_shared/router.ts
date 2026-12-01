import { notFound, routeSegments, serve } from "./http.ts";

export type Params = Record<string, string>;

export type Endpoint = {
  method: "GET" | "PUT" | "POST" | "DELETE";
  path: string;
  handler: (req: Request, params: Params) => Promise<Response>;
};

function match(pattern: string, segments: string[]): Params | null {
  const parts = pattern.split("/").filter((it) => it.length > 0);
  if (parts.length !== segments.length) {
    return null;
  }
  const params: Params = {};
  for (let index = 0; index < parts.length; index++) {
    const part = parts[index];
    if (part.startsWith(":")) {
      params[part.slice(1)] = decodeURIComponent(segments[index]);
    } else if (part !== segments[index]) {
      return null;
    }
  }
  return params;
}

export function serveEndpoints(functionName: string, endpoints: Endpoint[]) {
  serve(async (req) => {
    const segments = [functionName, ...routeSegments(req, functionName)];
    for (const endpoint of endpoints) {
      const params = endpoint.method === req.method ? match(endpoint.path, segments) : null;
      if (params) {
        return endpoint.handler(req, params);
      }
    }
    throw notFound();
  });
}
