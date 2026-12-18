import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { from, switchMap } from 'rxjs';
import { AuthService } from '../services/auth';

// Ajoute "Authorization: Bearer <token>" uniquement sur les services protégés
const PROTECTED = ['/CREDIT-SERVICE/', '/NOTIFICATION-SERVICE/'];

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  if (!PROTECTED.some((p) => req.url.includes(p))) {
    return next(req);
  }
  const auth = inject(AuthService);
  return from(auth.getToken()).pipe(
    switchMap((token) =>
      next(token ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : req)
    )
  );
};
