import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatMenuModule } from '@angular/material/menu';
import { MatTooltipModule } from '@angular/material/tooltip';
import { ThemeMode, ThemeService } from '../../../core/theme/theme.service';

@Component({
  selector: 'app-theme-toggle',
  standalone: true,
  imports: [MatButtonModule, MatIconModule, MatMenuModule, MatTooltipModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './theme-toggle.component.html',
  styleUrl: './theme-toggle.component.scss',
})
export class ThemeToggleComponent {
  protected readonly themeService = inject(ThemeService);

  protected readonly options: ReadonlyArray<{
    value: ThemeMode;
    label: string;
    icon: string;
  }> = [
    { value: 'light', label: 'Light', icon: 'light_mode' },
    { value: 'dark', label: 'Dark', icon: 'dark_mode' },
    { value: 'system', label: 'System', icon: 'desktop_windows' },
  ];

  protected readonly activeIcon = computed(() => {
    const mode = this.themeService.mode();
    if (mode === 'light') {
      return 'light_mode';
    }
    if (mode === 'dark') {
      return 'dark_mode';
    }
    return this.themeService.effectiveTheme() === 'dark' ? 'dark_mode' : 'light_mode';
  });

  protected readonly modeLabel = computed(() => {
    const mode = this.themeService.mode();
    return mode.charAt(0).toUpperCase() + mode.slice(1);
  });

  protected selectMode(mode: ThemeMode): void {
    this.themeService.setMode(mode);
  }
}
