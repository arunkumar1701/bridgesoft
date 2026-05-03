import { Routes } from '@angular/router';
import { AuthComponent } from './auth/auth.component';
import { LayoutComponent } from './layout/layout.component';
import { authGuard } from './core/auth.guard';

export const routes: Routes = [
  { path: 'login',  component: AuthComponent },
  { path: 'signup', component: AuthComponent },
  {
    path: '',
    component: LayoutComponent,
    canActivate: [authGuard],
    children: [
      {
        path: 'dashboard',
        loadComponent: () => import('./dashboard/dashboard.component').then(c => c.DashboardComponent)
      },
      {
        path: 'vault',
        loadComponent: () => import('./vault/vault.component').then(c => c.VaultComponent)
      },
      {
        path: 'database',
        loadComponent: () => import('./database/database.component').then(c => c.DatabaseComponent),
        data: { role: 'ADMIN' }
      },
      {
        path: 'profile',
        loadComponent: () => import('./profile/profile.component').then(c => c.ProfileComponent)
      },
      {
        path: 'my-dashboards',
        loadComponent: () => import('./my-dashboards/my-dashboards.component').then(c => c.MyDashboardsComponent)
      },
      {
        // renamed from /admin → /users  (admin component)
        path: 'users',
        loadComponent: () => import('./admin/admin.component').then(c => c.AdminComponent),
        data: { role: 'ADMIN' }
      },
      // keep /admin redirect for any bookmarked URLs
      { path: 'admin', redirectTo: 'users', pathMatch: 'full' },
      { path: '', redirectTo: 'dashboard', pathMatch: 'full' }
    ]
  },
  { path: '**', redirectTo: '/login' }
];
