import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { tap } from 'rxjs';
import { AuthService } from './auth.service';

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const auth = inject(AuthService);
  const token = auth.token;
  if (!token || !request.url.startsWith('/api/') || request.url === '/api/cms/login') {
    return next(request);
  }

  const router = inject(Router);
  const authorized = request.clone({ setHeaders: { Authorization: `Bearer ${token}` } });
  return next(authorized).pipe(
    tap({
      error: (error) => {
        if (error.status === 401 && auth.token === token) {
          auth.clearToken();
          router.navigateByUrl('/login');
        }
      },
    }),
  );
};
