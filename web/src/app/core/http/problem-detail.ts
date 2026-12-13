import { HttpErrorResponse } from '@angular/common/http';
import { FormGroup } from '@angular/forms';

export interface ProblemDetail {
  type?: string;
  title?: string;
  status?: number;
  detail?: string;
  instance?: string;
  errors?: Record<string, string>;
}

export function extractProblemDetail(error: unknown): ProblemDetail | null {
  if (!(error instanceof HttpErrorResponse)) {
    return null;
  }
  const body = error.error;
  if (!body || typeof body !== 'object') {
    return null;
  }
  return body as ProblemDetail;
}

export function getErrorMessage(
  error: unknown,
  fallback = 'An unexpected error occurred.',
): string {
  const problem = extractProblemDetail(error);
  if (problem?.detail) {
    return problem.detail;
  }
  if (problem?.title) {
    return problem.title;
  }
  if (error instanceof HttpErrorResponse) {
    if (error.status === 0) {
      return 'Server unavailable. Please check your connection.';
    }
    if (error.message) {
      return error.message;
    }
  }
  return fallback;
}

export function applyServerErrors(form: FormGroup, error: unknown): string | null {
  const problem = extractProblemDetail(error);
  if (!problem) {
    return getErrorMessage(error);
  }

  if (problem.errors && typeof problem.errors === 'object') {
    for (const [field, message] of Object.entries(problem.errors)) {
      const control = form.get(field);
      if (control) {
        control.setErrors({
          ...(control.errors ?? {}),
          server: message,
        });
        control.markAsTouched();
      }
    }
  }

  return problem.detail ?? problem.title ?? null;
}
