import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { AbstractControl, FormBuilder, ValidationErrors, ValidatorFn, Validators } from '@angular/forms';
import { PageEvent } from '@angular/material/paginator';
import { finalize } from 'rxjs';
import { ContractData, ContractFilters, ContractPayload } from '../model/fraud.model';
import { Auth } from '../services/auth';
import { FraudApi } from '../services/fraud-api';

@Component({
  selector: 'app-contracts',
  standalone: false,
  templateUrl: './contracts.html',
  styleUrl: './contracts.css',
})
export class Contracts implements OnInit {
  private fb = inject(FormBuilder);

  filterForm = this.fb.group({
    contractPrefix: [''],
    meterType: [''],
    region: [''],
    fromDate: [''],
    toDate: [''],
  });

  contractForm = this.fb.group({
    contractNumber: ['', Validators.required],
    subscriptionCategory: [''],
    billingCategory: [''],
    urbanType: [''],
    creationDate: [''],
    meterState: [''],
    meterType: [''],
    readingYear: [''],
    readingMonth: ['', [Validators.min(1), Validators.max(12)]],
    readingDate: [''],
    consumptionIndex: [''],
    consumedVolume: [''],
    region: [''],
  }, { validators: this.readingDateValidator() });

  contracts: ContractData[] = [];
  totalElements = 0;
  pageIndex = 0;
  pageSize = 25;
  isLoading = false;
  isSaving = false;
  showForm = false;
  editingId: number | undefined;
  errorMessage = '';

  constructor(
    private fraudApi: FraudApi,
    public auth: Auth,
    private cdr: ChangeDetectorRef,
  ) {}

  ngOnInit(): void {
    this.loadContracts();
  }

  get displayedColumns(): string[] {
    const columns = [
      'consumptionId',
      'contractNumber',
      'readingDate',
      'meterType',
      'consumedVolume',
      'consumptionIndex',
      'region',
    ];

    return this.auth.isAdmin() ? [...columns, 'actions'] : columns;
  }

  applyFilters(): void {
    this.pageIndex = 0;
    this.loadContracts();
  }

  resetFilters(): void {
    this.filterForm.reset({
      contractPrefix: '',
      meterType: '',
      region: '',
      fromDate: '',
      toDate: '',
    });
    this.applyFilters();
  }

  onPage(event: PageEvent): void {
    this.pageIndex = event.pageIndex;
    this.pageSize = event.pageSize;
    this.loadContracts();
  }

  openAddForm(): void {
    if (!this.auth.isAdmin()) {
      return;
    }

    this.editingId = undefined;
    this.showForm = true;
    this.errorMessage = '';
    this.contractForm.reset({
      contractNumber: '',
      subscriptionCategory: '',
      billingCategory: '',
      urbanType: '',
      creationDate: '',
      meterState: '',
      meterType: '',
      readingYear: '',
      readingMonth: '',
      readingDate: '',
      consumptionIndex: '',
      consumedVolume: '',
      region: '',
    });
  }

  openEditForm(contract: ContractData): void {
    if (!this.auth.isAdmin()) {
      return;
    }

    this.editingId = contract.consumptionId;
    this.showForm = true;
    this.errorMessage = '';
    this.contractForm.reset({
      contractNumber: contract.contractNumber,
      subscriptionCategory: contract.subscriptionCategory ?? '',
      billingCategory: contract.billingCategory ?? '',
      urbanType: contract.urbanType ?? '',
      creationDate: contract.creationDate ?? '',
      meterState: contract.meterState ?? '',
      meterType: contract.meterType ?? '',
      readingYear: this.toInputValue(contract.readingYear),
      readingMonth: this.toInputValue(contract.readingMonth),
      readingDate: contract.readingDate ?? '',
      consumptionIndex: this.toInputValue(contract.consumptionIndex),
      consumedVolume: this.toInputValue(contract.consumedVolume),
      region: this.toInputValue(contract.region),
    });
  }

  cancelForm(): void {
    this.showForm = false;
    this.editingId = undefined;
  }

