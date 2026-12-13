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
import { MatIconModule } from '@angular/material/icon';
import { PageEvent } from '@angular/material/paginator';
import { Sort } from '@angular/material/sort';
import { Router, RouterLink } from '@angular/router';
import { finalize } from 'rxjs';
import { getErrorMessage } from '../../../../core/http/problem-detail';
import { DataTableComponent } from '../../../../shared/components/data-table/data-table.component';
import { DataTableColumn } from '../../../../shared/components/data-table/data-table.models';
import { PageHeaderComponent } from '../../../../shared/components/page-header/page-header.component';
import { Organization } from '../organization.models';
import { OrganizationsApi } from '../organizations.api';

@Component({
  selector: 'app-organization-list',
  standalone: true,
  imports: [
    RouterLink,
    MatButtonModule,
    MatIconModule,
    PageHeaderComponent,
    DataTableComponent,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './organization-list.component.html',
  styleUrl: './organization-list.component.scss',
})
export class OrganizationListComponent implements OnInit {
  private readonly api = inject(OrganizationsApi);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly columns: readonly DataTableColumn<Organization>[] = [
    { key: 'name', header: 'Name', sortable: true, bold: true },
    { key: 'key', header: 'Key', cellType: 'key', sortable: true },
    { key: 'status', header: 'Status', cellType: 'status', sortable: true },
    {
      key: 'entitlements',
      header: 'Entitlements',
      cellType: 'chips',
      emptyText: 'Core only',
    },
    {
      key: 'deviceLimit',
      header: 'Device limit',
      cellType: 'number',
      sortable: true,
      align: 'right',
    },
    {
      key: 'alertRuleLimit',
      header: 'Alert-rule limit',
      cellType: 'number',
      sortable: true,
      align: 'right',
    },
    { key: 'createdAt', header: 'Created', cellType: 'relative-time', sortable: true },
  ];

  protected readonly items = signal<Organization[]>([]);
  protected readonly totalElements = signal(0);
  protected readonly page = signal(0);
  protected readonly size = signal(20);
  protected readonly sortActive = signal('createdAt');
  protected readonly sortDirection = signal<'asc' | 'desc'>('desc');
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
          this.errorMessage.set(getErrorMessage(err, 'Failed to load organizations.'));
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

  protected openDetail(row: Organization): void {
    void this.router.navigate(['/platform/organizations', row.id]);
  }
}
