import '@fluentui/web-components/button/define.js';
import { DatePipe } from '@angular/common';
import { HttpClient, httpResource } from '@angular/common/http';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import {
  afterNextRender,
  afterRenderEffect,
  Component,
  computed,
  CUSTOM_ELEMENTS_SCHEMA,
  effect,
  ElementRef,
  inject,
  input,
  linkedSignal,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { Attendance } from '../../core/attendance';
import { LiveUpdates } from '../../core/live-updates';
import { Page } from '../../core/page';
import { Icon } from '../icon/icon';

export interface ChatMessage {
  id: number;
  channel: 'TELEGRAM' | 'WHATSAPP';
  fromCompany: boolean;
  text: string;
  location: { latitude: number; longitude: number } | null;
  photo: boolean;
  delivered: boolean;
  at: string;
}

/** A foto vem pela API, porque um <img> não envia o token. */
@Component({
  selector: 'app-chat-photo',
  template: `
    @if (url(); as source) {
      <img [src]="source" alt="Foto enviada pelo cliente" />
    } @else {
      <span>{{ image.error() ? 'Foto não disponível' : 'Carregando foto…' }}</span>
    }
  `,
  styles: `
    img {
      display: block;
      max-width: 100%;
      max-height: 280px;
      border-radius: var(--borderRadiusMedium);
    }
  `,
})
export class ChatPhoto {
  readonly source = input.required<string>();
  protected readonly image = httpResource.blob(() => this.source());
  protected readonly url = signal<string | null>(null);

  constructor() {
    effect((onCleanup) => {
      const url = this.image.hasValue() ? URL.createObjectURL(this.image.value()) : null;
      this.url.set(url);
      onCleanup(() => url && URL.revokeObjectURL(url));
    });
  }
}

/** A sessão de um agendamento, com a aparência do canal em que aconteceu. */
@Component({
  selector: 'app-conversation',
  imports: [ChatPhoto, DatePipe, Icon],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  templateUrl: './conversation.html',
  styleUrl: './conversation.css',
})
export class Conversation {
  private readonly http = inject(HttpClient);

  readonly appointment = input.required<number>();
  readonly customer = input.required<string>();
  readonly closed = output<void>();
  /** Só quem está em atendimento recebe mensagem escrita pelo painel. */
  readonly replyable = input(false);

  private readonly attendance = inject(Attendance);
  protected readonly draft = signal('');
  protected readonly sending = signal(false);

  /** A página 0 é a das mensagens mais recentes. */
  protected readonly page = linkedSignal(() => {
    this.appointment();
    return 0;
  });
  protected readonly messages = httpResource<Page<ChatMessage>>(() => ({
    url: `/api/appointments/${this.appointment()}/messages`,
    params: { page: this.page(), size: 50 },
  }));
  protected readonly items = computed(() => (this.messages.hasValue() ? this.messages.value().items : []));
  protected readonly channel = computed(() => this.items().at(-1)?.channel ?? 'TELEGRAM');
  protected readonly older = computed(() => {
    const data = this.messages.hasValue() ? this.messages.value() : null;
    return !!data && (data.page + 1) * data.size < data.total;
  });
  protected readonly downloading = signal(false);
  protected readonly error = signal('');

  /** O WhatsApp só aceita texto livre até 24 horas depois de o cliente escrever. */
  protected readonly expired = computed(() => {
    const heard = [...this.items()].reverse().find((message) => !message.fromCompany);
    return this.channel() === 'WHATSAPP' && !!heard && Date.now() - Date.parse(heard.at) >= 24 * 60 * 60 * 1000;
  });

  constructor() {
    // Só com o foco dentro da janela o Esc chega a ela.
    afterNextRender(() => this.backdrop()?.nativeElement.focus());
    // Abre e continua na última mensagem; quem subiu para ler só é levado quando chega outra.
    afterRenderEffect(() => {
      const list = this.list()?.nativeElement;
      if (this.newest() !== undefined && list) {
        list.scrollTop = list.scrollHeight;
      }
    });
    // A resposta do cliente aparece sem ninguém pedir.
    inject(LiveUpdates)
      .changes.pipe(takeUntilDestroyed())
      .subscribe(() => this.messages.reload());
  }

  protected send(): void {
    const text = this.draft().trim();
    if (!text || this.sending() || this.expired()) {
      return;
    }
    this.sending.set(true);
    this.error.set('');
    this.attendance.reply(this.appointment(), text).subscribe({
      next: () => {
        this.sending.set(false);
        this.draft.set('');
        this.page.set(0);
        this.messages.reload();
      },
      error: () => {
        this.sending.set(false);
        this.error.set('A mensagem não foi entregue. Atualize a conversa e tente de novo.');
        this.messages.reload();
      },
    });
  }

  private readonly list = viewChild<ElementRef<HTMLElement>>('list');
  private readonly backdrop = viewChild<ElementRef<HTMLElement>>('backdrop');
  private readonly newest = computed(() => this.items().at(-1)?.id);

  protected day(message: ChatMessage): string {
    return new Date(message.at).toLocaleDateString('pt-BR');
  }

  protected download(): void {
    this.downloading.set(true);
    this.error.set('');
    this.http.get(`/api/appointments/${this.appointment()}/conversation.png`, { responseType: 'blob' }).subscribe({
      next: (image) => {
        const url = URL.createObjectURL(image);
        const link = document.createElement('a');
        link.href = url;
        link.download = `conversa-${this.appointment()}.png`;
        link.click();
        URL.revokeObjectURL(url);
        this.downloading.set(false);
      },
      error: () => {
        this.error.set('Não foi possível gerar a imagem.');
        this.downloading.set(false);
      },
    });
  }
}
