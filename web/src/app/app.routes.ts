import { Routes } from '@angular/router';
import { authGuard } from './core/guards/auth.guard';
import { passwordChangeGuard } from './core/guards/password-change.guard';
import { userTypeGuard } from './core/guards/user-type.guard';

export const routes: Routes = [
  { path: '', redirectTo: 'login', pathMatch: 'full' },
  {
    path: '',
    loadChildren: () =>
      import('./features/auth/auth.routes').then((m) => m.AUTH_ROUTES),
  },
  {
    path: 'platform',
    loadComponent: () =>
      import('./layout/platform-shell/platform-shell.component').then(
        (m) => m.PlatformShellComponent,
      ),
    canActivate: [authGuard, passwordChangeGuard, userTypeGuard('PLATFORM')],
    children: [
      { path: '', redirectTo: 'organizations', pathMatch: 'full' },
      {
        path: 'organizations',
        loadChildren: () =>
          import('./features/platform/organizations/organizations.routes').then(
            (m) => m.ORGANIZATIONS_ROUTES,
          ),
      },
      {
        path: 'data-points',
        loadChildren: () =>
          import('./features/platform/data-points/data-points.routes').then(
            (m) => m.DATA_POINTS_ROUTES,
          ),
      },
      {
        path: 'asset-types',
        loadChildren: () =>
          import('./features/platform/asset-types/asset-types.routes').then(
            (m) => m.ASSET_TYPES_ROUTES,
          ),
      },
    ],
  },
  {
    path: 'app',
    loadComponent: () =>
      import('./layout/org-shell/org-shell.component').then(
        (m) => m.OrgShellComponent,
      ),
    canActivate: [authGuard, passwordChangeGuard, userTypeGuard('ORG')],
    loadChildren: () =>
      import('./features/org/org.routes').then((m) => m.ORG_ROUTES),
  },
  {
    path: '**',
    loadComponent: () =>
      import('./features/not-found/not-found.component').then(
        (m) => m.NotFoundComponent,
      ),
  },
];
