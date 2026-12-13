import { Routes } from '@angular/router';

export const DATA_POINTS_ROUTES: Routes = [
  {
    path: '',
    loadComponent: () =>
      import('./data-point-list/data-point-list.component').then(
        (m) => m.DataPointListComponent,
      ),
  },
];
