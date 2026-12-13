import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { PermissionCode } from '../auth/auth.models';
import { AuthService } from '../auth/auth.service';

export function permissionGuard(requiredPermission?: PermissionCode): CanActivateFn {
  return (route) => {
    const authService = inject(AuthService);
    const router = inject(Router);

    const permission =
      requiredPermission ?? (route.data['permission'] as PermissionCode | undefined);

    if (!permission || authService.hasAuthority(permission)) {
      return true;
    }

    return router.createUrlTree([authService.homeRoute()]);
  };
}
