import { Component, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { CreditRequest, CreditStatus } from '../model/credit.model';
import { CreditApi } from '../services/credit-api';

@Component({
  selector: 'app-my-credits',
  imports: [DatePipe, DecimalPipe],
  template: `
    <div class="container mt-4">
      <h3>Mes demandes de crédit</h3>
      @if (error()) {
        <div class="text-danger">{{ error() }}</div>
      } @else if (credits() === null) {
        <div class="spinner-border text-warning"></div>
      } @else if (credits()!.length === 0) {
        <p class="text-muted">Aucune demande pour le moment.</p>
      } @else {
        <table class="table">
          <thead>
            <tr><th>Référence</th><th>Montant</th><th>Durée</th><th>Canal</th><th>Dépôt</th><th>Statut</th><th>Motif</th></tr>
          </thead>
          <tbody>
            @for (c of credits(); track c.reference) {
              <tr>
                <td>{{ c.reference }}</td>
                <td>{{ c.amount | number }} MAD</td>
                <td>{{ c.durationMonths }} mois</td>
                <td>{{ c.channel }}</td>
                <td>{{ c.createdAt | date: 'dd/MM/yyyy HH:mm' }}</td>
                <td><span class="badge" [class]="badge(c.status)">{{ c.status }}</span></td>
                <td>{{ c.decisionReason ?? '-' }}</td>
              </tr>
            }
          </tbody>
        </table>
      }
    </div>
  `,
})
export class MyCredits {
  credits = signal<CreditRequest[] | null>(null);
  error = signal('');

  constructor() {
    inject(CreditApi).mine().subscribe({
      next: list => this.credits.set(list),
      error: () => this.error.set('Impossible de charger vos demandes.'),
    });
  }

  badge(status: CreditStatus): string {
    return { EN_ATTENTE: 'bg-warning text-dark', ACCEPTEE: 'bg-success', REFUSEE: 'bg-danger' }[status];
  }
}
