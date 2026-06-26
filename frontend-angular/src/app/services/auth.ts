import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { catchError, map, Observable, of, tap, timeout } from 'rxjs';
import { environment } from '../../environments/environment';
import { LoginResponse } from '../model/fraud.model';

@Injectable({
  providedIn: 'root',
})
export class Auth {
  public username: string | undefined;
  public isAuthenticated = false;
  public roles: string[] = [];
  public token: string | undefined;

  constructor(private router: Router, private http: HttpClient) {
    localStorage.removeItem('fraud-auth-session');
  }

  public login(username: string, password: string): Observable<boolean> {
    return this.http
      .post<LoginResponse>(`${environment.backendHost}/auth/login`, { username, password })
      .pipe(
        timeout(8000),
        tap((response) => this.setSession(response)),
        map(() => true),
      );
  }

  public logout(): void {
    this.clearSession();
    this.router.navigateByUrl('/login');
  }

  public validateSession(): Observable<boolean> {
    if (!this.token) {
      this.clearSession();
      return of(false);
    }

    return this.http
      .get<LoginResponse>(`${environment.backendHost}/auth/me`)
      .pipe(
        timeout(8000),
        tap((response) => this.setSession({
          ...response,
          token: response.token || this.token || '',
        })),
        map(() => true),
        catchError(() => {
          this.clearSession();
          return of(false);
        }),
      );
  }

  public hasAnyRole(requiredRoles: string[] | undefined): boolean {
    if (!requiredRoles || requiredRoles.length === 0) {
      return true;
    }

    return requiredRoles.some((role) => this.roles.includes(role));
  }

  public clearSession(): void {
    this.isAuthenticated = false;
    this.roles = [];
    this.username = undefined;
    this.token = undefined;
    localStorage.removeItem('fraud-auth-session');
  }

  public isAdmin(): boolean {
    return this.roles.includes('ADMIN');
  }

  private setSession(response: LoginResponse): void {
    this.username = response.username;
    this.token = response.token;
    this.roles = response.role ? [response.role] : [];
    this.isAuthenticated = true;
  }
}
