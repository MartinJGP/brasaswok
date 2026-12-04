import { HttpInterceptorFn, HttpErrorResponse } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { AuthService } from '../services/auth.service';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const authService = inject(AuthService);
  const router = inject(Router);
  const token = authService.token();

  let cloned = req;
  if (token) {
    cloned = req.clone({
      setHeaders: {
        Authorization: `Bearer ${token}`
      }
    });
  }

  const isAuthEndpoint =
    req.url.includes('/api/auth/login') || req.url.includes('/api/auth/register');

  return next(cloned).pipe(
    catchError((error: HttpErrorResponse) => {
      if (!isAuthEndpoint) {
        if (error.status === 403) {
          router.navigate(['/forbidden']);
        } else if (error.status === 401) {
          authService.logout(true);
        }
      }
      return throwError(() => error);
    })
  );
};
