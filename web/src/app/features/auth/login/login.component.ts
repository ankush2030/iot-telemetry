import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { ActivatedRoute, Router } from '@angular/router';
import { finalize } from 'rxjs';
import { AuthService } from '../../../core/auth/auth.service';
import { applyServerErrors } from '../../../core/http/problem-detail';
import { ErrorBannerComponent } from '../../../shared/components/error-banner/error-banner.component';

const REMEMBER_CREDENTIALS_KEY = 'iot_telemetry_remembered_credentials';

interface RememberedCredentials {
  email: string;
  password: string;
}

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    MatFormFieldModule,
    MatInputModule,
    MatCheckboxModule,
    MatButtonModule,
    MatIconModule,
    MatProgressBarModule,
    ErrorBannerComponent,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './login.component.html',
  styleUrl: './login.component.scss',
})
export class LoginComponent {
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly hidePassword = signal(true);
  protected readonly submitting = signal(false);
  protected readonly errorMessage = signal<string | null>(null);

  private readonly saved = this.readRememberedCredentials();

  protected readonly form = this.fb.group({
    email: [this.saved?.email ?? '', [Validators.required, Validators.email]],
    password: [this.saved?.password ?? '', [Validators.required]],
    rememberMe: [true],
  });

  protected submit(): void {
    if (this.submitting()) {
      return;
    }
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.errorMessage.set(null);
    this.submitting.set(true);

    const { email, password, rememberMe } = this.form.getRawValue();

    this.authService
      .login({ email, password })
      .pipe(
        finalize(() => this.submitting.set(false)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: (user) => {
          this.persistRememberedCredentials(rememberMe, { email, password });

          if (user.mustChangePassword) {
            void this.router.navigate(['/change-password']);
            return;
          }
          const returnUrl = this.route.snapshot.queryParamMap.get('returnUrl');
          if (
            returnUrl &&
            returnUrl.startsWith('/') &&
            !returnUrl.startsWith('/login') &&
            !returnUrl.startsWith('/change-password')
          ) {
            void this.router.navigateByUrl(returnUrl);
            return;
          }
          void this.router.navigate([this.authService.homeRoute()]);
        },
        error: (err: unknown) => {
          const detail = applyServerErrors(this.form, err);
          this.errorMessage.set(detail ?? 'Unable to sign in. Please try again.');
        },
      });
  }

  private readRememberedCredentials(): RememberedCredentials | null {
    try {
      const raw = localStorage.getItem(REMEMBER_CREDENTIALS_KEY);
      if (!raw) {
        return null;
      }
      const parsed = JSON.parse(raw) as Partial<RememberedCredentials>;
      if (typeof parsed.email === 'string' && typeof parsed.password === 'string') {
        return { email: parsed.email, password: parsed.password };
      }
      return null;
    } catch {
      return null;
    }
  }

  private persistRememberedCredentials(
    remember: boolean,
    credentials: RememberedCredentials,
  ): void {
    try {
      if (remember) {
        localStorage.setItem(REMEMBER_CREDENTIALS_KEY, JSON.stringify(credentials));
      } else {
        localStorage.removeItem(REMEMBER_CREDENTIALS_KEY);
      }
    } catch {
      // Ignore storage quota / privacy mode errors
    }
  }
}
