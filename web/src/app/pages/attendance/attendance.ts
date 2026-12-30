import '@fluentui/web-components/button/define.js';
import { DatePipe } from '@angular/common';
import { HttpErrorResponse, httpResource } from '@angular/common/http';
import { Component, CUSTOM_ELEMENTS_SCHEMA, effect, ElementRef, inject, signal, viewChild } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { formatDay } from '../../core/appointments';
import { Attendance, Resolution, SUBJECT_LABELS, Waiting, whatsappLink } from '../../core/attendance';
import { Shift } from '../../core/clara-api';
import { errorMessage } from '../../core/error-message';
import { LiveUpdates } from '../../core/live-updates';
import { Page } from '../../core/page';
import { today } from '../../core/summary';
import { Conversation } from '../../shared/conversation/conversation';
import { ConversationButton } from '../../shared/conversation/conversation-button';
import { Icon } from '../../shared/icon/icon';
import { Pager } from '../../shared/pager/pager';

@Component({
  selector: 'app-attendance',
  imports: [Conversation, ConversationButton, DatePipe, Icon, Pager],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  templateUrl: './attendance.html',
  styleUrls: ['../appointments/appointments.css', '../dispatch/dispatch.css', './attendance.css'],
})
export class AttendancePage {
  private readonly attendance = inject(Attendance);

  protected readonly page = signal(0);
  protected readonly waiting = httpResource<Page<Waiting>>(() => ({
    url: '/api/attendance',
    params: { page: this.page(), size: 20 },
  }));

  protected readonly talking = signal<Waiting | null>(null);
  /** Quem está sendo concluído; o formulário é um só. */
  protected readonly closing = signal<Waiting | null>(null);
  protected readonly resolution = signal<Resolution>('CONFIRMED');
  protected readonly note = signal('');
  protected readonly newDate = signal('');
  protected readonly newShift = signal<Shift>('MORNING');
  protected readonly saving = signal(false);
  protected readonly error = signal('');
  protected readonly feedback = signal('');

  private readonly form = viewChild<ElementRef<HTMLElement>>('form');

  protected readonly formatDay = formatDay;
  protected readonly subjects = SUBJECT_LABELS;
  protected readonly whatsappLink = whatsappLink;
  protected readonly today = today;

  constructor() {
    // O formulário abre no topo: sem rolar até ele, o clique numa linha de baixo parece não fazer nada.
    effect(() => this.form()?.nativeElement.scrollIntoView({ block: 'nearest' }));
    // O menu já atualiza o contador a cada aviso.
    inject(LiveUpdates)
      .changes.pipe(takeUntilDestroyed())
      .subscribe(() => this.waiting.reload());
    this.attendance.refreshCount();
  }

  protected reload(): void {
    this.waiting.reload();
    this.attendance.refreshCount();
  }

  /** A última mensagem da lista pode ter mudado enquanto a conversa estava aberta. */
  protected closeConversation(): void {
    this.talking.set(null);
    this.reload();
  }

  protected open(item: Waiting): void {
    this.closing.set(item);
    this.resolution.set('CONFIRMED');
    this.note.set('');
    this.newDate.set('');
    this.newShift.set('MORNING');
    this.error.set('');
    this.feedback.set('');
  }

  protected save(event: Event): void {
    event.preventDefault();
    const item = this.closing();
    if (!item) {
      return;
    }
    const resolution = this.resolution();
    const note = this.note().trim();
    const moved = resolution === 'RESCHEDULED';
    if (resolution !== 'CONFIRMED' && !note) {
      this.error.set('Informe o motivo.');
      return;
    }
    if (moved && (!this.newDate() || this.newDate() < today())) {
      this.error.set('Informe o novo dia, a partir de hoje.');
      return;
    }
    this.error.set('');
    this.saving.set(true);
    this.attendance
      .close(item.number, {
        resolution,
        note: note || null,
        newDate: moved ? this.newDate() : null,
        newShift: moved ? this.newShift() : null,
      })
      .subscribe({
        next: () => {
          this.saving.set(false);
          this.closing.set(null);
          this.feedback.set(`Atendimento de ${item.customerName} concluído.`);
          this.waiting.reload();
        },
        error: async (error: HttpErrorResponse) => {
          this.saving.set(false);
          this.error.set(await errorMessage(error));
          this.waiting.reload();
        },
      });
  }
}
