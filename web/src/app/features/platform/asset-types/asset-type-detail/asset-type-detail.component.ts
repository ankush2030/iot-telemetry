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
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Router, RouterLink } from '@angular/router';
import { filter, finalize, forkJoin, switchMap } from 'rxjs';
import { getErrorMessage } from '../../../../core/http/problem-detail';
import {
  ConfirmDialogComponent,
  ConfirmDialogData,
} from '../../../../shared/components/confirm-dialog/confirm-dialog.component';
import { DataTableComponent } from '../../../../shared/components/data-table/data-table.component';
import {
  DataTableAction,
  DataTableActionEvent,
  DataTableColumn,
} from '../../../../shared/components/data-table/data-table.models';
import { ErrorBannerComponent } from '../../../../shared/components/error-banner/error-banner.component';
import { KeyChipComponent } from '../../../../shared/components/key-chip/key-chip.component';
import {
  AssetTypeDataPointDialogComponent,
  AssetTypeDataPointDialogData,
} from '../asset-type-data-point-dialog/asset-type-data-point-dialog.component';
import { AssetTypeDialogComponent } from '../asset-type-dialog/asset-type-dialog.component';
import { AssetType, AssetTypeDataPoint } from '../asset-type.models';
import { AssetTypesApi } from '../asset-types.api';

