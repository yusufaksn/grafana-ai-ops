import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '../services/auth.service';

export const roleGuard: CanActivateFn = (route) => {
  const authService = inject(AuthService);
  const router = inject(Router);

  const role = authService.getRole();

  if (!authService.isAuthenticated()) {
    return router.createUrlTree(['/login']);
  }

  if (role === route.data['role']) {
    return true;
  }

  if (role === 'ADMIN') {
    return router.createUrlTree(['/admin']);
  }

  if (role === 'USER') {
    return router.createUrlTree(['/app']);
  }

  return router.createUrlTree(['/login']);
};