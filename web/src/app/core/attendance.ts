import { HttpClient } from '@angular/common/http';
import { inject, Injectable, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { Shift } from './clara-api';
import { Page } from './page';

export type Subject = 'CONFIRMATION' | 'NEW_DAY' | 'NEW_SHIFT' | 'OTHER';
export type Resolution = 'CONFIRMED' | 'CANCELLED' | 'RESCHEDULED';

export interface Waiting {
  number: number;
  customerName: string;
  phone: string;
  address: string;
  date: string;
  shift: Shift;
  subject: Subject;
  since: string | null;
  lastMessage: string | null;
  messages: number;
}

export interface Closing {
  resolution: Resolution;
  note: string | null;
  newDate: string | null;
  newShift: Shift | null;
}

export const SUBJECT_LABELS: Record<Subject, string> = {
  CONFIRMATION: 'Não entendemos se vai estar em casa',
  NEW_DAY: 'Não entendemos o novo dia',
  NEW_SHIFT: 'Não entendemos o novo turno',
  OTHER: 'Encaminhado para atendimento',
};

/** O endereço do WhatsApp pede o código do país, que o cadastro costuma não ter. */
export function whatsappLink(phone: string): string {
  const digits = phone.replace(/\D/g, '');
  return `https://wa.me/${digits.length <= 11 ? '55' : ''}${digits}`;
}

@Injectable({ providedIn: 'root' })
export class Attendance {
  private readonly http = inject(HttpClient);

  /** Quantos esperam, para o menu. */
  readonly count = signal(0);

  refreshCount(): void {
    this.http.get<Page<Waiting>>('/api/attendance', { params: { size: 1 } }).subscribe({
      next: (page) => this.count.set(page.total),
      // Sem resposta, fica o último número conhecido.
      error: () => {},
    });
  }

  reply(number: number, text: string): Observable<void> {
    return this.http.post<void>(`/api/attendance/${number}/messages`, { text });
  }

  close(number: number, closing: Closing): Observable<void> {
    return this.http.put<void>(`/api/attendance/${number}`, closing).pipe(tap(() => this.refreshCount()));
  }
}
