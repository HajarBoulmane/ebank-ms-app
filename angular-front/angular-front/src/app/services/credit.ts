import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { CREDIT_API } from '../config';
import { CreditRequest, CreditResponse } from '../model/credit.model';

@Injectable({ providedIn: 'root' })
export class CreditApi {
  private http = inject(HttpClient);

  /** Côté serveur, un CLIENT ne reçoit que ses propres demandes. */
  mine() {
    return this.http.get<CreditResponse[]>(`${CREDIT_API}/credits`);
  }

  submit(request: CreditRequest) {
    return this.http.post<CreditResponse>(`${CREDIT_API}/credits`, request);
  }
}
