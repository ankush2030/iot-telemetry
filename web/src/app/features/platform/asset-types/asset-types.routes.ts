import { Routes } from '@angular/router';

export const ASSET_TYPES_ROUTES: Routes = [
  {
    path: '',
    loadComponent: () =>
      import('./asset-type-list/asset-type-list.component').then(
        (m) => m.AssetTypeListComponent,
      ),
  },
  {
    path: ':id',
    loadComponent: () =>
      import('./asset-type-detail/asset-type-detail.component').then(
        (m) => m.AssetTypeDetailComponent,
      ),
  },
];
