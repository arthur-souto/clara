import '@fluentui/web-components/button/define.js';
import { DatePipe } from '@angular/common';
import { httpResource } from '@angular/common/http';
import { Component, computed, CUSTOM_ELEMENTS_SCHEMA, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { appointmentPage } from '../../core/appointment-search';
import { Activity, Appointment, formatDay, MOVEMENT_LABELS, OUTCOME_LABELS } from '../../core/appointments';
import { Page } from '../../core/page';
import { Conversation } from '../../shared/conversation/conversation';
import { Counts, NEEDS_ATTENTION, summarize, today, WAITING } from '../../core/summary';
import { ConversationButton } from '../../shared/conversation/conversation-button';
import { Icon } from '../../shared/icon/icon';
import { Pager } from '../../shared/pager/pager';

@Component({
  selector: 'app-dashboard',
  imports: [Conversation, ConversationButton, DatePipe, Icon, Pager, RouterLink],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.css',
})
export class Dashboard {
  protected readonly counts = httpResource<Counts>(() => '/api/appointments/summary');
  protected readonly activities = httpResource<Page<Activity>>(() => '/api/activities?size=10');
  protected readonly upcoming = appointmentPage(
    signal({ from: today(), to: '', outcomes: [], page: 0, size: 8, extra: { hideReplaced: 'true' } }).asReadonly(),
  );
  protected readonly attentionPage = signal(0);
  protected readonly attention = appointmentPage(
    computed(() => ({
      from: '',
      to: '',
      outcomes: NEEDS_ATTENTION,
      page: this.attentionPage(),
      size: 20,
      // O que já virou um novo agendamento não precisa mais de ninguém.
      extra: { hideReplaced: 'true' },
    })),
  );

  protected readonly summary = computed(() => (this.counts.hasValue() ? summarize(this.counts.value()) : null));

  protected readonly talking = signal<Appointment | null>(null);

  protected readonly filters = {
    all: { reagendados: 'ocultar' },
    confirmed: { situacao: 'CONFIRMED', reagendados: 'ocultar' },
    waiting: { situacao: WAITING.join(), reagendados: 'ocultar' },
    attention: { situacao: NEEDS_ATTENTION.join(), reagendados: 'ocultar' },
  };

  protected readonly formatDay = formatDay;
  protected readonly outcomeLabels = OUTCOME_LABELS;
  protected readonly movementLabels = MOVEMENT_LABELS;

  protected reload(): void {
    this.counts.reload();
    this.upcoming.reload();
    this.attention.reload();
    this.activities.reload();
  }
}
