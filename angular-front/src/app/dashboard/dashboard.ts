import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CreditStats } from '../model/credit.model';
import { CreditApi } from '../services/credit-api';

@Component({
  selector: 'app-dashboard',
  imports: [FormsModule],
  template: `
    <div class="container mt-4">
      <h3>Tableau de bord</h3>

      <div class="row g-2 align-items-end mb-4">
        <div class="col-auto">
          <label class="form-label">Déposées du</label>
          <input type="date" class="form-control" [ngModel]="from()" (ngModelChange)="from.set($event)">
        </div>
        <div class="col-auto">
          <label class="form-label">au</label>
          <input type="date" class="form-control" [ngModel]="to()" (ngModelChange)="to.set($event)">
        </div>
        <div class="col-auto">
          <button class="btn btn-primary me-2" [disabled]="invalid()" (click)="load()">Appliquer</button>
          <button class="btn btn-outline-secondary" (click)="reset()">Réinitialiser</button>
        </div>
      </div>
      @if (invalid()) {
        <div class="text-danger mb-3">La date de début doit précéder la date de fin.</div>
      }
      @if (error()) { <div class="alert alert-danger">{{ error() }}</div> }

      @if (stats(); as s) {
        <div class="row g-3">
          <div class="col-md-4">
            <div class="card text-bg-warning"><div class="card-body">
              <div class="fs-1">{{ s.pending }}</div>En attente
            </div></div>
          </div>
          <div class="col-md-4">
            <div class="card text-bg-success"><div class="card-body">
              <div class="fs-1">{{ s.accepted }}</div>Acceptées
            </div></div>
          </div>
          <div class="col-md-4">
            <div class="card text-bg-danger"><div class="card-body">
              <div class="fs-1">{{ s.refused }}</div>Refusées
            </div></div>
          </div>
        </div>
        <div class="card mt-3"><div class="card-body">
          Délai moyen entre le dépôt et la décision :
          <strong>{{ formatDelay(s.averageDecisionSeconds) }}</strong>
        </div></div>
      } @else if (!error()) {
        <div class="spinner-border text-warning"></div>
      }
    </div>
  `,
})
export class Dashboard {
  private api = inject(CreditApi);

  from = signal('');
  to = signal('');
  stats = signal<CreditStats | null>(null);
  error = signal('');

  invalid = computed(() => !!this.from() && !!this.to() && this.from() > this.to());

  constructor() {
    this.load();
  }

  load() {
    this.error.set('');
    this.api.stats(this.from() || undefined, this.to() || undefined).subscribe({
      next: s => this.stats.set(s),
      error: () => this.error.set('Impossible de charger les statistiques.'),
    });
  }

  reset() {
    this.from.set('');
    this.to.set('');
    this.load();
  }

  formatDelay(seconds: number | null): string {
    if (seconds === null) return 'aucune demande traitée';
    if (seconds < 60) return `${Math.round(seconds)} s`;
    if (seconds < 3600) return `${Math.round(seconds / 60)} min`;
    if (seconds < 86400) return `${(seconds / 3600).toFixed(1)} h`;
    return `${(seconds / 86400).toFixed(1)} j`;
  }
}
