import '@fluentui/web-components/button/define.js';
import '@fluentui/web-components/checkbox/define.js';
import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, CUSTOM_ELEMENTS_SCHEMA, DestroyRef, inject, linkedSignal, signal } from '@angular/core';
import { Observable } from 'rxjs';
import { appointmentPage } from '../../core/appointment-search';
import { Appointment, formatDay, OUTCOME_LABELS, OUTCOMES, problems } from '../../core/appointments';
import { ClaraApi } from '../../core/clara-api';
import { GROUPS, outcomesFor } from '../../core/dispatch';
import { errorMessage } from '../../core/error-message';
import { today } from '../../core/summary';
import { VISIT_RESULTS, VisitResult } from '../../core/visits';
import { CurrentUser } from '../../core/current-user';
import { Conversation } from '../../shared/conversation/conversation';
import { ConversationButton } from '../../shared/conversation/conversation-button';
import { Icon } from '../../shared/icon/icon';
import { Pager } from '../../shared/pager/pager';

/** Um cancelamento de última hora precisa aparecer sem ninguém pedir. */
const REFRESH_MS = 30_000;
const FEEDBACK_MS = 5_000;

@Component({
  selector: 'app-dispatch',
  imports: [Conversation, ConversationButton, DatePipe, Icon, Pager],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  templateUrl: './dispatch.html',
  // Os filtros têm a mesma aparência dos de Agendamentos.
  styleUrls: ['../appointments/appointments.css', './dispatch.css'],
})
export class DispatchPage {
  private readonly api = inject(ClaraApi);

  protected readonly user = inject(CurrentUser);
  /** O agendamento cuja conversa está aberta. */
  protected readonly talking = signal<Appointment | null>(null);
  /** A foto aberta para análise. */
  protected readonly photo = signal<{ item: Appointment; url: string } | null>(null);
  protected readonly problems = problems;
  protected readonly visitResults = VISIT_RESULTS;
  protected readonly today = today;
  protected readonly error = signal('');
  protected readonly feedback = signal('');
  protected readonly saving = signal(false);
  private feedbackTimer?: ReturnType<typeof setTimeout>;

  protected readonly from = signal(today());
  protected readonly to = signal(today());
  protected readonly invalidPeriod = computed(() => !!this.from() && !!this.to() && this.from() > this.to());
  /** Nenhuma marcada mostra todas. */
  protected readonly selected = signal<ReadonlySet<string>>(new Set());

  /** Cada grupo tem a sua consulta e a sua página, que volta à primeira quando um filtro muda. */
  protected readonly groups = GROUPS.map((group) => {
    const page = linkedSignal(() => {
      this.from();
      this.to();
      this.selected();
      return 0;
    });
    const outcomes = computed(() => outcomesFor(group.outcomes, this.selected()));
    const result = appointmentPage(
      computed(() =>
        this.invalidPeriod() || !outcomes().length
          ? undefined
          : {
              from: this.from(),
              to: this.to(),
              outcomes: outcomes(),
              page: page(),
              extra: { dispatch: group.decision.toUpperCase() },
            },
      ),
    );
    return { ...group, page, result, hidden: computed(() => !outcomes().length) };
  });
  protected readonly failed = computed(() => this.groups.some((group) => group.result.error()));

  /** As visitas marcadas para registrar em lote. Mudar um filtro desmarca, para não salvar o que saiu da tela. */
  protected readonly checked = linkedSignal<ReadonlySet<number>>(() => {
    this.from();
    this.to();
    this.selected();
    return new Set();
  });
  protected readonly batchResult = linkedSignal<VisitResult | 'CLEAR' | ''>(() => {
    this.from();
    this.to();
    return '';
  });

  protected readonly formatDay = formatDay;
  protected readonly outcomes = OUTCOMES;
  protected readonly outcomeLabels = OUTCOME_LABELS;

  constructor() {
    let day = today();
    const timer = setInterval(() => {
      const now = today();
      // Quem estava vendo "hoje" continua vendo hoje depois da meia-noite.
      if (now !== day && this.from() === day && this.to() === day) {
        this.showToday();
      }
      day = now;
      this.reload();
    }, REFRESH_MS);
    inject(DestroyRef).onDestroy(() => {
      clearInterval(timer);
      clearTimeout(this.feedbackTimer);
      this.closePhoto();
    });
  }

