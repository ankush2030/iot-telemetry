import { Injectable, computed, effect, signal } from '@angular/core';

export type ThemeMode = 'light' | 'dark' | 'system';

const THEME_STORAGE_KEY = 'iot-theme-mode';

@Injectable({ providedIn: 'root' })
export class ThemeService {
  private readonly _mode = signal<ThemeMode>(this.readStoredMode());
  private readonly _systemDark = signal<boolean>(this.readSystemPrefersDark());

  readonly mode = this._mode.asReadonly();
  readonly effectiveTheme = computed<'light' | 'dark'>(() => {
    const current = this._mode();
    if (current === 'system') {
      return this._systemDark() ? 'dark' : 'light';
    }
    return current;
  });

  constructor() {
    this.listenToSystemTheme();
    effect(() => {
      this.applyColorScheme(this._mode());
    });
  }

  setMode(mode: ThemeMode): void {
    this._mode.set(mode);
    try {
      localStorage.setItem(THEME_STORAGE_KEY, mode);
    } catch {
      // Ignore storage errors
    }
  }

  private applyColorScheme(mode: ThemeMode): void {
    if (typeof document === 'undefined') {
      return;
    }
    document.documentElement.style.colorScheme =
      mode === 'system' ? 'light dark' : mode;
  }

  private readStoredMode(): ThemeMode {
    try {
      const value = localStorage.getItem(THEME_STORAGE_KEY);
      if (value === 'light' || value === 'dark' || value === 'system') {
        return value;
      }
    } catch {
      // Ignore storage errors
    }
    return 'system';
  }

  private readSystemPrefersDark(): boolean {
    if (typeof window === 'undefined' || !window.matchMedia) {
      return false;
    }
    return window.matchMedia('(prefers-color-scheme: dark)').matches;
  }

  private listenToSystemTheme(): void {
    if (typeof window === 'undefined' || !window.matchMedia) {
      return;
    }
    const mediaQuery = window.matchMedia('(prefers-color-scheme: dark)');
    mediaQuery.addEventListener('change', (event) => {
      this._systemDark.set(event.matches);
    });
  }
}
