import { COMMA, ENTER } from '@angular/cdk/keycodes';
import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  OnInit,
  computed,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import {
  AbstractControl,
  FormControl,
  NonNullableFormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  ValidatorFn,
  Validators,
} from '@angular/forms';
import { MatAutocompleteModule } from '@angular/material/autocomplete';
import { MatButtonModule } from '@angular/material/button';
import { MatChipInputEvent, MatChipsModule } from '@angular/material/chips';
import { ErrorStateMatcher } from '@angular/material/core';
import {
  MAT_DIALOG_DATA,
  MatDialogModule,
  MatDialogRef,
} from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { finalize, map, startWith } from 'rxjs';
import { applyServerErrors, getErrorMessage } from '../../../../core/http/problem-detail';
import { ErrorBannerComponent } from '../../../../shared/components/error-banner/error-banner.component';
import { KeyChipComponent } from '../../../../shared/components/key-chip/key-chip.component';
import { DataPoint, DataType } from '../../data-points/data-point.models';
import { DataPointsApi } from '../../data-points/data-points.api';
import { AssetTypeDataPoint } from '../asset-type.models';
import { AssetTypesApi } from '../asset-types.api';

export interface AssetTypeDataPointDialogData {
  assetTypeId: number;
  existingDataPointIds: number[];
  mapping?: AssetTypeDataPoint;
}

const isDataPointObject = (value: unknown): value is DataPoint =>
  typeof value === 'object' && value !== null && 'id' in value && 'key' in value;

const selectedDataPointValidator: ValidatorFn = (
  control: AbstractControl,
): ValidationErrors | null => {
  const value = control.value as unknown;
  if (!value) {
    return { required: true };
  }
  return isDataPointObject(value) ? null : { invalidSelection: true };
};

const minLeMaxValidator: ValidatorFn = (
  group: AbstractControl,
): ValidationErrors | null => {
  const minRaw = group.get('minValue')?.value as number | null | undefined;
  const maxRaw = group.get('maxValue')?.value as number | null | undefined;
  if (minRaw === null || minRaw === undefined || maxRaw === null || maxRaw === undefined) {
    return null;
  }
  return Number(minRaw) <= Number(maxRaw) ? null : { minExceedsMax: true };
};

class MaxValueErrorStateMatcher implements ErrorStateMatcher {
  isErrorState(control: AbstractControl | null): boolean {
    const invalidSelf = Boolean(control?.invalid && (control?.dirty || control?.touched));
    const rangeError = Boolean(
      control?.parent?.hasError('minExceedsMax') &&
        (control?.dirty || control?.touched),
    );
    return invalidSelf || rangeError;
  }
}

@Component({
  selector: 'app-asset-type-data-point-dialog',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatAutocompleteModule,
    MatChipsModule,
    MatButtonModule,
    MatIconModule,
    MatProgressBarModule,
    ErrorBannerComponent,
    KeyChipComponent,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './asset-type-data-point-dialog.component.html',
  styleUrl: './asset-type-data-point-dialog.component.scss',
})
export class AssetTypeDataPointDialogComponent implements OnInit {
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly assetTypesApi = inject(AssetTypesApi);
  private readonly dataPointsApi = inject(DataPointsApi);
  private readonly destroyRef = inject(DestroyRef);
  private readonly dialogRef = inject(
    MatDialogRef<
      AssetTypeDataPointDialogComponent,
      AssetTypeDataPoint | undefined
    >,
  );
  readonly data = inject<AssetTypeDataPointDialogData>(MAT_DIALOG_DATA);

  protected readonly isEdit = Boolean(this.data.mapping);
  protected readonly separatorKeys = [ENTER, COMMA] as const;
  protected readonly maxMatcher = new MaxValueErrorStateMatcher();

  protected readonly loadingCatalog = signal(false);
  protected readonly saving = signal(false);
  protected readonly errorMessage = signal<string | null>(null);
  protected readonly availableDataPoints = signal<DataPoint[]>([]);
  protected readonly allowedValues = signal<string[]>(
    this.data.mapping?.allowedValues ? [...this.data.mapping.allowedValues] : [],
  );
  protected readonly enumError = signal<string | null>(null);

  protected readonly dataPointControl = new FormControl<DataPoint | string | null>(
    null,
    this.isEdit ? [] : [selectedDataPointValidator],
  );
  protected readonly enumInputControl = new FormControl<string>('', {
    nonNullable: true,
  });

  protected readonly form = this.fb.group(
    {
      unit: [this.data.mapping?.unit ?? '', [Validators.maxLength(20)]],
      minValue: [this.data.mapping?.minValue ?? (null as number | null)],
      maxValue: [this.data.mapping?.maxValue ?? (null as number | null)],
    },
    { validators: minLeMaxValidator },
  );

  private readonly dataPointValue = toSignal(
    this.dataPointControl.valueChanges.pipe(startWith(this.dataPointControl.value)),
    { initialValue: this.dataPointControl.value },
  );

