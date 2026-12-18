import { Component, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { catchError, of, switchMap, timer } from 'rxjs';
import { NotificationApi } from '../services/notification';
import { AppNotification } from '../model/credit.model';

@Component({
  selector: 'app-notifications',
  imports: [DatePipe],
  templateUrl: './notifications.html',
})
export class Notifications {
  private api = inject(NotificationApi);

  items = signal<AppNotification[]>([]);
  error = signal('');

  constructor() {
    // rafraîchissement automatique toutes les 10 s
    timer(0, 10000)
      .pipe(
        switchMap(() =>
          this.api.list().pipe(
            catchError((err) => {
              this.error.set(err.status === 0 ? 'Service de notifications injoignable.' : 'Erreur ' + err.status);
              return of(null);
            })
          )
        ),
        takeUntilDestroyed()
      )
      .subscribe((list) => {
        if (list) {
          this.error.set('');
          this.items.set(list);
        }
      });
  }

  markSeen(n: AppNotification) {
    this.api.markSeen(n.id).subscribe((updated) =>
      this.items.update((list) => list.map((x) => (x.id === updated.id ? updated : x)))
    );
  }

  statusClass(s?: string): string {
    return s === 'ACCEPTED' ? 'bg-success' : s === 'REFUSED' ? 'bg-danger' : 'bg-secondary';
  }
}
