import { JwtClaims } from './auth.models';

export function decodeJwtPayload(token: string): JwtClaims | null {
  try {
    const parts = token.split('.');
    if (parts.length !== 3) {
      return null;
    }
    const base64Url = parts[1];
    const base64 = base64Url.replace(/-/g, '+').replace(/_/g, '/');
    const padded = base64.padEnd(base64.length + ((4 - (base64.length % 4)) % 4), '=');
    const decoded = atob(padded);
    return JSON.parse(decoded) as JwtClaims;
  } catch {
    return null;
  }
}

export function getTokenExpirationMs(token: string): number | null {
  const claims = decodeJwtPayload(token);
  if (typeof claims?.exp !== 'number') {
    return null;
  }
  return claims.exp * 1000;
}

export function isTokenExpired(token: string, skewMs = 5000): boolean {
  const expMs = getTokenExpirationMs(token);
  if (expMs === null) {
    return true;
  }
  return Date.now() >= expMs - skewMs;
}
