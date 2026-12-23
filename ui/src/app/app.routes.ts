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
      import('./features/auth/login/login')
        .then(m => m.Login)
  },
  {
    path: 'admin',
    canActivate: [authGuard, roleGuard],
    data: { role: 'ADMIN' },
    loadComponent: () =>
      import('./features/admin/layout/layout')
        .then(m => m.Layout),
    children: [
      {
        path: '',
        redirectTo: 'users',
        pathMatch: 'full'
      },
      {
        path: 'users',
        loadComponent: () =>
          import('./features/admin/users/users')
            .then(m => m.Users)
      },
      {
        path: 'ai-providers',
        loadComponent: () =>
          import('./features/admin/ai-providers/ai-providers')
            .then(m => m.AiProviders)
      },
      {
        path: 'ai-models',
        loadComponent: () =>
          import('./features/admin/ai-models/ai-models')
            .then(m => m.AiModels)
      },
      {
        path: 'ai-system-prompts',
        loadComponent: () =>
          import('./features/admin/ai-system-prompts/ai-system-prompts')
            .then(m => m.AiSystemPrompts)
      },
      {
        path: 'mcp-servers',
        loadComponent: () =>
          import('./features/admin/mcp-servers/mcp-servers')
            .then(m => m.McpServers)
      },
      {
        path: 'mcp-tools',
        loadComponent: () =>
          import('./features/admin/mcp-tools/mcp-tools')
            .then(m => m.McpTools)
      },
      {
        path: 'usage-limits',
        loadComponent: () =>
          import('./features/admin/usage-limits/usage-limits')
            .then(m => m.UsageLimits)
      },
      {
        path: 'token-usage',
        loadComponent: () =>
          import('./features/admin/token-usage/token-usage')
            .then(m => m.TokenUsage)
      }
    ]
  },
  {
    path: 'app',
    canActivate: [authGuard, roleGuard],
    data: { role: 'USER' },
    loadComponent: () =>
      import('./features/user/layout/layout')
        .then(m => m.Layout),
    children: [
      {
        path: '',
        redirectTo: 'assistant',
        pathMatch: 'full'
      },
      {
        path: 'assistant',
        loadComponent: () =>
          import('./features/user/assistant/assistant')
            .then(m => m.Assistant)
      }
    ]
  },
  {
    path: '**',
    redirectTo: 'login'
  }
];
