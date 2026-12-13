import {
  Directive,
  TemplateRef,
  ViewContainerRef,
  effect,
  inject,
  input,
} from '@angular/core';
import { AuthService } from '../../core/auth/auth.service';

@Directive({
  selector: '[appHasPermission]',
  standalone: true,
})
export class HasPermissionDirective {
  private readonly templateRef = inject(TemplateRef<unknown>);
  private readonly viewContainer = inject(ViewContainerRef);
  private readonly authService = inject(AuthService);

  readonly appHasPermission = input.required<string | string[]>();

  private hasView = false;

  constructor() {
    effect(() => {
      // Read currentUser so effect re-evaluates whenever auth state changes
      this.authService.currentUser();
      const required = this.appHasPermission();
      const codes = Array.isArray(required) ? required : [required];
      const allowed = this.authService.hasAnyAuthority(...codes);

      if (allowed && !this.hasView) {
        this.viewContainer.createEmbeddedView(this.templateRef);
        this.hasView = true;
      } else if (!allowed && this.hasView) {
        this.viewContainer.clear();
        this.hasView = false;
      }
    });
  }
}
