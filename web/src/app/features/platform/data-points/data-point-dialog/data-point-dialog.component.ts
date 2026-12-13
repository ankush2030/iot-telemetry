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
import {
  MAT_DIALOG_DATA,
  MatDialogModule,
  MatDialogRef,
} from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSelectModule } from '@angular/material/select';
import { MatTooltipModule } from '@angular/material/tooltip';
import { finalize } from 'rxjs';
import { applyServerErrors } from '../../../../core/http/problem-detail';
import { ErrorBannerComponent } from '../../../../shared/components/error-banner/error-banner.component';
import {
  CATALOG_KEY_PATTERN,
  DATA_TYPES,
  DataPoint,
  DataType,
} from '../data-point.models';
import { DataPointsApi } from '../data-points.api';

@Component({
  selector: 'app-data-point-dialog',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatButtonModule,
    MatIconModule,
    MatTooltipModule,
    MatProgressBarModule,
    ErrorBannerComponent,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './data-point-dialog.component.html',
  styleUrl: './data-point-dialog.component.scss',
})
export class DataPointDialogComponent {
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly api = inject(DataPointsApi);
  private readonly destroyRef = inject(DestroyRef);
  private readonly dialogRef = inject(
    MatDialogRef<DataPointDialogComponent, DataPoint | undefined>,
  );
  private readonly existing = inject<DataPoint | undefined>(MAT_DIALOG_DATA, {
    optional: true,
  });

  protected readonly isEdit = Boolean(this.existing);
  protected readonly dataTypes = DATA_TYPES;
  protected readonly saving = signal(false);
  protected readonly errorMessage = signal<string | null>(null);

  protected readonly form = this.fb.group({
    key: [
      { value: this.existing?.key ?? '', disabled: this.isEdit },
      [Validators.required, Validators.pattern(CATALOG_KEY_PATTERN)],
    ],
    name: [
      this.existing?.name ?? '',
      [Validators.required, Validators.maxLength(100)],
    ],
    dataType: [
      (this.existing?.dataType ?? 'NUMBER') as DataType,
      [Validators.required],
    ],
    description: [
      this.existing?.description ?? '',
      [Validators.maxLength(1000)],
    ],
  });

  protected cancel(): void {
    this.dialogRef.close();
  }

  protected submit(): void {
    if (this.saving()) {
      return;
    }
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.errorMessage.set(null);
    this.saving.set(true);

    const raw = this.form.getRawValue();
    const trimmedDesc = raw.description.trim();
    const description = trimmedDesc.length > 0 ? trimmedDesc : null;

    const request$ = this.existing
      ? this.api.update(this.existing.id, {
          name: raw.name.trim(),
          description,
          dataType: raw.dataType,
        })
      : this.api.create({
          key: raw.key.trim(),
          name: raw.name.trim(),
          description,
          dataType: raw.dataType,
        });

    request$
      .pipe(
        finalize(() => this.saving.set(false)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: (saved) => this.dialogRef.close(saved),
        error: (err: unknown) => {
          const detail = applyServerErrors(this.form, err);
          this.errorMessage.set(detail ?? 'Failed to save data point.');
        },
      });
  }
}
