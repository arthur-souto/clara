import { httpResource } from '@angular/common/http';
import { Signal } from '@angular/core';
import { Appointment } from './appointments';
import { Page } from './page';

export const PAGE_SIZE = 50;

export interface AppointmentQuery {
  from: string;
  to: string;
  outcomes: string[];
  q?: string;
  page: number;
  size?: number;
  /** Os demais filtros, com o nome que o servidor espera. */
  extra?: Record<string, string>;
}

/** Os filtros e a paginação são feitos no servidor. Sem consulta, nada é pedido. */
export function appointmentPage(query: Signal<AppointmentQuery | undefined>) {
  return httpResource<Page<Appointment>>(() => {
    const current = query();
    if (!current) {
      return undefined;
    }
    const params: Record<string, string | string[] | number> = {
      ...current.extra,
      page: current.page,
      size: current.size ?? PAGE_SIZE,
    };
    if (current.from) {
      params['from'] = current.from;
    }
    if (current.to) {
      params['to'] = current.to;
    }
    if (current.outcomes.length) {
      params['outcome'] = current.outcomes;
    }
    if (current.q) {
      params['q'] = current.q;
    }
    return { url: '/api/appointments', params };
  });
}
