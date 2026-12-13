import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { AuthService } from '../../../core/auth/auth.service';
import { KeyChipComponent } from '../../../shared/components/key-chip/key-chip.component';
import { PageHeaderComponent } from '../../../shared/components/page-header/page-header.component';
import { StatusChipComponent } from '../../../shared/components/status-chip/status-chip.component';

@Component({
  selector: 'app-org-home',
  standalone: true,
  imports: [PageHeaderComponent, StatusChipComponent, KeyChipComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './org-home.component.html',
  styleUrl: './org-home.component.scss',
})
export class OrgHomeComponent {
  protected readonly user = inject(AuthService).currentUser;
}
