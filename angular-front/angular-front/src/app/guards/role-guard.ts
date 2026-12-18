import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService, Role } from '../services/auth';

/** Usage dans les routes :  canActivate: [roleGuard('ADVISOR')]
 *  (confort d'interface : les vrais droits sont appliqués côté serveur) */
export const roleGuard = (role: Role): CanActivateFn => () => {
  const auth = inject(AuthService);
  return auth.hasRole(role) ? true : inject(Router).parseUrl('/accounts');
};
