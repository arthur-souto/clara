import '@fluentui/web-components/button/define.js';
import { DatePipe } from '@angular/common';
import { HttpClient, httpResource } from '@angular/common/http';
import {
  Component,
  computed,
  CUSTOM_ELEMENTS_SCHEMA,
  effect,
  inject,
  input,
  linkedSignal,
  output,
  signal,
} from '@angular/core';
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
