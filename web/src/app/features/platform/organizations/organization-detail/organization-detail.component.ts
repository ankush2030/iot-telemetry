import { DatePipe } from '@angular/common';
import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  OnInit,
  computed,
  inject,
  input,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSnackBar } from '@angular/material/snack-bar';
import { MatTooltipModule } from '@angular/material/tooltip';
import { RouterLink } from '@angular/router';
import { filter, finalize, switchMap } from 'rxjs';
import {
  applyServerErrors,
  getErrorMessage,
} from '../../../../core/http/problem-detail';
import {
  ConfirmDialogComponent,
  ConfirmDialogData,
} from '../../../../shared/components/confirm-dialog/confirm-dialog.component';
import { ErrorBannerComponent } from '../../../../shared/components/error-banner/error-banner.component';
import { KeyChipComponent } from '../../../../shared/components/key-chip/key-chip.component';
import { StatusChipComponent } from '../../../../shared/components/status-chip/status-chip.component';
import { RelativeTimePipe } from '../../../../shared/pipes/relative-time.pipe';
import { FeatureEntitlementsPickerComponent } from '../feature-entitlements-picker/feature-entitlements-picker.component';
import {
  OrgFeature,
  OrgStatus,
  Organization,
} from '../organization.models';
import { OrganizationsApi } from '../organizations.api';

function sameFeatures(a: readonly OrgFeature[], b: readonly OrgFeature[]): boolean {
  if (a.length !== b.length) {
    return false;
  }
  const setA = new Set(a);
  return b.every((item) => setA.has(item));
}

@Component({
  selector: 'app-organization-detail',
  standalone: true,
  imports: [
    DatePipe,
    ReactiveFormsModule,
    RouterLink,
    MatButtonModule,
    MatIconModule,
    MatFormFieldModule,
    MatInputModule,
    MatProgressBarModule,
    MatTooltipModule,
    ErrorBannerComponent,
    KeyChipComponent,
    StatusChipComponent,
    RelativeTimePipe,
    FeatureEntitlementsPickerComponent,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './organization-detail.component.html',
  styleUrl: './organization-detail.component.scss',
})
export class OrganizationDetailComponent implements OnInit {
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly api = inject(OrganizationsApi);
  private readonly dialog = inject(MatDialog);
  private readonly snackBar = inject(MatSnackBar);
  private readonly destroyRef = inject(DestroyRef);

  readonly id = input.required<string>();

  protected readonly organization = signal<Organization | null>(null);
  protected readonly selectedFeatures = signal<OrgFeature[]>([]);
  protected readonly loading = signal(false);
  protected readonly saving = signal(false);
  protected readonly updatingStatus = signal(false);
  protected readonly loadError = signal<string | null>(null);
  protected readonly saveError = signal<string | null>(null);
  private readonly formTick = signal(0);

  protected readonly form = this.fb.group({
    name: ['', [Validators.required, Validators.maxLength(100)]],
    deviceLimit: [0, [Validators.required, Validators.min(0)]],
    alertRuleLimit: [0, [Validators.required, Validators.min(0)]],
  });

  protected readonly isDirty = computed(() => {
    this.formTick();
    const org = this.organization();
    if (!org) {
      return false;
    }
    const raw = this.form.getRawValue();
    return (
      raw.name !== org.name ||
      Number(raw.deviceLimit) !== org.deviceLimit ||
      Number(raw.alertRuleLimit) !== org.alertRuleLimit ||
      !sameFeatures(this.selectedFeatures(), org.entitlements)
    );
  });

  ngOnInit(): void {
    this.form.valueChanges
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => this.formTick.update((n) => n + 1));
    this.load();
  }

  protected load(): void {
    const orgId = Number(this.id());
    if (!Number.isFinite(orgId)) {
      this.loadError.set('Invalid organization ID.');
      return;
    }

    this.loading.set(true);
    this.loadError.set(null);

    this.api
      .get(orgId)
      .pipe(
        finalize(() => this.loading.set(false)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: (org) => this.syncFromOrg(org),
        error: (err: unknown) => {
          this.loadError.set(
            getErrorMessage(err, 'Failed to load organization details.'),
          );
        },
      });
  }

  protected discard(): void {
    const org = this.organization();
    if (org) {
      this.syncFromOrg(org);
      this.saveError.set(null);
    }
  }

  protected save(): void {
    const org = this.organization();
    if (!org || this.saving() || !this.isDirty()) {
      return;
    }
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.saveError.set(null);
    this.saving.set(true);

    const raw = this.form.getRawValue();
    this.api
      .update(org.id, {
        name: raw.name.trim(),
        deviceLimit: Number(raw.deviceLimit),
        alertRuleLimit: Number(raw.alertRuleLimit),
        entitlements: this.selectedFeatures(),
      })
      .pipe(
        finalize(() => this.saving.set(false)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: (updated) => {
          this.syncFromOrg(updated);
          this.snackBar.open('Organization settings saved.', 'Dismiss', {
            duration: 3000,
          });
        },
        error: (err: unknown) => {
          const detail = applyServerErrors(this.form, err);
          this.saveError.set(detail ?? 'Failed to save organization settings.');
        },
      });
  }

  protected toggleStatus(org: Organization): void {
    const nextStatus: OrgStatus = org.status === 'ACTIVE' ? 'SUSPENDED' : 'ACTIVE';
    const isSuspending = nextStatus === 'SUSPENDED';

    const data: ConfirmDialogData = {
      title: isSuspending ? 'Suspend organization' : 'Activate organization',
      message: isSuspending
        ? `Suspend "${org.name}"? Users in this organization will be unable to sign in until reactivated.`
        : `Reactivate "${org.name}"? Users in this organization will be able to sign in again.`,
      confirmLabel: isSuspending ? 'Suspend' : 'Activate',
      destructive: isSuspending,
    };

    this.dialog
      .open<ConfirmDialogComponent, ConfirmDialogData, boolean>(
        ConfirmDialogComponent,
        { data, panelClass: 'app-dialog-panel' },
      )
      .afterClosed()
      .pipe(
        filter(Boolean),
        switchMap(() => {
          this.updatingStatus.set(true);
          return this.api
            .updateStatus(org.id, nextStatus)
            .pipe(finalize(() => this.updatingStatus.set(false)));
        }),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: (updated) => {
          this.organization.set(updated);
          this.snackBar.open(
            `Organization is now ${updated.status.toLowerCase()}.`,
            'Dismiss',
            { duration: 3000 },
          );
        },
        error: (err: unknown) => {
          this.snackBar.open(
            getErrorMessage(err, 'Failed to update organization status.'),
            'Dismiss',
            { duration: 5000 },
          );
        },
      });
  }

  private syncFromOrg(org: Organization): void {
    this.organization.set(org);
    this.form.reset({
      name: org.name,
      deviceLimit: org.deviceLimit,
      alertRuleLimit: org.alertRuleLimit,
    });
    this.selectedFeatures.set([...org.entitlements]);
    this.formTick.update((n) => n + 1);
  }
}