  protected reload(): void {
    this.groups.forEach((group) => group.result.reload());
  }

  /** Uma visita só, direto na linha. */
  protected recordVisit(item: Appointment, result: VisitResult | ''): void {
    const request = this.api.recordVisit(item.number, result || null);
    this.save(request, result ? `Visita de ${item.customerName} salva: ${this.visitLabel(result)}` : `Registro de ${item.customerName} desfeito`);
  }

  /** As marcadas, todas de uma vez. */
  protected recordSelected(): void {
    const choice = this.batchResult();
    const numbers = [...this.checked()];
    if (!choice || !numbers.length) {
      return;
    }
    const result = choice === 'CLEAR' ? null : choice;
    const count = `${numbers.length} ${numbers.length === 1 ? 'visita' : 'visitas'}`;
    const message = result ? `${count}: ${this.visitLabel(result)}. Salvo com sucesso.` : `${count} sem registro. Salvo com sucesso.`;
    this.save(this.api.recordVisits(numbers, result), message, () => this.clearChecked());
  }

  protected check(numbers: number[], checked: boolean): void {
    this.checked.update((current) => {
      const next = new Set(current);
      numbers.forEach((number) => (checked ? next.add(number) : next.delete(number)));
      return next;
    });
  }

  protected clearChecked(): void {
    this.checked.set(new Set());
    this.batchResult.set('');
  }

  /** Só as visitas de hoje ou de antes podem ter resultado. */
  protected eligible(items: Appointment[]): number[] {
    const now = today();
    return items.filter((item) => item.date <= now).map((item) => item.number);
  }

  protected allChecked(numbers: number[]): boolean {
    return numbers.length > 0 && numbers.every((number) => this.checked().has(number));
  }

  private save(request: Observable<void>, message: string, done: () => void = () => {}): void {
    this.error.set('');
    this.saving.set(true);
    request.subscribe({
      next: () => {
        this.saving.set(false);
        done();
        this.notify(message);
        this.reload();
      },
      error: async (error: HttpErrorResponse) => {
        this.saving.set(false);
        this.feedback.set('');
        this.error.set(await errorMessage(error));
        this.reload();
      },
    });
  }

  private notify(message: string): void {
    clearTimeout(this.feedbackTimer);
    this.feedback.set(message);
    this.feedbackTimer = setTimeout(() => this.feedback.set(''), FEEDBACK_MS);
  }

  private visitLabel(result: VisitResult): string {
    return VISIT_RESULTS.find((item) => item.value === result)?.label ?? result;
  }

  protected openPhoto(item: Appointment): void {
    this.error.set('');
    this.api.photo(item.number).subscribe({
      next: (image) => {
        this.closePhoto();
        this.photo.set({ item, url: URL.createObjectURL(image) });
      },
      error: () => this.error.set('Não foi possível buscar a foto.'),
    });
  }

  protected closePhoto(): void {
    const open = this.photo();
    if (open) {
      URL.revokeObjectURL(open.url);
      this.photo.set(null);
    }
  }

  protected review(item: Appointment, approved: boolean): void {
    const message = `Foto de ${item.customerName} ${approved ? 'aprovada' : 'reprovada'}.`;
    this.save(this.api.reviewPhoto(item.number, approved), message, () => this.closePhoto());
  }

  protected reviewAddress(item: Appointment, useNew: boolean): void {
    const message = useNew
      ? `Endereço de ${item.customerName} atualizado.`
      : `Endereço atual de ${item.customerName} mantido.`;
    this.save(this.api.reviewAddress(item.number, useNew), message);
  }

  protected toggle(outcome: string, checked: boolean): void {
    this.selected.update((current) => {
      const next = new Set(current);
      if (checked) {
        next.add(outcome);
      } else {
        next.delete(outcome);
      }
      return next;
    });
  }

  protected clearOutcomes(): void {
    this.selected.set(new Set());
  }

  protected showToday(): void {
    this.from.set(today());
    this.to.set(today());
  }
}
