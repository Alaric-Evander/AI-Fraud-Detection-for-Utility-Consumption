import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { FormBuilder } from '@angular/forms';
import { PageEvent } from '@angular/material/paginator';
import { finalize } from 'rxjs';
import { FraudPrediction, PredictionHistoryFilters } from '../model/fraud.model';
import { Auth } from '../services/auth';
import { FraudApi } from '../services/fraud-api';

@Component({
  selector: 'app-history',
  standalone: false,
  templateUrl: './history.html',
  styleUrl: './history.css',
})
export class History implements OnInit {
  private fb = inject(FormBuilder);

  filterForm = this.fb.group({
    contractPrefix: [''],
    risky: [''],
    fromDate: [''],
    toDate: [''],
  });

  predictions: FraudPrediction[] = [];
  totalElements = 0;
  pageIndex = 0;
  pageSize = 25;
  isLoading = false;
  errorMessage = '';

  constructor(
    private fraudApi: FraudApi,
    public auth: Auth,
    private cdr: ChangeDetectorRef,
  ) {}

  ngOnInit(): void {
    this.loadHistory();
  }

  get displayedColumns(): string[] {
    const columns = ['predictedAt', 'contractNumber', 'probability', 'risky', 'threshold', 'modelUsed'];
    return this.auth.isAdmin() ? [...columns, 'actions'] : columns;
  }

  applyFilters(): void {
    this.pageIndex = 0;
    this.loadHistory();
  }

  resetFilters(): void {
    this.filterForm.reset({
      contractPrefix: '',
      risky: '',
      fromDate: '',
      toDate: '',
    });
    this.applyFilters();
  }

  onPage(event: PageEvent): void {
    this.pageIndex = event.pageIndex;
    this.pageSize = event.pageSize;
    this.loadHistory();
  }

  deletePrediction(prediction: FraudPrediction): void {
    if (!this.auth.isAdmin()) {
      return;
    }

    const confirmed = window.confirm(`Delete prediction #${prediction.id}?`);
    if (!confirmed) {
      return;
    }

    this.fraudApi.deletePrediction(prediction.id).subscribe({
      next: () => this.loadHistory(),
      error: (error) => {
        this.errorMessage = error?.error?.message ?? 'Prediction could not be deleted';
        this.cdr.detectChanges();
      },
    });
  }

  probabilityPercent(value: number): string {
    return `${(value * 100).toFixed(2)}%`;
  }

  thresholdLabel(value: number | null): string {
    return value === null ? '-' : value.toFixed(2);
  }

  private loadHistory(): void {
    this.errorMessage = '';
    this.isLoading = true;

    this.fraudApi.getPredictionHistory(this.filters(), this.pageIndex, this.pageSize)
      .pipe(finalize(() => {
        this.isLoading = false;
        this.cdr.detectChanges();
      }))
      .subscribe({
        next: (page) => {
          this.predictions = page.content;
          this.totalElements = page.totalElements;
        },
        error: (error) => {
          this.predictions = [];
          this.totalElements = 0;
          this.errorMessage = error?.error?.message ?? 'Prediction history could not be loaded';
        },
      });
  }

  private filters(): PredictionHistoryFilters {
    const raw = this.filterForm.value;

    return {
      contractPrefix: raw.contractPrefix?.trim(),
      risky: raw.risky === '' ? null : raw.risky === 'true',
      fromDate: raw.fromDate || undefined,
      toDate: raw.toDate || undefined,
    };
  }
}
