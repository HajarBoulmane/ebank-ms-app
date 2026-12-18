import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { NOTIFICATION_API } from '../config';
import { AppNotification } from '../model/credit.model';

@Injectable({ providedIn: 'root' })
export class NotificationApi {
  private http = inject(HttpClient);

  list() {
    return this.http.get<AppNotification[]>(`${NOTIFICATION_API}/notifications`);
  }

  markSeen(id: string) {
    return this.http.put<AppNotification>(`${NOTIFICATION_API}/notifications/${id}/seen`, {});
  }
}
