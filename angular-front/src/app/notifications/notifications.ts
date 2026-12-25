import { Component, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { ClientNotification } from '../model/notification.model';
import { NotificationApi } from '../services/notification-api';

@Component({
  selector: 'app-notifications',
  imports: [DatePipe],
  template: `
    <div class="container mt-4">
      <div class="d-flex justify-content-between align-items-center mb-3">
        <h3 class="mb-0">Mes notifications</h3>
        <button class="btn btn-outline-secondary btn-sm" (click)="load()">Actualiser</button>
      </div>
      @if (error()) {
        <div class="text-danger">{{ error() }}</div>
      } @else if (items() === null) {
        <div class="spinner-border text-warning"></div>
      } @else if (items()!.length === 0) {
        <p class="text-muted">Aucune notification.</p>
      } @else {
        @for (n of items(); track n.id) {
          <div class="alert" [class]="n.status === 'ACCEPTEE' ? 'alert-success' : 'alert-danger'">
            <div class="small text-muted">{{ n.createdAt | date: 'dd/MM/yyyy HH:mm' }}</div>
            {{ n.message }}
          </div>
        }
      }
    </div>
  `,
})
export class Notifications {
  private api = inject(NotificationApi);
  items = signal<ClientNotification[] | null>(null);
  error = signal('');

  constructor() {
    this.load();
  }

  load() {
    this.error.set('');
    this.api.mine().subscribe({
      next: list => this.items.set(list),
      error: () => this.error.set('Impossible de charger vos notifications.'),
    });
  }
}