  saveContract(): void {
    if (!this.auth.isAdmin()) {
      return;
    }

    if (this.contractForm.invalid) {
      this.contractForm.markAllAsTouched();
      return;
    }

    const payload = this.formPayload();
    const request = this.editingId === undefined
      ? this.fraudApi.createContract(payload)
      : this.fraudApi.updateContract(this.editingId, payload);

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
          this.loadContracts();
        },
        error: (error) => {
          this.errorMessage = error?.error?.message ?? 'Contract row could not be saved';
          this.cdr.detectChanges();
        },
      });
  }

  deleteContract(contract: ContractData): void {
    if (!this.auth.isAdmin()) {
      return;
    }

    const confirmed = window.confirm(`Delete contract row #${contract.consumptionId}?`);
    if (!confirmed) {
      return;
    }

    this.fraudApi.deleteContract(contract.consumptionId).subscribe({
      next: () => this.loadContracts(),
      error: (error) => {
        this.errorMessage = error?.error?.message ?? 'Contract row could not be deleted';
        this.cdr.detectChanges();
      },
    });
  }

  private loadContracts(): void {
    this.errorMessage = '';
    this.isLoading = true;

    this.fraudApi.getContracts(this.filters(), this.pageIndex, this.pageSize)
      .pipe(finalize(() => {
        this.isLoading = false;
        this.cdr.detectChanges();
      }))
      .subscribe({
        next: (page) => {
          this.contracts = page.content;
          this.totalElements = page.totalElements;
        },
        error: (error) => {
          this.contracts = [];
          this.totalElements = 0;
          this.errorMessage = error?.error?.message ?? 'Contracts could not be loaded';
        },
      });
  }

  private filters(): ContractFilters {
    const raw = this.filterForm.value;

    return {
      contractPrefix: raw.contractPrefix?.trim(),
      meterType: raw.meterType?.trim(),
      region: this.toNumberOrNull(raw.region),
      fromDate: raw.fromDate || undefined,
      toDate: raw.toDate || undefined,
    };
  }

  private formPayload(): ContractPayload {
    const raw = this.contractForm.value;

    return {
      contractNumber: raw.contractNumber?.trim() ?? '',
      subscriptionCategory: this.blankToNull(raw.subscriptionCategory),
      billingCategory: this.blankToNull(raw.billingCategory),
      urbanType: this.blankToNull(raw.urbanType),
      creationDate: this.blankToNull(raw.creationDate),
      meterState: this.blankToNull(raw.meterState),
      meterType: this.blankToNull(raw.meterType),
      readingYear: this.toNumberOrNull(raw.readingYear),
      readingMonth: this.toNumberOrNull(raw.readingMonth),
      readingDate: this.blankToNull(raw.readingDate),
      consumptionIndex: this.toNumberOrNull(raw.consumptionIndex),
      consumedVolume: this.toNumberOrNull(raw.consumedVolume),
      region: this.toNumberOrNull(raw.region),
    };
  }

  private blankToNull(value: string | null | undefined): string | null {
    const cleanValue = value?.trim();
    return cleanValue ? cleanValue : null;
  }

  private toNumberOrNull(value: string | number | null | undefined): number | null {
    if (value === null || value === undefined || value === '') {
      return null;
    }

    const numericValue = Number(value);
    return Number.isFinite(numericValue) ? numericValue : null;
  }

  private toInputValue(value: number | null): string {
    return value === null ? '' : String(value);
  }

  private readingDateValidator(): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      const readingDateValue = control.get('readingDate')?.value;
      const readingMonthValue = control.get('readingMonth')?.value;
      const readingYearValue = control.get('readingYear')?.value;

      if (readingMonthValue !== null && readingMonthValue !== '') {
        const month = Number(readingMonthValue);
        if (!Number.isInteger(month) || month < 1 || month > 12) {
          return { readingMonthRange: true };
        }
      }

      if (!readingDateValue) {
        return null;
      }

      const date = new Date(`${readingDateValue}T00:00:00`);
      if (Number.isNaN(date.getTime())) {
        return { readingDateInvalid: true };
      }

      const month = date.getMonth() + 1;
      const day = date.getDate();
      const maxDay = this.maxDayForMonth(month);

      if (day > maxDay) {
        return { readingDateInvalid: true };
      }

      if (readingMonthValue !== null && readingMonthValue !== '' && Number(readingMonthValue) !== month) {
        return { readingMonthMismatch: true };
      }

      if (readingYearValue !== null && readingYearValue !== '' && Number(readingYearValue) !== date.getFullYear()) {
        return { readingYearMismatch: true };
      }

      return null;
    };
  }

  private maxDayForMonth(month: number): number {
    if (month === 2) {
      return 28;
    }

    return [4, 6, 9, 11].includes(month) ? 30 : 31;
  }
}
