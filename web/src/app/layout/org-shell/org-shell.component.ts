import { ChangeDetectionStrategy, Component } from '@angular/core';
import {
  ShellFrameComponent,
  ShellNavItem,
} from '../shell-frame/shell-frame.component';

@Component({
  selector: 'app-org-shell',
  standalone: true,
  imports: [ShellFrameComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './org-shell.component.html',
  styleUrl: './org-shell.component.scss',
})
export class OrgShellComponent {
  protected readonly navItems: ShellNavItem[] = [
    {
      label: 'Overview',
      route: '/app',
      icon: 'space_dashboard',
      exact: true,
    },
    {
      label: 'Dashboard',
      route: '/app/dashboard',
      icon: 'monitoring',
      permission: 'DASHBOARD_VIEW',
    },
    {
      label: 'Telemetry',
      route: '/app/telemetry',
      icon: 'timeline',
      permission: 'TELEMETRY_READ',
    },
    {
      label: 'Assets',
      route: '/app/assets',
      icon: 'devices',
      permission: 'ASSETS_READ',
    },
    {
      label: 'Alerts',
      route: '/app/alerts',
      icon: 'notifications_active',
      permission: 'ALERT_RULES_READ',
    },
    {
      label: 'Users',
      route: '/app/users',
      icon: 'group',
      permission: 'USERS_READ',
    },
    {
      label: 'Roles',
      route: '/app/roles',
      icon: 'admin_panel_settings',
      permission: 'ROLES_READ',
    },
  ];
}
