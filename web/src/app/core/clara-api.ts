import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { map, Observable } from 'rxjs';
import { Page } from './page';
import { VisitResult } from './visits';

export type Shift = 'MORNING' | 'AFTERNOON';

export type AppointmentOutcome =
  | 'CONFIRMED'
  | 'RESCHEDULE_REQUESTED'
  | 'CANCELLATION_REQUESTED'
  | 'IN_SERVICE'
  | 'NO_ANSWER'
  | 'PENDING';

export interface NewInstallation {
  customerName: string;
  phone: string;
  address: string;
  date: string;
  shift: Shift;
}

export interface Customer {
  name: string;
  phone: string;
  address: string;
}

export interface Invitation {
  url: string;
}

export interface ReportFilter {
  from: string;
  to: string;
  outcome: AppointmentOutcome[];
  shift: Shift | '';
  q: string;
  linked: 'true' | 'false' | '';
  testCustomer: 'true' | 'false' | '';
  hideReplaced: boolean;
}

@Injectable({ providedIn: 'root' })
export class ClaraApi {
  private readonly http = inject(HttpClient);

  registerInstallation(installation: NewInstallation): Observable<Invitation> {
    return this.http.post<Invitation>('/dev/installations', installation, { params: { asUrl: true } });
  }

  searchCustomers(name: string): Observable<Customer[]> {
    // Só a primeira página: é uma lista de sugestões, quem não aparece se digita mais.
    return this.http.get<Page<Customer>>('/api/customers', { params: { name } }).pipe(map((page) => page.items));
  }

  invitation(number: number): Observable<Invitation> {
    return this.http.get<Invitation>(`/dev/installations/${number}/invite`);
  }

  /** Nulo desfaz um registro feito por engano. */
  recordVisit(number: number, result: VisitResult | null): Observable<void> {
    return this.http.put<void>(`/api/appointments/${number}/visit`, { result });
  }

  recordVisits(numbers: number[], result: VisitResult | null): Observable<void> {
    return this.http.put<void>('/api/appointments/visits', { numbers, result });
  }

  /** A imagem vem pela API, porque um <img> não envia o token. */
  photo(number: number): Observable<Blob> {
    return this.http.get(`/api/appointments/${number}/photo`, { responseType: 'blob' });
  }

  reviewPhoto(number: number, approved: boolean): Observable<void> {
    return this.http.put<void>(`/api/appointments/${number}/photo-review`, { approved });
  }

  reviewAddress(number: number, useNew: boolean): Observable<void> {
    return this.http.put<void>(`/api/appointments/${number}/address-review`, { useNew });
  }

  saveVisitCost(cost: number): Observable<void> {
    return this.http.put<void>('/api/admin/visit-cost', { cost });
  }

  exportAppointments(filter: ReportFilter): Observable<Blob> {
    let params = new HttpParams();
    for (const [name, value] of Object.entries(filter)) {
      // Vazio e desmarcado ficam de fora; uma lista vira o parâmetro repetido.
      for (const item of Array.isArray(value) ? value : [value]) {
        if (item) {
          params = params.append(name, item);
        }
      }
    }
    return this.http.get('/reports/appointments.xlsx', { params, responseType: 'blob' });
  }
}
