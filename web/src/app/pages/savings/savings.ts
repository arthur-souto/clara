import '@fluentui/web-components/button/define.js';
import { CurrencyPipe, DecimalPipe } from '@angular/common';
import { HttpErrorResponse, httpResource } from '@angular/common/http';
import { Component, computed, CUSTOM_ELEMENTS_SCHEMA, inject, signal } from '@angular/core';
import { ClaraApi } from '../../core/clara-api';
import { CurrentUser } from '../../core/current-user';
import { errorMessage } from '../../core/error-message';
import { today } from '../../core/summary';
import { Savings, VISIT_RESULTS } from '../../core/visits';

@Component({
  selector: 'app-savings',
  imports: [CurrencyPipe, DecimalPipe],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  templateUrl: './savings.html',
  styleUrl: '../dashboard/dashboard.css',
})
export class SavingsPage {
  private readonly api = inject(ClaraApi);
  protected readonly user = inject(CurrentUser);

  /** Começa no mês corrente; um campo vazio deixa aquele lado em aberto. */
  protected readonly from = signal(today().slice(0, 8) + '01');
  protected readonly to = signal('');
  protected readonly invalidPeriod = computed(() => !!this.from() && !!this.to() && this.from() > this.to());

  protected readonly savings = httpResource<Savings>(() => {
    if (this.invalidPeriod()) {
      return undefined;
    }
    const params = Object.fromEntries(Object.entries({ from: this.from(), to: this.to() }).filter(([, value]) => value));
    return { url: '/api/savings', params };
  });

  protected readonly losses = computed(() => {
    if (!this.savings.hasValue()) {
      return [];
    }
    const data = this.savings.value();
    return VISIT_RESULTS.filter(({ value }) => value !== 'DONE').map(({ value, label }) => ({
      label: label.replace('Perdida: ', ''),
      count: data.results[value],
      percent: data.lost ? Math.round((data.results[value] / data.lost) * 100) : 0,
    }));
  });

  protected readonly error = signal('');
  protected readonly saved = signal(false);

  protected saveCost(event: Event, value: string): void {
    event.preventDefault();
    this.error.set('');
    this.saved.set(false);
    const cost = Number(value.replace(',', '.'));
    if (!value.trim() || !Number.isFinite(cost) || cost < 0) {
      this.error.set('Informe o custo em reais, por exemplo 120,50.');
      return;
    }
    this.api.saveVisitCost(cost).subscribe({
      next: () => {
        this.saved.set(true);
        this.savings.reload();
      },
      error: async (error: HttpErrorResponse) => this.error.set(await errorMessage(error)),
    });
  }
}
