import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { FormBuilder, Validators } from '@angular/forms';
import { finalize } from 'rxjs';
import { AppUser, UserPayload } from '../model/fraud.model';
import { FraudApi } from '../services/fraud-api';

@Component({
  selector: 'app-user-management',
  standalone: false,
  templateUrl: './user-management.html',
  styleUrl: './user-management.css',
})
export class UserManagement implements OnInit {
  private fb = inject(FormBuilder);

  userForm = this.fb.group({
    username: ['', Validators.required],
    email: ['', [Validators.required, Validators.email]],
    role: ['USER', Validators.required],
    password: [''],
  });

  users: AppUser[] = [];
  displayedColumns = ['id', 'username', 'email', 'role', 'createdAt', 'actions'];
  showForm = false;
  editingId: number | undefined;
  isLoading = false;
  isSaving = false;
  errorMessage = '';

  constructor(
    private fraudApi: FraudApi,
    private cdr: ChangeDetectorRef,
  ) {}

  ngOnInit(): void {
    this.loadUsers();
  }

  openAddForm(): void {
    this.editingId = undefined;
    this.showForm = true;
    this.errorMessage = '';
    this.userForm.reset({
      username: '',
      email: '',
      role: 'USER',
      password: '',
    });
  }

  openEditForm(user: AppUser): void {
    this.editingId = user.id;
    this.showForm = true;
    this.errorMessage = '';
    this.userForm.reset({
      username: user.username,
      email: user.email,
      role: user.role,
      password: '',
    });
  }

  cancelForm(): void {
    this.showForm = false;
    this.editingId = undefined;
    this.errorMessage = '';
  }

  saveUser(): void {
    this.userForm.markAllAsTouched();

    if (this.userForm.invalid) {
      return;
    }

    if (this.editingId === undefined && !this.userForm.value.password?.trim()) {
      this.errorMessage = 'Password is required for new users';
      return;
    }

    const payload = this.formPayload();
    const request = this.editingId === undefined
      ? this.fraudApi.createUser(payload)
      : this.fraudApi.updateUser(this.editingId, payload);

    this.isSaving = true;
    request
      .pipe(finalize(() => {
        this.isSaving = false;
        this.cdr.detectChanges();
      }))
      .subscribe({
        next: () => {
          this.showForm = false;
          this.editingId = undefined;
          this.loadUsers();
        },
        error: (error) => {
          this.errorMessage = error?.error?.message ?? error?.error?.detail ?? 'User could not be saved';
          this.cdr.detectChanges();
        },
      });
  }

  deleteUser(user: AppUser): void {
    const confirmed = window.confirm(`Delete ${user.username}?`);
    if (!confirmed) {
      return;
    }

    this.fraudApi.deleteUser(user.id).subscribe({
      next: () => this.loadUsers(),
      error: (error) => {
        this.errorMessage = error?.error?.message ?? error?.error?.detail ?? 'User could not be deleted';
        this.cdr.detectChanges();
      },
    });
  }

  private loadUsers(): void {
    this.errorMessage = '';
    this.isLoading = true;

    this.fraudApi.getUsers()
      .pipe(finalize(() => {
        this.isLoading = false;
        this.cdr.detectChanges();
      }))
      .subscribe({
        next: (users) => this.users = users,
        error: (error) => {
          this.users = [];
          this.errorMessage = error?.error?.message ?? error?.error?.detail ?? 'Users could not be loaded';
        },
      });
  }

  private formPayload(): UserPayload {
    const raw = this.userForm.value;
    const password = raw.password?.trim();

    return {
      username: raw.username?.trim() ?? '',
      email: raw.email?.trim() ?? '',
      role: raw.role === 'ADMIN' ? 'ADMIN' : 'USER',
      password: password ? password : null,
    };
  }
}
