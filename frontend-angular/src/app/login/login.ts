import { ChangeDetectorRef, Component, OnDestroy, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { Auth } from '../services/auth';
import { Router } from '@angular/router';
import { Subscription } from 'rxjs';

@Component({
  selector: 'app-login',
  standalone: false,
  templateUrl: './login.html',
  styleUrl: './login.css',
})
export class Login implements OnInit, OnDestroy {
  public loginForm!: FormGroup;
  public errorMessage = '';
  public isSubmitting = false;
  private loginSubscription: Subscription | undefined;
  
  constructor(private fb: FormBuilder,
    private auth: Auth,
    private router: Router,
    private cdr: ChangeDetectorRef
  ){

  }
  ngOnInit(): void {
    this.loginForm = this.fb.group(
      {
        username: this.fb.control('', Validators.required),
        password: this.fb.control('', Validators.required)
      }
    )
  }

  ngOnDestroy(): void {
    this.loginSubscription?.unsubscribe();
  }

  login(): void{
    this.loginForm.markAllAsTouched();

    if (this.loginForm.invalid || this.isSubmitting) {
      return;
    }

    this.errorMessage = '';
    this.isSubmitting = true;
    const username = this.loginForm.value.username.trim();
    const password = this.loginForm.value.password;
    const timeoutId = window.setTimeout(() => {
      if (!this.isSubmitting) {
        return;
      }

      this.loginSubscription?.unsubscribe();
      this.finishSubmitting();
      this.showError('Backend is not reachable on port 8021');
    }, 8000);

    this.loginSubscription = this.auth.login(username, password)
      .subscribe({
        next: () => {
          window.clearTimeout(timeoutId);
          this.finishSubmitting();
          this.router.navigateByUrl('/admin/dashboard');
        },
        error: (error) => {
          window.clearTimeout(timeoutId);
          if (error?.status === 0 || error?.name === 'TimeoutError') {
            this.finishSubmitting();
            this.showError('Backend is not reachable on port 8021');
            return;
          }

          this.finishSubmitting();
          this.showError(error?.status === 401 || error?.status === 403
            ? 'Invalid username or password'
            : error?.error?.message ?? 'Login failed');
        },
      });
  }

  private finishSubmitting(): void {
    this.isSubmitting = false;
    this.cdr.detectChanges();
  }

  private showError(message: string): void {
    this.errorMessage = message;
    this.cdr.detectChanges();
  }
}
