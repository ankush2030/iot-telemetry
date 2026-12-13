import { ChangeDetectionStrategy, Component, computed, model } from '@angular/core';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { ORG_FEATURE_OPTIONS, OrgFeature } from '../organization.models';

@Component({
  selector: 'app-feature-entitlements-picker',
  standalone: true,
  imports: [MatCheckboxModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './feature-entitlements-picker.component.html',
  styleUrl: './feature-entitlements-picker.component.scss',
})
export class FeatureEntitlementsPickerComponent {
  readonly selected = model<OrgFeature[]>([]);

  protected readonly featureOptions = ORG_FEATURE_OPTIONS;

  protected readonly allSelected = computed(() =>
    ORG_FEATURE_OPTIONS.every((option) => this.selected().includes(option.value)),
  );

  protected readonly someSelected = computed(() => {
    const count = this.selected().length;
    return count > 0 && count < ORG_FEATURE_OPTIONS.length;
  });

  protected toggleAll(checked: boolean): void {
    this.selected.set(
      checked ? ORG_FEATURE_OPTIONS.map((option) => option.value) : [],
    );
  }

  protected toggleFeature(feature: OrgFeature, checked: boolean): void {
    this.selected.update((current) => {
      if (checked) {
        return current.includes(feature) ? current : [...current, feature];
      }
      return current.filter((item) => item !== feature);
    });
  }
}
