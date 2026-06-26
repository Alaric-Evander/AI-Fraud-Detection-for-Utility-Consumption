import { Injectable } from '@angular/core';
import { ActivatedRouteSnapshot, CanActivate, GuardResult, MaybeAsync, Router, RouterStateSnapshot } from '@angular/router';
import { map } from 'rxjs';
import { Auth } from '../services/auth';

@Injectable()
export class AuthGuard implements CanActivate{

  constructor(private auth: Auth, private router : Router){}
  canActivate(route : ActivatedRouteSnapshot, state : RouterStateSnapshot): MaybeAsync<GuardResult>{
    return this.auth.validateSession().pipe(
      map((isValid) => isValid ? true : this.router.createUrlTree(['/login'])),
    );
  }
}
