import { Clipboard } from '@angular/cdk/clipboard';
import { BreakpointObserver } from '@angular/cdk/layout';
import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  ViewChild,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSnackBar } from '@angular/material/snack-bar';
import { MatStepper, MatStepperModule } from '@angular/material/stepper';
import { Router, RouterLink } from '@angular/router';
import { finalize, map } from 'rxjs';
import {
  applyServerErrors,
  extractProblemDetail,
} from '../../../../core/http/problem-detail';
import { ErrorBannerComponent } from '../../../../shared/components/error-banner/error-banner.component';
import { KeyChipComponent } from '../../../../shared/components/key-chip/key-chip.component';
import { PageHeaderComponent } from '../../../../shared/components/page-header/page-header.component';
import { FeatureEntitlementsPickerComponent } from '../feature-entitlements-picker/feature-entitlements-picker.component';
import {
  ORG_KEY_PATTERN,
  OnboardOrganizationResponse,
  OrgFeature,
} from '../organization.models';
import { OrganizationsApi } from '../organizations.api';

function slugifyOrgKey(name: string): string {
  const raw = name
    .trim()
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, '_')
    .replace(/^_+|_+$/g, '');
  if (!raw) {
    return '';
  }
  const prefixed = /^[a-z]/.test(raw) ? raw : `org_${raw}`;
  return prefixed.slice(0, 50);
}

function generateTempPassword(length = 16): string {
  const upper = 'ABCDEFGHJKLMNPQRSTUVWXYZ';
  const lower = 'abcdefghijkmnopqrstuvwxyz';
  const digits = '23456789';
  const symbols = '!@#$%^&*_-';
  const all = upper + lower + digits + symbols;
  const random = new Uint32Array(length);
  crypto.getRandomValues(random);

  const chars: string[] = [
    upper[random[0] % upper.length],
    lower[random[1] % lower.length],
    digits[random[2] % digits.length],
    symbols[random[3] % symbols.length],
  ];
  for (let i = 4; i < length; i++) {
    chars.push(all[random[i] % all.length]);
  }
  for (let i = chars.length - 1; i > 0; i--) {
    const j = random[i] % (i + 1);
    [chars[i], chars[j]] = [chars[j], chars[i]];
  }
  return chars.join('');
}

@Component({
  selector: 'app-organization-onboard',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    RouterLink,
    MatStepperModule,
    MatFormFieldModule,
    MatInputModule,
    MatButtonModule,
    MatIconModule,
    MatProgressBarModule,
    PageHeaderComponent,
    ErrorBannerComponent,
    KeyChipComponent,
    FeatureEntitlementsPickerComponent,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './organization-onboard.component.html',
  styleUrl: './organization-onboard.component.scss',
})
export class OrganizationOnboardComponent {
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly api = inject(OrganizationsApi);
  private readonly breakpointObserver = inject(BreakpointObserver);
  private readonly clipboard = inject(Clipboard);
  private readonly snackBar = inject(MatSnackBar);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  @ViewChild('stepper') private stepper?: MatStepper;

  protected readonly keyManuallyEdited = signal(false);
  protected readonly hidePassword = signal(true);
  protected readonly submitting = signal(false);
  protected readonly errorMessage = signal<string | null>(null);
  protected readonly selectedFeatures = signal<OrgFeature[]>([
    'ASSETS',
    'TELEMETRY',
    'DASHBOARD',
    'ALERTING',
  ]);
  protected readonly createdResult = signal<OnboardOrganizationResponse | null>(null);
  protected readonly createdTempPassword = signal('');

  protected readonly isHorizontal = toSignal(
    this.breakpointObserver
      .observe('(min-width: 768px)')
      .pipe(map((state) => state.matches)),
    { initialValue: true },
  );

  protected readonly orgForm = this.fb.group({
    name: ['', [Validators.required, Validators.maxLength(100)]],
    key: ['', [Validators.required, Validators.pattern(ORG_KEY_PATTERN)]],
  });

  protected readonly planForm = this.fb.group({
    deviceLimit: [10, [Validators.required, Validators.min(0)]],
    alertRuleLimit: [20, [Validators.required, Validators.min(0)]],
  });

  protected readonly adminForm = this.fb.group({
    fullName: ['', [Validators.required, Validators.maxLength(100)]],
    email: ['', [Validators.required, Validators.email, Validators.maxLength(255)]],
    temporaryPassword: [
      generateTempPassword(),
      [Validators.required, Validators.minLength(8), Validators.maxLength(72)],
    ],
  });

