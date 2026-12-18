import { Component, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { catchError, of, switchMap, timer } from 'rxjs';
import { TelegramApi } from '../services/telegram';
import { LinkCode, LinkStatus } from '../model/credit.model';

@Component({
  selector: 'app-telegram',
  imports: [DatePipe],
  templateUrl: './telegram.html',
})
export class Telegram {
  private api = inject(TelegramApi);

  status = signal<LinkStatus>({ linked: false });
  code = signal<LinkCode | null>(null);
  error = signal('');

  constructor() {
    // le statut est rafraîchi toutes les 4 s : le lien apparaît dès que tu envoies le code au bot
    timer(0, 4000)
      .pipe(
        switchMap(() => this.api.status().pipe(catchError(() => of(null)))),
        takeUntilDestroyed()
      )
      .subscribe((s) => {
        if (s) {
          this.status.set(s);
          if (s.linked) this.code.set(null);
        }
      });
  }

  generate() {
    this.error.set('');
    this.api.generateCode().subscribe({
      next: (c) => this.code.set(c),
      error: (err) => this.error.set(err.status === 0 ? 'Service injoignable.' : 'Erreur ' + err.status),
    });
  }

  unlink() {
    this.api.unlink().subscribe({
      next: () => this.status.set({ linked: false }),
      error: (err) => this.error.set('Erreur ' + err.status),
    });
  }
}
