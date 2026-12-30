import { inject, Injectable } from '@angular/core';
import { Observable, share } from 'rxjs';
import { Auth } from './auth';

const UNAUTHORIZED = 4401;
const MAX_WAIT_MS = 30_000;
/** Sem conexão, o painel volta a perguntar de tempos em tempos. */
const FALLBACK_MS = 60_000;

/** Avisa que algo mudou no servidor; cada tela busca de novo o que mostra. */
@Injectable({ providedIn: 'root' })
export class LiveUpdates {
  private readonly auth = inject(Auth);

  /** Uma conexão só, aberta enquanto alguma tela escuta. */
  readonly changes: Observable<void> = new Observable<void>((listener) => {
    let socket: WebSocket | undefined;
    let retry: ReturnType<typeof setTimeout> | undefined;
    let attempts = 0;
    let connected = false;
    let stopped = false;
    let renew = false;

    const connect = () => {
      const scheme = location.protocol === 'https:' ? 'wss' : 'ws';
      socket = new WebSocket(`${scheme}://${location.host}/ws/events`);
      socket.onopen = async () => {
        const token = (renew ? null : this.auth.token()) ?? (await this.auth.renew().catch(() => null));
        renew = false;
        if (token && socket?.readyState === WebSocket.OPEN) {
          socket.send(token);
        } else {
          socket?.close();
        }
      };
      // "ready" também recarrega: o que mudou enquanto não havia conexão não foi avisado.
      socket.onmessage = () => {
        connected = true;
        attempts = 0;
        listener.next();
      };
      socket.onclose = (event) => {
        connected = false;
        renew = event.code === UNAUTHORIZED;
        if (!stopped) {
          retry = setTimeout(connect, Math.min(MAX_WAIT_MS, 1_000 * 2 ** attempts++));
        }
      };
    };

    const fallback = setInterval(() => !connected && listener.next(), FALLBACK_MS);
    connect();
    return () => {
      stopped = true;
      clearInterval(fallback);
      clearTimeout(retry);
      socket?.close();
    };
  }).pipe(share());
}
