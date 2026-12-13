import { ChangeDetectionStrategy, Component } from '@angular/core';
import {
  ShellFrameComponent,
  ShellNavItem,
} from '../shell-frame/shell-frame.component';

@Component({
  selector: 'app-platform-shell',
  standalone: true,
  imports: [ShellFrameComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './platform-shell.component.html',
  styleUrl: './platform-shell.component.scss',
})
export class PlatformShellComponent {
  protected readonly navItems: ShellNavItem[] = [
    {
      label: 'Organizations',
      route: '/platform/organizations',
      icon: 'corporate_fare',
    },
    {
      label: 'Data points',
      route: '/platform/data-points',
      icon: 'sensors',
    },
    {
      label: 'Asset types',
      route: '/platform/asset-types',
      icon: 'category',
    },
  ];
}
