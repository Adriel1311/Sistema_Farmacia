import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService, defaultRouteForRole } from '../services/auth.service';

export const authGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  const router = inject(Router);

  if (auth.isAuthenticated()) {
    return true;
  }

  return router.createUrlTree(['/auth/login'], { queryParams: { returnUrl: state.url } });
};

export const guestGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  const router = inject(Router);

  if (!auth.isAuthenticated()) {
    return true;
  }

  // Si ya está autenticado y NO está en login, redirigir a su dashboard
  // Permitir acceso a /auth/login siempre para que el usuario vea la pantalla de login
  if (state.url === '/auth/login') {
    return true;
  }

  return router.createUrlTree([defaultRouteForRole(auth.getRole())]);
};
