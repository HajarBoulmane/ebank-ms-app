import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { CREDIT_API } from '../config';
import { LinkCode, LinkStatus } from '../model/credit.model';

@Injectable({ providedIn: 'root' })
export class TelegramApi {
  private http = inject(HttpClient);

  status() {
    return this.http.get<LinkStatus>(`${CREDIT_API}/telegram/link`);
  }

  generateCode() {
    return this.http.post<LinkCode>(`${CREDIT_API}/telegram/link-code`, {});
  }

  unlink() {
    return this.http.delete<void>(`${CREDIT_API}/telegram/link`);
  }
}
