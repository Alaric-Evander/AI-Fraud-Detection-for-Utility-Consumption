import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  ActionLog,
  ActionLogFilters,
  AppUser,
  BatchPredictionResponse,
  ContractData,
  ContractFilters,
  ContractHistory,
  ContractPayload,
  FlaskHealth,
  FraudPrediction,
  MLModelOption,
  PageResponse,
  PredictionHistoryFilters,
  PredictionResponse,
  ThresholdResponse,
  UserPayload,
} from '../model/fraud.model';

@Injectable({
  providedIn: 'root',
})
export class FraudApi {
  private readonly baseUrl = environment.backendHost;

  constructor(private http: HttpClient) {}

  searchContracts(prefix: string, limit = 10): Observable<string[]> {
    const params = new HttpParams()
      .set('prefix', prefix)
      .set('limit', limit);

    return this.http.get<string[]>(`${this.baseUrl}/contracts/search`, { params });
  }

  getContracts(
    filters: ContractFilters,
    page: number,
    size: number,
  ): Observable<PageResponse<ContractData>> {
    let params = new HttpParams()
      .set('page', page)
      .set('size', size);

    params = this.appendOptionalParams(params, filters);

    return this.http.get<PageResponse<ContractData>>(`${this.baseUrl}/contracts`, { params });
  }

  createContract(payload: ContractPayload): Observable<ContractData> {
    return this.http.post<ContractData>(`${this.baseUrl}/contracts`, payload);
  }

  updateContract(id: number, payload: ContractPayload): Observable<ContractData> {
    return this.http.put<ContractData>(`${this.baseUrl}/contracts/rows/${id}`, payload);
  }

  deleteContract(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/contracts/rows/${id}`);
  }

  getContractHistory(contractNumber: string): Observable<ContractHistory[]> {
    return this.http.get<ContractHistory[]>(
      `${this.baseUrl}/contracts/${encodeURIComponent(contractNumber)}`,
    );
  }

  predictContract(contractNumber: string, activeModels?: string[]): Observable<PredictionResponse> {
    return this.http.post<PredictionResponse>(
      `${this.baseUrl}/predictions/${encodeURIComponent(contractNumber)}`,
      activeModels ? { activeModels } : null,
    );
  }

  predictBatch(contractNumbers: string[], activeModels?: string[]): Observable<BatchPredictionResponse> {
    return this.http.post<BatchPredictionResponse>(`${this.baseUrl}/predictions/batch`, {
      contractNumbers,
      activeModels,
    });
  }

  checkFlaskHealth(): Observable<FlaskHealth> {
    return this.http.get<FlaskHealth>(`${this.baseUrl}/predictions/flask-health`);
  }

  getPredictionModels(): Observable<MLModelOption[]> {
    return this.http.get<MLModelOption[]>(`${this.baseUrl}/predictions/models`);
  }

  updateThreshold(threshold: number): Observable<ThresholdResponse> {
    return this.http.post<ThresholdResponse>(`${this.baseUrl}/predictions/threshold`, {
      threshold,
    });
  }

  getPredictionHistory(
    filters: PredictionHistoryFilters,
    page: number,
    size: number,
  ): Observable<PageResponse<FraudPrediction>> {
    let params = new HttpParams()
      .set('page', page)
      .set('size', size);

    params = this.appendOptionalParams(params, filters);

    return this.http.get<PageResponse<FraudPrediction>>(`${this.baseUrl}/predictions/history`, {
      params,
    });
  }

  deletePrediction(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/predictions/history/${id}`);
  }

  getUsers(): Observable<AppUser[]> {
    return this.http.get<AppUser[]>(`${this.baseUrl}/users`);
  }

  createUser(payload: UserPayload): Observable<AppUser> {
    return this.http.post<AppUser>(`${this.baseUrl}/users`, payload);
  }

  updateUser(id: number, payload: UserPayload): Observable<AppUser> {
    return this.http.put<AppUser>(`${this.baseUrl}/users/${id}`, payload);
  }

  deleteUser(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/users/${id}`);
  }

  getActionLogs(
    filters: ActionLogFilters,
    page: number,
    size: number,
  ): Observable<PageResponse<ActionLog>> {
    let params = new HttpParams()
      .set('page', page)
      .set('size', size);

    params = this.appendOptionalParams(params, filters);

    return this.http.get<PageResponse<ActionLog>>(`${this.baseUrl}/logs`, { params });
  }

  private appendOptionalParams(
    params: HttpParams,
    filters: object,
  ): HttpParams {
    let nextParams = params;

    Object.entries(filters).forEach(([key, value]) => {
      if (value === undefined || value === null || value === '') {
        return;
      }

      nextParams = nextParams.set(key, String(value));
    });

    return nextParams;
  }
}
