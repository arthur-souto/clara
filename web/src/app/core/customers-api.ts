import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { XLSX } from './users-api';

export interface CustomerData {
  name: string;
  phone: string;
  address: string;
  testCustomer: boolean;
  doNotContact: boolean;
}

export interface CustomerAccount extends CustomerData {
  id: number;
  messaged: boolean;
  lastMessageAt: string | null;
  installations: number;
}

@Injectable({ providedIn: 'root' })
export class CustomersApi {
  private readonly http = inject(HttpClient);

  create(data: CustomerData): Observable<CustomerAccount> {
    return this.http.post<CustomerAccount>('/api/admin/customers', data);
  }

  update(id: number, data: CustomerData): Observable<CustomerAccount> {
    return this.http.put<CustomerAccount>(`/api/admin/customers/${id}`, data);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`/api/admin/customers/${id}`);
  }

  export(): Observable<Blob> {
    return this.http.get('/api/admin/customers.xlsx', { responseType: 'blob' });
  }

  import(file: Blob): Observable<{ created: number; updated: number }> {
    return this.http.post<{ created: number; updated: number }>('/api/admin/customers/import', file, {
      headers: { 'Content-Type': XLSX },
    });
  }
}
