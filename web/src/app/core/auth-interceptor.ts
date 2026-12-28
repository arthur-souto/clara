import { HttpErrorResponse, HttpInterceptorFn, HttpRequest } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, from, of, switchMap, throwError } from 'rxjs';
import { Auth } from './auth';

// Só os caminhos da própria API recebem o token; /auth fica de fora.
const PROTECTED = /^\/(api|reports|dev)\//;

const withToken = (request: HttpRequest<unknown>, token: string | null) =>
  token ? request.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : request;

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  if (!PROTECTED.test(request.url) || request.url === '/api/features') {
    return next(request);
  }
  const auth = inject(Auth);
  const current = auth.token();

  return (current ? of(current) : from(auth.renew())).pipe(
    switchMap((token) =>
      next(withToken(request, token)).pipe(
        catchError((error: HttpErrorResponse) => {
          if (error.status !== 401) {
            return throwError(() => error);
          }
          // Outra chamada pode já ter renovado enquanto esta esperava.
          const latest = auth.token();
          return (latest && latest !== token ? of(latest) : from(auth.renew())).pipe(
            switchMap((fresh) => {
              if (!fresh) {
                auth.expired();
                return throwError(() => error);
              }
              return next(withToken(request, fresh));
            }),
          );
        }),
      ),
    ),
  );
};
