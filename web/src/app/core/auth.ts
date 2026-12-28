import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';

export const REFRESH_KEY = 'clara.refresh';

interface Tokens {
  accessToken: string;
  refreshToken: string;
}

/**
 * O token de acesso fica só na memória; o de renovação fica no navegador, para a sessão sobreviver a um F5.
 * Cada renovação troca os dois, e usar o mesmo token duas vezes encerra a sessão. Por isso só há uma
 * renovação por vez, mesmo com várias abas.
 */
@Injectable({ providedIn: 'root' })
export class Auth {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private access: string | null = null;
  private pending: Promise<string | null> | null = null;

  constructor() {
    // Saiu em outra aba: esta também sai.
    addEventListener('storage', (event) => {
      if (event.key === REFRESH_KEY && !event.newValue) {
        this.expired();
      }
    });
  }

  token(): string | null {
    return this.access;
  }

  signedIn(): boolean {
    return !!localStorage.getItem(REFRESH_KEY);
  }

  async login(email: string, password: string): Promise<void> {
    this.keep(await firstValueFrom(this.http.post<Tokens>('/auth/login', { email, password })));
  }

  /** Devolve um novo token de acesso, ou `null` se é preciso entrar de novo. */
  renew(): Promise<string | null> {
    this.pending ??= this.exclusive(() => this.rotate()).finally(() => (this.pending = null));
    return this.pending;
  }

  async logout(): Promise<void> {
    await this.exclusive(async () => {
      const refreshToken = localStorage.getItem(REFRESH_KEY);
      if (refreshToken) {
        // Sem a API, a saída local acontece do mesmo jeito.
        await firstValueFrom(this.http.post('/auth/logout', { refreshToken })).catch(() => undefined);
      }
      this.forget();
    });
    await this.router.navigateByUrl('/login');
  }

  expired(): void {
    this.forget();
    void this.router.navigate(['/login']);
  }

  private async rotate(): Promise<string | null> {
    // Lido dentro da trava: outra aba pode ter acabado de trocar.
    const refreshToken = localStorage.getItem(REFRESH_KEY);
    if (!refreshToken) {
      return null;
    }
    try {
      this.keep(await firstValueFrom(this.http.post<Tokens>('/auth/refresh', { refreshToken })));
      return this.access;
    } catch (error) {
      // Só a recusa encerra a sessão; uma queda da API não desloga ninguém.
      if (error instanceof HttpErrorResponse && error.status === 401) {
        this.forget();
        return null;
      }
      throw error;
    }
  }

  private exclusive<T>(work: () => Promise<T>): Promise<T> {
    return navigator.locks ? (navigator.locks.request(REFRESH_KEY, work) as Promise<T>) : work();
  }

  private keep({ accessToken, refreshToken }: Tokens): void {
    this.access = accessToken;
    localStorage.setItem(REFRESH_KEY, refreshToken);
  }

  private forget(): void {
    this.access = null;
    localStorage.removeItem(REFRESH_KEY);
  }
}

export const signedIn: CanActivateFn = (_route, state) =>
  inject(Auth).signedIn() || inject(Router).createUrlTree(['/login'], { queryParams: { voltar: state.url } });
