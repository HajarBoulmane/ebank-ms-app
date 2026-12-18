import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { CreditApi } from '../services/credit';
import { CreditResponse } from '../model/credit.model';

type Step = 'form' | 'confirm' | 'done';

@Component({
  selector: 'app-credits',
  imports: [FormsModule, DatePipe, DecimalPipe],
  templateUrl: './credits.html',
})
export class Credits implements OnInit {
  private api = inject(CreditApi);

  amount: number | null = null;
  durationMonths: number | null = null;

  step = signal<Step>('form');
  sending = signal(false);
  error = signal('');
  submitted = signal<CreditResponse | null>(null);
  credits = signal<CreditResponse[]>([]);

  ngOnInit() {
    this.load();
  }

  load() {
    this.api.mine().subscribe({
      next: (list) => this.credits.set(list),
      error: (err) => this.error.set(this.message(err)),
    });
  }

  get valid(): boolean {
    return (
      !!this.amount && this.amount > 0 &&
      !!this.durationMonths && this.durationMonths >= 1 && this.durationMonths <= 360
    );
  }

  // 1) saisie -> 2) récapitulatif -> 3) confirmation explicite -> référence
  review() {
    if (this.valid) {
      this.error.set('');
      this.step.set('confirm');
    }
  }

  edit() {
    this.step.set('form');
  }

  confirm() {
    if (!this.valid || this.sending()) return;
    this.sending.set(true);
    this.api
      .submit({ amount: this.amount!, durationMonths: this.durationMonths!, channel: 'ANGULAR' })
      .subscribe({
        next: (credit) => {
          this.submitted.set(credit);
          this.step.set('done');
          this.sending.set(false);
          this.load();
        },
        error: (err) => {
          this.error.set(this.message(err));
          this.sending.set(false);
        },
      });
  }

  newRequest() {
    this.amount = null;
    this.durationMonths = null;
    this.submitted.set(null);
    this.error.set('');
    this.step.set('form');
  }

  statusLabel(s?: string): string {
    return s === 'ACCEPTED' ? 'Acceptée' : s === 'REFUSED' ? 'Refusée' : 'En attente';
  }

  statusClass(s?: string): string {
    return s === 'ACCEPTED' ? 'bg-success' : s === 'REFUSED' ? 'bg-danger' : 'bg-warning text-dark';
  }

  private message(err: any): string {
    if (err.status === 0) return 'Service injoignable (gateway ou credit-service arrêté ?).';
    if (err.status === 401) return 'Session expirée, reconnecte-toi.';
    if (err.status === 403) return 'Accès refusé.';
    return err.error?.message ?? 'Erreur ' + err.status;
  }
}
