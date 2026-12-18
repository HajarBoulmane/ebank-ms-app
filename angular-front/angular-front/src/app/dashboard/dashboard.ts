import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DashboardApi } from '../services/dashboard';
import { DashboardResponse } from '../model/credit.model';

@Component({
  selector: 'app-dashboard',
  imports: [FormsModule],
  templateUrl: './dashboard.html',
})
export class Dashboard implements OnInit {
  private api = inject(DashboardApi);

  from = '';
  to = '';
  data = signal<DashboardResponse | null>(null);
  error = signal('');

  ngOnInit() {
    this.load();
  }

  load() {
    this.error.set('');
    this.api.get(this.from || undefined, this.to || undefined).subscribe({
      next: (d) => this.data.set(d),
      error: (err) =>
        this.error.set(
          err.status === 0 ? 'Service injoignable.' :
          err.status === 403 ? 'Accès réservé aux conseillers.' :
          err.error?.message ?? 'Erreur ' + err.status
        ),
    });
  }

  reset() {
    this.from = '';
    this.to = '';
    this.load();
  }

  channels(): [string, number][] {
    return Object.entries(this.data()?.byChannel ?? {});
  }

  formatDelay(minutes: number | null | undefined): string {
    if (minutes === null || minutes === undefined) return '—';
    if (minutes < 60) return minutes.toFixed(1) + ' min';
    if (minutes < 1440) return (minutes / 60).toFixed(1) + ' h';
    return (minutes / 1440).toFixed(1) + ' j';
  }
}
