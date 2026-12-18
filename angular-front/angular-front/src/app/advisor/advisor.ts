import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { CreditApi } from '../services/credit';
import { CreditResponse } from '../model/credit.model';

@Component({
  selector: 'app-advisor',
  imports: [FormsModule, DatePipe, DecimalPipe],
  templateUrl: './advisor.html',
})
export class Advisor implements OnInit {
  private api = inject(CreditApi);

  credits = signal<CreditResponse[]>([]);
  filter = signal<string>('ALL');
  filters = [
    { value: 'ALL', label: 'Toutes' },
    { value: 'PENDING', label: 'En attente' },
    { value: 'ACCEPTED', label: 'Acceptées' },
    { value: 'REFUSED', label: 'Refusées' },
  ];
  shown = computed(() =>
    this.filter() === 'ALL' ? this.credits() : this.credits().filter((c) => c.status === this.filter())
  );

  selected = signal<CreditResponse | null>(null);
  decision: 'ACCEPTED' | 'REFUSED' = 'ACCEPTED';
  reason = '';

  sending = signal(false);
  error = signal('');
  success = signal('');

  ngOnInit() {
    this.load();
  }

  load() {
    this.api.all().subscribe({
      next: (list) => this.credits.set(list),
      error: (err) => this.error.set(this.message(err)),
    });
  }

  open(c: CreditResponse) {
    this.selected.set(c);
    this.decision = 'ACCEPTED';
    this.reason = '';
    this.error.set('');
    this.success.set('');
  }

  cancel() {
    this.selected.set(null);
  }

  get canSubmit(): boolean {
    return this.reason.trim().length > 0;
  }

  submit() {
    const c = this.selected();
    if (!c || !this.canSubmit || this.sending()) return;
    this.sending.set(true);
    this.api.decide(c.reference!, this.decision, this.reason.trim()).subscribe({
      next: (updated) => {
        this.credits.update((list) => list.map((x) => (x.reference === updated.reference ? updated : x)));
        this.success.set(`Demande ${updated.reference} : ${this.statusLabel(updated.status).toLowerCase()}.`);
        this.selected.set(null);
        this.sending.set(false);
      },
      error: (err) => {
        this.error.set(this.message(err));
        this.sending.set(false);
        this.load();
      },
    });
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
