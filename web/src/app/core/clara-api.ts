import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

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
  outcome: AppointmentOutcome | '';
}

@Injectable({ providedIn: 'root' })
export class ClaraApi {
  private readonly http = inject(HttpClient);

  registerInstallation(installation: NewInstallation): Observable<Invitation> {
    return this.http.post<Invitation>('/dev/installations', installation, { params: { asUrl: true } });
  }

  searchCustomers(name: string): Observable<Customer[]> {
    return this.http.get<Customer[]>('/api/customers', { params: { name } });
  }

  invitation(number: number): Observable<Invitation> {
    return this.http.get<Invitation>(`/dev/installations/${number}/invite`);
  }

  exportAppointments(filter: ReportFilter): Observable<Blob> {
    let params = new HttpParams();
    for (const [name, value] of Object.entries(filter)) {
      if (value) {
        params = params.set(name, value);
      }
    }
    return this.http.get('/reports/appointments.xlsx', { params, responseType: 'blob' });
  }
}
