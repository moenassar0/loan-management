import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

export const authGuard: CanActivateFn = (route) => {
  const authenticated = !!inject(AuthService).token;
  const router = inject(Router);

  if (route.routeConfig?.path === 'login') {
    return authenticated ? router.parseUrl('/home') : true;
  }
  return authenticated ? true : router.parseUrl('/login');
};
