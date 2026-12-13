import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { UserType } from '../auth/auth.models';
import { AuthService } from '../auth/auth.service';

export function userTypeGuard(expectedType: UserType): CanActivateFn {
  return () => {
    const authService = inject(AuthService);
    const router = inject(Router);

    if (authService.userType() === expectedType) {
      return true;
    }

    return router.createUrlTree([authService.homeRoute()]);
  };
}
