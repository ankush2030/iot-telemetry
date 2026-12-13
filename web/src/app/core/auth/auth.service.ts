import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Router } from '@angular/router';
import { Observable, catchError, firstValueFrom, switchMap, tap, throwError } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  ChangePasswordRequest,
  CurrentUser,
  LoginRequest,
  LoginResponse,
} from './auth.models';
import { getTokenExpirationMs, isTokenExpired } from './jwt.util';
import { TokenStorage } from './token.storage';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private readonly snackBar = inject(MatSnackBar);
  private readonly tokenStorage = inject(TokenStorage);

  private readonly _currentUser = signal<CurrentUser | null>(null);
  private expiryTimerId: ReturnType<typeof setTimeout> | null = null;

  readonly currentUser = this._currentUser.asReadonly();
  readonly isLoggedIn = computed(() => this._currentUser() !== null);
  readonly userType = computed(() => this._currentUser()?.userType ?? null);
  readonly mustChangePassword = computed(() => this._currentUser()?.mustChangePassword ?? false);

  async init(): Promise<void> {
    const token = this.tokenStorage.getToken();
    if (!token || isTokenExpired(token)) {
      this.tokenStorage.clear();
      this._currentUser.set(null);
      return;
    }

    this.scheduleAutoLogout(token);
    try {
      await firstValueFrom(this.loadMe());
    } catch {
      this.clearSessionState();
    }
  }

  login(request: LoginRequest): Observable<CurrentUser> {
    return this.http
      .post<LoginResponse>(`${environment.apiBaseUrl}/auth/login`, request)
      .pipe(
        tap((response) => {
          this.tokenStorage.setToken(response.accessToken);
          this.scheduleAutoLogout(response.accessToken);
        }),
        switchMap(() => this.loadMe()),
        catchError((error) => {
          this.clearSessionState();
          return throwError(() => error);
        }),
      );
  }

  loadMe(): Observable<CurrentUser> {
    return this.http
      .get<CurrentUser>(`${environment.apiBaseUrl}/auth/me`)
      .pipe(tap((user) => this._currentUser.set(user)));
  }

  changePassword(request: ChangePasswordRequest): Observable<void> {
    return this.http.post<void>(`${environment.apiBaseUrl}/auth/change-password`, request);
  }

  logout(redirectToLogin = true, returnUrl?: string): void {
    this.clearSessionState();
    if (redirectToLogin) {
      const cleanReturnUrl =
        returnUrl && !returnUrl.startsWith('/login') ? returnUrl : undefined;
      void this.router.navigate(['/login'], {
        queryParams: cleanReturnUrl ? { returnUrl: cleanReturnUrl } : undefined,
      });
    }
  }

  hasAuthority(code: string): boolean {
    const user = this._currentUser();
    if (!user) {
      return false;
    }
    return user.authorities.includes(code);
  }

  hasAnyAuthority(...codes: string[]): boolean {
    const user = this._currentUser();
    if (!user) {
      return false;
    }
    return codes.some((code) => user.authorities.includes(code));
  }

  homeRoute(): string {
    const user = this._currentUser();
    if (!user) {
      return '/login';
    }
    if (user.mustChangePassword) {
      return '/change-password';
    }
    return user.userType === 'PLATFORM' ? '/platform/organizations' : '/app';
  }

  private scheduleAutoLogout(token: string): void {
    this.clearExpiryTimer();
    const expMs = getTokenExpirationMs(token);
    if (expMs === null) {
      return;
    }
    const delayMs = expMs - Date.now();
    if (delayMs <= 0) {
      this.handleExpiredSession();
      return;
    }
    const clampedDelay = Math.min(delayMs, 2_147_483_647);
    this.expiryTimerId = setTimeout(() => {
      this.handleExpiredSession();
    }, clampedDelay);
  }

  private handleExpiredSession(): void {
    const currentUrl = this.router.url;
    this.logout(true, currentUrl);
    this.snackBar.open('Session expired. Please sign in again.', 'Dismiss', {
      duration: 5000,
    });
  }

  private clearSessionState(): void {
    this.clearExpiryTimer();
    this.tokenStorage.clear();
    this._currentUser.set(null);
  }

  private clearExpiryTimer(): void {
    if (this.expiryTimerId !== null) {
      clearTimeout(this.expiryTimerId);
      this.expiryTimerId = null;
    }
  }
}
