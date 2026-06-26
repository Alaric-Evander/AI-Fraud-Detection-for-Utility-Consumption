import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { FormBuilder } from '@angular/forms';
import { PageEvent } from '@angular/material/paginator';
import { finalize } from 'rxjs';
import { ActionLog, ActionLogFilters } from '../model/fraud.model';
import { FraudApi } from '../services/fraud-api';

@Component({
  selector: 'app-activity-history',
  standalone: false,
  templateUrl: './activity-history.html',
  styleUrl: './activity-history.css',
})
export class ActivityHistory implements OnInit {
  private fb = inject(FormBuilder);

  filterForm = this.fb.group({
    userEmail: [''],
    action: [''],
  });

  logs: ActionLog[] = [];
  displayedColumns = ['createdAt', 'userEmail', 'action', 'targetTable', 'targetId', 'details'];
  totalElements = 0;
  pageIndex = 0;
  pageSize = 25;
  isLoading = false;
  errorMessage = '';

  constructor(
    private fraudApi: FraudApi,
    private cdr: ChangeDetectorRef,
  ) {}

  ngOnInit(): void {
    this.loadLogs();
  }

  applyFilters(): void {
    this.pageIndex = 0;
    this.loadLogs();
  }

  resetFilters(): void {
    this.filterForm.reset({
      userEmail: '',
      action: '',
    });
    this.applyFilters();
  }

  onPage(event: PageEvent): void {
    this.pageIndex = event.pageIndex;
    this.pageSize = event.pageSize;
    this.loadLogs();
  }

  private loadLogs(): void {
    this.errorMessage = '';
    this.isLoading = true;

    this.fraudApi.getActionLogs(this.filters(), this.pageIndex, this.pageSize)
      .pipe(finalize(() => {
        this.isLoading = false;
        this.cdr.detectChanges();
      }))
      .subscribe({
        next: (page) => {
          this.logs = page.content;
          this.totalElements = page.totalElements;
        },
        error: (error) => {
          this.logs = [];
          this.totalElements = 0;
          this.errorMessage = error?.error?.message ?? error?.error?.detail ?? 'History could not be loaded';
        },
      });
  }

  private filters(): ActionLogFilters {
    const raw = this.filterForm.value;

    return {
      userEmail: raw.userEmail?.trim(),
      action: raw.action?.trim(),
    };
  }
}
