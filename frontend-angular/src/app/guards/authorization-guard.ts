import { Injectable } from '@angular/core';
import { ActivatedRouteSnapshot, CanActivate, GuardResult, MaybeAsync, Router, RouterStateSnapshot } from '@angular/router';
import { map } from 'rxjs';
import { Auth } from '../services/auth';

@Injectable()
export class AuthorizationGuard implements CanActivate{

  constructor(private auth: Auth, private router : Router){}
  canActivate(route : ActivatedRouteSnapshot, state : RouterStateSnapshot): MaybeAsync<GuardResult>{
    const requiredRoles = route.data['roles'] as string[] | undefined;
    return this.auth.validateSession().pipe(
      map((isValid) => {
        if (!isValid) {
          return this.router.createUrlTree(['/login']);
        }

        return this.auth.hasAnyRole(requiredRoles) ? true : this.router.createUrlTree(['/admin/dashboard']);
      }),
    );
  }
}
