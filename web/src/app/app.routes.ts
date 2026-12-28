import { Routes } from '@angular/router';
import { signedIn } from './core/auth';
import { devOnly } from './core/features';
import { Shell } from './layout/shell';
import { AppointmentsPage } from './pages/appointments/appointments';
import { Dashboard } from './pages/dashboard/dashboard';
import { LoginPage } from './pages/login/login';
import { NewInstallationPage } from './pages/new-installation/new-installation';
import { ReportPage } from './pages/report/report';
import { UserPage } from './pages/user/user';

export const routes: Routes = [
  { path: 'login', component: LoginPage, title: 'Entrar · Clara' },
  {
    path: '',
    component: Shell,
    canActivate: [signedIn],
    children: [
      { path: '', component: Dashboard, title: 'Dashboard · Clara' },
      { path: 'agendamentos', component: AppointmentsPage, title: 'Agendamentos · Clara' },
      {
        path: 'instalacoes/nova',
        component: NewInstallationPage,
        canMatch: [devOnly],
        title: 'Nova instalação · Clara',
      },
      { path: 'usuario', component: UserPage, title: 'Usuário · Clara' },
      { path: 'relatorios', component: ReportPage, title: 'Relatório · Clara' },
    ],
  },
  { path: '**', redirectTo: '' },
];
