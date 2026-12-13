import { ChangeDetectionStrategy, Component, input } from '@angular/core';

@Component({
  selector: 'app-key-chip',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './key-chip.component.html',
  styleUrl: './key-chip.component.scss',
})
export class KeyChipComponent {
  readonly value = input.required<string>();
}
