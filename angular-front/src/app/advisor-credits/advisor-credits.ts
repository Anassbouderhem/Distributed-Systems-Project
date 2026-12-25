import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { CreditRequest, CreditStatus } from '../model/credit.model';
import { CreditApi } from '../services/credit-api';

@Component({
  selector: 'app-advisor-credits',
  imports: [DatePipe, DecimalPipe, FormsModule],
  template: `
    <div class="container mt-4">
      <div class="d-flex justify-content-between align-items-center mb-3">
        <h3 class="mb-0">Demandes de crédit</h3>
        <select class="form-select w-auto" [ngModel]="filter()" (ngModelChange)="filter.set($event)">
          <option value="ALL">Toutes</option>
          <option value="EN_ATTENTE">En attente</option>
          <option value="ACCEPTEE">Acceptées</option>
          <option value="REFUSEE">Refusées</option>
        </select>
      </div>

      @if (message()) { <div class="alert alert-success">{{ message() }}</div> }
      @if (error()) { <div class="alert alert-danger">{{ error() }}</div> }

      @if (credits() === null) {
        <div class="spinner-border text-warning"></div>
      } @else if (visible().length === 0) {
        <p class="text-muted">Aucune demande.</p>
      } @else {
        <table class="table align-middle">
          <thead>
            <tr>
              <th>Référence</th><th>Client</th><th>Montant</th><th>Durée</th>
              <th>Canal</th><th>Dépôt</th><th>Statut</th><th>Décision</th>
            </tr>
          </thead>
          <tbody>
            @for (c of visible(); track c.reference) {
              <tr>
                <td>{{ c.reference }}</td>
                <td>{{ c.clientId.substring(0, 8) }}</td>
                <td>{{ c.amount | number }} MAD</td>
                <td>{{ c.durationMonths }} mois</td>
                <td>{{ c.channel }}</td>
                <td>{{ c.createdAt | date: 'dd/MM/yyyy HH:mm' }}</td>
                <td><span class="badge" [class]="badge(c.status)">{{ c.status }}</span></td>
                <td>
                  @if (c.status === 'EN_ATTENTE') {
                    <button class="btn btn-sm btn-primary" (click)="open(c.reference)">Traiter</button>
                  } @else {
                    {{ c.decisionReason }}
                  }
                </td>
              </tr>
              @if (selected() === c.reference) {
                <tr class="table-light">
                  <td colspan="8">
                    <label class="form-label">Motif de la décision</label>
                    <input class="form-control mb-2" maxlength="250"
                           [ngModel]="reason()" (ngModelChange)="reason.set($event)">
                    <button class="btn btn-success me-2" [disabled]="!reason().trim() || sending()"
                            (click)="decide(c.reference, true)">Accepter</button>
                    <button class="btn btn-danger me-2" [disabled]="!reason().trim() || sending()"
                            (click)="decide(c.reference, false)">Refuser</button>
                    <button class="btn btn-link" (click)="selected.set(null)">Annuler</button>
                  </td>
                </tr>
              }
            }
          </tbody>
        </table>
      }
    </div>
  `,
})
export class AdvisorCredits {
  private api = inject(CreditApi);

  credits = signal<CreditRequest[] | null>(null);
  filter = signal<CreditStatus | 'ALL'>('EN_ATTENTE');
  selected = signal<string | null>(null);
  reason = signal('');
  message = signal('');
  error = signal('');
  sending = signal(false);

  visible = computed(() =>
    (this.credits() ?? [])
      .filter(c => this.filter() === 'ALL' || c.status === this.filter())
      .sort((a, b) => b.createdAt.localeCompare(a.createdAt))
  );

  constructor() {
    this.load();
  }

  load() {
    this.api.all().subscribe({
      next: list => this.credits.set(list),
      error: () => this.error.set('Impossible de charger les demandes.'),
    });
  }

  open(reference: string) {
    this.selected.set(reference);
    this.reason.set('');
  }

  decide(reference: string, accepted: boolean) {
    if (this.sending()) return;   // évite la double décision
    this.sending.set(true);
    this.error.set('');
    this.message.set('');
    this.api.decide(reference, accepted, this.reason().trim()).subscribe({
      next: () => {
        this.message.set(`Demande ${reference} ${accepted ? 'acceptée' : 'refusée'}.`);
        this.selected.set(null);
        this.sending.set(false);
        this.load();
      },
      error: e => {
        this.error.set(e.error?.detail ?? 'La décision a échoué.');
        this.sending.set(false);
        this.load();
      },
    });
  }

  badge(status: CreditStatus): string {
    return { EN_ATTENTE: 'bg-warning text-dark', ACCEPTEE: 'bg-success', REFUSEE: 'bg-danger' }[status];
  }
}
