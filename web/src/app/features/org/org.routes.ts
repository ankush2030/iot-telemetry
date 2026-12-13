import { Routes } from '@angular/router';
import { permissionGuard } from '../../core/guards/permission.guard';

export const ORG_ROUTES: Routes = [
  {
    path: '',
    loadComponent: () =>
      import('./home/org-home.component').then((m) => m.OrgHomeComponent),
  },
  {
    path: 'dashboard',
    canActivate: [permissionGuard('DASHBOARD_VIEW')],
    loadComponent: () =>
      import('./dashboard/dashboard.component').then((m) => m.DashboardComponent),
  },
  {
    path: 'telemetry',
    canActivate: [permissionGuard('TELEMETRY_READ')],
    loadComponent: () =>
      import('./telemetry/telemetry.component').then((m) => m.TelemetryComponent),
  },
  {
    path: 'assets',
    canActivate: [permissionGuard('ASSETS_READ')],
    loadComponent: () =>
      import('./assets/assets.component').then((m) => m.AssetsComponent),
  },
  {
    path: 'alerts',
    canActivate: [permissionGuard('ALERT_RULES_READ')],
    loadComponent: () =>
      import('./alerts/alerts.component').then((m) => m.AlertsComponent),
  },
  {
    path: 'users',
    canActivate: [permissionGuard('USERS_READ')],
    loadComponent: () =>
      import('./users/users.component').then((m) => m.UsersComponent),
  },
  {
    path: 'roles',
    canActivate: [permissionGuard('ROLES_READ')],
    loadComponent: () =>
      import('./roles/roles.component').then((m) => m.RolesComponent),
  },
];
