import { Routes } from '@angular/router';
import { authGuard } from './core/auth.guard';
import { ShellComponent } from './layout/shell.component';

export const routes: Routes = [
  { path: 'login', loadComponent: () => import('./pages/login.component').then((m) => m.LoginComponent) },
  {
    path: '',
    component: ShellComponent,
    canActivate: [authGuard],
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
      {
        path: 'dashboard',
        title: 'Dashboard',
        loadComponent: () => import('./pages/dashboard.component').then((m) => m.DashboardComponent),
      },
      {
        path: 'transacciones',
        title: 'Transacciones',
        loadComponent: () => import('./pages/transacciones.component').then((m) => m.TransaccionesComponent),
      },
      {
        path: 'comercios',
        title: 'Comercios',
        loadComponent: () => import('./pages/comercios.component').then((m) => m.ComerciosComponent),
      },
      {
        path: 'incidencias',
        title: 'Incidencias',
        loadComponent: () => import('./pages/incidencias.component').then((m) => m.IncidenciasComponent),
      },
      {
        path: 'conciliacion',
        title: 'Conciliación',
        loadComponent: () => import('./pages/conciliacion.component').then((m) => m.ConciliacionComponent),
      },
    ],
  },
  { path: '**', redirectTo: '' },
];
