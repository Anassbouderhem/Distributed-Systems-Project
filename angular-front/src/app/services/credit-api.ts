import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { CreditRequest } from '../model/credit.model';

@Injectable({ providedIn: 'root' })
export class CreditApi {
  private http = inject(HttpClient);
  private base = 'http://localhost:9999/CREDIT-SERVICE/credits';

  create(form: { amount: number; durationMonths: number }) {
    return this.http.post<CreditRequest>(this.base, form);
  }

  mine() {
    return this.http.get<CreditRequest[]>(`${this.base}/me`);
  }
}
