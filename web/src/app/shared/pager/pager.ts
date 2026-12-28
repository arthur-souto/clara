import '@fluentui/web-components/button/define.js';
import { Component, computed, CUSTOM_ELEMENTS_SCHEMA, input, output } from '@angular/core';

/** Só aparece quando o resultado não cabe em uma página, ou quando ficou-se além da última. */
@Component({
  selector: 'app-pager',
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  template: `
    @if (pages() > 1 || page() > 0) {
      <nav aria-label="Páginas">
        <fluent-button size="small" [attr.disabled]="page() === 0 ? '' : null" (click)="go(page() - 1)">Anterior</fluent-button>
        <span>Página {{ page() + 1 }} de {{ pages() }}</span>
        <fluent-button size="small" [attr.disabled]="page() + 1 >= pages() ? '' : null" (click)="go(page() + 1)">Próxima</fluent-button>
      </nav>
    }
  `,
  styles: `
    nav {
      display: flex;
      align-items: center;
      justify-content: flex-end;
      gap: var(--spacingHorizontalM);
      margin-top: var(--spacingVerticalM);
    }
  `,
})
export class Pager {
  readonly page = input.required<number>();
  readonly total = input.required<number>();
  readonly size = input.required<number>();
  readonly changed = output<number>();

  protected readonly pages = computed(() => Math.ceil(this.total() / this.size()));

  protected go(page: number): void {
    // A última página pode ter sumido depois de uma exclusão: voltar continua valendo.
    if (page >= 0 && (page < this.pages() || page < this.page())) {
      this.changed.emit(page);
    }
  }
}
