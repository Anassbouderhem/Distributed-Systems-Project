import { Component, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { CreditApi } from '../services/credit-api';

@Component({
  selector: 'app-telegram-link',
  imports: [DatePipe],
  template: `
    <div class="container mt-4" style="max-width: 560px">
      <h3>Associer mon compte Telegram</h3>

      @if (linked()) {
        <div class="alert alert-success">Un compte Telegram est associé à votre identité E-Bank.</div>
      } @else {
        <div class="alert alert-secondary">Aucun compte Telegram associé pour le moment.</div>
      }

      <p>Générez un code à usage unique (valable 10 minutes), puis envoyez-le au bot Telegram.</p>
      <button class="btn btn-primary mb-3" [disabled]="loading()" (click)="generate()">Générer un code</button>

      @if (code()) {
        <div class="card mb-3"><div class="card-body">
          <div>Envoyez ce message au bot <strong>&#64;Ebank_bot</strong> :</div>
          <div class="fs-4 font-monospace my-2">/link {{ code() }}</div>
          <div class="small text-muted">Expire à {{ expiresAt() | date: 'HH:mm' }}</div>
          <button class="btn btn-outline-secondary btn-sm mt-2" (click)="refresh()">
            J'ai envoyé le code, vérifier
          </button>
        </div></div>
      }
      @if (error()) { <div class="text-danger">{{ error() }}</div> }
    </div>
  `,
})
export class TelegramLink {
  private api = inject(CreditApi);

  linked = signal(false);
  code = signal('');
  expiresAt = signal('');
  loading = signal(false);
  error = signal('');

  constructor() {
    this.refresh();
  }

  refresh() {
    this.api.telegramStatus().subscribe({
      next: s => this.linked.set(s.linked),
      error: () => this.error.set("Impossible de vérifier l'état de l'association."),
    });
  }

  generate() {
    this.loading.set(true);
    this.error.set('');
    this.api.linkCode().subscribe({
      next: r => {
        this.code.set(r.code);
        this.expiresAt.set(r.expiresAt);
        this.loading.set(false);
      },
      error: () => {
        this.error.set('Impossible de générer un code.');
        this.loading.set(false);
      },
    });
  }
}
