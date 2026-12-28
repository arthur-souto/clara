import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

export interface Account {
  id: string;
  name: string;
  email: string;
  admin: boolean;
  testUser: boolean;
  active: boolean;
  createdAt: string;
}

export interface AccountData {
  name: string;
  email: string;
  admin: boolean;
  testUser: boolean;
  active: boolean;
  password: string | null;
}

export interface ImportResult {
  created: number;
  updated: number;
  ignored: number;
  passwords: { email: string; password: string }[];
}

export interface ImportProblem {
  line: number;
  reason: string;
}

export const XLSX = 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet';

@Injectable({ providedIn: 'root' })
export class UsersApi {
  private readonly http = inject(HttpClient);

  create(data: AccountData): Observable<Account> {
    return this.http.post<Account>('/api/admin/users', data);
  }

  update(id: string, data: AccountData): Observable<Account> {
    return this.http.put<Account>(`/api/admin/users/${id}`, data);
  }

  delete(id: string): Observable<void> {
    return this.http.delete<void>(`/api/admin/users/${id}`);
  }

  export(): Observable<Blob> {
    return this.http.get('/api/admin/users.xlsx', { responseType: 'blob' });
  }

  import(file: Blob): Observable<ImportResult> {
    // O navegador pode não reconhecer o tipo do arquivo; a API só aceita este.
    return this.http.post<ImportResult>('/api/admin/users/import', file, { headers: { 'Content-Type': XLSX } });
  }
}
