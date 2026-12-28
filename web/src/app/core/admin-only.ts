import { HttpClient } from '@angular/common/http';
import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { catchError, map, of } from 'rxjs';
import { User } from './current-user';

/** Só esconde a tela: quem decide de verdade é a API, que recusa com 403 quem não é administrador. */
export const adminOnly: CanActivateFn = () => {
  const home = inject(Router).createUrlTree(['/']);
  return inject(HttpClient)
    .get<User>('/api/me')
    .pipe(
      map((user) => user.admin || home),
      catchError(() => of(home)),
    );
};
