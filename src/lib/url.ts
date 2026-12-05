const DEFAULT_APP_URL = "http://localhost:3000";

export function getAppBaseUrl(fallback?: string): string {
  const configured = process.env.NEXT_PUBLIC_APP_URL?.trim();
  if (configured) {
    return configured.replace(/\/+$/, "");
  }
  return (fallback ?? DEFAULT_APP_URL).replace(/\/+$/, "");
}

export function absoluteUrl(path: string, fallback?: string): string {
  return `${getAppBaseUrl(fallback)}${path.startsWith("/") ? path : `/${path}`}`;
}