  protected onNameInput(): void {
    if (this.keyManuallyEdited()) {
      return;
    }
    const slug = slugifyOrgKey(this.orgForm.controls.name.value);
    this.orgForm.controls.key.setValue(slug);
  }

  protected regeneratePassword(): void {
    this.adminForm.controls.temporaryPassword.setValue(generateTempPassword());
    this.hidePassword.set(false);
  }

  protected copyTempPassword(): void {
    const pw = this.adminForm.controls.temporaryPassword.value;
    if (pw && this.clipboard.copy(pw)) {
      this.snackBar.open('Temporary password copied.', 'Dismiss', { duration: 2500 });
    }
  }

  protected copyCredentials(): void {
    const res = this.createdResult();
    if (!res) {
      return;
    }
    const text = [
      `Organization: ${res.organization.name} (${res.organization.key})`,
      `Email: ${res.admin.email}`,
      `Temporary password: ${this.createdTempPassword()}`,
    ].join('\n');
    if (this.clipboard.copy(text)) {
      this.snackBar.open('Credentials copied to clipboard.', 'Dismiss', {
        duration: 2500,
      });
    }
  }

  protected goToDetail(orgId: number): void {
    void this.router.navigate(['/platform/organizations', orgId]);
  }

  protected submit(): void {
    if (this.submitting()) {
      return;
    }
    if (this.orgForm.invalid) {
      this.orgForm.markAllAsTouched();
      if (this.stepper) {
        this.stepper.selectedIndex = 0;
      }
      return;
    }
    if (this.planForm.invalid) {
      this.planForm.markAllAsTouched();
      if (this.stepper) {
        this.stepper.selectedIndex = 1;
      }
      return;
    }
    if (this.adminForm.invalid) {
      this.adminForm.markAllAsTouched();
      if (this.stepper) {
        this.stepper.selectedIndex = 2;
      }
      return;
    }

    this.errorMessage.set(null);
    this.submitting.set(true);

    const orgVal = this.orgForm.getRawValue();
    const planVal = this.planForm.getRawValue();
    const adminVal = this.adminForm.getRawValue();

    this.api
      .onboard({
        key: orgVal.key.trim(),
        name: orgVal.name.trim(),
        deviceLimit: Number(planVal.deviceLimit),
        alertRuleLimit: Number(planVal.alertRuleLimit),
        entitlements: this.selectedFeatures(),
        admin: {
          fullName: adminVal.fullName.trim(),
          email: adminVal.email.trim(),
          temporaryPassword: adminVal.temporaryPassword,
        },
      })
      .pipe(
        finalize(() => this.submitting.set(false)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: (response) => {
          this.createdTempPassword.set(adminVal.temporaryPassword);
          this.createdResult.set(response);
          this.snackBar.open(
            `Organization "${response.organization.key}" created.`,
            'Dismiss',
            { duration: 3000 },
          );
        },
        error: (err: unknown) => {
          const problem = extractProblemDetail(err);
          const detail =
            applyServerErrors(this.orgForm, err) ??
            applyServerErrors(this.planForm, err) ??
            problem?.detail ??
            'Failed to onboard organization.';

          if (problem?.errors) {
            for (const [field, msg] of Object.entries(problem.errors)) {
              if (field.startsWith('admin.')) {
                const adminField = field.slice('admin.'.length);
                const ctrl = this.adminForm.get(adminField);
                if (ctrl) {
                  ctrl.setErrors({ ...(ctrl.errors ?? {}), server: msg });
                  ctrl.markAsTouched();
                }
              }
            }
          }

          this.errorMessage.set(detail);

          const lower = detail.toLowerCase();
          if (this.stepper) {
            if (lower.includes('key') || this.orgForm.invalid) {
              this.orgForm.controls.key.setErrors({
                ...(this.orgForm.controls.key.errors ?? {}),
                server: detail,
              });
              this.orgForm.controls.key.markAsTouched();
              this.stepper.selectedIndex = 0;
            } else if (lower.includes('email') || this.adminForm.invalid) {
              this.adminForm.controls.email.setErrors({
                ...(this.adminForm.controls.email.errors ?? {}),
                server: detail,
              });
              this.adminForm.controls.email.markAsTouched();
              this.stepper.selectedIndex = 2;
            } else if (this.planForm.invalid) {
              this.stepper.selectedIndex = 1;
            }
          }
        },
      });
  }
}
