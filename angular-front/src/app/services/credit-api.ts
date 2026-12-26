import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { CreditRequest, CreditStats } from '../model/credit.model';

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

  all() {
    return this.http.get<CreditRequest[]>(this.base);
  }

  decide(reference: string, accepted: boolean, reason: string) {
    return this.http.put<CreditRequest>(`${this.base}/${reference}/decision`, { accepted, reason });
  }

  stats(from?: string, to?: string) {
    let params = new HttpParams();
    if (from) params = params.set('from', from);
    if (to) params = params.set('to', to);
    return this.http.get<CreditStats>(`${this.base}/stats`, { params });
  }

  linkCode() {
    return this.http.post<{ code: string; expiresAt: string }>(`${this.base}/telegram/link-code`, {});
  }
  telegramStatus() {
    return this.http.get<{ linked: boolean }>(`${this.base}/telegram/status`);
  }
}
