import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';

type StatusTone = 'active' | 'suspended' | 'neutral';

@Component({
  selector: 'app-status-chip',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './status-chip.component.html',
  styleUrl: './status-chip.component.scss',
})
export class StatusChipComponent {
  readonly status = input.required<string>();

  protected readonly tone = computed<StatusTone>(() => {
    const normalized = this.status().toUpperCase();
    if (normalized === 'ACTIVE') {
      return 'active';
    }
    if (normalized === 'SUSPENDED' || normalized === 'DISABLED') {
      return 'suspended';
    }
    return 'neutral';
  });

  protected readonly label = computed(() => {
    const raw = this.status();
    if (!raw) {
      return '';
    }
    return raw.charAt(0).toUpperCase() + raw.slice(1).toLowerCase();
  });
}
