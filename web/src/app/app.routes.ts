import { Routes } from '@angular/router';
import { devOnly } from './core/features';
import { AppointmentsPage } from './pages/appointments/appointments';
import { Dashboard } from './pages/dashboard/dashboard';
import { NewInstallationPage } from './pages/new-installation/new-installation';
import { ReportPage } from './pages/report/report';

export const routes: Routes = [
  { path: '', component: Dashboard, title: 'Dashboard · Clara' },
  { path: 'agendamentos', component: AppointmentsPage, title: 'Agendamentos · Clara' },
  {
    path: 'instalacoes/nova',
    component: NewInstallationPage,
    canMatch: [devOnly],
    title: 'Nova instalação · Clara',
  },
  { path: 'relatorios', component: ReportPage, title: 'Relatório · Clara' },
  { path: '**', redirectTo: '' },
];