  protected readonly filteredDataPoints = computed(() => {
    const raw = this.dataPointValue();
    const list = this.availableDataPoints();
    if (!raw || isDataPointObject(raw)) {
      return list;
    }
    const query = raw.trim().toLowerCase();
    if (!query) {
      return list;
    }
    return list.filter(
      (dp) =>
        dp.key.toLowerCase().includes(query) ||
        dp.name.toLowerCase().includes(query),
    );
  });

  protected readonly activeDataType = computed<DataType | null>(() => {
    if (this.isEdit && this.data.mapping) {
      return this.data.mapping.dataType;
    }
    const val = this.dataPointValue();
    return isDataPointObject(val) ? val.dataType : null;
  });

  ngOnInit(): void {
    if (!this.isEdit) {
      this.loadCatalog();
    }
  }

  protected displayDataPoint = (value: DataPoint | string | null): string => {
    if (!value) {
      return '';
    }
    if (typeof value === 'string') {
      return value;
    }
    return `${value.key} — ${value.name}`;
  };

  protected onDataPointSelected(): void {
    this.errorMessage.set(null);
    this.enumError.set(null);
  }

  protected addEnumValue(event: MatChipInputEvent): void {
    const raw = (event.value ?? '').trim();
    event.chipInput.clear();
    this.enumInputControl.setValue('');

    if (!raw) {
      return;
    }
    this.pushEnumValue(raw);
  }

  protected removeEnumValue(val: string): void {
    this.allowedValues.update((values) => values.filter((item) => item !== val));
    this.enumError.set(null);
  }

  protected cancel(): void {
    this.dialogRef.close();
  }

  protected submit(): void {
    if (this.saving()) {
      return;
    }

    if (!this.isEdit && this.dataPointControl.invalid) {
      this.dataPointControl.markAsTouched();
      return;
    }

    const dataType = this.activeDataType();
    if (!dataType) {
      return;
    }

    if (dataType === 'NUMBER' && this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    if (dataType === 'ENUM') {
      const pending = this.enumInputControl.value.trim();
      if (pending) {
        this.enumInputControl.setValue('');
        if (!this.pushEnumValue(pending)) {
          return;
        }
      }
      if (this.allowedValues().length === 0) {
        this.enumError.set('Add at least one allowed value.');
        return;
      }
    }

    this.errorMessage.set(null);
    this.saving.set(true);

    const payload = this.buildPayload(dataType);

    const request$ =
      this.isEdit && this.data.mapping
        ? this.assetTypesApi.updateDataPoint(
            this.data.assetTypeId,
            this.data.mapping.dataPointId,
            payload,
          )
        : this.assetTypesApi.addDataPoint(this.data.assetTypeId, {
            dataPointId: (this.dataPointControl.value as DataPoint).id,
            ...payload,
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
          this.errorMessage.set(detail ?? 'Failed to save data point mapping.');
        },
      });
  }

  private pushEnumValue(raw: string): boolean {
    if (raw.length > 50) {
      this.enumError.set('Each value must be at most 50 characters.');
      return false;
    }
    const current = this.allowedValues();
    if (current.length >= 50) {
      this.enumError.set('Maximum 50 allowed values supported.');
      return false;
    }
    if (current.includes(raw)) {
      this.enumError.set(`"${raw}" is already in the list.`);
      return false;
    }
    this.allowedValues.set([...current, raw]);
    this.enumError.set(null);
    return true;
  }

  private buildPayload(dataType: DataType) {
    if (dataType === 'NUMBER') {
      const raw = this.form.getRawValue();
      const unitTrimmed = raw.unit.trim();
      const min =
        raw.minValue === null || (raw.minValue as unknown) === ''
          ? null
          : Number(raw.minValue);
      const max =
        raw.maxValue === null || (raw.maxValue as unknown) === ''
          ? null
          : Number(raw.maxValue);
      return {
        unit: unitTrimmed.length > 0 ? unitTrimmed : null,
        minValue: min,
        maxValue: max,
        allowedValues: null,
      };
    }

    if (dataType === 'ENUM') {
      return {
        unit: null,
        minValue: null,
        maxValue: null,
        allowedValues: this.allowedValues(),
      };
    }

    return {
      unit: null,
      minValue: null,
      maxValue: null,
      allowedValues: null,
    };
  }

  private loadCatalog(): void {
    this.loadingCatalog.set(true);
    this.dataPointsApi
      .list({ page: 0, size: 100, sort: 'key,asc' })
      .pipe(
        map((page) =>
          page.content.filter(
            (dp) => !this.data.existingDataPointIds.includes(dp.id),
          ),
        ),
        finalize(() => this.loadingCatalog.set(false)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: (list) => this.availableDataPoints.set(list),
        error: (err: unknown) => {
          this.errorMessage.set(
            getErrorMessage(err, 'Could not load catalog data points.'),
          );
        },
      });
  }
}
