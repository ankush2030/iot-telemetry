import { BreakpointObserver } from '@angular/cdk/layout';
import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  input,
  signal,
} from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { MatIconModule } from '@angular/material/icon';
import { MatSidenavModule } from '@angular/material/sidenav';
import { MatTooltipModule } from '@angular/material/tooltip';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { map } from 'rxjs';
import { PermissionCode } from '../../core/auth/auth.models';
import { AuthService } from '../../core/auth/auth.service';
import { NavbarComponent } from '../../shared/components/navbar/navbar.component';

export interface ShellNavItem {
  label: string;
  route: string;
  icon: string;
  exact?: boolean;
  permission?: PermissionCode;
}

@Component({
  selector: 'app-shell-frame',
  standalone: true,
  imports: [
    RouterOutlet,
    RouterLink,
    RouterLinkActive,
    MatSidenavModule,
    MatIconModule,
    MatTooltipModule,
    NavbarComponent,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './shell-frame.component.html',
  styleUrl: './shell-frame.component.scss',
})
export class ShellFrameComponent {
  private readonly breakpointObserver = inject(BreakpointObserver);
  private readonly authService = inject(AuthService);

  readonly scopeLabel = input.required<string>();
  readonly navItems = input.required<ShellNavItem[]>();

  protected readonly collapsed = signal(false);
  protected readonly mobileOpened = signal(false);

  protected readonly isDesktop = toSignal(
    this.breakpointObserver
      .observe('(min-width: 960px)')
      .pipe(map((state) => state.matches)),
    { initialValue: true },
  );

  protected readonly visibleNavItems = computed(() => {
    this.authService.currentUser();
    return this.navItems().filter(
      (item) => !item.permission || this.authService.hasAuthority(item.permission),
    );
  });

  protected toggleNavigation(): void {
    if (this.isDesktop()) {
      this.collapsed.update((value) => !value);
    } else {
      this.mobileOpened.update((value) => !value);
    }
  }

  protected onNavClick(): void {
    if (!this.isDesktop()) {
      this.mobileOpened.set(false);
    }
  }
}
