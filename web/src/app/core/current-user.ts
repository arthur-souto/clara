import { httpResource } from '@angular/common/http';
import { computed, Injectable } from '@angular/core';

export interface User {
  id: number;
  name: string;
  email: string;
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
}
