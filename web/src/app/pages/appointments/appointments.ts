import '@fluentui/web-components/button/define.js';
import '@fluentui/web-components/checkbox/define.js';
import { DatePipe } from '@angular/common';
import { HttpErrorResponse, httpResource } from '@angular/common/http';
import { Component, computed, CUSTOM_ELEMENTS_SCHEMA, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router } from '@angular/router';
import { Appointment, formatDay, OUTCOME_LABELS, OUTCOMES } from '../../core/appointments';
import { ClaraApi } from '../../core/clara-api';
import { errorMessage } from '../../core/error-message';
import { Features } from '../../core/features';
import { Icon } from '../../shared/icon/icon';

@Component({
  selector: 'app-appointments',
  imports: [DatePipe, Icon],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  templateUrl: './appointments.html',
  styleUrl: './appointments.css',
})
export class AppointmentsPage {
  private readonly api = inject(ClaraApi);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly query = toSignal(this.route.queryParamMap);

  protected readonly devEndpoints = inject(Features).devEndpoints;
  protected readonly appointments = httpResource<Appointment[]>(() => '/api/appointments');
  protected readonly search = signal('');

  /** A URL guarda o filtro, para o dashboard abrir a lista já filtrada e o "voltar" funcionar. */
  protected readonly selected = computed(
    () => new Set<string>(this.query()?.get('situacao')?.split(',').filter((value) => value in OUTCOME_LABELS)),
  );

  protected readonly filtered = computed(() => {
    if (!this.appointments.hasValue()) {
      return [];
    }
    const text = this.search().trim().toLocaleLowerCase('pt-BR');
    const selected = this.selected();
    return this.appointments
      .value()
      .filter((item) => !selected.size || selected.has(item.outcome))
      .filter((item) =>
        [item.customerName, item.phone, item.address].some((field) => field.toLocaleLowerCase('pt-BR').includes(text)),
      );
  });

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
