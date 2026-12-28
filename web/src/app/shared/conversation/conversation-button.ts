import '@fluentui/web-components/button/define.js';
import { Component, CUSTOM_ELEMENTS_SCHEMA, input, output } from '@angular/core';
import { Icon } from '../icon/icon';

/** Abre a conversa e mostra, de longe, onde há uma. */
@Component({
  selector: 'app-conversation-button',
  imports: [Icon],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  template: `
    @if (count() === 0) {
      <span class="none">Sem mensagens</span>
    } @else {
      <fluent-button size="small" (click)="opened.emit()" [attr.aria-label]="'Ver conversa de ' + customer()">
        <app-icon slot="start" name="messageCircle" />
        Conversa
        @if (count()) {
          <span class="count">{{ count() }}</span>
        }
      </fluent-button>
    }
  `,
  styles: `
    :host {
      white-space: nowrap;
    }

    fluent-button {
      font-weight: var(--fontWeightRegular);
    }

    .count {
      margin-left: var(--spacingHorizontalXS);
      color: var(--colorNeutralForeground3);
    }

    .none {
      color: var(--colorNeutralForeground3);
      font-size: var(--fontSizeBase200);
    }
  `,
})
export class ConversationButton {
  readonly customer = input.required<string>();
  /** Sem número, a API ainda não informa quantas há. */
  readonly count = input<number>();
  readonly opened = output<void>();
}
