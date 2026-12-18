import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { CREDIT_API } from '../config';
import { DashboardResponse } from '../model/credit.model';

@Injectable({ providedIn: 'root' })
export class DashboardApi {
  private http = inject(HttpClient);

  /** from / to : période de dépôt au format YYYY-MM-DD (optionnels). */
  get(from?: string, to?: string) {
    let params = new HttpParams();
    if (from) params = params.set('from', from);
    if (to) params = params.set('to', to);
    return this.http.get<DashboardResponse>(`${CREDIT_API}/dashboard`, { params });
  }
}
