import { Routes } from '@angular/router';
import { authGuard } from './core/guards/auth.guard';
import { roleGuard } from './core/guards/role.guard';
import { guestGuard } from './core/guards/guest.guard';

export const routes: Routes = [
  {
    path: '',
    redirectTo: 'login',
    pathMatch: 'full'
  },
  {
    path: 'login',
    canActivate: [guestGuard],
    loadComponent: () =>
        import('./features/auth/login/login').then(m => m.Login)
    },
  {
    path: 'admin',
    canActivate: [authGuard, roleGuard],
    data: { role: 'ADMIN' },
    loadComponent: () =>
      import('./features/admin/layout/layout').then(m => m.Layout)
  },
  {
    path: 'app',
    canActivate: [authGuard, roleGuard],
    data: { role: 'USER' },
    loadComponent: () =>
      import('./features/user/layout/layout').then(m => m.Layout)
  },
  {
    path: '**',
    redirectTo: 'login'
  }
];