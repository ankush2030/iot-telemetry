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
import { Router } from '@angular/router';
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
import { AssetTypeDialogComponent } from '../asset-type-dialog/asset-type-dialog.component';
import { AssetType } from '../asset-type.models';
import { AssetTypesApi } from '../asset-types.api';

@Component({
  selector: 'app-asset-type-list',
  standalone: true,
  imports: [
    MatButtonModule,
    MatIconModule,
    PageHeaderComponent,
    DataTableComponent,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './asset-type-list.component.html',
  styleUrl: './asset-type-list.component.scss',
})
export class AssetTypeListComponent implements OnInit {
  private readonly api = inject(AssetTypesApi);
  private readonly dialog = inject(MatDialog);
  private readonly snackBar = inject(MatSnackBar);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly columns: readonly DataTableColumn<AssetType>[] = [
    { key: 'key', header: 'Key', cellType: 'key', sortable: true },
    { key: 'name', header: 'Name', sortable: true, bold: true },
    { key: 'description', header: 'Description', cellType: 'truncated' },
    { key: 'updatedAt', header: 'Updated', cellType: 'relative-time', sortable: true },
  ];

  protected readonly actions: readonly DataTableAction<AssetType>[] = [
    { id: 'view', label: 'View details', icon: 'open_in_new' },
    { id: 'edit', label: 'Edit', icon: 'edit' },
    { id: 'delete', label: 'Delete', icon: 'delete', destructive: true },
  ];

  protected readonly rowLabel = (row: AssetType): string => row.key;

  protected readonly items = signal<AssetType[]>([]);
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
          this.errorMessage.set(getErrorMessage(err, 'Failed to load asset types.'));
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

  protected openDetail(row: AssetType): void {
    void this.router.navigate(['/platform/asset-types', row.id]);
  }

  protected onAction(event: DataTableActionEvent<AssetType>): void {
    if (event.actionId === 'view') {
      this.openDetail(event.row);
    } else if (event.actionId === 'edit') {
      this.openEdit(event.row);
    } else if (event.actionId === 'delete') {
      this.confirmDelete(event.row);
    }
  }

  protected openCreate(): void {
    this.dialog
      .open<AssetTypeDialogComponent, AssetType | undefined, AssetType | undefined>(
        AssetTypeDialogComponent,
        { panelClass: 'app-dialog-panel' },
      )
      .afterClosed()
      .pipe(
        filter((result): result is AssetType => Boolean(result)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((created) => {
        this.snackBar.open(`Asset type "${created.key}" created.`, 'Dismiss', {
          duration: 3000,
        });
        this.load();
      });
  }

  private openEdit(row: AssetType): void {
    this.dialog
      .open<AssetTypeDialogComponent, AssetType, AssetType | undefined>(
        AssetTypeDialogComponent,
        { data: row, panelClass: 'app-dialog-panel' },
      )
      .afterClosed()
      .pipe(
        filter((result): result is AssetType => Boolean(result)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((updated) => {
        this.snackBar.open(`Asset type "${updated.key}" updated.`, 'Dismiss', {
          duration: 3000,
        });
        this.load();
      });
  }

  private confirmDelete(row: AssetType): void {
    const data: ConfirmDialogData = {
      title: 'Delete asset type',
      message: `Delete asset type "${row.key}"? This cannot be undone.`,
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
          this.snackBar.open(`Asset type "${row.key}" deleted.`, 'Dismiss', {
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
