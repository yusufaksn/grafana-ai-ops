import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '../services/auth.service';

export const guestGuard: CanActivateFn = () => {
  const authService = inject(AuthService);
  const router = inject(Router);

  if (!authService.isAuthenticated()) {
    return true;
  }

  switch (authService.getRole()) {
    case 'ADMIN':
      return router.createUrlTree(['/admin']);

    case 'USER':
      return router.createUrlTree(['/app']);

    default:
      authService.logout();
      return true;
  }
};