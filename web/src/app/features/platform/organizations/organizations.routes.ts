import { Routes } from '@angular/router';

export const ORGANIZATIONS_ROUTES: Routes = [
  {
    path: '',
    loadComponent: () =>
      import('./organization-list/organization-list.component').then(
        (m) => m.OrganizationListComponent,
      ),
  },
  {
    path: 'onboard',
    loadComponent: () =>
      import('./organization-onboard/organization-onboard.component').then(
        (m) => m.OrganizationOnboardComponent,
      ),
  },
  {
    path: ':id',
    loadComponent: () =>
      import('./organization-detail/organization-detail.component').then(
        (m) => m.OrganizationDetailComponent,
      ),
  },
];
