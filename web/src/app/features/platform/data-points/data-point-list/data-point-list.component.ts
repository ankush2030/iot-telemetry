import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  OnInit,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { PageEvent } from '@angular/material/paginator';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Sort } from '@angular/material/sort';
import { filter, finalize, switchMap } from 'rxjs';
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
import { PageHeaderComponent } from '../../../../shared/components/page-header/page-header.component';
import { DataPointDialogComponent } from '../data-point-dialog/data-point-dialog.component';
import { DataPoint } from '../data-point.models';
import { DataPointsApi } from '../data-points.api';

@Component({
  selector: 'app-data-point-list',
  standalone: true,
  imports: [
    MatButtonModule,
    MatIconModule,
    PageHeaderComponent,
    DataTableComponent,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './data-point-list.component.html',
  styleUrl: './data-point-list.component.scss',
})
export class DataPointListComponent implements OnInit {
  private readonly api = inject(DataPointsApi);
  private readonly dialog = inject(MatDialog);
  private readonly snackBar = inject(MatSnackBar);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly columns: readonly DataTableColumn<DataPoint>[] = [
    { key: 'key', header: 'Key', cellType: 'key', sortable: true },
    { key: 'name', header: 'Name', sortable: true, bold: true },
    { key: 'dataType', header: 'Type', cellType: 'type-badge', sortable: true },
    { key: 'description', header: 'Description', cellType: 'truncated' },
    { key: 'updatedAt', header: 'Updated', cellType: 'relative-time', sortable: true },
  ];

  protected readonly actions: readonly DataTableAction<DataPoint>[] = [
    { id: 'edit', label: 'Edit', icon: 'edit' },
    { id: 'delete', label: 'Delete', icon: 'delete', destructive: true },
  ];

  protected readonly rowLabel = (row: DataPoint): string => row.key;

  protected readonly items = signal<DataPoint[]>([]);
  protected readonly totalElements = signal(0);
  protected readonly page = signal(0);
  protected readonly size = signal(20);
  protected readonly sortActive = signal('key');
  protected readonly sortDirection = signal<'asc' | 'desc'>('asc');
  protected readonly loading = signal(false);
  protected readonly errorMessage = signal<string | null>(null);

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.loading.set(true);
    this.errorMessage.set(null);

    this.api
      .list({
        page: this.page(),
        size: this.size(),
        sort: `${this.sortActive()},${this.sortDirection()}`,
      })
      .pipe(
        finalize(() => this.loading.set(false)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: (response) => {
          this.items.set(response.content);
          this.totalElements.set(response.totalElements);
        },
        error: (err: unknown) => {
          this.errorMessage.set(getErrorMessage(err, 'Failed to load data points.'));
        },
      });
  }

  protected onSortChange(sort: Sort): void {
    if (!sort.direction) {
      return;
    }
    this.sortActive.set(sort.active);
    this.sortDirection.set(sort.direction);
    this.page.set(0);
    this.load();
  }

  protected onPageChange(event: PageEvent): void {
    this.page.set(event.pageIndex);
    this.size.set(event.pageSize);
    this.load();
  }

  protected onAction(event: DataTableActionEvent<DataPoint>): void {
    if (event.actionId === 'edit') {
      this.openEdit(event.row);
    } else if (event.actionId === 'delete') {
      this.confirmDelete(event.row);
    }
  }

  protected openCreate(): void {
    this.dialog
      .open<DataPointDialogComponent, DataPoint | undefined, DataPoint | undefined>(
        DataPointDialogComponent,
        { panelClass: 'app-dialog-panel' },
      )
      .afterClosed()
      .pipe(
        filter((result): result is DataPoint => Boolean(result)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((created) => {
        this.snackBar.open(`Data point "${created.key}" created.`, 'Dismiss', {
          duration: 3000,
        });
        this.load();
      });
  }

  private openEdit(row: DataPoint): void {
    this.dialog
      .open<DataPointDialogComponent, DataPoint, DataPoint | undefined>(
        DataPointDialogComponent,
        { data: row, panelClass: 'app-dialog-panel' },
      )
      .afterClosed()
      .pipe(
        filter((result): result is DataPoint => Boolean(result)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((updated) => {
        this.snackBar.open(`Data point "${updated.key}" updated.`, 'Dismiss', {
          duration: 3000,
        });
        this.load();
      });
  }

  private confirmDelete(row: DataPoint): void {
    const data: ConfirmDialogData = {
      title: 'Delete data point',
      message: `Delete data point "${row.key}"? This cannot be undone.`,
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
        switchMap(() => this.api.delete(row.id)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: () => {
          this.snackBar.open(`Data point "${row.key}" deleted.`, 'Dismiss', {
            duration: 3000,
          });
          if (this.items().length === 1 && this.page() > 0) {
            this.page.update((p) => p - 1);
          }
          this.load();
        },
        error: (err: unknown) => {
          this.snackBar.open(
            getErrorMessage(err, `Failed to delete "${row.key}".`),
            'Dismiss',
            { duration: 6000 },
          );
        },
      });
  }
}
