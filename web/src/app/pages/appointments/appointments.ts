import '@fluentui/web-components/button/define.js';
import '@fluentui/web-components/checkbox/define.js';
import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, CUSTOM_ELEMENTS_SCHEMA, inject, linkedSignal, signal } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router } from '@angular/router';
import { debounceTime } from 'rxjs';
import { appointmentPage } from '../../core/appointment-search';
import { formatDay, OUTCOME_LABELS, OUTCOMES } from '../../core/appointments';
import { ClaraApi } from '../../core/clara-api';
import { CurrentUser } from '../../core/current-user';
import { errorMessage } from '../../core/error-message';
import { Features } from '../../core/features';
import { Conversation } from '../../shared/conversation/conversation';
import { ConversationButton } from '../../shared/conversation/conversation-button';
import { Icon } from '../../shared/icon/icon';
import { Pager } from '../../shared/pager/pager';
import { InstallationImport } from './installation-import';

@Component({
  selector: 'app-appointments',
  imports: [Conversation, ConversationButton, DatePipe, Icon, InstallationImport, Pager],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  templateUrl: './appointments.html',
  styleUrl: './appointments.css',
})
export class AppointmentsPage {
  private readonly api = inject(ClaraApi);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly query = toSignal(this.route.queryParamMap);

  protected readonly me = inject(CurrentUser);
  protected readonly devEndpoints = inject(Features).devEndpoints;
  protected readonly search = signal('');

  /** A URL guarda o filtro, para o dashboard abrir a lista já filtrada e o "voltar" funcionar. */
  protected readonly selected = computed(
    () => new Set<string>(this.query()?.get('situacao')?.split(',').filter((value) => value in OUTCOME_LABELS)),
  );

  protected readonly from = computed(() => this.query()?.get('de') ?? '');
  protected readonly to = computed(() => this.query()?.get('ate') ?? '');
  /** Os que já viraram um novo agendamento, que o dashboard não conta. */
  protected readonly hideReplaced = computed(() => this.query()?.get('reagendados') === 'ocultar');
  protected readonly invalidPeriod = computed(() => !!this.from() && !!this.to() && this.from() > this.to());

  /** Espera a digitação parar antes de consultar o servidor. */
  private readonly text = toSignal(toObservable(this.search).pipe(debounceTime(300)), { initialValue: '' });

  private readonly filters = computed(() => ({
    from: this.from(),
    to: this.to(),
    outcomes: [...this.selected()],
    q: this.text().trim(),
    extra: (this.hideReplaced() ? { hideReplaced: 'true' } : {}) as Record<string, string>,
  }));
  /** Volta à primeira página quando um filtro muda. */
  protected readonly page = linkedSignal(() => {
    this.filters();
    return 0;
  });
  protected readonly appointments = appointmentPage(
    computed(() => (this.invalidPeriod() ? undefined : { ...this.filters(), page: this.page() })),
  );

  protected readonly talking = signal<{ number: number; customerName: string } | null>(null);
  protected readonly links = signal<Record<number, string>>({});
  protected readonly copied = signal<number | null>(null);
  protected readonly error = signal('');

  protected readonly formatDay = formatDay;
  protected readonly outcomes = OUTCOMES;
  protected readonly outcomeLabels = OUTCOME_LABELS;

  protected toggle(outcome: string, checked: boolean): void {
    const next = new Set(this.selected());
    if (checked) {
      next.add(outcome);
    } else {
      next.delete(outcome);
    }
    this.filterBy([...next]);
  }

  protected filterBy(outcomes: string[]): void {
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { situacao: outcomes.join() || null },
      queryParamsHandling: 'merge',
      replaceUrl: true,
    });
  }

  protected setHideReplaced(checked: boolean): void {
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { reagendados: checked ? 'ocultar' : null },
      queryParamsHandling: 'merge',
      replaceUrl: true,
    });
  }

  protected filterByDate(params: { de?: string | null; ate?: string | null }): void {
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: params,
      queryParamsHandling: 'merge',
      replaceUrl: true,
    });
  }

  protected showLink(number: number): void {
    this.error.set('');
    this.api.invitation(number).subscribe({
      next: ({ url }) => this.links.update((links) => ({ ...links, [number]: url })),
      error: async (error: HttpErrorResponse) => this.error.set(await errorMessage(error)),
    });
  }

  // Copiar em um segundo clique: o Safari só libera a área de transferência direto no gesto.
  protected async copy(number: number): Promise<void> {
    await navigator.clipboard.writeText(this.links()[number]);
    this.copied.set(number);
  }
}
