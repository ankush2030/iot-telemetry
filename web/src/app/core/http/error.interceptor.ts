import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { AuthService } from '../auth/auth.service';
import { extractProblemDetail } from './problem-detail';

export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  const authService = inject(AuthService);
  const router = inject(Router);
  const snackBar = inject(MatSnackBar);

  return next(req).pipe(
    catchError((error: unknown) => {
      if (!(error instanceof HttpErrorResponse)) {
        return throwError(() => error);
      }

      const isLoginRequest = req.url.endsWith('/auth/login');

      if (error.status === 401 && !isLoginRequest) {
        const problem = extractProblemDetail(error);
        authService.logout(true, router.url);
        if (problem?.detail) {
          snackBar.open(problem.detail, 'Dismiss', { duration: 4000 });
        }
        return throwError(() => error);
      }

      if (error.status === 403) {
        const problem = extractProblemDetail(error);
        snackBar.open(
          problem?.detail ?? "You don't have permission to perform this action.",
          'Dismiss',
          { duration: 4000 },
        );
        return throwError(() => error);
      }

      if (error.status === 0 || error.status >= 500) {
        const message =
          error.status === 0
            ? 'Server unavailable. Check your connection.'
            : 'Something went wrong on the server.';
        snackBar.open(message, 'Dismiss', { duration: 5000 });
      }

      return throwError(() => error);
    }),
  );
};
