import { Routes } from '@angular/router';
import { adminOnly } from './core/admin-only';
import { signedIn } from './core/auth';
import { devOnly } from './core/features';
import { Shell } from './layout/shell';
import { Dashboard } from './pages/dashboard/dashboard';
import { LoginPage } from './pages/login/login';

export const routes: Routes = [
  { path: 'login', component: LoginPage, title: 'Entrar · Clara' },
  {
    path: '',
    component: Shell,
    canActivate: [signedIn],
    children: [
      { path: '', component: Dashboard, title: 'Dashboard · Clara' },
      { path: 'economia', loadComponent: () => import('./pages/savings/savings').then((m) => m.SavingsPage), title: 'Economia · Clara' },
      { path: 'agendamentos', loadComponent: () => import('./pages/appointments/appointments').then((m) => m.AppointmentsPage), title: 'Agendamentos · Clara' },
      { path: 'despacho', loadComponent: () => import('./pages/dispatch/dispatch').then((m) => m.DispatchPage), title: 'Despacho · Clara' },
      { path: 'atendimento', loadComponent: () => import('./pages/attendance/attendance').then((m) => m.AttendancePage), title: 'Atendimento · Clara' },
      {
        path: 'instalacoes/nova',
        loadComponent: () =>
          import('./pages/new-installation/new-installation').then((m) => m.NewInstallationPage),
        canMatch: [devOnly],
        title: 'Nova instalação · Clara',
      },
      { path: 'administrador', loadComponent: () => import('./pages/admin/admin').then((m) => m.AdminPage), canActivate: [adminOnly], title: 'Administrador · Clara' },
      {
        path: 'administrador/clientes',
        loadComponent: () => import('./pages/customers/customers').then((m) => m.CustomersPage),
        canActivate: [adminOnly],
        title: 'Clientes · Clara',
      },
      { path: 'usuario', loadComponent: () => import('./pages/user/user').then((m) => m.UserPage), title: 'Usuário · Clara' },
      { path: 'relatorios', loadComponent: () => import('./pages/report/report').then((m) => m.ReportPage), title: 'Relatório · Clara' },
    ],
  },
  { path: '**', redirectTo: '' },
];
