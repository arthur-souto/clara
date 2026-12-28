import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { CanMatchFn } from '@angular/router';
import { catchError, map, of, shareReplay } from 'rxjs';

/** O que a API em execução oferece. Na dúvida (erro), a tela de desenvolvimento fica escondida. */
@Injectable({ providedIn: 'root' })
export class Features {
  readonly devEndpoints$ = inject(HttpClient)
    .get<{ devEndpoints: boolean }>('/api/features')
    .pipe(
      map(({ devEndpoints }) => devEndpoints === true),
      catchError(() => of(false)),
      shareReplay(1),
    );

  readonly devEndpoints = toSignal(this.devEndpoints$, { initialValue: false });
}

export const devOnly: CanMatchFn = () => inject(Features).devEndpoints$;
