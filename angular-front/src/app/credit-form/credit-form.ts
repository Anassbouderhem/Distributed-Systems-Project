import { Component, computed, inject, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { CreditApi } from '../services/credit-api';

@Component({
  selector: 'app-credit-form',
  imports: [FormsModule, RouterLink, DecimalPipe],
  template: `
    <div class="container mt-4" style="max-width: 520px">
      <h3>Demande de crédit</h3>

      @if (step() === 'form') {
        <div class="mb-3">
          <label class="form-label">Montant (MAD)</label>
          <input type="number" class="form-control" placeholder="1 000 à 1 000 000"
                 [ngModel]="amount()" (ngModelChange)="amount.set($event)">
        </div>
        <div class="mb-3">
          <label class="form-label">Durée (mois)</label>
          <input type="number" class="form-control" placeholder="6 à 360"
                 [ngModel]="duration()" (ngModelChange)="duration.set($event)">
        </div>
        @if (!valid() && (amount() !== null || duration() !== null)) {
          <div class="text-danger mb-2">Montant : 1 000 à 1 000 000. Durée : 6 à 360 mois.</div>
        }
        <button class="btn btn-primary" [disabled]="!valid()" (click)="step.set('confirm')">
          Continuer
        </button>
      }

      @if (step() === 'confirm') {
        <div class="alert alert-info">
          Vous allez déposer une demande de <strong>{{ amount() | number }} MAD</strong>
          sur <strong>{{ duration() }} mois</strong>.
        </div>
        @if (error()) { <div class="text-danger mb-2">{{ error() }}</div> }
        <button class="btn btn-secondary me-2" [disabled]="sending()" (click)="step.set('form')">Modifier</button>
        <button class="btn btn-success" [disabled]="sending()" (click)="confirm()">Confirmer le dépôt</button>
      }

      @if (step() === 'done') {
        <div class="alert alert-success">
          Demande enregistrée. Votre référence : <strong>{{ reference() }}</strong>
        </div>
        <a class="btn btn-primary" routerLink="/credits">Voir mes demandes</a>
      }
    </div>
  `,
})
export class CreditForm {
  private api = inject(CreditApi);

  amount = signal<number | null>(null);
  duration = signal<number | null>(null);
  step = signal<'form' | 'confirm' | 'done'>('form');
  reference = signal('');
  error = signal('');
  sending = signal(false);

  valid = computed(() => {
    const a = this.amount();
    const d = this.duration();
    return a !== null && d !== null && a >= 1000 && a <= 1000000 && d >= 6 && d <= 360;
  });

  confirm() {
    if (!this.valid() || this.sending()) return;   // évite le double dépôt
    this.sending.set(true);
    this.error.set('');
    this.api.create({ amount: this.amount()!, durationMonths: this.duration()! }).subscribe({
      next: credit => {
        this.reference.set(credit.reference);
        this.step.set('done');
        this.sending.set(false);
      },
      error: e => {
        this.error.set(e.error?.detail ?? 'Le dépôt a échoué, veuillez réessayer.');
        this.sending.set(false);
      },
    });
  }
}