@Component({
  selector: 'app-asset-type-detail',
  standalone: true,
  imports: [
    RouterLink,
    MatButtonModule,
    MatIconModule,
    MatProgressBarModule,
    ErrorBannerComponent,
    KeyChipComponent,
    DataTableComponent,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './asset-type-detail.component.html',
  styleUrl: './asset-type-detail.component.scss',
})
export class AssetTypeDetailComponent implements OnInit {
  private readonly api = inject(AssetTypesApi);
  private readonly dialog = inject(MatDialog);
  private readonly snackBar = inject(MatSnackBar);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  readonly id = input.required<string>();

  protected readonly columns: readonly DataTableColumn<AssetTypeDataPoint>[] = [
    { key: 'dataPointKey', header: 'Key', cellType: 'key' },
    { key: 'dataPointName', header: 'Name', bold: true },
    { key: 'dataType', header: 'Type', cellType: 'type-badge' },
    { key: 'unit', header: 'Unit', mono: true },
    {
      key: 'range',
      header: 'Range',
      cellType: 'number',
      align: 'right',
      value: (row) => this.formatRange(row),
    },
    {
      key: 'allowedValues',
      header: 'Allowed values',
      cellType: 'chips',
      maxChips: 3,
    },
  ];

  protected readonly actions: readonly DataTableAction<AssetTypeDataPoint>[] = [
    { id: 'edit', label: 'Edit settings', icon: 'tune' },
    { id: 'remove', label: 'Remove', icon: 'link_off', destructive: true },
  ];

  protected readonly rowLabel = (row: AssetTypeDataPoint): string => row.dataPointKey;

  protected readonly assetType = signal<AssetType | null>(null);
  protected readonly mappings = signal<AssetTypeDataPoint[]>([]);
  protected readonly loading = signal(false);
  protected readonly errorMessage = signal<string | null>(null);

  protected readonly assetTypeId = computed(() => Number(this.id()));

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    const id = this.assetTypeId();
    if (!Number.isFinite(id)) {
      this.errorMessage.set('Invalid asset type ID.');
      return;
    }

    this.loading.set(true);
    this.errorMessage.set(null);

    forkJoin({
      assetType: this.api.get(id),
      mappings: this.api.listDataPoints(id),
    })
      .pipe(
        finalize(() => this.loading.set(false)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: ({ assetType, mappings }) => {
          this.assetType.set(assetType);
          this.mappings.set(mappings);
        },
        error: (err: unknown) => {
          this.errorMessage.set(
            getErrorMessage(err, 'Failed to load asset type details.'),
          );
        },
      });
  }

  protected editAssetType(at: AssetType): void {
    this.dialog
      .open<AssetTypeDialogComponent, AssetType, AssetType | undefined>(
        AssetTypeDialogComponent,
        { data: at, panelClass: 'app-dialog-panel' },
      )
      .afterClosed()
      .pipe(
        filter((result): result is AssetType => Boolean(result)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((updated) => {
        this.assetType.set(updated);
        this.snackBar.open(`Asset type "${updated.key}" updated.`, 'Dismiss', {
          duration: 3000,
        });
      });
  }

  protected deleteAssetType(at: AssetType): void {
    const data: ConfirmDialogData = {
      title: 'Delete asset type',
      message: `Delete asset type "${at.key}"? This cannot be undone.`,
      confirmLabel: 'Delete',
      destructive: true,
    };

    this.dialog
      .open<ConfirmDialogComponent, ConfirmDialogData, boolean>(
        ConfirmDialogComponent,
        { data, panelClass: 'app-dialog-panel' },
      )
      .afterClosed()
      .pipe(
        filter(Boolean),
        switchMap(() => this.api.delete(at.id)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: () => {
          this.snackBar.open(`Asset type "${at.key}" deleted.`, 'Dismiss', {
            duration: 3000,
          });
          void this.router.navigate(['/platform/asset-types']);
        },
        error: (err: unknown) => {
          this.snackBar.open(
            getErrorMessage(err, `Failed to delete "${at.key}".`),
            'Dismiss',
            { duration: 6000 },
          );
        },
      });
  }

  protected openAddMapping(at: AssetType): void {
    const data: AssetTypeDataPointDialogData = {
      assetTypeId: at.id,
      existingDataPointIds: this.mappings().map((m) => m.dataPointId),
    };

    this.dialog
      .open<
        AssetTypeDataPointDialogComponent,
        AssetTypeDataPointDialogData,
        AssetTypeDataPoint | undefined
      >(AssetTypeDataPointDialogComponent, {
        data,
        panelClass: 'app-dialog-panel',
      })
      .afterClosed()
      .pipe(
        filter((result): result is AssetTypeDataPoint => Boolean(result)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((added) => {
        this.mappings.update((list) => [...list, added]);
        this.snackBar.open(`Added "${added.dataPointKey}".`, 'Dismiss', {
          duration: 3000,
        });
      });
  }

  protected onMappingAction(
    at: AssetType,
    event: DataTableActionEvent<AssetTypeDataPoint>,
  ): void {
    if (event.actionId === 'edit') {
      this.openEditMapping(at, event.row);
    } else if (event.actionId === 'remove') {
      this.confirmRemoveMapping(at, event.row);
    }
  }

  private openEditMapping(at: AssetType, mapping: AssetTypeDataPoint): void {
    const data: AssetTypeDataPointDialogData = {
      assetTypeId: at.id,
      existingDataPointIds: this.mappings().map((m) => m.dataPointId),
      mapping,
    };

    this.dialog
      .open<
        AssetTypeDataPointDialogComponent,
        AssetTypeDataPointDialogData,
        AssetTypeDataPoint | undefined
      >(AssetTypeDataPointDialogComponent, {
        data,
        panelClass: 'app-dialog-panel',
      })
      .afterClosed()
      .pipe(
        filter((result): result is AssetTypeDataPoint => Boolean(result)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((updated) => {
        this.mappings.update((list) =>
          list.map((item) =>
            item.dataPointId === updated.dataPointId ? updated : item,
          ),
        );
        this.snackBar.open(`Updated "${updated.dataPointKey}".`, 'Dismiss', {
          duration: 3000,
        });
      });
  }

  private confirmRemoveMapping(at: AssetType, mapping: AssetTypeDataPoint): void {
    const data: ConfirmDialogData = {
      title: 'Remove data point',
      message: `Remove "${mapping.dataPointKey}" from "${at.key}"?`,
      confirmLabel: 'Remove',
      destructive: true,
    };

    this.dialog
      .open<ConfirmDialogComponent, ConfirmDialogData, boolean>(
        ConfirmDialogComponent,
        { data, panelClass: 'app-dialog-panel' },
      )
      .afterClosed()
      .pipe(
        filter(Boolean),
        switchMap(() => this.api.removeDataPoint(at.id, mapping.dataPointId)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: () => {
          this.mappings.update((list) =>
            list.filter((item) => item.dataPointId !== mapping.dataPointId),
          );
          this.snackBar.open(
            `Removed "${mapping.dataPointKey}".`,
            'Dismiss',
            { duration: 3000 },
          );
        },
        error: (err: unknown) => {
          this.snackBar.open(
            getErrorMessage(err, `Failed to remove "${mapping.dataPointKey}".`),
            'Dismiss',
            { duration: 6000 },
          );
        },
      });
  }

  private formatRange(mapping: AssetTypeDataPoint): string {
    const hasMin = mapping.minValue !== null && mapping.minValue !== undefined;
    const hasMax = mapping.maxValue !== null && mapping.maxValue !== undefined;
    if (hasMin && hasMax) {
      return `${mapping.minValue} – ${mapping.maxValue}`;
    }
    if (hasMin) {
      return `≥ ${mapping.minValue}`;
    }
    if (hasMax) {
      return `≤ ${mapping.maxValue}`;
    }
    return '—';
  }
}
