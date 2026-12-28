import { Component, computed, inject, input } from '@angular/core';
import { DomSanitizer } from '@angular/platform-browser';
import { ICONS, IconName } from './icons';

@Component({
  selector: 'app-icon',
  template: '',
  styleUrl: './icon.css',
  host: {
    'aria-hidden': 'true',
    '[innerHTML]': 'svg()',
  },
})
export class Icon {
  readonly name = input.required<IconName>();

  private readonly sanitizer = inject(DomSanitizer);

  // Os SVGs vêm do pacote lucide-static, nunca de dados externos.
  protected readonly svg = computed(() => this.sanitizer.bypassSecurityTrustHtml(ICONS[this.name()]));
}
