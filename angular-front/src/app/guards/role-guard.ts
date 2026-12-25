import {CanActivateFn, Router} from '@angular/router';
import {inject} from '@angular/core';
import {Auth} from '../services/auth';

export const roleGuard = (role: string): CanActivateFn => () => {
  const auth = inject(Auth);
  return auth.hasRole(role) ? true : inject(Router).parseUrl('/accounts');
};
