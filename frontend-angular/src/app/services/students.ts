import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { environment } from '../../environments/environment.development';
import { Observable } from 'rxjs';
import { PaymentModel, StudentModel } from '../model/students.model';

@Injectable({
  providedIn: 'root',
})
export class Students {


  constructor(private http: HttpClient) { }

  public getAllpayements(): Observable<Array<PaymentModel>> {
    return this.http.get<Array<PaymentModel>>(environment.backendHost + "/payments");
  }

  public getStudents(): Observable<Array<StudentModel>> {
    return this.http.get<Array<StudentModel>>(environment.backendHost + "/students");
  }

  public getStudentPayments(code: string): Observable<Array<PaymentModel>> {
    return this.http.get<Array<PaymentModel>>(environment.backendHost + "/students/" + code + "/payments");
  }

  public savePayment(formData: any): Observable<PaymentModel> {
    return this.http.post<PaymentModel>(environment.backendHost + "/payments", formData);
  }


}
