import { httpResource } from '@angular/common/http';
import { computed, effect, Injectable, signal } from '@angular/core';

export interface User {
  id: string;
  name: string;
  email: string;
  hasPhoto: boolean;
  admin: boolean;
}

/** Quem está logado. Fornecido pela casca, para o cabeçalho e a tela de usuário usarem a mesma resposta. */
@Injectable()
export class CurrentUser {
  readonly resource = httpResource<User>(() => '/api/me');

  readonly value = computed(() => (this.resource.hasValue() ? this.resource.value() : null));

  readonly initials = computed(() =>
    (this.value()?.name ?? '')
      .split(/\s+/)
      .filter(Boolean)
      .slice(0, 2)
      .map((word) => word[0].toLocaleUpperCase('pt-BR'))
      .join(''),
  );

  private readonly version = signal(0);

  // Um <img> não envia o token, então a foto é baixada pela API e mostrada a partir da memória.
  private readonly picture = httpResource.blob(() =>
    this.value()?.hasPhoto ? `/api/me/photo?v=${this.version()}` : undefined,
  );

  readonly photo = signal<string | null>(null);

  constructor() {
    effect((onCleanup) => {
      const blob = this.value()?.hasPhoto && this.picture.hasValue() ? this.picture.value() : null;
      const url = blob ? URL.createObjectURL(blob) : null;
      this.photo.set(url);
      onCleanup(() => url && URL.revokeObjectURL(url));
    });
  }

  reload(): void {
    this.version.update((version) => version + 1);
    this.resource.reload();
  }
}
