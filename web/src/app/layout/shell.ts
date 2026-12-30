import '@fluentui/web-components/button/define.js';
import { Component, computed, CUSTOM_ELEMENTS_SCHEMA, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { filter, map } from 'rxjs';
import { Attendance } from '../core/attendance';
import { Auth } from '../core/auth';
import { CurrentUser } from '../core/current-user';
import { Features } from '../core/features';
import { LiveUpdates } from '../core/live-updates';
import { Icon } from '../shared/icon/icon';
import { IconName } from '../shared/icon/icons';

interface Item {
  path: string;
  label: string;
  icon: IconName;
  devOnly?: boolean;
  adminOnly?: boolean;
}

const SECTIONS: { title: string; items: Item[] }[] = [
  {
    title: 'Operação',
    items: [
      { path: '/', label: 'Dashboard', icon: 'layoutDashboard' },
      { path: '/despacho', label: 'Despacho', icon: 'calendarCheck' },
      { path: '/atendimento', label: 'Atendimento', icon: 'headset' },
      { path: '/agendamentos', label: 'Agendamentos', icon: 'calendarDays' },
      { path: '/instalacoes/nova', label: 'Nova instalação', icon: 'calendarPlus', devOnly: true },
    ],
  },
  {
    title: 'Dados',
    items: [
      { path: '/economia', label: 'Economia', icon: 'piggyBank' },
      { path: '/relatorios', label: 'Relatório', icon: 'fileSpreadsheet' },
    ],
  },
  {
    title: 'Administrador',
    items: [
      { path: '/administrador', label: 'Usuários', icon: 'shield', adminOnly: true },
      { path: '/administrador/clientes', label: 'Clientes', icon: 'contact', adminOnly: true },
    ],
  },
  { title: 'Conta', items: [{ path: '/usuario', label: 'Usuário', icon: 'userRound' }] },
];

const NARROW = '(max-width: 800px)';

@Component({
  selector: 'app-shell',
  imports: [Icon, RouterLink, RouterLinkActive, RouterOutlet],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  providers: [CurrentUser],
  templateUrl: './shell.html',
  styleUrl: './shell.css',
})
export class Shell {
  /** O item continua marcado quando a tela tem filtros na URL. */
  protected readonly matchPath = {
    paths: 'exact',
    queryParams: 'ignored',
    matrixParams: 'ignored',
    fragment: 'ignored',
  } as const;

  private readonly router = inject(Router);
  private readonly auth = inject(Auth);
  protected readonly user = inject(CurrentUser);
  private readonly devEndpoints = inject(Features).devEndpoints;

  private readonly url = toSignal(
    this.router.events.pipe(
      filter((event) => event instanceof NavigationEnd),
      map((event) => event.urlAfterRedirects.split('?')[0]),
    ),
    { initialValue: this.router.url },
  );

  protected readonly sections = computed(() =>
    SECTIONS.map(({ title, items }) => ({
      title,
      items: items.filter(
        (item) => (!item.devOnly || this.devEndpoints()) && (!item.adminOnly || this.user.value()?.admin),
      ),
    })).filter((section) => section.items.length),
  );

  protected readonly current = computed(
    () => SECTIONS.flatMap((section) => section.items).find((item) => item.path === this.url().split('?')[0])?.label,
  );

  protected readonly open = signal(!this.narrow());

  protected readonly waiting = inject(Attendance).count;

  constructor() {
    const attendance = inject(Attendance);
    attendance.refreshCount();
    inject(LiveUpdates)
      .changes.pipe(takeUntilDestroyed())
      .subscribe(() => attendance.refreshCount());
  }

  protected logout(): void {
    void this.auth.logout();
  }

  protected toggle(): void {
    this.open.update((open) => !open);
  }

  /** Em telas estreitas o menu cobre o conteúdo, então fecha depois da escolha. */
  protected chosen(): void {
    if (this.narrow()) {
      this.open.set(false);
    }
  }

  private narrow(): boolean {
    return globalThis.matchMedia?.(NARROW).matches ?? false;
  }
}
