import { Injectable } from '@angular/core';

const TOKEN_STORAGE_KEY = 'iot_telemetry_access_token';

@Injectable({ providedIn: 'root' })
export class TokenStorage {
  getToken(): string | null {
    try {
      return localStorage.getItem(TOKEN_STORAGE_KEY);
    } catch {
      return null;
    }
  }

  setToken(token: string): void {
    try {
      localStorage.setItem(TOKEN_STORAGE_KEY, token);
    } catch {
      // Ignore storage quota / privacy mode errors
    }
  }

  clear(): void {
    try {
      localStorage.removeItem(TOKEN_STORAGE_KEY);
    } catch {
      // Ignore storage errors
    }
  }
}
