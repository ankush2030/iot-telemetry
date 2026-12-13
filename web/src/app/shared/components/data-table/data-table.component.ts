import { DatePipe } from '@angular/common';
import {
  ChangeDetectionStrategy,
  Component,
  computed,
  input,
  output,
} from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatMenuModule } from '@angular/material/menu';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSortModule, Sort } from '@angular/material/sort';
import { MatTableModule } from '@angular/material/table';
import { MatTooltipModule } from '@angular/material/tooltip';
import { RelativeTimePipe } from '../../pipes/relative-time.pipe';
import { EmptyStateComponent } from '../empty-state/empty-state.component';
import { ErrorBannerComponent } from '../error-banner/error-banner.component';
import { KeyChipComponent } from '../key-chip/key-chip.component';
import { StatusChipComponent } from '../status-chip/status-chip.component';
import {
  DataTableAction,
  DataTableActionEvent,
  DataTableColumn,
} from './data-table.models';

@Component({
  selector: 'app-data-table',
  standalone: true,
  imports: [
    DatePipe,
    MatTableModule,
    MatSortModule,
    MatPaginatorModule,
    MatButtonModule,
    MatIconModule,
    MatMenuModule,
    MatProgressBarModule,
    MatTooltipModule,
    EmptyStateComponent,
    ErrorBannerComponent,
    KeyChipComponent,
    StatusChipComponent,
    RelativeTimePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './data-table.component.html',
  styleUrl: './data-table.component.scss',
})
export class DataTableComponent<T extends object> {
  readonly data = input.required<readonly T[]>();
  readonly columns = input.required<readonly DataTableColumn<T>[]>();
  readonly loading = input<boolean>(false);
  readonly loadingText = input<string>('Loading...');
  readonly errorMessage = input<string | null>(null);
  readonly emptyIcon = input<string>('inbox');
  readonly emptyTitle = input<string>('No records yet');
  readonly emptyDescription = input<string>();
  readonly clickableRows = input<boolean>(false);

  readonly sortActive = input<string>('');
  readonly sortDirection = input<'asc' | 'desc'>('asc');

  readonly paginated = input<boolean>(true);
  readonly totalElements = input<number>(0);
  readonly pageIndex = input<number>(0);
  readonly pageSize = input<number>(20);
  readonly pageSizeOptions = input<readonly number[]>([10, 20, 50]);

  readonly rowActions = input<readonly DataTableAction<T>[]>([]);
  readonly rowLabel = input<(row: T) => string>();

  readonly retry = output<void>();
  readonly sortChange = output<Sort>();
  readonly pageChange = output<PageEvent>();
  readonly rowClick = output<T>();
  readonly actionClick = output<DataTableActionEvent<T>>();

  protected readonly hasActions = computed(() => this.rowActions().length > 0);
  protected readonly displayedColumnKeys = computed(() => {
    const keys = this.columns().map((c) => c.key);
    return this.hasActions() ? [...keys, 'actions'] : keys;
  });

  protected rawValue(col: DataTableColumn<T>, row: T): unknown {
    if (col.value) {
      return col.value(row);
    }
    return (row as Record<string, unknown>)[col.key];
  }

  protected stringValue(col: DataTableColumn<T>, row: T): string {
    const val = this.rawValue(col, row);
    if (val === null || val === undefined) {
      return '';
    }
    return String(val);
  }

  protected chipValues(col: DataTableColumn<T>, row: T): readonly string[] {
    if (col.chips) {
      return col.chips(row) ?? [];
    }
    const raw = this.rawValue(col, row);
    return Array.isArray(raw) ? (raw as string[]) : [];
  }

  protected visibleChips(col: DataTableColumn<T>, row: T): readonly string[] {
    const all = this.chipValues(col, row);
    const max = col.maxChips;
    return max !== undefined && all.length > max ? all.slice(0, max) : all;
  }

  protected overflowChipsText(col: DataTableColumn<T>, row: T): string {
    const all = this.chipValues(col, row);
    const max = col.maxChips;
    if (max === undefined || all.length <= max) {
      return '';
    }
    return all.slice(max).join(', ');
  }

  protected overflowCount(col: DataTableColumn<T>, row: T): number {
    const all = this.chipValues(col, row);
    const max = col.maxChips;
    if (max === undefined || all.length <= max) {
      return 0;
    }
    return all.length - max;
  }

  protected onRowClick(row: T): void {
    if (this.clickableRows()) {
      this.rowClick.emit(row);
    }
  }

  protected onActionClick(actionId: string, row: T): void {
    this.actionClick.emit({ actionId, row });
  }

  protected visibleActionsFor(row: T): readonly DataTableAction<T>[] {
    return this.rowActions().filter((a) => !a.visible || a.visible(row));
  }

  protected actionsAriaLabel(row: T): string {
    const fn = this.rowLabel();
    return fn ? `Actions for ${fn(row)}` : 'Row actions';
  }
}
